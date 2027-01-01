"""svg_png over drawings, and over SVGs made to reach or break the server."""

from __future__ import annotations

import base64
import io
import sys
import time
from pathlib import Path

import pytest
from PIL import Image

from api.utils import svgpicture
from api.utils.svgpicture import svg_png

_NS = 'xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"'
_RED, _GREEN = (255, 0, 0, 255), (0, 255, 0, 255)


def _svg(inside: str, of: str = 'viewBox="0 0 10 10"') -> bytes:
    return f"<svg {_NS} {of}>{inside}</svg>".encode()


def _drawn(data: bytes) -> Image.Image:
    png = svg_png(data)
    assert png is not None
    return Image.open(io.BytesIO(png)).convert("RGBA")


def _green_png() -> bytes:
    buf = io.BytesIO()
    Image.new("RGBA", (4, 4), _GREEN).save(buf, format="PNG")
    return buf.getvalue()


@pytest.mark.parametrize(
    "of, size",
    [
        ('viewBox="0 0 200 100"', (512, 256)),
        ('width="50" height="200"', (128, 512)),
        ('width="1000000" height="1000000"', (512, 512)),
    ],
)
def test_it_keeps_its_shape_and_colors(of: str, size: tuple[int, int]):
    img = _drawn(_svg('<rect width="100%" height="100%" fill="red"/>', of))
    assert img.size == size
    assert img.getpixel((img.width // 2, img.height // 2)) == _RED


def test_what_is_not_drawn_on_stays_clear():
    img = _drawn(_svg('<rect width="5" height="10" fill="red"/>'))
    assert img.getpixel((500, 256)) == (0, 0, 0, 0)


@pytest.mark.parametrize("attribute", ["href", "xlink:href"])
@pytest.mark.parametrize("scheme", ["", "file://"])
def test_it_never_shows_another_file(tmp_path: Path, attribute: str, scheme: str):
    secret = tmp_path / "secret.png"
    secret.write_bytes(_green_png())
    link = f'<image width="10" height="10" {attribute}="{scheme}{secret}"/>'
    assert svg_png(_svg(link)) is None
    img = _drawn(_svg('<rect width="10" height="10" fill="red"/>' + link))
    assert img.getpixel((256, 256)) == _RED


def test_an_svg_inside_it_cannot_show_another_file_either(tmp_path: Path):
    secret = tmp_path / "secret.png"
    secret.write_bytes(_green_png())
    inner = base64.b64encode(
        _svg(f'<image width="10" height="10" href="{secret}"/>')
    ).decode()
    link = f"data:image/svg+xml;base64,{inner}"
    assert svg_png(_svg(f'<image width="10" height="10" href="{link}"/>')) is None


def test_an_entity_cannot_read_a_file(tmp_path: Path):
    secret = tmp_path / "secret.txt"
    secret.write_text("secret")
    doctype = f'<!DOCTYPE svg [<!ENTITY x SYSTEM "file://{secret}">]>'.encode()
    assert svg_png(doctype + _svg('<text y="9">&x;</text>')) is None


def test_a_picture_inside_the_file_shows():
    data = base64.b64encode(_green_png()).decode()
    link = f"data:image/png;base64,{data}"
    img = _drawn(_svg(f'<image width="10" height="10" href="{link}"/>'))
    assert img.getpixel((256, 256)) == _GREEN


@pytest.mark.parametrize("family", ["", "No Such Font", "monospace"])
def test_writing_shows_in_whatever_font_there_is(family: str):
    _drawn(_svg(f'<text y="9" font-size="9" font-family="{family}">a</text>'))


def test_a_script_does_nothing():
    script = "<script>document.documentElement.innerHTML = ''</script>"
    img = _drawn(_svg('<rect width="10" height="10" fill="red"/>' + script))
    assert img.getpixel((256, 256)) == _RED


def test_a_slow_one_is_stopped():
    slow = '<filter id="f"><feGaussianBlur stdDeviation="999"/></filter>'
    slow += '<rect width="10" height="10" filter="url(#f)"/>' * 20_000
    start = time.monotonic()
    assert svg_png(_svg(slow)) is None
    assert time.monotonic() - start < svgpicture._PATIENCE


@pytest.mark.skipif(sys.platform != "linux", reason="macOS has no such limit")
def test_one_that_needs_too_much_memory_is_refused(monkeypatch: pytest.MonkeyPatch):
    square = _svg('<rect width="10" height="10"/>')
    assert svg_png(square) is not None
    monkeypatch.setattr(svgpicture, "_EDGE", 16_000)
    assert svg_png(square) is None


def test_one_that_copies_itself_without_end_is_refused():
    groups = '<g id="a0"><rect width="1" height="1"/></g>'
    for i in range(1, 12):
        uses = f'<use href="#a{i - 1}"/>' * 10
        groups += f'<g id="a{i}">{uses}</g>'
    assert svg_png(_svg(f'<defs>{groups}</defs><use href="#a11"/>')) is None


def test_no_picture_of_what_shows_nothing_or_is_no_svg():
    for data in (b"", b"just text", b"<project/>", b"<svg", _svg("")):
        assert svg_png(data) is None
