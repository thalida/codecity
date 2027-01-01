"""An SVG as a PNG, for clients that can't draw one, like the Minecraft mod.

The drawing happens in a process of its own (svgdraw.py), so one that takes too
long or too much memory is stopped without touching the server."""

from __future__ import annotations

import io
import subprocess
import sys
import threading
from pathlib import Path

from PIL import Image

from api.utils.media import probe_media_dims_from_bytes

_DRAW = Path(__file__).with_name("svgdraw.py")
# The longer side, in pixels: more than any wall in the game has room for.
_EDGE = 512
_SECONDS = 2
# Beyond the processor time above, for one that waits instead of working.
_PATIENCE = 20
_MEMORY = 512 * 1024 * 1024
# Each may use all of that memory, so a city full of them has to queue.
_AT_ONCE = threading.BoundedSemaphore(2)


def svg_png(data: bytes) -> bytes | None:
    """The drawing in its own shape and colors, on a clear background.

    None when `data` is no SVG, can't be drawn in time, or shows nothing."""
    wide, high = probe_media_dims_from_bytes(data)
    side = "height" if wide and high and high > wide else "width"
    limits = map(str, (_EDGE, _SECONDS, _MEMORY))
    try:
        with _AT_ONCE:
            # -I: nothing beside this program or in its surroundings is loaded.
            drawn = subprocess.run(
                [sys.executable, "-I", str(_DRAW), side, *limits],
                input=data,
                capture_output=True,
                timeout=_PATIENCE,
            )
    except subprocess.TimeoutExpired:
        return None
    if drawn.returncode != 0 or not _shows(drawn.stdout):
        return None
    return drawn.stdout


def _shows(png: bytes) -> bool:
    """Whether there is anything to see in it."""
    try:
        with Image.open(io.BytesIO(png)) as img:
            return img.convert("RGBA").getchannel("A").getbbox() is not None
    except (OSError, Image.DecompressionBombError):
        return False
