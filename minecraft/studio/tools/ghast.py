"""Draws the ghast people ride through a city: a white coat with a shimmer, a harness, and what glows on both.

`just mc-ghast` writes the mod's pictures. `just mc-ghast OUT.png '#8a5cd6'` also draws it from the front and
the back, with a harness of that color. The faces of each box lie where Minecraft's own model looks for them.
"""

import math
import os
import random
import struct
import sys
import zlib

OUT = os.path.join(os.path.dirname(__file__), "../../mod/src/main/resources/assets/codecity/textures/entity")
BODY = "equipment/happy_ghast_body"
SIDE = 128
FACE = 32  # pixels along one side of the body
# Where each face of the body starts, and of the harness, which is the same box.
TOP, UNDER, RIGHT, FRONT, LEFT, BACK = (32, 0), (64, 0), (0, 32), (32, 32), (64, 32), (96, 32)
AROUND = (RIGHT, FRONT, LEFT, BACK)
GOGGLES, STRAPS = (10, 74), ((0, 74), (42, 74), (52, 74))
CRYSTAL = (64, 64, 32, 24)  # x, y, wide, high: what the crystals on the saddle are drawn with

WHITE, PEARL, LILAC, AQUA = (250, 249, 253), (238, 236, 246), (208, 190, 240), (178, 230, 226)
INK, BLUSH = (74, 56, 110), (226, 196, 238)
SEAT, SEAM, STITCH = (62, 46, 92), (44, 32, 68), (150, 120, 206)
TEAL, VIOLET, SPARK = (120, 240, 226), (190, 140, 255), (236, 222, 255)
HEM = 11  # how far the cloth hangs down each side
RUNES = ["#.#|###|.#.|.#.", ".#.|#.#|.#.|###", "##.|.##|##.|#..", ".#.|###|.#.|#.#", "#..|###|..#|.##"]


class Picture:
    def __init__(self):
        self.at = {}

    def put(self, x, y, color, light=255):
        self.at[x, y] = (*color, light)

    def box(self, x, y, wide, high, color, light=255):
        for i in range(wide):
            for j in range(high):
                self.put(x + i, y + j, color, light)

    def drawn(self, x, y, rows, colors, light=255):
        """Rows of letters, each with its color. Dots leave what is there."""
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c in colors:
                    self.put(x + i, y + j, colors[c], light)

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


def waves(x, y):
    """Slow bands that run on around the body, from -1 to 1. A lap is four faces."""
    lap = 2 * math.pi / (4 * FACE)
    return (math.sin(2 * lap * x + y * 0.16) + math.sin(5 * lap * x - y * 0.27)) / 2


def coat():
    chance, coat, glow = random.Random(4), Picture(), Picture()

    def fur(x, y, along, down):
        shade = mix(WHITE, PEARL, chance.choice((0, 0, 0.5, 1)))
        shade = mix(shade, LILAC, 0.75 * down**2 + 0.35 * max(0, waves(along, y)))
        coat.put(x, y, mix(shade, AQUA, 0.55 * max(0, -waves(along + 9, y) - 0.25)))

    for i, (fx, fy) in enumerate(AROUND):
        for x in range(FACE):
            for y in range(FACE):
                fur(fx + x, fy + y, i * FACE + x, y / FACE)
    for x in range(FACE):
        for y in range(FACE):
            fur(TOP[0] + x, TOP[1] + y, FACE + x, 0)
            fur(UNDER[0] + x, UNDER[1] + y, FACE + x, 1)
    # The legs: two pixels to a side, ending in teal.
    for x in range(16):
        for y in range(18):
            coat.put(x, y, mix(mix(PEARL, LILAC, y / 12), AQUA, (y - 9) / 9))
    x, y = FRONT
    eye = ["#......#", ".######.", "..####.."]
    coat.drawn(x + 5, y + 13, eye, {"#": INK})
    coat.drawn(x + 19, y + 13, eye, {"#": INK})
    coat.drawn(x + 12, y + 20, ["#......#", ".#....#.", "..####.."], {"#": INK})
    for bx in (3, 24):
        coat.box(x + bx, y + 18, 5, 2, BLUSH)
    # Sparkles in the fur on every side but the face.
    for fx, fy in (RIGHT, LEFT, BACK):
        for _ in range(7):
            sx, sy = fx + chance.randrange(2, 30), fy + chance.randrange(HEM + 5, 30)
            color = chance.choice((TEAL, VIOLET))
            glow.put(sx, sy, SPARK, 230)
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                glow.put(sx + dx, sy + dy, color, 90)
    for x in range(16):
        for y in range(13, 18):
            glow.put(x, y, TEAL, (y - 12) * 22)
    return coat, glow


