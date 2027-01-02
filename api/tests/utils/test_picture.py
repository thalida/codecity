"""picture_png over pictures, and over files made to reach or break the server."""

from __future__ import annotations

import base64
import io
import sys
from pathlib import Path

import pytest
from PIL import Image

from api.utils import picture
from api.utils.drawer import CannotDrawNow, TooSlow
from api.utils.picture import picture_png

_NS = 'xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"'
_RED, _GREEN = (255, 0, 0, 255), (0, 255, 0, 255)


def svg_png(data: bytes) -> bytes | None:
    return picture_png(Path("a.svg"), data)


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
        ('width="20mm" height="10mm"', (512, 256)),
        ('width="2cm" height="1cm"', (512, 256)),
        ('width="2in" height="1in"', (512, 256)),
        ('width="72pt" height="144pt" viewBox="0 0 72 144"', (256, 512)),
        # Wide, though its drawing is tall: the first guess is wrong.
        ('width="1in" height="20" viewBox="0 0 10 50"', (512, 107)),
    ],
)
def test_it_keeps_its_shape_and_colors(of: str, size: tuple[int, int]):
    img = _drawn(_svg('<rect width="100%" height="100%" fill="red"/>', of))
    assert img.size == size
    assert img.getpixel((img.width // 2, img.height // 2)) == _RED


def test_a_strip_is_no_longer_than_any_other():
    of = 'width="1e0" height="200" viewBox="0 0 10 5"'
    assert _drawn(_svg('<rect width="10" height="5"/>', of)).size == (3, 512)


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
    with pytest.raises(TooSlow):
        svg_png(_svg(slow))


def test_a_process_that_cannot_run_is_not_the_files_fault(
    tmp_path: Path, monkeypatch: pytest.MonkeyPatch
):
    good = _svg('<rect width="10" height="10"/>')
    with monkeypatch.context() as m:
        m.setattr(picture, "_PATIENCE", 0.001)
        with pytest.raises(CannotDrawNow):
            svg_png(good)
    with monkeypatch.context() as m:
        m.setattr(picture, "_DRAW", tmp_path / "gone.py")
        with pytest.raises(CannotDrawNow):
            svg_png(good)
    monkeypatch.setattr(sys, "executable", str(tmp_path / "gone"))
    with pytest.raises(CannotDrawNow):
        svg_png(good)


@pytest.mark.skipif(sys.platform != "linux", reason="macOS has no such limit")
def test_one_that_needs_too_much_memory_is_refused(monkeypatch: pytest.MonkeyPatch):
    square = _svg('<rect width="10" height="10"/>')
    assert svg_png(square) is not None
    monkeypatch.setattr(picture, "_EDGE", 16_000)
    assert svg_png(square) is None


def test_one_that_copies_itself_without_end_is_refused():
    groups = '<g id="a0"><rect width="1" height="1"/></g>'
    for i in range(1, 12):
        uses = f'<use href="#a{i - 1}"/>' * 10
        groups += f'<g id="a{i}">{uses}</g>'
    assert svg_png(_svg(f'<defs>{groups}</defs><use href="#a11"/>')) is None


def test_no_picture_of_what_shows_nothing_or_is_no_svg():
    odd = b'<?xml version="1.0" encoding="nope"?><svg/>'
    for data in (b"", b"just text", b"<project/>", b"<svg", _svg(""), odd):
        assert svg_png(data) is None


def _raster(name: str, *frames: Image.Image, **how: object) -> Image.Image:
    buf = io.BytesIO()
    frames[0].save(buf, format=name.upper(), **how)
    png = picture_png(Path(f"a.{name}"), buf.getvalue())
    assert png is not None
    return Image.open(io.BytesIO(png))


@pytest.mark.parametrize("name", ["webp", "avif"])
def test_a_photo_is_made_smaller_but_never_bigger(name: str):
    img = _raster(name, Image.new("RGB", (2000, 1000), "red"))
    assert (img.format, img.size) == ("PNG", (512, 256))
    assert _raster(name, Image.new("RGB", (20, 10), "red")).size == (20, 10)


@pytest.mark.parametrize("name", ["webp", "avif"])
def test_an_animation_shows_its_first_frame(name: str):
    frames = [Image.new("RGB", (16, 16), c) for c in ("red", "blue")]
    img = _raster(name, *frames, save_all=True, append_images=frames[1:])
    red, _, blue, _ = img.getpixel((8, 8))
    assert red > 200 and blue < 50


def test_an_icon_shows_its_largest():
    img = _raster("ico", Image.new("RGBA", (64, 64), _RED), sizes=[(16, 16), (64, 64)])
    assert img.size == (64, 64)


def test_a_broken_or_blank_photo_has_no_picture():
    blank = io.BytesIO()
    Image.new("RGBA", (9, 9)).save(blank, format="WEBP")
    for data in (b"", b"RIFF1234WEBP", blank.getvalue()):
        assert picture_png(Path("a.webp"), data) is None
