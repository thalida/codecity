"""Draws the nautilus people ride through a city: a pearly shell with a glowing spiral, a saddle and crystals.

`just mc-ride` writes the mod's pictures. `just mc-ride OUT.png '#8a5cd6'` also lays them out as one big
picture, with a saddle of that color. The faces of each box lie where Minecraft's own model looks for them.
"""

import math
import os
import random
import struct
import sys
import zlib

OUT = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/codecity/textures/entity")
SIDE = 128
# Where each box starts, and how wide, high and deep it is.
SHELL, RIM, SKIRT = (0, 0, 14, 10, 16), (0, 26, 14, 8, 20), (48, 26, 14, 8, 0)
BODY, NECK = (0, 54, 10, 8, 14), (0, 76, 10, 8, 0)
ARMS = ((54, 54, 10, 4, 4), (54, 62, 10, 4, 4), (54, 70, 6, 4, 4))
CRYSTAL = (80, 96, 40, 12)  # x, y, wide, high: what all the crystals are drawn with
FRONT_EDGE = -7  # how far ahead of its middle the shell starts
EYE_OF_SHELL = (1.5, -0.5)  # where its spiral starts: along and down, from the middle

WHITE, PEARL, LILAC, AQUA = (250, 249, 253), (236, 232, 246), (190, 164, 232), (168, 224, 222)
PLUM, INK = (138, 104, 190), (62, 44, 98)
SEAT, SEAM, STITCH = (62, 46, 92), (44, 32, 68), (170, 140, 224)
TEAL, VIOLET, SPARK = (120, 240, 226), (190, 140, 255), (236, 222, 255)
RUNES = ["#.#|###|.#.", ".#.|#.#|.#.", "##.|.##|##.", ".#.|###|#.#"]