def harness():
    """What is colored, what isn't, and what glows."""
    cloth, trim, glow = Picture(), Picture(), Picture()
    for i, (fx, fy) in enumerate(AROUND):
        for x in range(FACE):
            # The cloth is cut away over the face.
            cut = max(0, 9 - abs(x - 15.5) * 0.75) if (fx, fy) == FRONT else 0
            low = round(HEM - cut) + (1 if x % 4 in (1, 2) else 0)
            for y in range(max(0, low)):
                fold = (225, 205, 190, 215)[(x + i) % 4] - 3 * y
                cloth.put(fx + x, fy + y, (fold,) * 3)
            if low > 0:
                trim.put(fx + x, fy + low, STITCH)
        # Runes along the hem.
        if (fx, fy) != FRONT:
            for n in range(5):
                glow.drawn(fx + 2 + n * 6, fy + 4, RUNES[(n + i) % len(RUNES)].split("|"), {"#": TEAL}, 235)
    x, y = TOP
    cloth.box(x, y, FACE, FACE, (215,) * 3)
    trim.box(x + 3, y + 3, FACE - 6, FACE - 6, SEAT)
    for n in range(3, FACE - 3):
        for a, b in ((n, 3), (n, FACE - 4), (3, n), (FACE - 4, n)):
            trim.put(x + a, y + b, STITCH)
    for a in range(4, FACE - 4):
        for b in range(4, FACE - 4):
            if (a + b) % 8 == 0 or (a - b) % 8 == 0:
                trim.put(x + a, y + b, SEAM)
    ring = [(round(15.5 + 6 * math.cos(t / 20 * math.pi)), round(15.5 + 6 * math.sin(t / 20 * math.pi))) for t in range(40)]
    for a, b in ring:
        glow.put(x + a, y + b, VIOLET, 200)
    glow.drawn(x + 14, y + 13, [".##.", "####", "####", "####", ".##."], {"#": TEAL}, 210)
    # Goggles of teal crystal, on a strap around the head.
    for sx, sy in STRAPS:
        trim.box(sx, sy + 4, FACE if sx == 52 else 10, 2, SEAT)
    gx, gy = GOGGLES
    lens = ["..######..", ".#oooooo#.", "#oowooooo#", "#owoooooo#", "#oooooooo#", "#oooooooo#", ".#oooooo#.", "..######.."]
    trim.box(gx, gy + 4, FACE, 2, SEAT)
    for lx in (4, 18):
        trim.drawn(gx + lx, gy + 1, lens, {"#": SEAT, "o": (92, 190, 186), "w": SPARK})
        glow.drawn(gx + lx, gy + 1, lens, {"o": TEAL, "w": SPARK}, 80)
    cx, cy, wide, high = CRYSTAL
    chance = random.Random(2)
    for a in range(wide):
        for b in range(high):
            shade = mix((226, 196, 255), (134, 86, 206), b / high + chance.uniform(-0.12, 0.12) + (a % 4 == 0) * 0.15)
            trim.put(cx + a, cy + b, shade)
            glow.put(cx + a, cy + b, shade, 150)
    return cloth, trim, glow


def show(out, color, coat, coat_glow, cloth, trim, glow):
    """The body from the front and the back corner, as if lit from above at night."""
    size, scale = FACE, 6
    dye = tuple(int(color[i : i + 2], 16) for i in (1, 3, 5))

    def pixel(x, y, light):
        shade = (0, 0, 0)
        for picture, lit in ((coat, light), (coat_glow, 1), (cloth, light), (trim, light), (glow, 1)):
            r, g, b, a = picture.at.get((x, y), (0, 0, 0, 0))
            c = (r, g, b) if picture is not cloth else tuple(p * d // 255 for p, d in zip((r, g, b), dye))
            shade = mix(shade, tuple(p * lit for p in c), a / 255)
        return shade

    wide, high = 2 * size * scale * 2 + 60, size * scale * 2 + 40
    seen = {}
    for n, (left, right, turn) in enumerate(((FRONT, LEFT, False), (BACK, RIGHT, True))):
        ox, oy = 20 + n * (2 * size * scale + 20), 20
        for x in range(2 * size * scale):
            for y in range(high - 40):
                a, b = x / scale, y / scale
                lean = abs(a - size) / 2
                if b < lean:
                    continue
                # The top is a flat diamond, and the sides hang from its near edges.
                near = size - lean
                if b < near:
                    u, v = (a + 2 * b - size) / 2, (2 * b - a + size) / 2
                    if 0 <= u < size and 0 <= v < size:
                        tx, ty = (size - 1 - int(u), size - 1 - int(v)) if turn else (int(u), int(v))
                        seen[ox + x, oy + y] = pixel(TOP[0] + tx, TOP[1] + ty, 0.85)
                elif b < near + size:
                    fx, fy = left if a < size else right
                    seen[ox + x, oy + y] = pixel(fx + int(a % size), fy + int(b - near), 0.7 if a < size else 0.55)
    png(out, wide, high, lambda x, y: (*seen.get((x, y), (24, 22, 40)), 255))


def main(args):
    coated, sparkles = coat()
    cloth, trim, glow = harness()
    coated.save(f"{OUT}/ride.png")
    sparkles.save(f"{OUT}/ride_glow.png")
    cloth.save(f"{OUT}/{BODY}/ride_cloth.png")
    trim.save(f"{OUT}/{BODY}/ride_trim.png")
    glow.save(f"{OUT}/ride_harness_glow.png")
    if args:
        show(args[0], args[1] if len(args) > 1 else "#8a5cd6", coated, sparkles, cloth, trim, glow)


if __name__ == "__main__":
    main(sys.argv[1:])
