"""glyph_png over two tiny WOFF2 fonts cut from Pillow's own: one with letters,
and one whose only shape sits where icon fonts keep theirs."""

from __future__ import annotations

import io
from pathlib import Path

from PIL import Image

from api.utils.fontglyph import glyph_png

FONTS = Path(__file__).parent.parent / "fixtures" / "fonts"


def _drawn(name: str) -> Image.Image:
    png = glyph_png((FONTS / name).read_bytes())
    assert png is not None
    img = Image.open(io.BytesIO(png))
    assert img.mode == "LA"
    return img


def test_the_letter_is_centered_and_fills_most_of_a_square():
    img = _drawn("letter.woff2")
    wide, high = img.size
    assert wide == high
    box = img.getchannel("A").getbbox()
    assert box is not None
    left, top, right, bottom = box
    assert abs(left + right - wide) <= 4
    assert abs(top + bottom - high) <= 4
    assert 0.6 * wide < max(right - left, bottom - top) < wide


def test_a_font_without_the_letter_shows_a_shape_it_has():
    # The icon font holds the shape of a "b", so an "a" or a blank would differ.
    img = _drawn("icon.woff2").getchannel("A")
    box = img.getbbox()
    assert box is not None
    assert box[3] - box[1] > 1.2 * (box[2] - box[0])


def test_no_picture_of_what_is_not_a_whole_font():
    whole = (FONTS / "letter.woff2").read_bytes()
    for data in (b"", b"just text", whole[: len(whole) // 2]):
        assert glyph_png(data) is None
