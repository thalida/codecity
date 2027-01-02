"""The middle ones: two wings with a tall glass hall between them, and a house with round corners."""

from little import front_door
from tkit import *  # noqa: F403


def gallery(n):
    """Two wings behind steel, and between them a hall of glass as high as the house, with a round roof."""
    b, W, D, T = B(), 20, 13, 4 * n
    F = D - 2
    b.box(0, 0, 0, W - 1, 0, F, FOOT)
    for a in (0, W - 7):
        c = a + 6
        for f in range(n):
            q = 4 * f
            b.box(a, q, 0, c, q, F - 1, WALL if f else FOOT), b.box(a, q + 1, 0, c, q + 3, F - 1, GLASS)
            b.box(a + 1, q + 1, 1, c - 1, q + 3, F - 2, None), b.box(a + 1, q, 1, c - 1, q, F - 2, FLOOR)
            if f % 2 == 0:
                b.box(a, q + 1, 0, c, q + 1, 0, WALL), b.box(a, q + 1, F - 1, c, q + 1, F - 1, WALL)
            else:
                b.box(a, q + 3, F, c, q + 3, F, td("iron", "south", "top", "true"))
        b.box(a, T, 0, c, T, F, BEAM), ring(b, a, c, 0, F, T, FRAME), ring(b, a, c, 0, F, T + 1, RAIL)
        for x in range(a, c + 1, 3):
            for z in (0, F):
                b.box(x, 0, z, x, T + 1, z, FRAME)
        for z in range(2, F, 3):
            x = a or 0
            b.box(0 if a == 0 else W - 1, 0, z, 0 if a == 0 else W - 1, T + 1, z, FRAME)
    # the hall
    a, c = 7, 12
    b.box(a, 0, 0, c, 0, F, FOOT)
    arch = [(a, y) for y in range(1, T + 3)] + [(a + 1, T + 3)]
    for z in range(0, F):
        edge = z == F - 1
        for x, y in arch:
            for i in (x, W - 1 - x):
                if y > T or z in (0, F - 1):
                    b.p(i, y, z, WALL if edge else FRAME if z % 3 == 2 else GLASS)
        for x in (a + 2, a + 3):
            b.p(x, T + 4, z, WALL if edge else FRAME if z % 3 == 2 else GLASS)
    for z in (0, F - 2):
        b.box(a + 1, 1, z, c - 1, T + 2, z, GLASS), b.box(a + 2, T + 3, z, c - 2, T + 3, z, GLASS)
        for q in range(4, T + 1, 4):
            b.box(a + 1, q, z, c - 1, q, z, FRAME)
    S = Side(b, "south", F - 2, 0, W - 1)
    front_door(S, 9), S.box(8, 11, 3, 3, 1, 3, WALL), S.box(9, 10, 3, 3, 2, 2, LAMP)
    unit(b, 1, 2, T + 1), funnel(b, W - 3, 7, T + 1, 3), mast(b, W - 5, 1, T + 1, 6)
    return b


def disc_of(x0, x1, z0, z1, r):
    """A block of ground with round corners."""
    out = set()
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            i, j = max(x0 + r - x, x - x1 + r, 0), max(z0 + r - z, z - z1 + r, 0)
            if i * i + j * j <= (r + 0.35) ** 2:
                out.add((x, z))
    return out


def rim(spots):
    return {(x, z) for x, z in spots if any((x + i, z + j) not in spots for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))}


def rounded(n):
    """Round corners, and a white ring round every floor that stands clear of the glass on thin rods."""
    b, W, D, T = B(), 20, 13, 4 * n
    plate, room = disc_of(0, W - 1, 0, D - 1, 4), disc_of(1, W - 2, 1, D - 2, 3)
    wall = rim(room)
    for x, z in room:
        b.p(x, 0, z, FOOT)
        for f in range(n):
            q = 4 * f
            for y in range(1, 4):
                (x, z) in wall and b.p(x, q + y, z, WALL if y == 1 and f else GLASS)
            q and b.p(x, q, z, FLOOR)
        b.p(x, T, z, BEAM)
    for x, z in rim(plate):
        for f in range(1, n + 1):
            b.p(x, 4 * f, z, FRAME)
            if f % 2 == 0 and f < n:
                b.p(x, 4 * f + 1, z, RAIL)
        b.p(x, T + 1, z, WALL)
    for x, z in plate - room - rim(plate):
        for f in range(1, n + 1):
            b.p(x, 4 * f, z, FRAME)
    rods = [(x, z) for x in (4, 7, 12, 15) for z in (0, D - 1)] + [(x, z) for z in (4, 8) for x in (0, W - 1)]
    for x, z in rods:
        for y in range(T):
            y % 4 and b.p(x, y, z, RAIL)
        b.p(x, 0, z, FOOT)
    b.box(8, T + 1, 1, 11, T + 4, 4, WALL), b.box(9, T + 1, 2, 10, T + 4, 3, None), b.box(8, T + 5, 1, 11, T + 5, 4, sl(BEAM))
    for s in sides(b, 8, 11, 1, 4):  # the room for machines, at the back
        s.box(1, 2, T + 2, T + 3, 0, 0, DARK)
    mast(b, 9, 2, T + 5, 6), unit(b, 5, 9, T + 1, d=2), funnel(b, 12, 9, T + 1, 3), funnel(b, 14, 9, T + 1, 2)
    S = Side(b, "south", D - 2, 0, W - 1)
    front_door(S, 9), S.box(8, 11, 3, 3, 1, 1, WALL), S.box(9, 10, 3, 3, 1, 1, LAMP), S.box(8, 11, 0, 0, 1, 1, FOOT)
    return b
