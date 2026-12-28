"""Slim houses for narrow plots: a pointed bay up the middle, and iron galleries across the whole front."""

from vkit import *  # noqa: F403

COPPER = "prismarine_brick"


def bay_tower(floors, more, deep=12):
    """A bay in the middle of the front rises past the roof to a pointed copper hat."""
    b, T, Z = B(), 4 * floors, deep - 5
    W, tall = 9 + 6 * more, T + 4
    m = W // 2
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    S = F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T)
    for q in range(0, T, 4):
        for u in (m + way * (5 + 3 * i) for i in range(more) for way in (-1, 1)):
            F.window(u, q, 3), F.p(u, q, 1, sl(TRIM, "top")) if q else None
            K.framed(u, q, 1, False)
        for z in (2, 5):
            R.framed(Z - z, q, 1, False), L.framed(z, q, 1, False)
        K.framed(m, q, 1, False)
        if q % 12 == 8:
            for s in S:
                s.box(0, s.n - 1, q, q, 0, 0, TRIM)
    for s in S:
        s.box(0, 0, 1, 3, 0, 0, QUOIN), s.box(0, s.n - 1, T, T, 0, 0, TRIM)
    F.box(0, W - 1, T, T, 1, 1, sl(TRIM))
    top = bowed(b, 0, W - 1, 0, Z, T + 1, (0, 0.5, 1), rail=False)
    chimney(b, m - 1, 0, T + 1, top + 6, 3, 1)
    for x, z, rim in disc(2):  # half a round tower, whole above the roof
        for y in range(4 if z > 0 else T + 1, tall + 1):
            cheek = abs(x) == 2 and abs(z) == 1
            face = TRIM if y in (4, T, tall) or cheek else WALL if y % 4 < 2 else "glass" if y % 4 == 2 else STAIN
            b.p(m + x, y, Z + z, face if rim or y == 4 else FLOOR if y % 4 == 0 else None)
    for q in range(4, T, 4):  # the wall behind the bay is open to it
        F.box(m - 1, m + 1, q + 1, q + 3, 0, 0, None)
    spire(b, m, Z, tall + 1, (2, 2, 2, 1.1, 1, 0), DOME, 2)
    for x in (-2, 2):  # its edge only reaches out to the front, over the bay
        b.p(m + x, tall + 1, Z + 2, DOME)
    for x in (-1, 0, 1):
        b.p(m + x, tall + 1, Z + 3, st(COPPER, "north"))
    for x in (-2, 2):
        b.p(m + x, 0, Z + 1, FOOT), b.box(m + x, 1, Z + 1, m + x, 3, Z + 1, "polished_calcite_wall")
        F.window(m + x, 0, 3)
    F.box(m - 1, m + 1, 1, 3, 0, 0, TRIM), F.door(m, 1), F.p(m, 3, 0, STAIN), F.p(m, 3, -1, LAMP)
    F.box(m - 1, m + 1, 0, 0, 1, 1, FOOT), F.box(m - 1, m + 1, 0, 0, 2, 2, st("stone_brick", "in"))
    for u in (m - 1, m + 1):
        F.p(u, 3, 1, "lantern[hanging=true]")
    return b


def galleries(floors, bays, deep=12):
    """An iron gallery on every floor, under a copper roof, between two end walls that carry the chimneys."""
    b, T, Z = B(), 4 * floors, deep - 3
    W = 4 * bays + 1
    b.box(0, -1, 0, W - 1, -1, Z + 2, FOOT)
    S = F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T)
    for u in (0, W - 1):
        F.box(u, u, 1, T, 0, 0, QUOIN)
    for q in range(0, T, 4):
        for a in range(0, 4 * bays, 4):
            F.window(a + 2, q, 3), K.framed(W - 3 - a, q, 1, False)
        for z in (2, 5):
            R.framed(Z - z, q, 1, False), L.framed(z, q, 1, False)
        F.box(0, W - 1, q, q, 1, 2, FOOT if q == 0 else TRIM)
        glazed = q % 12 == 8
        for u in range(W):
            if u % 4 == 0:
                F.box(u, u, q + 1, q + 3, 2, 2, "polished_calcite_wall")
            elif glazed:
                gallery_glass(F, u, q, 2)
            else:
                q and F.p(u, q + 1, 2, IRON)
                if u % 4 != 2:
                    F.p(u, q + 3, 2, st(TRIM, "left" if u % 4 == 1 else "right", "top"))
                if u % 4 == 1 and q:
                    F.box(u, u, q + 2, q + 3, 1, 1, BERRIES)
        for u in (0, W - 1) if q else ():
            gallery_glass(F, u, q, 1) if glazed else F.p(u, q + 1, 1, IRON)
    F.door(2, 1), F.p(2, 0, 2, st("stone_brick", "in")), F.p(2, 3, 1, "lantern[hanging=true]")
    for s in S:
        s.box(0, s.n - 1, T, T, 0, 0, TRIM)
    F.box(0, W - 1, T, T, 2, 2, TRIM), F.box(0, W - 1, T, T, 1, 1, DOME)
    F.box(0, W - 1, T + 1, T + 1, 2, 2, sl(COPPER)), F.box(0, W - 1, T + 1, T + 1, 1, 1, st(COPPER, "in"))
    for i, j in enumerate((0, 0, 0.5, 1.5)):  # slates between the end walls
        k = int(j)
        for s in (F, K):
            s.box(0, W - 1, T + 1 + i, T + 1 + i, -k, -k, st(SLATE_, "in") if j != k else SLATE)
            s.box(0, W - 1, T + 1 + i, T + 1 + i, -k - 1, -k - 1, SLATE)
    b.box(0, T + 4, 2, W - 1, T + 4, Z - 2, SLATE)
    for x in (0, W - 1):
        b.box(x, T + 1, 0, x, T + 4, Z, WALL), b.box(x, T + 5, 0, x, T + 5, Z, sl(TRIM))
        chimney(b, x, 1, T + 4, T + 8, 1, 3)
    for a in range(0, 4 * bays, 4):
        gablet(F, a + 2, T + 1)
    return b


def gallery_glass(s, u, q, o):
    s.p(u, q + 1, o, WALL), s.p(u, q + 2, o, "glass"), s.p(u, q + 3, o, STAIN)


def gablet(s, u, y, o=0, deep=3):
    """A small pointed dormer, three wide."""
    s.box(u - 1, u + 1, y, y + 1, o - deep, o, SLATE), s.box(u, u, y + 2, y + 2, o - deep, o, SLATE)
    for i, half in ((u - 1, "right"), (u + 1, "left")):
        s.box(i, i, y, y + 1, o, o, TRIM)
        for j in range(o - deep, o + 1):
            s.at(i, y + 2, j) in s.b.d and j < o or s.p(i, y + 2, j, st(TRIM if j == o else SLATE_, half))
    for j in range(o - deep, o + 1):
        s.at(u, y + 3, j) in s.b.d or s.p(u, y + 3, j, sl(TRIM if j == o else SLATE_))
    s.p(u, y, o, "glass"), s.p(u, y + 1, o, STAIN), s.p(u, y + 2, o, TRIM), s.p(u, y + 1, o - 1, LAMP)
