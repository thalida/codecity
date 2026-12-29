"""One letter of a font, drawn in that font, as a picture.

For clients that can't load a repo's own font. Drawn here because few can read
WOFF2, which is what most repos ship. A pure function of the font's bytes."""

from __future__ import annotations

import io
import time
from collections.abc import Iterator
from math import ceil

from PIL import Image, ImageDraw, ImageFont

# The letter the web app draws on a font's building.
_LETTER = "a"
_EDGE = 256
# How much of the picture the letter's longer side fills.
_FILL = 0.75
# Big enough to tell two shapes apart, small enough to try thousands.
_PROBE_SIZE = 24
# A damaged font can claim a letter the size of a wall: refused before drawing.
_MOST_TIMES_SIZE = 8
_SEARCH_SECONDS = 0.5
# Unicode never gives these a meaning, so they draw the font's "missing" box.
# Two, since a font may still hold a shape for one of them.
_NOWHERE = ("\ufdd0", "\U0010ffff")

_Box = tuple[float, float, float, float]


def glyph_png(data: bytes) -> bytes | None:
    """A lowercase 'a' as a square white-on-transparent PNG (mode LA). A font
    without one shows the first shape it does have: an icon font, its own icon.

    None when `data` is no font, or has nothing to draw."""
    try:
        probe = _load(data, _PROBE_SIZE)
        char = _first_drawn(probe)
        if char is None:
            return None
        left, top, right, bottom = probe.getbbox(char)
        longest = max(right - left, bottom - top)
        size = min(_PROBE_SIZE * _EDGE * _FILL / longest, _EDGE * _MOST_TIMES_SIZE)
        return _draw(_load(data, size), char)
    # Pillow reports a damaged font as any of these, by where it gave up.
    except (OSError, ValueError, MemoryError, Image.DecompressionBombError):
        return None


def _load(data: bytes, size: float) -> ImageFont.FreeTypeFont:
    # BASIC: one letter needs no shaping, so no shaping library sees the file.
    return ImageFont.truetype(
        io.BytesIO(data), size, layout_engine=ImageFont.Layout.BASIC
    )


def _draw(font: ImageFont.FreeTypeFont, char: str) -> bytes | None:
    box = font.getbbox(char)
    if not _drawable(box, font.size):
        return None
    left, top, right, bottom = box
    canvas = Image.new("L", (_EDGE, _EDGE), 0)
    at = ((_EDGE - left - right) / 2, (_EDGE - top - bottom) / 2)
    ImageDraw.Draw(canvas).text(at, char, fill=255, font=font)
    # The font's box has the spacing beside a letter in it, which is lopsided.
    ink = canvas.crop(canvas.getbbox())
    alpha = Image.new("L", canvas.size, 0)
    alpha.paste(ink, ((_EDGE - ink.width) // 2, (_EDGE - ink.height) // 2))
    white = Image.new("L", alpha.size, 255)
    buf = io.BytesIO()
    Image.merge("LA", (white, alpha)).save(buf, format="PNG")
    return buf.getvalue()


def _drawable(box: _Box, size: float) -> bool:
    wide, high = box[2] - box[0], box[3] - box[1]
    return min(wide, high) > 0 and max(wide, high) <= size * _MOST_TIMES_SIZE


def _candidates() -> Iterator[str]:
    yield _LETTER
    # Where icon fonts keep theirs, then every other script.
    yield from map(chr, range(0xE000, 0xF900))
    yield from map(chr, range(0x21, 0xD800))


def _first_drawn(font: ImageFont.FreeTypeFont) -> str | None:
    """The first character the font has a shape of its own for."""
    missing = [_shape(font, char) for char in _NOWHERE]
    # Hostile fonts can make every shape slow, so the search is on a clock: one
    # that stops while a busy machine does other work, or good fonts would fail.
    until = time.thread_time() + _SEARCH_SECONDS
    for char in _candidates():
        shape = _shape(font, char)
        if shape is not None and shape not in missing:
            return char
        if time.thread_time() > until:
            return None
    return None


def _shape(font: ImageFont.FreeTypeFont, char: str) -> tuple[_Box, bytes] | None:
    box = font.getbbox(char)
    if not _drawable(box, font.size):
        return None
    left, top, right, bottom = box
    ink = Image.new("L", (ceil(right - left), ceil(bottom - top)), 0)
    ImageDraw.Draw(ink).text((-left, -top), char, fill=255, font=font)
    return box, ink.tobytes()
