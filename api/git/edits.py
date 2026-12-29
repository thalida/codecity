"""How many times each file was edited, and when, followed through moves."""

from __future__ import annotations

from collections import defaultdict
from collections.abc import Callable
from typing import NamedTuple


# Enough for anything that weighs recent work more; caps what a changelog costs.
WORKED_ON_LIMIT = 50


class FileChange(NamedTuple):
    """One path in one commit, the way ``git log --raw`` reports it."""

    status: str
    path: str
    old_sha: str
    new_sha: str


class EditCounter:
    """Fed one commit's changes at a time, newest commit first.

    Creating a file is not an edit, and neither is moving it unchanged. See
    "Counting edits" in the README for how a move is recognized."""

    def __init__(self) -> None:
        self.edits: dict[str, int] = {}
        # Newest first: the day of each edit, then of the commit that added the file.
        self.worked_on: dict[str, list[int]] = {}
        # Path as of the commit being read -> path today. None once the file was
        # created: an older commit naming that path means a different file.
        self._today: dict[str, str | None] = {}

    def add_commit(self, changes: list[FileChange], day: int) -> None:
        added = [c for c in changes if c.status == "A"]
        deleted = [c for c in changes if c.status == "D"]
        for change in changes:
            if change.status not in "AD" and change.old_sha != change.new_sha:
                self._count(self._path_today(change.path), day)
        if not added:
            return
        moved: dict[str, str | None] = {}
        arrived: set[str] = set()
        for new, old in _pair_moves(added, deleted):
            today = self._path_today(new.path)
            if new.new_sha != old.old_sha:
                self._count(today, day)
            moved[old.path] = today
            arrived.add(new.path)
        for change in added:
            if change.path not in arrived:
                self._work(self._path_today(change.path), day)
        self._today.update({c.path: None for c in added})
        self._today.update(moved)

    def paths_today(self, changes: list[FileChange]) -> list[str]:
        """Where each changed file is now, or was when it was last seen."""
        return [self._today.get(c.path) or c.path for c in changes]

    def _path_today(self, path: str) -> str | None:
        return self._today.get(path, path)

    def _count(self, path: str | None, day: int) -> None:
        if path is not None:
            self.edits[path] = self.edits.get(path, 0) + 1
            self._work(path, day)

    def _work(self, path: str | None, day: int) -> None:
        if path is not None:
            days = self.worked_on.setdefault(path, [])
            if len(days) < WORKED_ON_LIMIT:
                days.append(day)


def _pair_moves(
    added: list[FileChange], deleted: list[FileChange]
) -> list[tuple[FileChange, FileChange]]:
    """(new, old) for each move: same content first, then same file name. Only
    where the match is one to one, since a guess would hand over a history."""
    pairs: list[tuple[FileChange, FileChange]] = []
    for new_key, old_key in ((_new_sha, _old_sha), (_file_name, _file_name)):
        taken = {c.path for pair in pairs for c in pair}
        news = _only_ones(added, new_key, taken)
        olds = _only_ones(deleted, old_key, taken)
        pairs += [(news[k], olds[k]) for k in news.keys() & olds.keys()]
    return pairs


def _new_sha(change: FileChange) -> str:
    return change.new_sha


def _old_sha(change: FileChange) -> str:
    return change.old_sha


def _file_name(change: FileChange) -> str:
    return change.path.rsplit("/", 1)[-1]


def _only_ones(
    changes: list[FileChange], key: Callable[[FileChange], str], taken: set[str]
) -> dict[str, FileChange]:
    groups: defaultdict[str, list[FileChange]] = defaultdict(list)
    for change in changes:
        if change.path not in taken:
            groups[key(change)].append(change)
    return {k: group[0] for k, group in groups.items() if len(group) == 1}
