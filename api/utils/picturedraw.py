"""Draws one picture as a PNG, run as a program of its own by picture.py.

The file is a stranger's: it can be slow, huge, or an SVG that points at files
here. So it is only ever read where the system can stop it."""

from __future__ import annotations

import io
import re
import resource
import struct
import sys
import xml.etree.ElementTree as ET

import resvg_py
from PIL import AvifImagePlugin, Image, ImageOps

# How this program says "not a picture", apart from Python's own ways to fail.
REFUSED = 3
# What a browser takes a CSS inch for, and so what 10mm or 72pt comes out as.
_DPI = 96
# The server's only font: with none named, writing is left out. macOS has its own.
_FONT = "DejaVu Sans" if sys.platform == "linux" else None
# A picture inside the file itself. Not an SVG: that could link out again.
_EMBEDDED = re.compile(r"data:image/(png|jpe?g|gif|webp)[;,]")
_LENGTH = re.compile(r"\s*([\d.]+(?:[eE][+-]?\d+)?)\s*([a-z%]*)")
# PNG, since many a favicon.ico is one.
_RASTERS = ("WEBP", "AVIF", "ICO", "PNG")
# A thread per processor would each claim memory of their own.
AvifImagePlugin.DEFAULT_MAX_THREADS = 1


def without_links(root: ET.Element) -> str:
    """The same drawing with every link out of it gone. The renderer would open
    any path it names, so what stays is only what points back into the file."""
    for element in root.iter():
        for name in list(element.attrib):
            if name.rsplit("}", 1)[-1] != "href":
                continue
            to = element.attrib[name]
            if not to.startswith("#") and not _EMBEDDED.match(to):
                del element.attrib[name]
    return ET.tostring(root, encoding="unicode")


def _looks_tall(root: ET.Element) -> bool:
    """A guess at which side is longer. Only the finished size is trusted."""
    wide, high = (_LENGTH.match(root.get(side, "")) for side in ("width", "height"))
    if wide and high and wide[2] == high[2]:
        return float(high[1]) > float(wide[1])
    box = root.get("viewBox", "").replace(",", " ").split()
    return len(box) == 4 and float(box[3]) > float(box[2])


def draw_svg(data: bytes, edge: int) -> bytes:
    root = ET.fromstring(data)
    svg = without_links(root)
    sides = ("height", "width") if _looks_tall(root) else ("width", "height")
    for side in sides:
        png = resvg_py.svg_to_bytes(
            svg_string=svg,
            width=edge if side == "width" else None,
            height=edge if side == "height" else None,
            dpi=_DPI,
            serif_family=_FONT,
            sans_serif_family=_FONT,
            monospace_family=_FONT,
        )
        if max(struct.unpack(">II", png[16:24])) <= edge:
            return png
    raise ValueError("fits neither way")


def draw_raster(data: bytes, edge: int) -> bytes:
    """The first frame, or an icon's largest, never made bigger than it is."""
    with Image.open(io.BytesIO(data), formats=_RASTERS) as img:
        turned = ImageOps.exif_transpose(img).convert("RGBA")
    turned.thumbnail((edge, edge))
    # Or the PNG would carry the file's own notes along.
    turned.info.clear()
    buf = io.BytesIO()
    turned.save(buf, format="PNG")
    return buf.getvalue()


def _shows(png: bytes) -> bool:
    with Image.open(io.BytesIO(png)) as img:
        return img.convert("RGBA").getchannel("A").getbbox() is not None


def main(kind: str, edge: int, seconds: int, memory: int) -> int:
    # The gap is what makes the system say it was time, and not just kill it.
    resource.setrlimit(resource.RLIMIT_CPU, (seconds, seconds + 1))
    # The server runs on Linux. macOS refuses this one.
    if sys.platform == "linux":
        resource.setrlimit(resource.RLIMIT_AS, (memory, memory))
    data = sys.stdin.buffer.read()
    try:
        png = draw_svg(data, edge) if kind == "svg" else draw_raster(data, edge)
        if not _shows(png):
            return REFUSED
    # Whatever a broken file sets off, and the renderer's panics are no Exception.
    except BaseException:
        return REFUSED
    sys.stdout.buffer.write(png)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], *map(int, sys.argv[2:])))
