"""The little buildings for small files: a round pavilion, a shop under a sunrise, two slim houses, a zigzag row
and a house of terraces."""

from dkit import *  # noqa: F403
from vkit import disc  # noqa: E402

GEM = "cyan_stained_glass"  # whole blocks of the file's glass
BODY = 6  # the front wall of the slim ones, with two more rows for what stands before it


def side_windows(b, x0, x1, spots, back, q, h=3, floor=PANEL):
    """The same slim windows in both side walls, and in the back wall, of one floor."""
    for z in spots:
        for x in (x0, x1):
            for y in range(q + 4 - h, q + 4):
                b.p(x, y, z, STAIN if y == q + 3 else GLASS)
            b.p(x, q, z, floor) if q else None
    for x in back:
        for y in range(q + 4 - h, q + 4):
            b.p(x, y, 0, STAIN if y == q + 3 else GLASS)


def jewel(b, x, y, z):
    b.p(x, y, z, GOLD), b.p(x, y + 1, z, CRYSTAL), b.p(x, y + 2, z, SHARD)


def pavilion():
    """A round booth under a thin brim, with a lit glass drum and a jewel on top."""
    b, m = B(), 4
    round_ = lambda r: {(m + x, m + z) for x, z, _ in disc(r)}  # noqa: E731
    wall = rim(round_(3))
    put(b, round_(3), -1, 0, FOOT), put(b, wall, 1, 3, WALL)
    for x, z in wall:
        if m in (x, z) or abs(x - m) != abs(z - m):
            b.p(x, 2, z, "glass"), b.p(x, 3, z, "glass")
    put(b, round_(4), 4, 4, sl(TIP)), put(b, round_(3), 4, 4, WALL), put(b, round_(2), 5, 7, WALL)
    for x, z in rim(round_(2)):
        if abs(x - m) != abs(z - m):
            b.p(x, 5, z, GEM), b.p(x, 6, z, GEM)
    put(b, round_(1), 5, 6, LAMP)  # right behind the glass, so the whole drum shines like a lantern
    put(b, round_(2), 7, 7, TRIM), put(b, round_(1), 8, 8, TIP), jewel(b, m, 8, m)
    F = Side(b, "south", 7, 0, 8)
    for u in (3, 5):
        F.box(u, u, 1, 3, 0, 0, TRIM), F.p(u, 3, 1, "lantern[hanging=true]")
    F.p(m, 3, 0, STAIN), F.door(m, 1), F.p(m, 0, 1, st(FOOT, "in")), F.p(m, 4, 1, GOLD)
    return b


def sunrise(s, m, y):
    """Half a sun: gold rays with lit glass between them, inside a stepped arch."""
    for i in range(-3, 4):
        for j in range(4):
            r = (i * i + j * j) ** 0.5
            if r > 3.4:
                continue
            # Rays that spread: a straight one up the middle makes a cross.
            ray = (abs(i), j) in {(0, 0), (1, 0), (0, 1), (2, 1), (1, 2)}
            s.p(m + i, y + j, 0, WALL if r > 2.5 else GOLD if ray else GEM)
            s.p(m + i, y + j, -1, WALL if r > 2.5 else LAMP)
    for i, j in ((3, 2), (2, 3), (1, 4)):
        for u in (m - i, m + i):
            s.p(u, y + j, 0, sl(TIP))
    s.p(m, y + 4, 0, GOLD)


