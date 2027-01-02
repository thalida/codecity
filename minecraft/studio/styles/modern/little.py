"""The smallest ones: a capsule in steel hoops, a workshop under slanted roofs, and two slim houses. They stand low,
with their floor in the ground, so the way in needs no steps."""

from tkit import *  # noqa: F403


def front_door(s, m, q=0, wide=2):
    """Steel doors with a frame, a pane over them and a button on each side."""
    a, c = m - 1, m + wide
    s.box(a, c, q + 1, q + 3, 0, 0, FRAME), s.box(m, c - 1, q + 3, q + 3, 0, 0, STAIN)
    s.door(m, q + 1, 0, "iron_door"), wide > 1 and s.door(m + 1, q + 1, 0, "iron_door", "right")
    s.p(c, q + 2, 1, "stone_button[face=wall,facing=out]"), s.p(c, q + 2, -1, "stone_button[face=wall,facing=in]")


def capsule():
    """One round room held up in steel hoops, its nose all glass."""
    b, D = B(), 9
    b.box(1, 0, 0, 7, 0, D - 2, FOOT), b.box(3, 0, D - 1, 5, 0, D - 1, FOOT)
    for z in range(D - 1):
        end = z in (0, D - 2)
        for x, y in [(x, y) for x in range(1, 8) for y in range(1, 7)]:
            edge = x in (1, 7) or y in (1, 6)
            if not (x in (1, 7) and y in (1, 6)) and (edge or end):
                b.p(x, y, z, WALL if edge or z == 0 else GLASS)
        if z % 3 == 2:  # a hoop, standing on the ground
            for x in (0, 8):
                b.box(x, 0, z, x, 5, z, FRAME)
            for x, y in ((1, 1), (7, 1), (1, 6), (7, 6)):
                b.p(x, y, z, FRAME)
            b.box(2, 7, z, 6, 7, z, FRAME)
        elif z not in (0, D - 2):
            for x in (1, 7):
                b.box(x, 3, z, x, 4, z, GLASS)
            b.box(3, 6, z, 5, 6, z, GLASS)
    b.box(3, 3, 0, 5, 4, 0, GLASS)
    front_door(Side(b, "south", D - 2, 0, 8), 4, 1, 1)
    b.box(3, 1, D - 1, 5, 1, D - 1, st(FOOT, "north"))
    b.box(3, 7, 5, 5, 7, 5, LAMP), b.p(4, 8, 2, CRYSTAL), b.p(4, 9, 2, LAMP), b.box(4, 10, 2, 4, 12, 2, RAIL)
    return b


def workshop(n):
    """Every bay has a roof of its own that climbs to a wall of glass, so the front ends in teeth."""
    b, W, D, T, F = B(), 15, 9, 4 * n, 7
    b.box(1, 0, 1, W - 2, 0, F, FOOT)
    for q in range(4, T + 1, 4):
        b.box(1, q, 1, W - 2, q, F - 1, FLOOR)
    for s in sides(b, 1, W - 2, 1, F - 1):
        for q in range(0, T, 4):
            s.box(0, s.n - 1, q + 1, q + 3, 0, 0, GLASS if s.way == "south" or q else WALL)
            s.box(0, s.n - 1, q + 4, q + 4, 0, 0, WALL)
    for s in (Side(b, "east", W - 2, 1, F - 1), Side(b, "west", 1, 1, F - 1)):
        for u in (1, 4):
            s.box(u, u + 1, 2, 3, 0, 0, GLASS) if u + 1 < s.n else None
    for x0 in range(1, W - 2, 6):
        for i in range(1, 7):  # half a block up for each one along
            y, x = T + (i + 1) // 2, x0 + i
            for z in range(D):
                b.p(x, y, z, sl(BEAM, "top" if i % 2 == 0 else "bottom"))
                if z in (1, F) and y > T + 1:
                    b.box(x, T + 1, z, x, y - 1, z, WALL)
        x = x0 + 6
        b.box(x, T + 1, 1, x, T + 2, F, GLASS), b.box(x, T + 3, 0, x, T + 3, D - 1, FRAME)
    for x in range(1, W, 6):
        for z in (1, 4, 7):
            if x in (1, W - 2) or z != 4:
                b.box(x, 0, z, x, T, z, FRAME)
    for z in (1, F):
        b.box(1, T, z, W - 2, T, z, FRAME)
    for x in range(7, W, 6):
        for z in (1, 4, 7):
            b.box(x, T + 1, z, x, T + 3, z, FRAME)
    for x, way, v in ((0, 1, WALL), (W - 1, -1, PANEL)):  # an air pipe up each side, bent in over the edge
        b.box(x, 0, 5, x, T + 1, 5, v), b.p(x + way, T + 1, 5, v) if way > 0 else None
        for y in range(0, T + 1, 4):
            b.p(x, y, 5, FRAME)
    b.box(W - 1, 1, 6, W - 1, 2, 6, PANEL), b.p(W - 1, 3, 6, sl(BEAM)), b.p(W - 1, 0, 6, FOOT)
    S = Side(b, "south", F - 1, 0, W - 1)
    front_door(S, 3)
    S.box(2, 6, 3, 3, 1, 2, WALL), S.box(3, 4, 3, 3, 2, 2, LAMP)
    S.box(8, 12, 1, 3, 0, 0, WALL), S.box(8, 12, 2, 2, 0, 0, DARK)
    return b


