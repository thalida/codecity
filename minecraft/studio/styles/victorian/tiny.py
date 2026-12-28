"""The smallest things on the street: a round kiosk, a shop behind a curved parapet, a glasshouse."""

from vkit import *  # noqa: F403

COPPER = "prismarine_brick"


def kiosk(floors):
    """A round stall under a pointed copper cap that reaches out all round."""
    b, T, r = B(), 4 * floors, 3
    drum(b, 0, 0, r, 0, T)
    for x, z, rim in disc(r):
        b.p(x, -1, z, FOOT)
        if not rim:
            continue
        b.p(x, 0, z, FOOT)
        for q in range(0, T, 4):
            if q:
                b.p(x, q, z, TRIM if z > 1 else WALL)
            b.box(x, q + 1, z, x, q + 3, z, QUOIN if abs(x) == abs(z) else WALL)
            if 0 in (x, z):
                b.p(x, q + 2, z, "glass"), b.p(x, q + 3, z, STAIN)
    F = Side(b, "south", r, -r, r)
    F.door(r, 1)
    for q in range(4, T, 4):
        F.p(r, q + 1, 1, sl(TRIM, "top"))
    for x, z, rim in disc(r + 1):
        b.p(x, T, z, sl(TRIM) if rim else TRIM)
    spire(b, 0, 0, T + 1, (3.4, 3, 2.2, 2, 1, 1), DOME, 2)
    for x in (-2, 2):
        b.p(x, T - 1, r, "lantern[hanging=true]")
    return b


def shop(floors, more, deep=12):
    """A shopfront under a copper awning. A curved parapet hides the roof, and more windows go on beside it."""
    b, T, Z, W = B(), 4 * floors, deep - 3, 9 + 3 * more
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    S = F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T)
    bays = [9 + 3 * i for i in range(more)]
    ends = [8, *(a + 2 for a in bays)]
    for q in range(0, T, 4):
        for z in (2, 5):
            L.capped(z, q), R.capped(Z - z, q)
        for u in ends:
            F.box(u, u, q + 1, q + 3, 0, 0, QUOIN)
        for x in (2, 6, *bays):
            K.capped(W - 1 - x, q)
        for u in (2, 6, *bays) if q else ():
            F.window(u, q, 3), F.p(u, q + 1, 0, WALL), F.p(u, q + 1, 1, sl(TRIM, "top"))
    F.box(0, 0, 1, T - 1, 0, 0, QUOIN)
    for u, w in ((1, 2), (6, 2), *((u, 2) for u in bays)):
        F.window(u, 0, 3, 0, w), F.box(u, u + w - 1, 1, 1, 0, 0, WALL)
    F.box(3, 5, 1, 3, 0, 0, TRIM), F.door(4, 1), F.p(4, 3, 0, STAIN), F.p(4, 3, -1, LAMP)
    F.p(4, 0, 1, st("stone_brick", "in"))
    F.box(0, W - 1, 4, 4, 1, 1, DOME), F.box(0, W - 1, 4, 4, 2, 2, sl(COPPER))
    for u in (0, *ends):
        F.p(u, 3, 1, st(TRIM, "in", "top"))
    for u in (3, 5):
        F.p(u, 3, 1, "lantern[hanging=true]")
    for s in S:
        s.box(0, s.n - 1, T, T, 0, 0, TRIM)
    for y, a in ((1, 1), (2, 1), (3, 2), (4, 3)):
        b.box(a, T + y, 0, 8 - a, T + y, Z - 1, SLATE)
        for x, way in ((a - 1, "east"), (9 - a, "west")):
            y != 2 and b.box(x, T + y, 0, x, T + y, Z - 1, st(SLATE_, way))
    b.box(3, T + 5, 0, 5, T + 5, Z - 1, sl(SLATE_))
    F.box(0, 8, T + 1, T + 2, 0, 0, WALL), F.box(1, 7, T + 3, T + 4, 0, 0, WALL), F.box(3, 5, T + 5, T + 5, 0, 0, WALL)
    for a, c, y in ((0, 8, T + 3), (1, 7, T + 5), (2, 6, T + 5), (3, 5, T + 6)):
        F.p(a, y, 0, st(TRIM, "right")), F.p(c, y, 0, st(TRIM, "left"))
    F.p(4, T + 6, 0, TRIM), F.box(3, 5, T + 3, T + 3, 0, 0, TRIM), F.box(4, 4, T + 2, T + 4, 0, 0, TRIM), F.p(4, T + 3, 0, STAIN)
    if more:
        b.box(9, T + 1, 0, W - 1, T + 1, Z, SLATE)
        F.box(9, W - 1, T + 1, T + 1, 0, 0, TRIM), F.box(9, W - 1, T + 2, T + 2, 0, 0, IRON)
    chimney(b, 6, 1, T + 1, T + 7, 1, 2)
    return b


def glasshouse(floors, wings, deep=15):
    """A round-topped hall of glass between rows of small pointed roofs."""
    b, T, Z = B(), 4 * floors, deep - 2
    curve = [*((0, y) for y in range(1, T + 2)), (1, T + 2), (1, T + 3), (2, T + 4), (3, T + 5), (4, T + 5)]
    top = {x: max(y for i, y in curve if i == x) for x in range(5)}

    def pane(y, rib):
        return FOOT if y == 0 else WALL if y <= T and y % 4 < 2 else (QUOIN if y <= T else TRIM) if rib else "glass"

    b.box(0, -1, 0, 8, -1, Z, FOOT)
    for z in range(Z + 1):
        for x, y in ((0, 0), *curve):
            for i in (x, 8 - x):
                b.p(i, y, z, pane(y, z in (0, Z) or (Z - z) % 3 == 1))
        b.p(4, T + 6, z, IRON)
    for z in (0, Z):
        for x in range(1, 8):
            for y in range(0, top[min(x, 8 - x)]):
                (x, y, z) in b.d or b.p(x, y, z, pane(y, x in (2, 6)))
        b.p(4, T + 6, z, TRIM), b.p(4, T + 7, z, "lightning_rod[facing=up]")
    F = Side(b, "south", Z, 0, 8)
    F.box(3, 5, 1, 3, 0, 0, TRIM), F.door(4, 1), F.p(4, 3, 0, STAIN)
    F.box(2, 6, 0, 0, 1, 1, FOOT), F.p(4, 0, 1, st("stone_brick", "in"))
    for u in (2, 6):
        F.p(u, 1, 1, "flowering_azalea_leaves[persistent=true]")
    for a in (x for w in range(wings) for x in (-3 * w - 3, 9 + 3 * w)):
        out = a if a < 0 else a + 2
        b.box(a, -1, 0, a + 2, -1, Z - 1, FOOT)
        for z in range(Z):
            end, rib = z in (0, Z - 1), (Z - z) % 3 == 1
            for x in range(a, a + 3):
                for y in range(0, T + 1):
                    if end or x == out:
                        b.p(x, y, z, pane(y, x == out and (end or rib)))
            b.p(a, T + 1, z, st(COPPER, "east")), b.p(a + 2, T + 1, z, st(COPPER, "west"))
            b.p(a + 1, T + 1, z, TRIM if end else "glass"), b.p(a + 1, T + 2, z, sl(COPPER))
    return b
