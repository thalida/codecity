"""Which folder each commit was mostly about."""

from __future__ import annotations

from pathlib import Path

import pytest

from api.git.folders import main_folder
from api.git.meta import collect_git_history
from api.tests.git.test_edits import Repo


@pytest.mark.parametrize(
    "paths,expected",
    [
        ([], ""),
        (["README.md"], ""),
        (["api/scan/tree.py"], "api/scan"),
        (["api/scan/a.py", "api/git/b.py"], "api"),
        (["api/scan/a.py", "api/scan/b.py", "app/main.ts"], "api/scan"),
        (["api/a.py", "app/b.ts"], ""),
        (["api/a.py", "api-docs/b.md"], ""),
    ],
    ids=["none", "root", "one", "siblings", "most", "spread", "same-start"],
)
def test_main_folder(paths: list[str], expected: str) -> None:
    assert main_folder(paths) == expected


@pytest.fixture
def repo(tmp_path: Path) -> Repo:
    return Repo(tmp_path)


def folders(repo: Repo) -> list[str]:
    history = collect_git_history(repo.root, use_cache=False)
    return [c.folder for c in history.commits]


def test_a_commit_follows_its_files_when_their_folder_is_renamed(repo: Repo) -> None:
    repo.write("old/a.txt", "one")
    repo.commit()
    repo.write("old/a.txt", "two")
    repo.commit()
    repo.move("old/a.txt", "new/a.txt")
    repo.commit()
    assert folders(repo) == ["new", "new", "new"]


def test_deleted_files_only_count_on_their_own(repo: Repo) -> None:
    for name in "abc":
        repo.write(f"gone/{name}.txt", name)
    repo.write("kept/d.txt", "d")
    repo.commit()
    for name in "ab":
        (repo.root / f"gone/{name}.txt").unlink()
    repo.write("kept/d.txt", "changed")
    repo.commit()
    (repo.root / "gone/c.txt").unlink()
    repo.commit()
    assert folders(repo) == ["gone", "kept", "gone"]


def test_a_merge_has_the_folder_of_what_it_brings_in(repo: Repo) -> None:
    repo.write("top.txt", "one")
    repo.commit()
    repo.branch("side")
    repo.write("side/a.txt", "a")
    repo.commit()
    repo.merge_into_main("side")
    assert folders(repo) == ["", "side", "side"]
