"""An SVG, WebP, AVIF or ICO as a PNG, for clients that can't read those, like
the Minecraft mod. Nothing of the file is read here, only in picturedraw.py: a
process of its own, so a bad one is stopped without touching the server."""

from __future__ import annotations

import logging
import signal
import subprocess
import sys
from pathlib import Path

from api.utils.drawer import CannotDrawNow, TooSlow

_log = logging.getLogger(__name__)

_DRAW = Path(__file__).with_name("picturedraw.py")
_KINDS = {".svg": "svg", ".webp": "raster", ".avif": "raster", ".ico": "raster"}
# The longer side, in pixels: more than any wall in the game has room for.
_EDGE = 512
_SECONDS = 2
# Beyond the processor time above, for one that waits instead of working.
_PATIENCE = 20
_MEMORY = 512 * 1024 * 1024
# What picturedraw.py answers, and how the system ends one that ran out of
# memory or nested too deep: the file's own doing, so the same every time.
_REFUSED = (3, -signal.SIGABRT, -signal.SIGSEGV)


def is_drawable(path: Path) -> bool:
    return path.suffix.lower() in _KINDS


def picture_png(path: Path, data: bytes) -> bytes | None:
    """The picture in its own shape and colors, on a clear background.

    None when the file is broken, needs too much memory, or shows nothing."""
    limits = map(str, (_EDGE, _SECONDS, _MEMORY))
    try:
        # -I: nothing beside this program or in its surroundings is loaded.
        drawn = subprocess.run(
            [sys.executable, "-I", str(_DRAW), _KINDS[path.suffix.lower()], *limits],
            input=data,
            capture_output=True,
            timeout=_PATIENCE,
        )
    except (subprocess.TimeoutExpired, OSError) as e:
        raise CannotDrawNow(str(e)) from e
    if drawn.returncode == 0:
        return drawn.stdout
    if drawn.returncode in _REFUSED:
        return None
    if drawn.returncode == -signal.SIGXCPU:
        raise TooSlow
    _log.warning("drawing failed (%s): %s", drawn.returncode, drawn.stderr[-500:])
    raise CannotDrawNow(f"drawing ended with {drawn.returncode}")
