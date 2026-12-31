"""Turns the symbols on the big map's pins into pictures the mod can use.

They are from Pixelarticons (pixelarticons.com, MIT license), as SVG files in studio/symbols, and get
filled in. Add one and run `just mc-symbols`: it becomes a choice in the editor for every place.
"""

import json
import os
import re
import shutil
import struct
import zlib

HERE = os.path.dirname(__file__)
FROM = os.path.join(HERE, "../symbols")
OUT = os.path.join(HERE, "../../mod/src/main/resources/assets/codecity/textures/symbols")
SETTINGS = os.path.join(HERE, "../../core/src/main/resources/codecity/settings-own.json")
PLACES = (
    "OLDEST LATEST MOST_EDITED LONGEST BIGGEST_FILE FIRST_COMMIT LAST_COMMIT BIGGEST_COMMIT "
    "BIGGEST_FOLDER FRESHEST STALEST PORTAL"
).split()
SIDE = 24
# How wide one square of their drawings is, in the units of the file.
SQUARE = 2


def outlines(svg):
    """The corners of every shape. All lines in these files are straight."""
    for path in re.findall(r'<path[^>]*\sd="([^"]*)"', svg):
        parts = iter(re.findall(r"[A-Za-z]|-?\d*\.?\d+", path))
        x = y = 0
        start, shape, kind = (0, 0), [], ""
        for part in parts:
            if part.isalpha():
                kind = part
                if kind in "zZ":
                    yield shape
                    (x, y), shape = start, []
                    continue
                part = next(parts)
            one, moved = float(part), kind.islower()
            if kind in "hH":
                x = one + x * moved
            elif kind in "vV":
                y = one + y * moved
            elif kind in "mMlL":
                x, y = one + x * moved, float(next(parts)) + y * moved
            else:
                raise ValueError(f"no curves here yet: {kind}")
            if kind in "mM":
                start, shape, kind = (x, y), [], "l" if moved else "L"
            elif not shape:
                shape.append(start)
            shape.append((x, y))
        if shape:
            yield shape


def inside(shapes, x, y):
    turns = 0
    for shape in shapes:
        for (ax, ay), (bx, by) in zip(shape, shape[1:] + shape[:1]):
            if (ay <= y) != (by <= y) and ax + (y - ay) * (bx - ax) / (by - ay) > x:
                turns += 1 if by > ay else -1
    return turns != 0


def squares(svg):
    """Which squares are drawn, on the grid that cuts the fewest of them in half."""
    shapes = list(outlines(svg))
    dots = {(x, y) for x in range(SIDE) for y in range(SIDE) if inside(shapes, x + 0.5, y + 0.5)}
    grids = []
    for off in [(x, y) for x in range(SQUARE) for y in range(SQUARE)]:
        full = {}
        for x, y in dots:
            at = (x + off[0]) // SQUARE, (y + off[1]) // SQUARE
            full[at] = full.get(at, 0) + 1
        grids.append((sum(n < SQUARE**2 for n in full.values()), off, full))
    return {at for at, n in min(grids, key=lambda g: g[:2])[2].items() if n * 2 >= SQUARE**2}


def around(at):
    return [(at[0] + x, at[1] + y) for x in (-1, 0, 1) for y in (-1, 0, 1) if x or y]


def solid(on):
    """Filled in, so it is easy to see when tiny. Lines inside its shape are left out instead."""
    most = SIDE // SQUARE + 1
    outside, todo = set(), [(-1, -1)]
    while todo:
        x, y = todo.pop()
        if (x, y) in outside or (x, y) in on or not (-1 <= x <= most and -1 <= y <= most):
            continue
        outside.add((x, y))
        todo += [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
    lines = {at for at in on if not outside.intersection(around(at))}
    every = {(x, y) for x in range(most) for y in range(most)}
    return every - outside - lines


def picture(on):
    """White, so the mod can give it any color, and exactly in the middle."""
    left, top = min(x for x, _ in on), min(y for _, y in on)
    wide = (max(x for x, _ in on) - left + 1) * SQUARE
    high = (max(y for _, y in on) - top + 1) * SQUARE
    beside, over = (SIDE - wide) // 2, (SIDE - high) // 2

    def lit(x, y):
        return ((x - beside) // SQUARE + left, (y - over) // SQUARE + top) in on

    def line(y):
        return b"".join(b"\xff\xff\xff" + (b"\xff" if lit(x, y) else b"\0") for x in range(SIDE))

    lines = [b"\0" + line(y) for y in range(SIDE)]

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    head = struct.pack(">IIBBBBB", SIDE, SIDE, 8, 6, 0, 0, 0)
    body = chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(b"".join(lines), 9)) + chunk(b"IEND", b"")
    return b"\x89PNG\r\n\x1a\n" + body


def main():
    os.makedirs(OUT, exist_ok=True)
    names = sorted(f[:-4] for f in os.listdir(FROM) if f.endswith(".svg"))
    for name in names:
        with open(os.path.join(FROM, name + ".svg")) as f, open(os.path.join(OUT, name + ".png"), "wb") as out:
            out.write(picture(solid(squares(f.read()))))
    shutil.copy(os.path.join(FROM, "LICENSE"), os.path.join(OUT, "license.txt"))
    with open(SETTINGS) as f:
        settings = json.load(f)
    choices = [{"value": n, "label": n.replace("-", " ").capitalize()} for n in names]
    for place in PLACES:
        field = settings["CITY_MAP"][place]
        assert field["default"] in names, f"{place} has no symbol called {field['default']}"
        field.update(kind="select", options=choices)
    with open(SETTINGS, "w") as f:
        f.write(json.dumps(settings, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
