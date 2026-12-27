"""The low ones: a glass house on posts, a hall under a row of round roofs, and a hall hung from masts."""

from tkit import *  # noqa: F403


def glass_house(n):
    """A glass box in a steel frame, a thick colored edge round its roof; above one floor it stands on posts."""
    b, W, D, T = B(), 25, 19, 4 * n
    plinth(b, 0, W - 1, 0, D - 1)
    if n > 1:
        glass_box(b, 4, W - 5, 4, D - 5, 0, 1), glass_box(b, 2, W - 3, 2, D - 3, 1, n)
        b.box(1, 4, 1, W - 2, 4, D - 2, PANEL)
    else:
        glass_box(b, 2, W - 3, 2, D - 3, 0, 1)
    frame(b, W, D, 6, T)
    for s in sides(b, 2, W - 3, 2, D - 3):
        bars(s, (u for u in range(s.n) if (u + 2) % 3 == 0), 4 if n > 1 else 1, T - 1)
    b.box(0, T, 0, W - 1, T, D - 1, BEAM), ceiling(b, 2, W - 3, 2, D - 3, T)
    if n > 1:
        ceiling(b, 2, W - 3, 2, D - 3, 4)
    for y in (T, T + 1):
        ring(b, 0, W - 1, 0, D - 1, y, WALL)
        for x in (0, W - 1):  # pale behind the pipes, so they stand out from the edge
            b.box(x, y, D - 6, x, y, D - 2, PANEL)
    for x, z in posts(W, D, 6):
        b.box(x, T, z, x, T + 2, z, FRAME)
    unit(b, 8, 8, T + 1)  # in the bay that repeats, so a wide roof has more of them
    # the roof: a lantern of glass, one long pipe, a unit
    b.box(14, T + 1, 13, 22, T + 2, 16, WALL), b.box(15, T, 14, 21, T + 2, 15, None), b.box(15, T + 2, 14, 21, T + 2, 15, GLASS)
    duct(b, [(x, T + 1, 4) for x in range(4, W - 5)], lambda x, y, z: x % 6 == 0), unit(b, 1, 3, T + 1)
    machine_room(b, W - 7, 1, T + 1)
    funnel(b, 3, 14, T + 1, 5), funnel(b, 5, 14, T + 1, 4), funnel(b, 3, 16, T + 1, 3)
    risers(b, W - 1, -1, (14, 16), T), risers(b, 0, 1, (14, 16), T)
    F = Side(b, "south", D - 5 if n > 1 else D - 3, 0, W - 1)
    entrance(F, 14, 4 if n > 1 else 2)
    return b


def machine_room(b, x, z, y, w=6, d=5, h=5):
    """A tall room for machines on a roof: a steel frame, slotted walls, a line of color, a mast."""
    b.box(x, y, z, x + w - 1, y + h - 1, z + d - 1, WALL), b.box(x + 1, y, z + 1, x + w - 2, y + h - 1, z + d - 2, None)
    for s in sides(b, x, x + w - 1, z, z + d - 1):
        for u in (0, s.n - 1):
            s.box(u, u, y, y + h - 1, 0, 0, FRAME)
        s.box(1, s.n - 2, y + 1, y + h - 3, 0, 0, DARK), s.box(1, s.n - 2, y + 1, y + h - 3, 1, 1, td("iron", "out", "top", "true"))
    b.box(x, y + h, z, x + w - 1, y + h, z + d - 1, sl(BEAM)), b.p(x + 2, y + h, z + 2, FRAME), b.box(x + 2, y + h + 1, z + 2, x + 2, y + h + 5, z + 2, RAIL)


RISE = (0, 1, 2, 3, 3, 3, 2, 1)