def sun_shop():
    """A shop with a sun rising over its door, under a round copper roof."""
    b, W, D, m, T = B(), 13, 7, 6, 8
    plan = {(x, z) for x in range(W) for z in range(D)}
    edge = rim(plan)
    put(b, plan, -1, 0, FOOT), put(b, edge, 1, T, WALL)
    for y in (4, 8):
        put(b, plan, y, y, FLOOR), put(b, edge, y, y, TRIM)
    F, core = Side(b, "south", D - 1, 0, W - 1), Side(b, "south", D, 0, W - 1)
    core.box(3, 9, 0, 0, 0, 0, FOOT), core.box(3, 9, 1, T, 0, 0, WALL), core.box(4, 8, 1, 7, -1, -1, None)
    for q in (0, 4):
        side_windows(b, 0, W - 1, (2, 4), (3, 6, 9), q, 2, TRIM)
        for u in (1, 11):
            F.box(u, u, q + 2, q + 2, 0, 0, GLASS), F.p(u, q + 3, 0, STAIN), F.p(u, q + 3, -1, LAMP)
    core.box(4, 8, 2, 2, 0, 0, GLASS), core.box(4, 8, 3, 3, 0, 0, STAIN), core.box(4, 8, 3, 3, -1, -1, LAMP)
    core.box(m - 1, m + 1, 1, 3, 0, 0, TRIM), core.p(m, 3, 0, STAIN), core.door(m, 1), core.p(m, 0, 1, st(FOOT, "in"))
    core.box(4, 8, 6, 6, 0, 0, GLASS), core.box(4, 8, 7, 7, 0, 0, STAIN), core.box(4, 8, 7, 7, -1, -1, LAMP)
    for y in (4, 8):
        core.box(3, 9, y, y, 0, 0, TRIM), core.box(4, 8, y, y, 1, 1, sl(TRIM, "top"))
    core.p(m, 4, 1, GOLD)
    put(b, plan, T + 1, T + 1, sl(ROOF)), put(b, edge, T + 1, T + 1, sl(TIP))
    for j, half in enumerate((3, 3, 2, 1)):  # the roof behind the sun has its outline
        b.box(m - half, T + 1 + j, 0, m + half, T + 1 + j, D - 1, TIP), b.box(m - half, T + 1 + j, 0, m + half, T + 1 + j, 0, WALL)
    for half, y in ((3, T + 3), (2, T + 4), (1, T + 5)):
        for x in (m - half, m + half):
            b.box(x, y, 0, x, y, D - 1, sl(TIP))
    b.box(m, T + 5, 0, m, T + 5, D - 1, sl(TIP))
    sunrise(core, m, T + 1)
    return b


def bow_house(floors):
    """A slim house with one round bay of glass from the door to over the roof."""
    b, T, W, m = B(), 4 * floors, 13, 6
    plan = {(x, z) for x in range(W) for z in range(BODY + 1)}
    hollow(b, plan, 0, T), deck(b, plan, T)
    F = Side(b, "south", BODY, 0, W - 1)
    for q in range(0, T, 4):
        side_windows(b, 0, W - 1, (2, 4), (1, 5, 7, 11), q)
        for u in (1, 11):
            strip(F, u, max(q, 1), q + 3)
    for q in range(4, T, 4):
        F.box(m - 1, m + 1, q, q + 3, -1, 1, None)
        F.box(m - 1, m + 1, q, q, 0, 2, TRIM if q % 8 else WALL)
        F.box(m - 1, m + 1, q + 1, q + 3, 2, 2, "glass"), F.box(m - 1, m + 1, q + 3, q + 3, 1, 1, LAMP)
    for u in (m - 2, m + 2):
        F.box(u, u, 0, 0, 1, 1, FOOT), F.box(u, u, 1, T + 3, 1, 1, TRIM), F.p(u, T + 4, 1, sl(TIP))
        F.box(u, u, T + 1, T + 3, -2, 0, WALL), F.box(u, u, T + 4, T + 4, -2, 0, sl(TIP))
    F.box(m - 1, m + 1, T, T, 0, 2, TRIM), F.box(m - 1, m + 1, T + 1, T + 4, -2, 2, WALL)
    F.box(m - 1, m + 1, T + 1, T + 3, 2, 2, "glass"), F.box(m - 1, m + 1, T + 1, T + 3, 1, 1, LAMP)
    F.box(m - 1, m + 1, T + 5, T + 5, -2, 2, sl(TIP))
    F.box(m, m, T + 5, T + 5, 0, 2, TRIM), F.p(m, T + 6, 2, GOLD), F.box(m, m, T + 6, T + 6, 0, 1, sl(TIP))
    F.box(m - 1, m + 1, 1, 3, 0, 0, TRIM), F.p(m, 3, 0, STAIN), F.p(m, 3, -1, LAMP), F.door(m, 1)
    F.box(m - 1, m + 1, 0, 0, 1, 1, FOOT), F.box(m - 1, m + 1, 0, 0, 2, 2, st(FOOT, "in"))
    F.p(m, 4, 2, GOLD), lamps(F, (m - 1, m + 1), 3, 2)
    return b