def lift_house(n):
    """A slim house beside a round glass lift that climbs past its roof."""
    b, T = B(), 4 * n
    for f in range(n):
        q = 4 * f
        b.box(0, q, 0, 8, q, 3, WALL if f else FOOT), b.box(0, q, 4, 6, q, 6, WALL if f else FOOT)
        b.box(0, q + 1, 0, 8, q + 3, 3, WALL), b.box(0, q + 1, 4, 6, q + 3, 6, WALL)
        for y, v in ((q, FLOOR), (q + 1, None), (q + 2, None), (q + 3, None)):
            b.box(1, y, 1, 7, y, 2, v), b.box(1, y, 3, 6, y, 5, v)
        b.box(1, q + 1, 6, 2, q + 3, 6, GLASS), b.box(0, q + 1, 1, 0, q + 3, 2, GLASS), b.box(0, q + 1, 4, 0, q + 3, 5, GLASS)
        b.box(8, q + 1, 1, 8, q + 3, 2, GLASS), b.box(2, q + 2, 0, 6, q + 3, 0, GLASS)
        if f:
            b.box(0, q, 7, 3, q, 7, sl(BEAM, "top"))
            if f % 2:
                b.box(0, q + 1, 7, 3, q + 1, 7, RAIL)
            else:
                b.box(1, q + 3, 7, 2, q + 3, 7, td("iron", "south", "top", "true"))
    for x, z in ((0, 0), (0, 3), (0, 6), (3, 6), (8, 0), (8, 3), (4, 0)):
        b.box(x, 0, z, x, T + 1, z, FRAME)
    b.box(0, T, 0, 8, T, 3, FRAME), b.box(0, T, 4, 6, T, 6, FRAME), b.box(1, T, 1, 7, T, 2, BEAM), b.box(1, T, 3, 4, T, 5, BEAM)
    for x, z in [(x, 0) for x in range(9)] + [(0, z) for z in range(7)] + [(8, z) for z in range(4)] + [(x, 6) for x in range(4)]:
        (x, T + 1, z) in b.d or b.p(x, T + 1, z, RAIL)
    unit(b, 1, 1, T + 1)
    top = T + 5
    for y in range(top + 1):
        for x in range(4, 9):
            for z in range(4, 9):
                i, j = abs(x - 6), abs(z - 6)
                if i + j < 4:
                    skin = FRAME if y in (*range(0, T + 1, 4), top) else GLASS if y < T else DARK if y in (T + 2, T + 3) else WALL
                    b.p(x, y, z, skin if 2 in (i, j) else BEAM if y in (0, top) else None)
    b.box(5, top + 1, 5, 7, top + 1, 7, WALL), b.p(6, top + 2, 6, CRYSTAL), b.p(6, top + 3, 6, LAMP), b.box(6, top + 4, 6, 6, top + 6, 6, RAIL)
    front_door(Side(b, "south", 6, 0, 8), 1)
    b.box(0, 3, 7, 3, 3, 8, WALL), b.box(1, 3, 7, 2, 3, 7, LAMP)
    return b


def stair_house(n):
    """Stairs climb its front from side to side behind a thick edge of color, up to a deck and a small top floor."""
    b, W, T = B(), 13, 4 * n
    top = T - 4  # where the deck is
    b.box(0, 0, 0, W - 1, 0, 6, FOOT)
    for q in range(0, top, 4):
        b.box(0, q, 0, W - 1, q, 6, PANEL if q else FOOT), b.box(0, q + 1, 0, W - 1, q + 3, 6, GLASS)
        b.box(1, q, 0, W - 2, q, 0, WALL if q else FOOT)
        b.box(1, q + 1, 1, W - 2, q + 3, 5, None), b.box(1, q, 1, W - 2, q, 5, FLOOR)
        for x in (0, W - 1):
            b.box(x, q + 1, 0, x, q + 3, 6, WALL), b.box(x, q + 2, 1, x, q + 3, 2, GLASS), b.box(x, q + 2, 4, x, q + 3, 5, GLASS)
        if q:
            b.box(8, q, 7, W - 2, q, 7, sl(BEAM, "top")), b.box(8, q + 1, 7, W - 2, q + 1, 7, RAIL)
            left = q % 8 == 0  # which end this flight starts from
            at = lambda i: i if left else 7 - i  # noqa: E731
            for i in range(3):  # its landing
                b.box(at(i), q, 7, at(i), q, 8, sl(BEAM, "top"))
                b.p(at(i), q, 8, WALL), b.p(at(i), q + 1, 8, WALL if i > 1 else RAIL)
            b.p(at(0), q + 1, 7, RAIL)
            for i in range(3):
                x = at(2 + i)
                b.p(x, q + 1 + i, 7, st(FLOOR, "east" if left else "west"))
                b.box(x, q + 1 + i, 8, x, q + 2 + i, 8, WALL)
            b.p(at(5), q + 3, 8, WALL)
            Side(b, "south", 6, 0, W - 1).door(at(1), q + 1, 0, "iron_door"), b.box(at(2), q + 1, 6, at(2), q + 3, 6, FRAME)
    for x in (0, 8, W - 1):
        for z in (0, 3, 6):
            if x != 8 or z != 3:
                b.box(x, 0, z, x, top + (x != 8), z, FRAME)
    b.box(0, top, 0, W - 1, top, 6, BEAM), b.box(0, top, 7, W - 1, top, 8, WALL)
    b.box(3, top, 7, 4, top, 7, "iron_trapdoor[facing=north,half=top,open=false]")  # the hatch the stairs come up through
    ring(b, 0, W - 1, 0, 8, top + 1, RAIL)
    glass_box(b, 1, W - 2, 1, 4, n - 1, n)
    b.box(0, T, 0, W - 1, T, 5, BEAM), ring(b, 0, W - 1, 0, 5, T, WALL)
    for x in (0, W - 1):
        b.box(x, top, 5, x, T, 5, FRAME)
    unit(b, 2, 1, T + 1), funnel(b, 6, 2, T + 1, 3)
    front_door(Side(b, "south", 6, 0, W - 1), 3)
    return b
