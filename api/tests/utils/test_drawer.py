"""Drawer: who waits, who shares a drawing, and what it remembers."""

from __future__ import annotations

import asyncio
import threading
from pathlib import Path

import pytest

from api.utils.drawer import CannotDrawNow, Drawer, TooSlow


def _files(root: Path, count: int) -> list[Path]:
    files = [root / str(i) for i in range(count)]
    for f in files:
        f.write_text("x")
    return files


def test_asking_at_once_for_one_file_draws_it_once(tmp_path: Path):
    drawn: list[Path] = []
    go = threading.Event()

    def draw(path: Path) -> bytes:
        drawn.append(path)
        go.wait(5)
        return b"png"

    async def ask() -> list[bytes | None]:
        (file,) = _files(tmp_path, 1)
        drawer = Drawer(draw, at_once=2, waiting=0, remember=1)
        asks = [asyncio.create_task(drawer.png(file, file.stat())) for _ in range(9)]
        await asyncio.sleep(0.05)
        # One that gives up leaves the drawing to the others.
        asks.pop(0).cancel()
        go.set()
        return await asyncio.gather(*asks)

    assert asyncio.run(ask()) == [b"png"] * 8
    assert len(drawn) == 1


def test_a_long_line_is_refused_but_known_answers_are_not(tmp_path: Path):
    go = threading.Event()
    known, *others, late = _files(tmp_path, 4)

    def draw(path: Path) -> bytes:
        if path != known:
            go.wait(5)
        return path.name.encode()

    async def ask() -> None:
        drawer = Drawer(draw, at_once=1, waiting=1, remember=9)
        await drawer.png(known, known.stat())
        asks = [asyncio.create_task(drawer.png(f, f.stat())) for f in others]
        await asyncio.sleep(0.05)
        with pytest.raises(CannotDrawNow):
            await drawer.png(late, late.stat())
        assert await drawer.png(known, known.stat()) == b"0"
        go.set()
        assert await asyncio.gather(*asks) == [b"1", b"2"]
        assert await drawer.png(late, late.stat()) == b"3"

    asyncio.run(ask())


@pytest.mark.parametrize("error", [CannotDrawNow, TooSlow, OSError])
def test_it_remembers_answers_but_no_errors(tmp_path: Path, error: type[Exception]):
    a, b = _files(tmp_path, 2)
    answers: list[bytes | None | type[Exception]] = [error, None, b"b", b"again"]

    def draw(_path: Path) -> bytes | None:
        answer = answers.pop(0)
        if isinstance(answer, type):
            raise answer
        return answer

    async def ask() -> None:
        drawer = Drawer(draw, at_once=1, waiting=0, remember=1)
        with pytest.raises(error):
            await drawer.png(a, a.stat())
        assert await drawer.png(a, a.stat()) is None
        assert await drawer.png(a, a.stat()) is None
        assert await drawer.png(b, b.stat()) == b"b"
        assert await drawer.png(a, a.stat()) == b"again"

    asyncio.run(ask())