class Picture:
    def __init__(self):
        self.at = {}

    def put(self, x, y, color, light=255):
        self.at[x, y] = (*color, max(0, min(255, round(light))))

    def drawn(self, x, y, rows, color, light=255):
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c == "#":
                    self.put(x + i, y + j, color, light)

    def save(self, path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        png(path, SIDE, SIDE, lambda x, y: self.at.get((x, y), (0, 0, 0, 0)))


def png(path, wide, high, color):
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    lines = b"".join(b"\0" + b"".join(bytes(color(x, y)) for x in range(wide)) for y in range(high))
    head = struct.pack(">IIBBBBB", wide, high, 8, 6, 0, 0, 0)
    body = chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(lines, 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + body)


def mix(a, b, much):
    return tuple(round(p + (q - p) * min(1, max(0, much))) for p, q in zip(a, b))


def faces(box):
    """Every face of a box: its name, where it starts, and how wide and high it is."""
    x, y, wide, high, deep = box
    yield "top", x + deep, y, wide, deep
    yield "under", x + deep + wide, y, wide, deep
    yield "right", x, y + deep, deep, high
    yield "front", x + deep, y + deep, wide, high
    yield "left", x + deep + wide, y + deep, deep, high
    yield "back", x + 2 * deep + wide, y + deep, wide, high


def shell(coat, glow, chance):
    """Both of its boxes as one. Its sides wind up in a spiral, and its bands run on over the top."""

    def color(along, down, across):
        z, y = along - EYE_OF_SHELL[0], down - EYE_OF_SHELL[1]
        far = max(0.6, math.hypot(z, y))
        turn = (math.atan2(y, z) / (2 * math.pi) - math.log(far) / 1.35) % 1
        band = (math.log(far) * 2.2 + 2.6 * math.atan2(y, z)) % 1
        shade = mix(WHITE, PEARL, chance.choice((0, 0, 0.6, 1)))
        shade = mix(shade, LILAC, 0.75 if band < 0.36 else 0.15 * (down + 10) / 18)
        shade = mix(shade, AQUA, 0.45 if 0.5 < band < 0.66 else 0)
        lit = across is None and turn < 0.17 / max(0.35, min(1, far / 6)) and far < 9
        return (mix(shade, PLUM, 0.6) if lit else shade), lit

    for box, top in ((SHELL, -10), (RIM, 0)):
        for name, fx, fy, wide, high in faces(box):
            for a in range(wide):
                for b in range(high):
                    if name in ("right", "left"):
                        along = FRONT_EDGE + 0.5 + (wide - 1 - a if name == "right" else a)
                        shade, lit = color(along, top + b + 0.5, None)
                        if lit:
                            glow.put(fx + a, fy + b, TEAL, 190)
                    elif name in ("front", "back"):
                        shade, _ = color(FRONT_EDGE if name == "front" else 9, top + b + 0.5, a)
                    else:
                        # The front of what lies flat is at the bottom of its picture.
                        shade, _ = color(FRONT_EDGE + high - 1 - b, top if name == "top" else top + 8, a)
                    inner = box is RIM and name in ("top", "back") or box is SHELL and name == "under"
                    coat.put(fx + a, fy + b, mix(shade, PLUM, 0.65) if inner else shade)
    for name, fx, fy, wide, high in faces(SKIRT):
        for a in range(wide):
            for b in range(high):
                coat.put(fx + a, fy + b, mix(PLUM, INK, b / high))


def body(coat, glow, chance):
    for name, fx, fy, wide, high in faces(BODY):
        for a in range(wide):
            for b in range(high):
                # From the shell to the arms.
                back = {"right": wide - 1 - a, "left": a, "top": b, "under": b}.get(name, 13) / 13
                shade = mix(mix(PLUM, LILAC, back), WHITE, chance.choice((0, 0.08, 0.16)))
                shade = mix(shade, INK, 0.25 * b / high if name in ("right", "left") else 0)
                coat.put(fx + a, fy + b, shade)
        if name in ("right", "left"):
            # A wide awake eye with a glint, and freckles that glow.
            ex = fx + (4 if name == "right" else 7)
            for a in range(3):
                for b in range(3):
                    coat.put(ex + a, fy + 1 + b, INK)
            coat.put(ex + (0 if name == "right" else 2), fy + 1, WHITE)
            for a, b in ((1, 5), (3, 6), (6, 5)):
                glow.put(fx + (a if name == "right" else wide - 1 - a), fy + b, TEAL, 170)
    for name, fx, fy, wide, high in faces(NECK):
        for a in range(wide):
            for b in range(high):
                coat.put(fx + a, fy + b, mix(PLUM, INK, 0.5))
    for n, box in enumerate(ARMS):
        for name, fx, fy, wide, high in faces(box):
            for a in range(wide):
                for b in range(high):
                    # Along the arm, from the body to its tip.
                    out = {"right": high - 1 - a, "left": a, "top": high - 1 - b, "under": high - 1 - b}.get(name, 3)
                    if name in ("top", "under") and (a + n) % 3 == 2 and out > 0:
                        continue
                    if name in ("right", "left") and b % 2 == 1 and out > 1:
                        continue
                    if name in ("front", "back"):
                        coat.put(fx + a, fy + b, INK)
                        continue
                    coat.put(fx + a, fy + b, mix(LILAC, AQUA, out / 3))
                    if out >= 2:
                        glow.put(fx + a, fy + b, TEAL, 70 * (out - 1))


def crystals(coat, glow, chance):
    x, y, wide, high = CRYSTAL
    for a in range(wide):
        for b in range(high):
            shade = mix((232, 206, 255), (134, 86, 206), b / high + chance.uniform(-0.12, 0.12) + (a % 3 == 0) * 0.15)
            coat.put(x + a, y + b, shade)
            glow.put(x + a, y + b, shade, 130)


def saddle():
    """What is colored, what isn't, and what glows. It lies on the shell and hangs down both sides."""
    cloth, trim, glow = Picture(), Picture(), Picture()
    first, last, hem = 3, 13, 5
    for name, fx, fy, wide, high in faces(SHELL):
        if name == "top":
            for a in range(wide):
                for b in range(high - last, high - first):
                    cloth.put(fx + a, fy + b, ((235, 220, 210, 225)[a % 4],) * 3)
            for a in range(3, wide - 3):
                for b in range(high - last + 1, high - first - 1):
                    edge = a in (3, wide - 4) or b in (high - last + 1, high - first - 2)
                    corner = a in (3, wide - 4) and b in (high - last + 1, high - first - 2)
                    if not corner:
                        trim.put(fx + a, fy + b, STITCH if edge else SEAM if (a + b) % 4 == 0 else SEAT)
            for a, b in ((6, 7), (7, 7), (6, 8), (7, 8)):
                glow.put(fx + a, fy + b, TEAL, 200)
        if name in ("right", "left"):
            for along in range(first, last):
                a = wide - 1 - along if name == "right" else along
                low = hem + (1 if along % 3 == 1 else 0)
                for b in range(low):
                    cloth.put(fx + a, fy + b, (225 - 9 * b,) * 3)
                trim.put(fx + a, fy + low, STITCH)
            start = wide - last if name == "right" else first
            for n in range(2):
                rune = RUNES[n + (2 if name == "left" else 0)].split("|")
                glow.drawn(fx + start + 1 + 5 * n, fy + 1, rune, TEAL, 235)
    return cloth, trim, glow


def show(out, color, coat, glow, cloth, trim, runes):
    """Both sheets side by side as they lie in the pictures, large and as if at night."""
    scale = 8
    dye = tuple(int(color[i : i + 2], 16) for i in (1, 3, 5))

    def pixel(x, y):
        x, y = x // scale, y // scale
        if x < SIDE:
            layers = ((coat, 0.8), (glow, 1))
        else:
            layers, x = ((cloth, 0.8), (trim, 0.8), (runes, 1)), x - SIDE
        shade = (24, 22, 40)
        for picture, lit in layers:
            r, g, b, a = picture.at.get((x, y), (0, 0, 0, 0))
            c = tuple(p * d / 255 for p, d in zip((r, g, b), dye)) if picture is cloth else (r, g, b)
            shade = mix(shade, tuple(p * lit for p in c), a / 255)
        return (*shade, 255)

    png(out, 2 * SIDE * scale, SIDE * scale, pixel)


def main(args):
    chance, coat, glow = random.Random(4), Picture(), Picture()
    shell(coat, glow, chance)
    body(coat, glow, chance)
    crystals(coat, glow, chance)
    cloth, trim, runes = saddle()
    for name, picture in (("", coat), ("_glow", glow), ("_cloth", cloth), ("_saddle", trim), ("_saddle_glow", runes)):
        picture.save(f"{OUT}/ride{name}.png")
    if args:
        show(args[0], args[1] if len(args) > 1 else "#8a5cd6", coat, glow, cloth, trim, runes)


if __name__ == "__main__":
    main(sys.argv[1:])
