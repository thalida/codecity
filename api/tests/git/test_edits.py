"""How many times each file was edited, followed through moves."""

from __future__ import annotations

import os
import subprocess
from pathlib import Path

import pytest

from api.git.edits import EditCounter, FileChange
from api.git.meta import collect_git_history
from api.utils.dates import epoch_day


class Repo:
    def __init__(self, root: Path) -> None:
        self.root = root
        self._commits = 0
        self._git("init", "-q", "-b", "main")
        self._git("config", "user.email", "t@example.com")
        self._git("config", "user.name", "T")

    def _git(self, *args: str) -> None:
        # A day apart, so git lists them in the order they were made.
        date = f"2024-01-{self._commits + 1:02}T00:00:00Z"
        dates = {"GIT_AUTHOR_DATE": date, "GIT_COMMITTER_DATE": date}
        subprocess.run(
            ["git", "-C", str(self.root), *args], check=True, env=os.environ | dates
        )

    def write(self, path: str, text: str) -> None:
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text)

    def move(self, old: str, new: str) -> None:
        self.write(new, (self.root / old).read_text())
        (self.root / old).unlink()

    def commit(self) -> None:
        self._git("add", "-A")
        self._git("-c", "commit.gpgsign=false", "commit", "-q", "-m", "change")
        self._commits += 1

    def branch(self, name: str) -> None:
        self._git("checkout", "-q", "-b", name)

    def merge_into_main(self, name: str) -> None:
        self._git("checkout", "-q", "main")
        self._git("-c", "commit.gpgsign=false", "merge", "-q", "--no-ff", name)

    def edits(self, path: str) -> int:
        return collect_git_history(self.root, use_cache=False).edits.get(path, 0)

    def worked_on(self, path: str) -> list[int]:
        """Counted from the day of the first commit."""
        days = collect_git_history(self.root, use_cache=False).worked_on[path]
        return [day - epoch_day("2024-01-01T00:00:00Z") for day in days]


@pytest.fixture
def repo(tmp_path: Path) -> Repo:
    repo = Repo(tmp_path)
    repo.write("src/a.py", "one\n")
    repo.commit()
    return repo


def test_a_new_file_has_no_edits(repo: Repo) -> None:
    assert repo.edits("src/a.py") == 0


def test_each_later_commit_counts_once(repo: Repo) -> None:
    for text in ("two\n", "three\n"):
        repo.write("src/a.py", text)
        repo.commit()
    assert repo.edits("src/a.py") == 2


def test_a_move_keeps_the_count_and_is_not_an_edit(repo: Repo) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    repo.move("src/a.py", "lib/b.py")
    repo.commit()
    assert repo.edits("lib/b.py") == 1


def test_a_move_that_also_changes_the_file_is_an_edit(repo: Repo) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    (repo.root / "src/a.py").unlink()
    repo.write("lib/a.py", "three\n")
    repo.commit()
    assert repo.edits("lib/a.py") == 2


def test_a_file_that_takes_over_an_old_name_starts_over(repo: Repo) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    repo.move("src/a.py", "lib/b.py")
    repo.commit()
    repo.write("src/a.py", "something else\n")
    repo.commit()
    assert repo.edits("src/a.py") == 0
    assert repo.edits("lib/b.py") == 1


def test_a_name_shared_by_several_files_is_not_a_move(repo: Repo) -> None:
    for folder in ("x", "y"):
        repo.write(f"{folder}/__init__.py", f"{folder}\n")
    repo.commit()
    for folder in ("x", "y"):
        repo.write(f"{folder}/__init__.py", f"{folder} again\n")
    repo.commit()
    for folder in ("x", "y"):
        (repo.root / folder / "__init__.py").unlink()
    repo.write("z/__init__.py", "z\n")
    repo.commit()
    assert repo.edits("z/__init__.py") == 0


def test_a_merge_does_not_count_the_branch_again(repo: Repo) -> None:
    repo.branch("side")
    repo.write("src/a.py", "two\n")
    repo.commit()
    repo.merge_into_main("side")
    assert repo.edits("src/a.py") == 1


def test_making_a_file_executable_is_not_an_edit(repo: Repo) -> None:
    (repo.root / "src/a.py").chmod(0o755)
    repo.commit()
    assert repo.edits("src/a.py") == 0


def test_work_days_run_from_the_last_edit_back_to_the_first_commit(repo: Repo) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    repo.write("other.py", "one\n")
    repo.commit()
    repo.write("src/a.py", "three\n")
    repo.commit()
    assert repo.worked_on("src/a.py") == [3, 1, 0]
    assert repo.worked_on("other.py") == [2]


def test_a_move_keeps_the_work_days_and_is_not_one(repo: Repo) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    repo.move("src/a.py", "lib/b.py")
    repo.commit()
    assert repo.worked_on("lib/b.py") == [1, 0]


def test_a_file_that_takes_over_an_old_name_starts_its_days_over(repo: Repo) -> None:
    repo.move("src/a.py", "lib/b.py")
    repo.commit()
    repo.write("src/a.py", "something else\n")
    repo.commit()
    assert repo.worked_on("src/a.py") == [2]
    assert repo.worked_on("lib/b.py") == [0]


def test_every_day_of_work_is_there_once_however_many_edits_it_had() -> None:
    counter = EditCounter()
    for day in range(200, 0, -1):
        for edit in range(3):
            counter.add_commit(
                [FileChange("M", "log.md", f"{day}{edit}", f"{day}{edit}x")], day
            )
    assert counter.edits["log.md"] == 600
    assert counter.worked_on["log.md"] == list(range(200, 0, -1))


def test_the_count_survives_the_cache(repo: Repo, redirect_cache_root: Path) -> None:
    repo.write("src/a.py", "two\n")
    repo.commit()
    fresh = collect_git_history(repo.root, use_cache=False)
    cached = collect_git_history(repo.root)
    assert cached.edits == fresh.edits
    assert cached.worked_on == fresh.worked_on
