"""Six shapes at two sizes each, to compare before anything is drawn for real."""

from vkit import *  # noqa: F403


def terrace(homes, floors, deep=14):
    b, T, W = B(), 4 * floors, 8 * homes
    b.box(-1, -1, -1, W, -1, deep + 2, FOOT)
    F, K, R, L = shell(b, 0, W - 1, 0, deep - 1, 0, T, corner=WALL)
    for h in range(homes):
        u = 8 * h
        F.box(u, u, 0, T, 0, 0, QUOIN)
        for q in range(0, T, 4):
            F.box(u + 1, u + 4, q, q + 4, 1, 1, TRIM)
            F.box(u + 2, u + 3, q, q + 4, 2, 2, TRIM)
            F.box(u + 1, u + 4, q + 1, q + 3, 0, 1, None)
            F.box(u + 1, u + 4, q, q, 0, 0, FLOOR)
            for i, o in ((1, 1), (2, 2), (3, 2), (4, 1)):
                F.window(u + i, q, 3, o)
            if q:
                F.hooded(u + 6, q)
            K.hooded(W - 3 - u, q), K.hooded(W - 6 - u, q)
        F.door(u + 6, 1)
        F.box(u + 5, u + 7, 3, 3, 0, 0, TRIM), F.box(u + 5, u + 7, 4, 4, 1, 1, sl(TRIM))
        F.p(u + 6, 0, 1, st(FOOT.replace("bricks", "brick"), "in"))
        F.box(u + 1, u + 4, T, T, 1, 1, TRIM), F.box(u + 2, u + 3, T, T, 2, 2, TRIM)
    for q in range(4, T + 1, 4):
        F.box(0, W - 1, q, q, 0, 0, TRIM)
    ring(b, 0, W - 1, 0, deep - 1, T, TRIM)
    mansard(b, 0, W - 1, 0, deep - 1, T + 1, 6, rail=False)
    for h in range(homes):  # a gable over every bay, a stack on every wall between two homes
        u = 8 * h
        for i in range(3):
            b.box(u + 1 + i, T + 1, deep - 4, u + 5 - i, T + 1 + i * 1, deep, WALL)
        F.box(u + 1, u + 4, T + 1, T + 3, 0, 1, WALL)
        F.box(u + 2, u + 3, T + 1, T + 2, 1, 1, GLASS)
        for i in range(3):
            for o in range(-5, 2):
                F.p(u + i, T + 3 + i, o, st(SLATE_, "right")), F.p(u + 5 - i, T + 3 + i, o, st(SLATE_, "left"))
                F.box(u + i + 1, u + 4 - i, T + 3 + i, T + 3 + i, o, o, WALL) if i < 2 else 0
        chimney(b, u + 6, 5, T + 1, T + 11, 2, 4)
    return b


