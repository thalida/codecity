"""Draws files on a few threads of its own, so a city full of them asking at once
leaves the rest of the server free."""

from __future__ import annotations

import asyncio
import os
from collections.abc import Callable
from functools import partial
from pathlib import Path

from anyio import CapacityLimiter, to_thread

_Key = tuple[str, float, int]


class CannotDrawNow(Exception):
    """Nothing wrong with the file: asking again later may work."""


class TooSlow(Exception):
    """The file took more time than a drawing gets."""


class Drawer:
    """Runs `draw` on a file, `at_once` at a time with `waiting` more in line.

    The last `remember` answers are kept, None for an undrawable file too. What
    `draw` raises is not: that says something about now, not about the file."""

    def __init__(
        self,
        draw: Callable[[Path], bytes | None],
        *,
        at_once: int,
        waiting: int,
        remember: int,
    ) -> None:
        self._draw = draw
        self._threads = CapacityLimiter(at_once)
        self._most = at_once + waiting
        self._remember = remember
        self._done: dict[_Key, bytes | None] = {}
        self._running: dict[_Key, asyncio.Task[bytes | None]] = {}

    async def png(self, path: Path, stat: os.stat_result) -> bytes | None:
        """Keyed on time and size, so an edited file is drawn again."""
        key = (str(path), stat.st_mtime, stat.st_size)
        if key in self._done:
            self._done[key] = self._done.pop(key)  # the newest is at the end
            return self._done[key]
        task = self._running.get(key)
        if task is None:
            if len(self._running) >= self._most:
                raise CannotDrawNow("too many drawings are waiting")
            task = asyncio.create_task(self._run(key, path))
            self._running[key] = task
        # Shielded: one that stops asking must not take it from the others.
        return await asyncio.shield(task)

    async def _run(self, key: _Key, path: Path) -> bytes | None:
        try:
            draw = partial(self._draw, path)
            png = await to_thread.run_sync(draw, limiter=self._threads)
        finally:
            del self._running[key]
        self._done[key] = png
        if len(self._done) > self._remember:
            del self._done[next(iter(self._done))]
        return png
