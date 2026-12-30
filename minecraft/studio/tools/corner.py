"""corner.py OUT.png STYLE/NAME ... : draws shipped buildings from the front right corner and from the back left
one, without starting the game, to judge their shape."""

import sys

from flat import GAP, NIGHT, Colors, load, save

HALF = 4  # half a block's width in pixels; its top is as high as that, and its sides twice as high
LIT = ("froglight", "sea_lantern", "glass", "amethyst", "vines", "glowstone", "bulb", "lantern")


def faces():
    """Each pixel of a block, and how bright the side it is on looks."""
    for i in range(2 * HALF):
        slant = abs(i - HALF + 0.5) / 2
        for j in range(3 * HALF):
            if slant <= j < HALF - slant:
                yield i, j, 1
            elif HALF - slant <= j < 3 * HALF - slant:
                yield i, j, 0.62 if i < HALF else 0.8


FACES = list(faces())


def view(size, blocks, colors, back):
    w, h, d = size
    dots = {}
    turned = {(w - 1 - x, y, d - 1 - z) if back else (x, y, z): v for (x, y, z), v in blocks.items()}
    # Nearer blocks are painted later, over the ones behind them.
    for (x, y, z), v in sorted(turned.items(), key=lambda e: (e[0][0] + e[0][2], e[0][1])):
        if all(n in turned and "glass" not in turned[n] for n in ((x + 1, y, z), (x, y + 1, z), (x, y, z + 1))):
            continue
        color, glows = colors.of(v), any(t in v for t in LIT)
        left, top = (x - z + d - 1) * HALF, (x + z) * HALF // 2 + (h - 1 - y) * 2 * HALF
        for i, j, s in FACES:
            dots[left + i, top + j] = bytes(int(c * (s + (1 - s) * 0.6 if glows else s)) for c in color)
    return (w + d) * HALF, (w + d) * HALF // 2 + (h + 1) * 2 * HALF, dots


def main(out, names):
    colors = Colors()
    views = [view(*load(name), colors, back) for name in names for back in (False, True)]
    gap = GAP * HALF
    wide, high = sum(w + gap for w, _, _ in views) + gap, max(h for _, h, _ in views) + 2 * gap
    rows, at = [bytearray(bytes(NIGHT) * wide) for _ in range(high)], gap
    for w, h, dots in views:
        for (i, j), color in dots.items():
            rows[high - gap - h + j][(at + i) * 3 : (at + i) * 3 + 3] = color
        at += w + gap
    save(out, wide, rows)


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2:])
