"""Which folder a commit was mostly about."""

from __future__ import annotations

from collections import Counter


def main_folder(paths: list[str]) -> str:
    """The deepest folder holding over half of `paths`, or "" for the root."""
    inside: Counter[str] = Counter()
    for path in paths:
        end = path.rfind("/")
        while end > 0:
            inside[path[:end]] += 1
            end = path.rfind("/", 0, end)
    # Two folders can only both hold over half when one is inside the other.
    most = [folder for folder, n in inside.items() if 2 * n > len(paths)]
    return max(most, key=len, default="")