def vaults(n):
    """A long hall under round roofs side by side, each on its own ribs, its ends all glass."""
    b, W, D, T = B(), 25, 25, 4 * n
    plinth(b, 0, W - 1, 0, D - 1)
    glass_box(b, 0, W - 1, 2, D - 3, 0, n)
    b.box(1, T, 3, W - 2, T, D - 4, None)
    for x in range(W):
        up = RISE[x % 8]
        for z in range(D):
            b.p(x, T + up, z, WALL if up and z % 6 else FRAME)
            if up and z in (2, D - 3):
                b.box(x, T, z, x, T + up - 1, z, GLASS)
        if up == 3 and x % 8 == 4:  # a strip of glass along each top lets the light in
            for z in range(1, D - 1):
                z % 6 and b.p(x, T + 3, z, GLASS)
    for x in range(0, W, 8):
        for z in (0, D - 1):
            b.box(x, 0, z, x, T, z, FRAME), b.p(x, T + 1, z, sl(BEAM))
        for z in range(0, D, 6):
            b.p(x, T + 1, z, FRAME)
    for s in (Side(b, "east", W - 1, 0, D - 1), Side(b, "west", 0, 0, D - 1)):
        for u in range(0, D, 6):
            s.box(u, u, 0, T, 0, 0, FRAME)
            s.box(u, u, 1, T - 1, 1, 1, RAIL) if 0 < u < D - 1 else None
    for s in (Side(b, "south", D - 3, 0, W - 1), Side(b, "north", 2, 0, W - 1)):
        for u in range(0, W, 8):
            s.box(u, u, 1, T, 0, 0, FRAME)
        bars(s, (u for u in range(W) if u % 8 in (2, 6)), 1, T - 1)
        for q in range(4, T, 4):
            s.box(0, W - 1, q, q, 1, 1, sl(BEAM, "top")), s.box(0, W - 1, q + 1, q + 1, 1, 1, RAIL)
    for x, z, h in ((8, 16, 5), (8, 19, 4), (24, 4, 5), (24, 2, 4)):  # air pipes out of the valleys
        funnel(b, x, z, T + 1, h)
    entrance(Side(b, "south", D - 3, 0, W - 1), 19, 2)
    return b


def mast_hall(n):
    """A hall with nothing holding its roof but rods, let down from tall masts in the file's color."""
    b, W, D, T = B(), 25, 21, 4 * n
    plinth(b, 0, W - 1, 0, D - 1)
    glass_box(b, 1, W - 2, 3, D - 4, 0, n)
    for s in sides(b, 1, W - 2, 3, D - 4):
        ends = s.way in ("east", "west")
        bars(s, (u for u in range(1, s.n) if u % (3 if ends else 4) == (0 if ends else 3)), 1, T - 1)
        for q in range(4, T, 4):
            s.box(-1, s.n, q, q, 1, 1, sl(WALL, "top"))
    b.box(0, T, 0, W - 1, T, D - 1, BEAM), ring(b, 0, W - 1, 0, D - 1, T, WALL)
    for x in range(4, W, 8):
        b.box(x, T + 1, 0, x, T + 1, D - 1, FRAME)
        for z, way in ((0, 1), (D - 1, -1)):
            b.box(x, 0, z, x, T + 6, z, WALL), b.p(x, T + 7, z, FRAME), b.p(x, 0, z, FOOT)
            for i in range(1, 6):  # one rod in over the roof, and one each way along its edge to where the next one lands
                b.box(x, T + 6 - i, z + way * i, x, T + 7 - i, z + way * i, FRAME)
                for k in (x - i, x + i) if i < 5 else ():
                    b.box(k, T + 1 if i == 4 else T + 6 - i, z, k, T + 7 - i, z, FRAME)  # the last lands on the roof
        for z in range(3, D - 3, 3):
            b.p(x, T + 2, z, sl(BEAM))
    unit(b, 17, 3, T + 1), unit(b, 17, D - 6, T + 1), funnel(b, 6, 4, T + 1, 3), funnel(b, 6, D - 5, T + 1, 3)
    for x, way in ((0, 1), (W - 1, -1)):  # air pipes up the long sides, clear of the bay that repeats
        risers(b, x, way, (4, 6), T), risers(b, x, way, (14, 16), T)
    entrance(Side(b, "south", D - 4, 0, W - 1), 17, 3)
    return b