def block(wide, floors, deep=20):
    """A mansard block with a domed corner."""
    b, T = B(), 4 * floors
    b.box(-1, -1, -1, wide, -1, deep, FOOT)
    S = shell(b, 0, wide - 1, 0, deep - 1, 0, T)
    for s in S:
        for u in range(3, s.n - 3, 4):
            s.box(u - 1, u - 1, 0, T, 1, 1, QUOIN)
            for q in range(0, T, 4):
                s.window(u, q) if q % 12 else s.hooded(u, q)
        for q in range(4, T + 1, 12):
            s.box(-1, s.n, q, q, 1, 1, TRIM), s.box(-1, s.n, q, q, 2, 2, sl(TRIM, "top"))
        s.box(-1, s.n, T, T, 1, 1, TRIM), s.box(-2, s.n + 1, T, T, 2, 2, sl(TRIM, "top"))
    j = mansard(b, 0, wide - 1, 0, deep - 1, T + 1, 7)
    for s in S:
        for u in range(3, s.n - 3, 4):
            s.box(u - 1, u + 1, T + 1, T + 4, 0, 0, TRIM), s.box(u, u, T + 2, T + 3, 0, 0, GLASS)
            s.box(u - 1, u + 1, T + 5, T + 5, 0, 0, sl(SLATE_))
    # the corner: an eight sided tower with a green bell on top
    cx, cz, r = wide - 3, deep - 3, 4
    for y in range(0, T + 7):
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if abs(x) + abs(z) <= 6:
                    e = max(abs(x), abs(z)) == r or abs(x) + abs(z) == 6
                    v = (WALL if y % 4 else TRIM) if e else None
                    b.p(cx + x, y, cz + z, v)
                    if e and y % 4 and (abs(x) in (0,) or abs(z) in (0,)):
                        b.p(cx + x, y, cz + z, GLASS)
    for i, r in enumerate((5, 5, 4, 4, 4, 4, 3, 3, 3, 2, 2, 1, 1)):
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if abs(x) + abs(z) <= r + max(1, r // 2):
                    b.p(cx + x, T + 7 + i, cz + z, TRIM if i == 0 else GREEN)
    b.box(cx, T + 20, cz, cx, T + 23, cz, IRON)
    F = S[0]
    F.door(wide // 2 - 4, 1), F.door(wide // 2 - 3, 1, hinge="right")
    for x in range(4, wide - 8, 10):
        chimney(b, x, 4, T + 7, T + 12, 4, 2)
    return b


def works(teeth, floors, deep=22):
    """Pillars, tall iron windows and a sawtooth roof, each tooth with its stack."""
    b, T, W = B(), 4 * floors, 9 * teeth + 1
    b.box(-1, -1, -1, W, -1, deep, FOOT)
    S = shell(b, 0, W - 1, 0, deep - 1, 0, T, corner=FOOT)
    for s in S:
        step = 9 if s.way in ("south", "north") else 7
        for u in range(0, s.n, step):
            s.box(u, u, 0, T, 1, 1, FOOT), s.box(u, u, 0, 2, 2, 2, FOOT)
            s.p(u, 3, 2, st("stone_brick", "in"))
        for u in range(0, s.n - step, step):
            m = u + step // 2
            wide = 2 if step == 9 else 1
            s.box(m - wide, m + wide + (step == 9), 1, T - 2, 0, 0, GLASS)
            for q in range(4, T - 2, 4):
                s.box(m - wide, m + wide + (step == 9), q, q, 0, 0, "polished_deepslate")
            s.box(m - wide, m + wide + (step == 9), T - 2, T - 2, 0, 0, STAIN)
            s.box(m - wide - 1, m + wide + 1 + (step == 9), T - 1, T - 1, 1, 1, sl(TRIM))
        s.box(0, s.n - 1, T, T, 1, 1, TRIM)
    for t in range(teeth):
        x = 9 * t
        for i in range(9):  # steep glass one way, a slate slope the other
            top = T + 1 + (8 - i) * 2 // 3
            b.box(x + i, T + 1, 0, x + i, top, deep - 1, WALL)
            b.box(x + i, top + 1, -1, x + i, top + 1, deep, sl(SLATE_) if (8 - i) * 2 % 3 else SLATE)
        chimney(b, x + 1, 3, T + 1, T + 18, 3, 3, False)
        b.box(x, T + 16, 2, x + 4, T + 16, 6, sl("brick", "top"))
    S[0].door(4, 1), S[0].door(5, 1, hinge="right")
    return b


def tower(floors, w=13):
    """A clock tower: a wide foot, a plain shaft with corner posts, a clock room and a spire."""
    b, T, c = B(), 4 * floors, w // 2
    b.box(-3, -1, -3, w + 2, -1, w + 2, FOOT)
    shell(b, -2, w + 1, -2, w + 1, 0, 4, TRIM, FOOT)
    S = shell(b, 0, w - 1, 0, w - 1, 0, T)
    for s in S:
        for u in (0, w - 1):
            s.box(u, u, 5, T, 1, 1, QUOIN)
        for q in range(4, T - 8, 4):
            for u in (c - 2, c, c + 2):
                s.window(u, q)
            if q % 16 == 0:
                s.box(-1, w, q, q, 1, 1, TRIM), s.box(-1, w, q + 1, q + 1, 2, 2, IRON)
                s.box(-1, w, q, q, 2, 2, sl(TRIM, "top"))
        s.box(-1, w, T - 8, T - 8, 1, 1, TRIM), s.box(-1, w, T, T, 1, 1, TRIM)
        for y in range(9):  # the clock
            for u in range(-4, 5):
                if u * u + (y - 4) ** 2 <= 18:
                    s.p(c + u, T - 8 + y, 1, TRIM if u * u + (y - 4) ** 2 <= 10 else "polished_deepslate")
        s.box(c, c, T - 4, T - 2, 2, 2, "iron_bars"), s.box(c, c + 1, T - 4, T - 4, 2, 2, "iron_bars")
        for i in range(5):
            s.box(c - 4 + i, c + 4 - i, T + 1 + i, T + 1 + i, 0, 1, WALL)
            s.p(c - 5 + i, T + 1 + i, 1, st(SLATE_, "right")), s.p(c + 5 - i, T + 1 + i, 1, st(SLATE_, "left"))
    for i in range(20):
        j = i // 3
        if j <= c:
            b.box(j, T + 1 + i, j, w - 1 - j, T + 1 + i, w - 1 - j, GREEN)
    for x in (0, w - 1):
        for z in (0, w - 1):
            b.box(x, T, z, x, T + 5, z, QUOIN), b.box(x, T + 6, z, x, T + 8, z, SLATE_ + "_wall")
    b.box(c, T + 21, c, c, T + 25, c, IRON)
    s = Side(b, "south", w + 1, -2, w + 1)
    s.box(c + 1, c + 3, 1, 3, 0, 0, None), s.box(c + 1, c + 3, 1, 3, -2, -2, TRIM)
    s.door(c + 2, 1, -2)
    return b


def glass(ribs, floors, r=9):
    """A long glass vault with a taller domed middle."""
    b, up, W = B(), 4 * floors, 4 * ribs + 1
    dark = "polished_deepslate"
    b.box(-1, -1, -1, W, -1, 2 * r + 1, FOOT)

    def vault(x0, x1, z0, z1, y0, rr, base):
        m = (z0 + z1) / 2
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                h = int(round((max(0, rr * rr - (z - m) ** 2)) ** 0.5))
                for y in range(base, y0 + h + 1):
                    edge = z in (z0, z1) or x in (x0, x1) or y == y0 + h
                    nh = int(round((max(0, rr * rr - (abs(z - m) + 1) ** 2)) ** 0.5))
                    if edge or y > y0 + nh:
                        rib = (x - x0) % 4 == 0 and (z in (z0, z1) or x not in (x0, x1) or (z - z0) % 3 == 0)
                        b.p(x, y, z, dark if rib or y in (base, y0) else "white_stained_glass")
                    else:
                        b.p(x, y, z, None)

    vault(0, W - 1, 0, 2 * r, up, r, 0)
    m = W // 2
    R = r + 2
    for x in range(-R, R + 1):
        for z in range(-R, R + 1):
            d = (x * x + z * z) ** 0.5
            for y in range(0, up + 4 + R + 1):
                e = d if y <= up + 4 else (d * d + (y - up - 4) ** 2) ** 0.5
                if e <= R + 0.4:
                    e2 = e > R - 0.7
                    rib = x == 0 or z == 0 or abs(abs(x) - abs(z)) < 1 or y in (0, up + 4)
                    b.p(m + x, y, r + z, (dark if rib else "white_stained_glass") if e2 else None)
    b.box(m - 2, up + 4 + R, r - 2, m + 2, up + 7 + R, r + 2, "white_stained_glass")
    b.box(m - 2, up + 8 + R, r - 2, m + 2, up + 8 + R, r + 2, WALL)
    b.box(m, up + 9 + R, r, m, up + 11 + R, r, IRON)
    return b


def porch(wide, floors, deep=18):
    """A house with a porch all round, a gable to the front and one pointed corner tower."""
    b, T = B(), 4 * floors
    b.box(-4, -1, -4, wide + 3, -1, deep + 3, FOOT)
    b.box(-4, 0, -4, wide + 3, 0, deep + 3, "spruce_planks")
    S = shell(b, 0, wide - 1, 0, deep - 1, 0, T)
    for s in S:
        for u in range(3, s.n - 2, 4):
            for q in range(0, T, 4):
                s.window(u, q) if q % 8 == 0 else s.hooded(u, q)
        s.box(-1, s.n, T, T, 1, 1, sl(TRIM, "top"))
        for q in range(4, T, 4):
            s.box(0, s.n - 1, q, q, 0, 0, TRIM)
    for i in range(3):
        ring(b, -4 + i, wide + 3 - i, -4 + i, deep + 3 - i, 4 + i // 2, sl(SLATE_, "top" if i % 2 else "bottom"))
    for s in sides(b, -4, wide + 3, -4, deep + 3):
        for u in range(0, s.n, 5):
            s.box(u, u, 1, 3, 0, 0, "polished_calcite_wall")
        for u in range(s.n):
            if u % 5:
                s.p(u, 1, 0, "birch_fence"), s.p(u, 3, 0, "birch_fence")
    S[0].door(wide // 2, 1)
    s = sides(b, -4, wide + 3, -4, deep + 3)[0]
    s.box(wide // 2 + 3, wide // 2 + 5, 1, 1, 0, 0, None)
    s.box(wide // 2 + 3, wide // 2 + 5, 0, 0, 1, 1, st("spruce", "in"))
    # the main roof runs front to back, steep, over the whole house
    m = wide // 2
    for i in range(m + 2):
        y = T + 1 + i
        for z in range(-1, deep + 1):
            b.p(-1 + i, y, z, st(SLATE_, "east")), b.p(wide - i, y, z, st(SLATE_, "west"))
        for z in (0, deep - 1):
            b.box(i, y, z, wide - 1 - i, y, z, WALL) if i <= m else 0
        for z in (-1, deep):
            b.p(-1 + i, y, z, st(TRIM, "east")), b.p(wide - i, y, z, st(TRIM, "west"))
    S[0].window(m - 1, T + 2, 3), S[0].window(m + 1, T + 2, 3)
    cx, cz = wide - 1, deep - 1
    for y in range(1, T + 5):
        for x in range(-3, 4):
            for z in range(-3, 4):
                if abs(x) + abs(z) <= 4:
                    e = max(abs(x), abs(z)) == 3 or abs(x) + abs(z) == 4
                    b.p(cx + x, y, cz + z, (TRIM if y % 4 == 0 else GLASS if 0 in (x, z) else WALL) if e else None)
    for i in range(14):
        r = 4 - i // 3
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if abs(x) + abs(z) <= r + r // 2:
                    b.p(cx + x, T + 5 + i, cz + z, SLATE)
    b.box(cx, T + 19, cz, cx, T + 21, cz, IRON)
    chimney(b, 4, 4, T + 1, T + wide // 2 + 5, 3, 2)
    return b


for name, small, large in (
    ("vt", terrace(3, 2), terrace(5, 5, 22)),
    ("vb", block(26, 5), block(38, 14, 34)),
    ("vw", works(2, 2, 22), works(4, 5, 36)),
    ("vc", tower(6), tower(24, 17)),
    ("vg", glass(6, 1, 8), glass(10, 2, 12)),
    ("vp", porch(17, 2, 17), porch(25, 4, 25)),
):
    save(small, name + "1"), save(large, name + "2")
