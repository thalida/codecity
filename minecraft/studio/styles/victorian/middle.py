"""Buildings for middle plots: a cottage with one steep gable, and small works under a sawtooth roof."""

from slim import gablet
from vkit import *  # noqa: F403

COPPER = "prismarine_brick"


def steep(b, w, z0, z1, y):
    """A steep roof along z, 2 up for each one in, with a pale edge in front that hangs one out. w is odd."""
    m = w // 2
    for z in range(z0, z1 + 2):
        edge = z == z1 + 1
        full, half = (TRIM, TRIM) if edge else (SLATE, SLATE_)
        for x, way in ((-1, "east"), (w, "west")):
            b.p(x, y, z, st(half, way))
        for i in range(m):
            for x, way, back in ((i, "east", "west"), (w - 1 - i, "west", "east")):
                b.p(x, y + 2 * i, z, full), b.p(x, y + 2 * i + 1, z, st(half, way))
                edge and b.p(x, y + 2 * i - 1, z, st(TRIM, back, "top"))
        b.p(m, y + 2 * m, z, full), b.p(m, y + 2 * m + 1, z, sl(half))
        edge and b.p(m, y + 2 * m - 1, z, TRIM)
    for z in (z0, z1):
        for i in range(m + 1):
            for x in (i, w - 1 - i):
                i and b.box(x, y, z, x, y + 2 * i - 1, z, WALL)


def cottage(floors, more, deep=16):
    """A steep gable faces the street. The lower wing beside it ends in the porch, with a dormer for every bay."""
    b, T, Z = B(), 4 * floors, deep - 3
    W, back, p = 7 + 4 * (1 + more), Z - 2, 4 * more  # the wing stands back from the gable
    b.box(0, -1, 0, 6, -1, Z, FOOT), b.box(7, -1, 0, W - 1, -1, back, FOOT)
    G, H, R, _ = wing = shell(b, 6, W - 1, 0, back, 0, T)
    F, K, _, L = main = shell(b, 0, 6, 0, Z, 0, T, corner=QUOIN)
    b.box(6, 1, 1, 6, T - 1, back - 1, None)
    for q in range(0, T, 4):
        F.window(2, q, 3, 0, 3), F.box(2, 4, q + 1, q + 1, 0, 0, WALL)
        F.box(1, 5, q, q, 1, 1, sl(TRIM, "top")) if q else None
        for z in (2, 5, 9):
            L.capped(z, q), R.capped(back - z, q)
        b.box(W - 1, q + 1, back, W - 1, q + 3, back, QUOIN)
        K.capped(3, q)
        for u in range(3, W - 6, 4):
            by = u == p + 3  # the bay with the porch
            by and q == 0 or G.framed(u, q, 1, q > 0 and not (by and q == 4))
            H.capped(W - 7 - u, q)
    for s in (G, H, K):
        s.box(0, s.n - 1, T, T, 0, 0, TRIM)
    for i, j in enumerate((0, 0.5, 1.5, 2.5, 3.5)):  # the wing's roof: from both long sides up to a flat top
        k = int(j)
        for s in (G, H):
            s.box(0, s.n - 1, T + 1 + i, T + 1 + i, -k, -k, st(SLATE_, "in") if j != k else SLATE)
            s.box(0, s.n - 1, T + 1 + i, T + 1 + i, -k - 1, -k - 1, SLATE)
        b.box(W - 1, T + 1 + i, k + 1, W - 1, T + 1 + i, back - k - 1, WALL)
    b.box(W - 1, T, 0, W - 1, T, back, TRIM)
    for z in (3, 7):
        R.capped(back - z, T)
    b.box(6, T + 5, 4, W - 1, T + 5, back - 4, SLATE)
    G.box(1, W - 7, T, T, 1, 1, sl(TRIM, "top"))
    for u in range(3, W - 6 if floors > 1 else W - 10, 4):
        gablet(G, u, T + 1)
    steep(b, 7, 0, Z, T)
    b.p(3, T + 7, Z + 1, TRIM), b.p(3, T + 8, Z + 1, "lightning_rod[facing=up]")
    F.box(1, 5, T, T, 0, 0, TRIM), F.window(3, T, 3), F.p(3, T + 4, 0, TRIM), F.p(3, T, 1, sl(TRIM, "top"))
    G.box(p + 2, p + 4, 1, 3, 0, 0, TRIM), G.door(p + 3, 1), G.p(p + 3, 3, 0, STAIN), G.p(p + 3, 3, -1, LAMP)
    G.box(p + 1, p + 4, -1, -1, 1, 2, FOOT), G.box(p + 1, p + 4, 0, 0, 1, 2, FOOT), G.p(p + 3, 0, 2, st("stone_brick", "in"))
    G.box(p + 4, p + 4, 1, 3, 2, 2, "polished_calcite_wall"), G.p(p + 3, 3, 1, "lantern[hanging=true]")
    if more:
        G.box(p + 1, p + 1, 1, 3, 2, 2, "polished_calcite_wall")
    a = p + 1
    G.box(a, p + 4, 4, 4, 1, 2, TRIM), G.box(a, p + 4, 5, 5, 2, 2, sl(COPPER)), G.box(a, p + 4, 5, 5, 1, 1, st(COPPER, "in"))
    chimney(b, 1, 1, T, T + 11, 2, 2)
    return b


