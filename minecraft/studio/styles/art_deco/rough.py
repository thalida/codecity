"""rough.py : the Art deco outlines in one plain block, small and large, to compare before any detail."""

import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/plots")
STUFF, LINE = "white_concrete", "light_gray_concrete"


def cut(x, z, w, d, r, corners="abcd"):
    """Whether a spot is inside a w by d plan whose named corners are rounded by r. a, b are at the front."""
    if not (0 <= x < w and 0 <= z < d):
        return False
    for name, cx, cz, out in (
        ("a", r - 0.5, d - r - 0.5, x < r and z >= d - r),
        ("b", w - r - 0.5, d - r - 0.5, x >= w - r and z >= d - r),
        ("c", r - 0.5, r - 0.5, x < r and z < r),
        ("d", w - r - 0.5, r - 0.5, x >= w - r and z < r),
    ):
        if name in corners and out and (x - cx) ** 2 + (z - cz) ** 2 > (r + 0.2) ** 2:
            return False
    return True


def write(name, w, d, inside):
    """inside(x, y, z) gives a block or None."""
    rows = [f"{x - w // 2} {y} {z - d // 2} minecraft:{v}" for y in range(1, 140) for x in range(-2, w + 2) for z in range(-2, d + 2) if (v := inside(x, y, z))]
    with open(f"{OUT}/{name}.txt", "w") as f:
        f.write("\n".join([f"{w + 4} 140 {d + 4}", *rows]) + "\n")


def corner_house(n, w=28, d=22):
    """Round at one corner, a ledge at each floor that follows it, one fin by the door."""

    def inside(x, y, z):
        if 19 <= x <= 20 and d - 5 <= z <= d and y <= 4 * n + 5:
            return LINE
        ledge = y % 4 == 0 and y <= 4 * n
        if ledge and cut(x + 1, z + 1, w + 2, d + 2, 9, "a"):
            return LINE
        return STUFF if y <= 4 * n + 1 and cut(x, z, w, d, 8, "a") else None

    return w, d, inside


def fin_house(n, w=28, d=22):
    """The same on both sides, with a middle that steps up and forward."""

    def inside(x, y, z):
        off = abs(x - (w - 1) / 2)
        for half, up, out in ((2, 6, 2), (4, 4, 1), (6, 2, 0)):
            if off < half and y <= 4 * n + up and d - 7 <= z < d + out:
                return LINE if off < 2 else STUFF
        return STUFF if y <= 4 * n and cut(x, z, w, d, 2) else None

    return w, d, inside


def court(n, w=34, d=26):
    """Two round-ended wings with the door set back between them, a ledge at each floor."""

    def inside(x, y, z):
        side = min(x, w - 1 - x)
        court_ = side >= 12 and z >= d - 8
        if y % 4 == 0 and y <= 4 * n:
            wing = cut(x + 1, z + 1, w + 2, d + 2, 6) and not (side >= 13 and z >= d - 7)
            return LINE if wing else None
        return STUFF if y <= 4 * n + 1 and cut(x, z, w, d, 5) and not court_ else None

    return w, d, inside


def slab(n, w=34, d=24):
    """A tall middle with solid ends and stripes between, a lower wing each side."""

    def inside(x, y, z):
        off = abs(x - (w - 1) / 2)
        low = 4 * max(1, round(n * 0.65)) + 1
        middle = off < 10
        if y > (4 * n + 2 if middle else low) or not (0 <= z < d and 0 <= x < w) or (not middle and not 2 <= z < d - 2):
            return None
        striped = (off < 6 or not middle) and int(off) % 2 == 1 and (z in (0, d - 1) or not middle and z in (2, d - 3))
        return None if striped and 5 <= y <= (4 * n - 1 if middle else low - 2) else STUFF

    return w, d, inside


def steps(n, w=36, d=36):
    """Steps back on every side, more often near the top."""

    def inside(x, y, z):
        off = max(abs(x - (w - 1) / 2), abs(z - (d - 1) / 2))
        both = min(abs(x - (w - 1) / 2), abs(z - (d - 1) / 2))
        for half, share in ((18, 0.4), (14, 0.7), (10, 0.9), (6, 1), (3, 1.08)):
            if off < half and off + both < half * 1.8 and y <= 4 * round(n * share) + 1:
                return STUFF
        return None

    return w, d, inside


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, shape in {
        "da1": corner_house(1), "da3": corner_house(3), "db2": fin_house(2), "db4": fin_house(4), "dc4": court(4),
        "dc8": court(8, 40, 30), "dd7": slab(7), "dd16": slab(16, 40, 28), "de14": steps(14),
    }.items():
        write(name, *shape)
