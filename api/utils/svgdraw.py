"""Draws one SVG, run as a program of its own by svgpicture.py.

An SVG is a stranger's program: it can be slow, huge, or point at files here.
So it is drawn where the system can stop it, and only after its links are gone."""

from __future__ import annotations

import re
import resource
import sys
import xml.etree.ElementTree as ET

import resvg_py

# The server's only font. Without one to fall back on, writing is left out.
_FONT = "DejaVu Sans"
# A picture inside the file itself. Not an SVG: that could link out again.
_EMBEDDED = re.compile(r"data:image/(png|jpe?g|gif|webp)[;,]")


def without_links(data: bytes) -> str:
    """The same drawing with every link out of it gone. The renderer would open
    any path it names, so what stays is only what points back into the file."""
    root = ET.fromstring(data)
    for element in root.iter():
        for name in list(element.attrib):
            if name.rsplit("}", 1)[-1] != "href":
                continue
            to = element.attrib[name]
            if not to.startswith("#") and not _EMBEDDED.match(to):
                del element.attrib[name]
    return ET.tostring(root, encoding="unicode")


def main(side: str, edge: int, seconds: int, memory: int) -> None:
    resource.setrlimit(resource.RLIMIT_CPU, (seconds, seconds))
    font = None
    # The server runs on Linux. macOS refuses the limit, and has fonts of its own.
    if sys.platform == "linux":
        resource.setrlimit(resource.RLIMIT_AS, (memory, memory))
        font = _FONT
    svg = without_links(sys.stdin.buffer.read())
    wide = side == "width"
    png = resvg_py.svg_to_bytes(
        svg_string=svg,
        width=edge if wide else None,
        height=None if wide else edge,
        serif_family=font,
        sans_serif_family=font,
        monospace_family=font,
    )
    sys.stdout.buffer.write(png)


if __name__ == "__main__":
    main(sys.argv[1], *map(int, sys.argv[2:]))
