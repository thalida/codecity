"""Shapes at two sizes each, to put beside the other styles before anything is drawn for real.
Nothing here is pointed: curves are what sets this style apart."""

from vkit import *  # noqa: F403

BELL = (1.12, 1.0, 0.98, 0.94, 0.88, 0.78, 0.64, 0.48, 0.36, 0.28, 0.24)


def bell(b, cx, cz, r, y, tip=4):
    """A bell shaped roof: it swells over its ledge, then draws in to a small lantern."""
    spire(b, cx, cz, y, [r * k for k in BELL], SLATE, tip)


def dome(b, cx, cz, r, y, v=SLATE, tall=1.0):
    n = int(r * tall)
    spire(b, cx, cz, y, [(max(0, 1 - (i / (n + 0.5)) ** 2)) ** 0.5 * r for i in range(n + 1)], v, 1)
    return y + n


def rows_of(s, q, first, step, hood=True):
    for u in range(first, s.n - 2, step):
        s.hooded(u, q) if hood else s.window(u, q)


def shaped(F, u0, u1, y, o=1):
    """A curved gable with a pale edge."""
    c, half = (u0 + u1) / 2, (u1 - u0) / 2
    for i, k in enumerate((1, 1, 0.98, 0.78, 0.55, 0.5, 0.42, 0.18)):
        a, z = round(c - half * k), round(c + half * k)
        F.box(a, z, y + i, y + i, o, o, WALL), F.box(a, z, y + i, y + i, o - 3, o - 1, SLATE)
        F.p(a, y + i, o, TRIM), F.p(z, y + i, o, TRIM)
    F.box(round(c - 1), round(c + 1), y + 1, y + 3, o, o, GLASS)


def curved(b, x0, x1, z0, z1, y, steps=(0, 0, 0, 1, 1, 2, 3), rail=True):
    """A mansard that bows out, flat on top inside an iron rail."""
    for i, j in enumerate(steps):
        b.box(x0 + j, y + i, z0 + j, x1 - j, y + i, z1 - j, SLATE)
    e, top = steps[-1] + 1, y + len(steps)
    b.box(x0 + e, y, z0 + e, x1 - e, top - 2, z1 - e, None)
    ring(b, x0 + e, x1 - e, z0 + e, z1 - e, top, IRON) if rail else None
    return top


def round_dormer(s, u, y, o=0):
    """A round topped window standing out of the roof."""
    s.box(u - 1, u + 1, y, y + 3, o, o, TRIM), s.box(u, u, y + 1, y + 2, o, o, GLASS)
    s.p(u - 1, y + 3, o, st(TRIM, "right")), s.p(u + 1, y + 3, o, st(TRIM, "left")), s.p(u, y + 4, o, sl(TRIM))


def terrace(homes, floors, deep=16):
    b, T, W, Z = B(), 4 * floors, 10 * homes + 1, deep - 1
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T)
    for s in (K, R, L):
        for q in range(0, T, 4):
            rows_of(s, q, 3, 5)
    for h in range(homes):
        u = 10 * h
        for q in range(0, T, 4):
            for i, o in ((1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1)):
                F.box(u + i, u + i, q, q, 0, o, WALL if q else FOOT)
                F.box(u + i, u + i, q + 1, q + 3, 0, o, None), F.window(u + i, q, 3, o)
            for i, o in ((2, 1), (5, 1), (3, 2), (4, 2)):
                F.p(u + i, q, o, FLOOR)
            F.hooded(u + 8, q) if q else F.door(u + 8, 1)
        for i, o in ((1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1)):
            F.box(u + i, u + i, T, T, 0, o, TRIM)
        F.p(u + 8, 0, 1, st("stone_brick", "in"))
    for s in (F, K, R, L):
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), band(s, 0, s.n - 1, T)
    top = curved(b, 0, W - 1, 0, Z, T + 1, (0, 0, 1, 1, 2), False)
    for h in range(homes):
        shaped(F, 10 * h + 1, 10 * h + 6, T + 1) if h % 2 == 0 else round_dormer(F, 10 * h + 4, T + 1)
        chimney(b, 10 * h, 4, T + 1, top + 5, 2, 4)
    chimney(b, W - 2, 4, T + 1, top + 5, 2, 4)
    return b


