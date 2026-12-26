"""The glass house: dark ribs over a round roof, a drum and dome in the middle, a small stone porch."""

from vkit import *  # noqa: F403

RIB = "polished_deepslate"
PALE = "white_stained_glass"


def glass(ribs, floors, r=8):
    """ribs counts bays of four, an even number so that the middle has one."""
    b, up, W, Z = B(), 4 * floors, 4 * ribs + 1, 2 * r
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    h = lambda v: round(max(0, r * r - v * v) ** 0.5 * 0.9)  # noqa: E731
    for x in range(W):
        rib, end = x % 4 == 0, x in (0, W - 1)
        for z in range(-r, r + 1):
            for y in range(0, up + h(z) + 1):
                rim = abs(z) == r or end or y == up + h(z) or y > up and y >= up + h(abs(z) + 1)
                if y == 0:
                    v = FOOT if rim else "spruce_planks"
                elif not rim:
                    v = FLOOR if y % 4 == 0 and y < up else None
                elif y < 3:
                    v = QUOIN if (rib if abs(z) == r else z % 4 == 0) else WALL
                elif y == 3 or y == up:
                    v = TRIM if y == 3 else RIB
                elif rib and (not end or z % 4 == 0):
                    v = RIB
                else:
                    v = RIB if abs(z) == r // 2 and y > up else PALE
                b.p(x, y, r + z, v)
        b.p(x, up + h(0) + 1, r, IRON)
    for s in sides(b, 0, W - 1, 0, Z):
        s.box(0, s.n - 1, 3, 3, 1, 1, sl(TRIM, "top"))
    m, R = W // 2, 6
    for s in sides(b, 0, W - 1, 0, Z):
        front = s.way == "south"
        for u in range(0, s.n, 4):  # a pier at every rib, and a low window between
            if front and abs(u - m) <= 4:
                continue
            s.box(u, u, 0, 2, 1, 1, QUOIN), s.p(u, 3, 1, TRIM)
            if u + 4 < s.n and not (front and abs(u + 2 - m) <= 4):
                s.box(u + 1, u + 3, 2, 2, 0, 0, GLASS), s.box(u + 1, u + 3, 1, 1, 1, 1, sl(TRIM, "top"))
    top = up + h(0) + 1
    for y in range(up + 1, top + 1):
        for x, z, rim in disc(R):
            if y > up + h(z) or not rim:
                post = 0 in (x, z) or abs(x) == abs(z)
                b.p(m + x, y, r + z, (RIB if post else PALE) if rim else None)
    drum(b, m, r, R, top, top, WALL)
    inner = {(x, z) for x, z, rim in disc(R) if not rim}
    for x, z, _ in disc(R + 1):
        b.p(m + x, top + 1, r + z, None if (x, z) in inner else TRIM)
    for i in range(R):
        here = max(0, 1 - (i / (R - 0.5)) ** 2) ** 0.5 * R
        above = max(0, 1 - ((i + 1) / (R - 0.5)) ** 2) ** 0.5 * R
        inner = {(x, z) for x, z, rim in disc(above) if not rim} if i < R - 1 else set()
        for x, z, rim in disc(here):
            if rim or (x, z) not in inner:
                b.p(m + x, top + 2 + i, r + z, RIB if 0 in (x, z) or abs(x) == abs(z) else PALE if i < R - 1 else RIB)
            else:
                b.p(m + x, top + 2 + i, r + z, None)
    b.p(m, top + R + 2, r, "polished_calcite_wall"), b.box(m, top + R + 3, r, m, top + R + 4, r, "lightning_rod[facing=up]")
    # the porch: stone, in the file's color, with a round top
    F = Side(b, "south", Z, 0, W - 1)
    F.box(m - 3, m + 3, 0, 4, 0, 3, WALL), F.box(m - 2, m + 2, 1, 4, -1, 2, None), F.box(m - 3, m + 3, 0, 0, 1, 3, FOOT)
    F.box(m - 3, m + 3, -1, -1, 1, 3, FOOT)
    for i, (a, half) in enumerate(((3, 1), (2, 1), (1, 1))):
        F.box(m - a, m + a, 5 + i, 5 + i, 0, 3, SLATE), F.box(m - a, m + a, 5 + i, 5 + i, 3, 3, TRIM)
    for u in (m - 3, m + 3):
        F.box(u, u, 1, 4, 3, 3, QUOIN)
    F.box(m - 2, m - 2, 1, 2, 3, 3, GLASS), F.box(m + 2, m + 2, 1, 2, 3, 3, GLASS)
    F.box(m - 2, m + 2, 3, 3, 3, 3, STAIN), F.box(m - 1, m + 1, 5, 5, 3, 3, STAIN), F.box(m - 1, m + 1, 5, 5, 2, 2, LAMP)
    F.box(m - 1, m - 1, 1, 2, 3, 3, TRIM), F.box(m + 1, m + 1, 1, 2, 3, 3, TRIM), F.door(m, 1, 3)
    F.box(m - 1, m + 1, 0, 0, 4, 4, st("stone_brick", "in"))
    return b


if __name__ == "__main__":
    save(glass(6, 1), "vg1"), save(glass(8, 2, 9), "vg2")