def arched(s, u, q, sill=False):
    """A round-topped window two wide between pale stones."""
    s.window(u, q, 3, 0, 2)
    for i in (u - 1, u + 2):
        s.p(i, q + 3, 0, TRIM)
    s.box(u, u + 1, q, q, 1, 1, sl(TRIM, "top")) if sill else None


def works(floors, bays, deep=15):
    """Arched windows between piers, and a sawtooth roof with one tall chimney."""
    b, T, Z = B(), 4 * floors, deep - 2
    W = 5 * bays + 1
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    S = F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T)
    for q in range(0, T, 4):
        for a in range(0, W - 1, 5):
            arched(F, a + 2, q, q > 0), arched(K, W - 3 - a - 1, q)
        for z in (3, 7):
            arched(R, Z - z - 1, q), arched(L, z, q)
    for u in range(0, W, 5):
        F.box(u, u, 1, T - 1, 0, 1, QUOIN), F.p(u, 0, 1, FOOT), F.p(u, T, 1, st(TRIM, "in"))
        K.box(u, u, 1, T - 1, 0, 0, QUOIN)
    for s in S:
        s.box(0, s.n - 1, T, T, 0, 0, TRIM)
    F.box(1, 4, 1, 3, 0, 0, TRIM), F.door(2, 1), F.door(3, 1, hinge="right")
    F.box(2, 3, 3, 3, 0, 0, STAIN), F.box(2, 3, 3, 3, -1, -1, LAMP), F.box(2, 3, 0, 0, 1, 1, st("stone_brick", "in"))
    for a in range(0, W - 1, 5):
        for j in range(5):  # one tooth: glass up the left, slates down to the right
            high = T + 5 - j
            b.box(a + j, T + 1, 0, a + j, high, Z, SLATE), b.box(a + j, high + 1, 0, a + j, high + 1, Z, sl(SLATE_))
            for z in (0, Z):
                b.box(a + j, T + 1, z, a + j, high - 1, z, WALL), b.p(a + j, high, z, TRIM), b.p(a + j, high + 1, z, sl(TRIM))
        for z in range(1, Z):
            b.box(a, T + 2, z, a, T + 4, z, TRIM if z % 4 == 2 else "glass"), b.p(a, T + 5, z, TRIM)
    b.box(W - 1, T + 1, 0, W - 1, T + 1, Z, TRIM)
    chimney(b, 2, 7, T + 2, T + 11, 2, 2)
    return b