def block(wide, floors, deep=22):
    b, T, Z = B(), 4 * floors, deep - 1
    b.box(0, -1, 0, wide - 1, -1, Z, FOOT)
    S = shell(b, 0, wide - 1, 0, Z, 0, T)
    for s in S:
        for q in range(0, T, 4):
            rows_of(s, q, 3, 4, q > 0)
        for q in (4, T - 4):
            s.box(0, s.n - 1, q, q, 0, 0, TRIM), band(s, 0, s.n - 1, q)
        cornice(s, 0, s.n - 1, T - 1)
    curved(b, 0, wide - 1, 0, Z, T + 1)
    for s in S:
        for u in range(3, s.n - 2, 8):
            round_dormer(s, u, T + 1)
    cx, cz = wide - 4, Z - 3
    drum(b, cx, cz, 6, 0, T + 5)
    for q in range(0, T + 4, 4):
        for x, z in ((6, 0), (0, 6), (4, 4), (0, -6), (-6, 0)):
            if (cx + x > wide - 1) or (cz + z > Z):
                b.box(cx + x, q + 1, cz + z, cx + x, q + 3, cz + z, GLASS)
    for q in (4, T - 4, T + 5):
        drum(b, cx, cz, 6, q, q, TRIM)
    bell(b, cx, cz, 6, T + 6, 5)
    S[0].door(wide // 2 - 5, 1), S[0].door(wide // 2 - 4, 1, hinge="right")
    return b


def hall(aisle, floors, bays, r=8):
    """An iron roofed hall: a half round front that is all window, low aisles beside it, one round stack."""
    b, T, N = B(), 4 * floors, 2 * r + 1
    W, Z = N + 2 * aisle, 5 * bays
    low = max(4, T - 4)
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    for x0, x1, top in ((0, aisle, low), (aisle + N - 1, W - 1, low), (aisle, aisle + N - 1, T)):
        S = shell(b, x0, x1, 0, Z, 0, top)
        for s in S:
            for q in range(0, top, 4):
                step = 5 if s.way in ("east", "west") else 4
                for u in range(2, s.n - 2, step):
                    s.window(u, q, 3, 0, 2 if step == 5 else 1)
            band(s, 0, s.n - 1, top)
            s.box(0, s.n - 1, top + 1, top + 1, 0, 0, "polished_calcite_wall") if top == low else 0
    c = aisle + r
    for z in range(0, Z + 1):
        rib = z % 5 == 0
        for x in range(-r, r + 1):
            h = lambda v: round(max(0, r * r - v * v) ** 0.5)  # noqa: E731
            for y in range(0, h(x) + 1):
                rim = y >= h(abs(x) + 1) or y == h(x) or abs(x) == r
                end = z in (0, Z)
                if rim:
                    v = TRIM if end else "polished_deepslate" if rib else SLATE if abs(x) > 3 else "white_stained_glass"
                elif end:
                    v = "polished_calcite_wall" if x % 3 == 0 or y == 4 else GLASS
                else:
                    v = None
                b.p(c + x, T + 1 + y, z, v)
    F = Side(b, "south", Z, 0, W - 1)
    F.box(c - 2, c + 2, 1, 3, 0, 0, TRIM), F.box(c - 1, c + 1, 1, 3, 0, 0, None)
    F.door(c - 1, 1), F.door(c, 1, hinge="right"), F.box(c - 1, c + 1, 3, 3, 0, 0, STAIN), F.box(c + 1, c + 1, 1, 2, 0, 0, GLASS)
    x = 3
    for i, y in enumerate(range(0, T + r + 12)):
        rr = 3 if y < 3 else 2.3 if y < T + r + 8 else 3
        drum(b, x, -3, rr, y, y, BRICK if y not in (3, T + r + 7) else TRIM, "air")
    return b


def light(floors, r=8):
    """A round tower: rings of balconies, a glass lantern room and a dome."""
    b, T = B(), 4 * floors
    drum(b, 0, 0, r + 2, -1, 0, FOOT, FOOT), drum(b, 0, 0, r + 1, 1, 4), drum(b, 0, 0, r, 5, T)
    drum(b, 0, 0, r + 2, 4, 4, TRIM)
    around = [(x, z) for x, z, rim in disc(r) if rim]
    for q in range(4, T, 4):
        for x, z in around:
            if x == 0 or z == 0 or abs(x) == abs(z):
                b.box(x, q + 1, z, x, q + 3, z, GLASS)
        if q % 20 == 0:
            for x, z, rim in disc(r + 2):
                if (x, q, z) not in b.d:
                    b.p(x, q, z, sl(TRIM, "top")), rim and b.p(x, q + 1, z, IRON)
    for x, z, rim in disc(r + 2):
        b.p(x, T, z, TRIM), rim and b.p(x, T + 1, z, IRON)
    drum(b, 0, 0, r - 2, T + 1, T + 5, GLASS, "air")
    for x, z, rim in disc(r - 2):
        if rim and (x + z) % 3 == 0:
            b.box(x, T + 1, z, x, T + 5, z, "polished_deepslate")
    drum(b, 0, 0, r - 1, T + 6, T + 6, TRIM)
    dome(b, 0, 0, r - 2, T + 7, SLATE, 1.1)
    s = Side(b, "south", r + 1, 0, 0)
    s.box(-1, 1, 1, 3, 0, 0, TRIM), s.door(0, 1), s.p(0, 0, 2, st("stone_brick", "in"))
    return b


def glass(ribs, floors, r=8):
    b, up, W, Z = B(), 4 * floors, 4 * ribs + 1, 2 * r
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    dark = "polished_deepslate"
    for x in range(W):
        rib = x % 4 == 0
        for z in range(-r, r + 1):
            h = lambda v: round(max(0, r * r - v * v) ** 0.5 * 0.9)  # noqa: E731
            for y in range(0, up + h(z) + 1):
                rim = abs(z) == r or x in (0, W - 1) or y >= up + h(abs(z) + 1) and y > up or y == up + h(z)
                v = None
                if rim:
                    v = dark if rib and (x not in (0, W - 1) or z % 4 == 0) or y == up else "white_stained_glass"
                    v = WALL if y < 2 else TRIM if y == 2 else v
                    v = "cyan_stained_glass" if abs(z) < 3 and y > up and not rib else v
                b.p(x, y, r + z, v if y else (v or FLOOR))
    m, R = W // 2, 6
    drum(b, m, r, R, 0, up + 9, "white_stained_glass", "air")
    for x, z, rim in disc(R):
        if rim and (x in (0, 4, -4) or z in (0, 4, -4)):
            b.box(m + x, 3, r + z, m + x, up + 9, r + z, dark)
    drum(b, m, r, R, up + 9, up + 10, WALL, "air"), drum(b, m, r, R + 1, up + 11, up + 11, TRIM, "air")
    dome(b, m, r, R, up + 12, "white_stained_glass", 1.0)
    for i in range(7):
        rr = round(max(0, R * R - i * i) ** 0.5)
        for x, z in ((rr, 0), (-rr, 0), (0, rr), (0, -rr)):
            b.p(m + x, up + 12 + i, r + z, dark)
    return b


def villa(wide, floors, deep=19):
    """Low bowed roof, a round corner tower with a bell on top, and a porch that bends round it."""
    b, T, Z = B(), 4 * floors, deep - 1
    b.box(-4, -1, -4, wide + 3, -1, Z + 4, FOOT), b.box(-4, 0, -4, wide + 3, 0, Z + 4, "spruce_planks")
    cx, cz = wide - 2, Z - 1
    drum(b, cx, cz, 8, -1, 0, "spruce_planks", "spruce_planks")
    for x, z, rim in disc(8):  # the porch roof
        b.p(cx + x, 4, cz + z, sl(TRIM if rim else SLATE_, "top"))
    for x in range(-4, wide + 4):
        for z in range(-4, Z + 5):
            rim = x in (-4, wide + 3) or z in (-4, Z + 4)
            b.p(x, 4, z, sl(TRIM if rim else SLATE_, "top"))
    S = shell(b, 0, wide - 1, 0, Z, 0, T)
    for s in S:
        for q in range(0, T, 4):
            rows_of(s, q, 3, 4)
        cornice(s, 0, s.n - 1, T - 1)
    curved(b, 0, wide - 1, 0, Z, T + 1, (0, 1, 2, 3))
    for s in sides(b, -4, wide + 3, -4, Z + 4):
        for u in range(0, s.n, 4):
            s.box(u, u, 1, 3, 0, 0, "polished_calcite_wall")
        for u in range(s.n):
            u % 4 and s.p(u, 1, 0, "pale_oak_fence")
    drum(b, cx, cz, 5, 0, T + 4)
    for q in range(0, T + 4, 4):
        for x, z in ((5, 0), (0, 5), (3, 4), (4, 3)):
            b.box(cx + x, q + 1, cz + z, cx + x, q + 3, cz + z, GLASS)
        drum(b, cx, cz, 5, q, q, TRIM)
    drum(b, cx, cz, 6, T + 4, T + 4, TRIM), bell(b, cx, cz, 5, T + 5, 4)
    F = sides(b, -4, wide + 3, -4, Z + 4)[0]
    F.box(8, 10, 1, 1, 0, 0, None), F.box(8, 10, 0, 0, 1, 1, st("spruce", "in")), S[0].door(5, 1)
    chimney(b, 3, 4, T + 1, T + 9, 4, 2)
    return b


for name, small, large in (
    ("vt", terrace(3, 2), terrace(4, 5, 22)),
    ("vb", block(28, 6), block(40, 14, 36)),
    ("vh", hall(4, 2, 5), hall(8, 5, 7, 11)),
    ("vl", light(6), light(22, 10)),
    ("vg", glass(6, 1), glass(10, 2, 11)),
    ("vv", villa(19, 2), villa(27, 4, 25)),
):
    save(small, name + "1"), save(large, name + "2")
