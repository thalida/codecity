"""What the scanner is allowed to see: the global noise list, per-project
``.codecityignore`` overrides, and the filtered directory listing every walk
is built on."""

from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

# Noise someone committed on purpose, which the tracked-files filter can't
# catch. What is deliberately absent, and why, is in this package's README.
ALWAYS_SKIP: frozenset[str] = frozenset(
    {
        ".git",
        ".hg",
        ".svn",  # VCS
        "node_modules",  # JS
        ".venv",
        "venv",
        "env",
        "__pycache__",  # Python
        "target",
        ".cargo",  # Rust
        ".next",
        ".nuxt",
        ".svelte-kit",  # framework caches
        ".pytest_cache",
        ".mypy_cache",
        ".ruff_cache",
        ".tox",
        ".coverage",
        "htmlcov",  # test/coverage
        ".idea",
        ".vscode",  # IDE state
        ".DS_Store",  # macOS junk
        "package-lock.json",
        "yarn.lock",
        "pnpm-lock.yaml",  # JS
        "bun.lock",
        "bun.lockb",  # Bun
        "deno.lock",  # Deno
        "Cargo.lock",  # Rust
        "poetry.lock",
        "uv.lock",
        "Pipfile.lock",  # Python
        "composer.lock",  # PHP
        "Gemfile.lock",  # Ruby
        "mix.lock",  # Elixir
        "Podfile.lock",  # CocoaPods
        "flake.lock",  # Nix
        "Gopkg.lock",
        "go.sum",  # Go
        "sbom.json",  # CycloneDX / SPDX
        "sqlite3.c",
        "miniz.c",
        "lua.c",  # vendored amalgamations
    }
)


def normalize_excludes(exclude: list[str]) -> frozenset[str]:
    """Repeated `?exclude=` params as root-anchored rel-paths: trimmed, empties
    dropped, one leading '/' stripped.

    Here rather than in the routes because the shape it produces is the one
    SkipRules.load consumes, and both the manifest and timeline routes have to
    produce it identically or a bundle keys differently from the scan."""
    return frozenset(e.strip().lstrip("/") for e in exclude if e.strip())


@dataclass(frozen=True, slots=True)
class SkipRules:
    """The resolved skip decision for one scan root. Travels as one value
    because every walk needs all four sets together."""

    ignore_names: frozenset[str] = frozenset()
    ignore_paths: frozenset[str] = frozenset()
    unignore_names: frozenset[str] = frozenset()
    unignore_paths: frozenset[str] = frozenset()

    @classmethod
    def load(
        cls,
        root: Path,
        *,
        extra_exclude_paths: frozenset[str] = frozenset(),
    ) -> "SkipRules":
        """Read ``<root>/.codecityignore``, folding in UI-supplied excludes.

        A line without '/' matches that name anywhere in the tree; a line with
        '/' is a path anchored to the root. A leading ``!`` un-ignores, which
        is the only way to override ALWAYS_SKIP. Comments (#), blank lines, and
        surrounding whitespace/slashes are stripped. The file is optional, and
        a symlink counts as absent.

        Excludes join ``ignore_paths`` so they can't resurrect a default skip.
        """
        names: set[str] = set()
        paths: set[str] = set(extra_exclude_paths)
        unignore_names: set[str] = set()
        unignore_paths: set[str] = set()
        ignore_file = root / ".codecityignore"
        text = ""
        # The repo wrote it, so a symlink could aim this read at any path here,
        # an endless one like /dev/zero included.
        if ignore_file.is_file() and not ignore_file.is_symlink():
            try:
                text = ignore_file.read_text(encoding="utf-8")
            except (OSError, UnicodeDecodeError):
                pass
        for raw in text.splitlines():
            line = raw.strip()
            if not line or line.startswith("#"):
                continue
            negate = line.startswith("!")
            if negate:
                line = line[1:]
            line = line.removeprefix("/").removesuffix("/")
            if not line:
                continue
            target_names = unignore_names if negate else names
            target_paths = unignore_paths if negate else paths
            if "/" in line:
                target_paths.add(line)
            else:
                target_names.add(line)
        return cls(
            ignore_names=frozenset(names),
            ignore_paths=frozenset(paths),
            unignore_names=frozenset(unignore_names),
            unignore_paths=frozenset(unignore_paths),
        )

    def skips(self, name: str, rel_path: str) -> bool:
        """First match wins: .git, then negations, then the ignore lists.

        .git is unconditional — walking the object database is never useful,
        so ``!.git`` is silently ignored."""
        if name == ".git":
            return True
        if name in self.unignore_names or rel_path in self.unignore_paths:
            return False
        return (
            name in ALWAYS_SKIP
            or name in self.ignore_names
            or rel_path in self.ignore_paths
        )

    def skips_path(self, rel_path: str) -> bool:
        """``skips`` on every segment — a skipped parent hides the file. For
        paths that arrive flat (ls-tree) rather than a directory at a time."""
        parts = rel_path.split("/")
        for i in range(len(parts)):
            if self.skips(parts[i], "/".join(parts[: i + 1])):
                return True
        return False


def tracked_entries(
    abs_dir: str,
    rel_dir: str,
    *,
    tracked: set[str],
    rules: SkipRules,
) -> list[tuple[os.DirEntry[str], str]]:
    """Survivors of one directory, each paired with its repo-relative path.

    The single source of 'which entries, in what order' — the tree build and
    the signature walk share it, which is what keeps their hashes identical."""
    try:
        entries = sorted(os.scandir(abs_dir), key=lambda e: e.name)
    except OSError:
        return []
    out: list[tuple[os.DirEntry[str], str]] = []
    for entry in entries:
        entry_rel = entry.name if rel_dir == "." else f"{rel_dir}/{entry.name}"
        if rules.skips(entry.name, entry_rel) or entry_rel not in tracked:
            continue
        out.append((entry, entry_rel))
    return out