def balcony_house(floors):
    """A plain stair tower with one tall slim window, and long balconies that run out of it and round the corner."""
    b, T, W = B(), 4 * floors, 12
    flat = {(x, z) for x in range(5, W - 1) for z in range(BODY + 1)} - {(W - 2, BODY)}
    tower = {(x, z) for x in range(5) for z in range(BODY + 2)}
    hollow(b, flat | tower, 0, T), deck(b, flat | tower, T)
    out = {(x, z) for x in range(5, W) for z in range(4, BODY + 3)} - {(W - 1, BODY + 2), (W - 1, 4)} - flat
    edge = {(x, z) for x, z in out if z == BODY + 2 or x == W - 1 or (x, z) == (W - 2, BODY + 1)}
    F = Side(b, "south", BODY, 0, W - 1)
    for q in range(0, T, 4):
        side_windows(b, 0, W - 2, (2,), (2, 6, 8), q)
        for u in (5, 6, 8, 9):
            window(F, u, q, 1)
        for y in (q + 1, q + 2, q + 3):
            b.p(W - 2, y, 4, "glass"), b.p(W - 2, y, 5, "glass")
        b.p(W - 3, q + 3, 5, None)
        if q:
            put(b, out, q, q, TRIM), put(b, edge, q + 1, q + 1, WALL if q % 8 else RAIL)
    put(b, out, T, T, sl(TRIM, "top"))
    for u0, u1, up in ((5, 9, 1), (6, 8, 2), (7, 7, 3)):  # a stepped crest, so the flat side has a top of its era too
        F.box(u0, u1, T + up, T + up, -1, 0, WALL), F.box(u0, u1, T + up + 1, T + up + 1, -1, 0, sl(TIP))
    F.box(6, 8, T + 1, T + 1, 0, 0, TRIM), F.p(7, T + 2, 0, GOLD)
    S = Side(b, "south", BODY + 1, 0, 4)
    for q in range(4, T, 4):
        S.box(2, 2, q + 1, q + 3, 0, 0, STAIN), S.box(2, 2, q + 1, q + 3, -1, -1, LAMP)
    top = {(x, z) for x, z in tower if z > 2}
    put(b, top, T + 1, T + 6, WALL), put(b, rim(tower), T, T, WALL)
    for y in (T + 2, T + 4):
        put(b, rim(top), y, y, TRIM)
    put(b, top, T + 7, T + 7, sl(TIP))
    b.box(1, T + 7, 4, 3, T + 7, 6, WALL), b.box(1, T + 8, 4, 3, T + 8, 6, sl(TIP)), b.p(2, T + 8, 5, GOLD)
    b.box(2, T + 9, 5, 2, T + 11, 5, "lightning_rod[facing=up]")
    S.box(1, 3, 1, 3, 0, 0, TRIM), S.p(2, 3, 0, STAIN), S.p(2, 3, -1, LAMP), S.door(2, 1), S.p(2, 0, 1, st(FOOT, "in"))
    S.box(1, 3, 4, 4, 1, 1, TRIM), S.p(2, 4, 1, GOLD), lamps(S, (1, 3), 3, 1)
    return b


def zigzag(s, T):
    """A copper line that climbs to a peak over every bay, with a lit gem of the file's glass under each peak."""
    for u in range(s.n):
        up = 4 - abs(u % 4 - 2)
        s.box(u, u, T + 1, T + up - 1, 0, 0, WALL), s.p(u, T + up, 0, TIP)
        if u % 4:
            s.box(u, u, T + 1, T + up - 1, -1, -1, WALL), s.p(u, T + up, -1, TIP)
            s.box(u, u, T + 2, T + up - 1, 0, 0, GEM), s.box(u, u, T + 2, T + up - 1, -1, -1, LAMP)
            s.box(u, u, T + 1, T + up - 1, -2, -2, WALL)
        s.p(u, T + 1, 0, GOLD if u % 4 == 2 else TRIM)


def zigzag_house():
    """Rows of bays between piers on every side, under one zigzag of copper and lit glass that runs all round."""
    b, W, D, T = B(), 21, 9, 12
    plan = {(x, z) for x in range(1, W + 1) for z in range(1, D + 1)}
    put(b, plan, -1, 0, FOOT), put(b, rim(plan), 1, T, WALL)
    for y in (4, 8, 12):
        put(b, plan - rim(plan), y, y, FLOOR)
    put(b, plan, T + 1, T + 1, sl(ROOF))
    walls = sides(b, 1, W, 1, D)
    F = next(s for s in walls if s.way == "south")
    for s in walls:
        for u in range(2, s.n, 4):
            for q in (0, 4, 8):
                if s is F:
                    window(s, u - 1, q), s.box(u - 1, u + 1, q + 4, q + 4, 0, 0, PANEL)
                    s.box(u - 1, u + 1, q + 4, q + 4, 1, 1, sl(TRIM, "top"))
                else:
                    window(s, u, q, 1), s.box(u - 1, u + 1, q + 4, q + 4, 0, 0, TRIM)
                s.p(u, q + 4, 0, GOLD)
        zigzag(s, T)
        for u in range(0, s.n, 4):
            s.box(u, u, 1, T + 1, 1, 1, WALL), s.p(u, 0, 1, FOOT), s.p(u, T + 2, 1, sl(TIP))
    F.box(5, 7, 1, 3, 0, 0, TRIM), F.p(6, 3, 0, STAIN), F.door(6, 1), F.p(6, 0, 1, st(FOOT, "in"))
    F.box(5, 7, 4, 4, 1, 1, TRIM), F.p(6, 4, 1, GOLD), lamps(F, (5, 7), 3, 1)
    return b


def terrace_house(floors):
    """Three parts side by side, each a floor lower than the last, with plants along the edge of every terrace."""
    b, T, W, D = B(), 4 * floors, 17, 13
    left, mid = ({(x, z) for x in range(a, c) for z in range(D - 2)} for a, c in ((0, 7), (7, 11)))
    right = {(x, z) for x in range(11, W) for z in range(D - 1)}
    levels = ((left | mid | right, 0, T - 8), (left | mid, T - 8, T - 4), (left, T - 4, T))
    for plan, y0, y1 in levels:
        hollow(b, plan, y0, y1), put(b, rim(plan), y0, y0, WALL) if y0 else None
    for part, y in ((right, T - 8), (mid, T - 4), (left, T)):
        deck(b, part, y)
    for plan, y0, y1 in levels:
        for x, z in rim(plan):
            for way, (i, j) in zip(("e", "w", "s", "n"), NEAR):
                u = x if way in "sn" else z
                if (x + i, z + j) in plan or u % 2 == 0 or way == "w" and x or (x, z) in {(6, 1)}:
                    continue
                for y in range(y0 + 1, y1):
                    b.p(x, y, z, PANEL if y % 4 == 0 else STAIN if y % 4 == 3 else GLASS)
            if x % 2 == 0 and (x, z + 1) not in plan:
                b.box(x, 1, z + 1, x, y1 + 1, z + 1, WALL), b.p(x, 0, z + 1, FOOT), b.p(x, y1 + 2, z + 1, sl(TIP))
    for x in (7, 9, 11, 13, 15):  # clipped plants between the piers
        z, y = (D - 3, T - 4) if x < 11 else (D - 2, T - 8)
        b.p(x, y + 2, z, LEAF)
    b.box(1, T + 1, 2, 5, T + 3, 8, WALL), b.box(1, T + 4, 2, 5, T + 4, 8, sl(TIP))
    b.box(2, T + 4, 3, 4, T + 4, 7, TRIM), b.box(2, T + 5, 3, 4, T + 5, 7, sl(TIP)), jewel(b, 3, T + 5, 6)
    F = Side(b, "south", D - 3, 0, W - 1)
    F.box(1, 5, 1, 4, 1, 1, None), F.box(1, 5, 1, 4, 0, 0, TRIM), F.box(2, 4, 1, 2, 0, 0, "glass")
    F.box(2, 4, 3, 3, 0, 0, STAIN), F.door(3, 1), F.box(2, 4, 0, 0, 1, 1, FOOT), F.box(2, 4, 0, 0, 2, 2, st(FOOT, "in"))
    F.box(1, 5, 4, 4, 1, 2, TRIM), F.box(1, 5, 5, 5, 2, 2, sl(TIP)), F.p(3, 4, 2, GOLD), lamps(F, (1, 5), 3, 2)
    return b


FLOOR_BY_FLOOR = [(6, 9), (10, 13)]
SMALL = {
    "pavilion": (pavilion(), [], [], [], [0], 1),
    "sun_shop": (sun_shop(), [(1, 2), (10, 11)], [(2, 3)], [(5, 8)], [0, 5], 3),
    "bow_house": (bow_house(4), [(1, 2), (10, 11)], [(2, 3)], FLOOR_BY_FLOOR, [0, 4, 8, 12], None),
    "balcony_house": (balcony_house(4), [(7, 9)], [(1, 2)], FLOOR_BY_FLOOR, [0, 4, 8, 12], None),
    "zigzag_house": (zigzag_house(), [(9, 12), (13, 16)], [(3, 6)], [(5, 8), (9, 12)], [0, 5, 9], 6),
    "terrace_house": (terrace_house(6), [(8, 9), (12, 13)], [(4, 5)], FLOOR_BY_FLOOR, [0, 4, 8, 12, 16, 20], 8),
}
