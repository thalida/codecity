"""The higher ones: a block with its stair and lift outside, a block between round stair towers, and a tower held
by big crosses."""

from tkit import *  # noqa: F403


def served(n):
    """Glass floors in a frame, and beside them all that serves them: a lift, an open stair, pipes."""
    b, W, D, T, X = B(), 19, 25, 4 * n, 27
    plinth(b, 0, X, 0, D - 1)
    glass_box(b, 2, W - 3, 2, D - 3, 0, n), frame(b, W, D, 6, T + 1)
    for s in sides(b, 2, W - 3, 2, D - 3):
        bars(s, (u for u in range(s.n) if (u + 2) % 3 == 0 and (u + 2) % 6), 1, T - 1)
    for y in (T, T + 1):
        ring(b, 0, W - 1, 0, D - 1, y, FRAME if y == T else RAIL)
    for x, z in posts(W, D, 6):
        b.box(x, T, z, x, T + 2, z, FRAME)
    # a room pushed out of the front on every other floor
    for q in range(12, T, 8):
        b.box(1, q, D - 2, 5, q + 3, D + 1, WALL), b.box(2, q + 1, D - 3, 4, q + 2, D, None)
        b.box(2, q + 1, D + 1, 4, q + 2, D + 1, GLASS), b.box(2, q, D - 1, 4, q, D, FLOOR)
        for x in (1, 5):
            b.box(x, q + 1, D - 1, x, q + 2, D, GLASS)
    # the lift: a tall colored shaft with a strip of lit glass up its front
    L = T + 7
    b.box(21, 0, 17, X - 1, L, 22, WALL), b.box(22, 1, 18, X - 2, L - 1, 21, None), b.box(21, L + 1, 17, X - 1, L + 1, 22, sl(BEAM))
    for s, (u0, u1) in ((Side(b, "south", 22, 21, X - 1), (2, 3)), (Side(b, "east", X - 1, 17, 22), (2, 3))):
        for y in range(1, L - 1):
            s.box(u0, u1, y, y, 0, 0, FRAME if y % 4 == 0 else STAIN)
            y % 4 == 3 and s.box(u0, u1, y, y, -1, -1, LAMP)
    for q in range(4, T + 1, 4):
        b.box(W, q, 18, 20, q, 21, BEAM), b.box(W, q + 1, 18, 20, q + 2, 18, GLASS), b.box(W, q + 1, 21, 20, q + 2, 21, GLASS)
        b.box(W, q + 3, 18, 20, q + 3, 21, PANEL)
    # the stair: one flight a floor, all the same way, a walk back beside it
    for q in range(0, T, 4):
        for i in range(0 if q else 1, 4):  # the base is the first step up
            b.box(21, q + i, 3 + i, 22, q + i, 3 + i, st("polished_andesite", "south"))
            b.box(23, q + i, 3 + i, 23, q + i + 1, 3 + i, RAIL)
        b.box(W, q + 4, 7, 25, q + 4, 8, sl(BEAM, "top")), b.box(24, q + 4, 2, 25, q + 4, 6, sl(BEAM, "top"))
        b.box(21, q + 4, 1, 25, q + 4, 2, sl(BEAM, "top"))
        for z in range(1, 9):
            b.p(26, q + 5, z, RAIL), b.p(26, q + 4, z, sl(BEAM, "top"))
        for x in range(W, 26):
            b.p(x, q + 5, 9, RAIL), b.p(x, q + 4, 9, sl(BEAM, "top"))
    for x, z in ((26, 1), (26, 9), (20, 1)):
        b.box(x, 0, z, x, T + 2, z, FRAME)
    # pipes between the two, bent over the roof
    for z, v in ((10, PANEL), (12, WALL), (14, PANEL)):
        for y in range(0, T + 3):
            b.p(20, y, z, FRAME if y % 4 == 0 else v)
        b.box(16, T + 3, z, 20, T + 3, z, v), b.box(16, T + 1, z, 16, T + 2, z, v)
    b.box(2, T + 1, 16, 5, T + 4, 21, WALL), b.box(3, T + 2, 22, 4, T + 3, 22, RAIL), b.box(2, T + 5, 16, 5, T + 5, 21, sl(BEAM))
    unit(b, 14, 3, T + 1), unit(b, 2, 3, T + 1), funnel(b, 14, 20, T + 1, 3), funnel(b, 16, 20, T + 1, 4), mast(b, 4, 18, T + 5, 6)
    entrance(Side(b, "south", D - 3, 0, W - 1), 14, 2)
    return b


def drum(b, cx, cz, top):
    """A round stair tower: steel, a slot of glass turning with every floor, a cap."""
    for x in range(-3, 4):
        for z in range(-3, 4):
            r = x * x + z * z
            if r > 11:
                continue
            edge = r > 5
            b.box(cx + x, 0, cz + z, cx + x, top, cz + z, FRAME if edge else None)
            for y in range(0, top, 4):
                edge and b.box(cx + x, y + 2, cz + z, cx + x, y + 2, cz + z, GLASS)
                b.p(cx + x, y, cz + z, FRAME if edge else FLOOR)
            b.p(cx + x, -1, cz + z, FOOT), b.p(cx + x, top, cz + z, WALL), b.p(cx + x, top + 1, cz + z, sl(BEAM))


def drums(n):
    """Rooms in the file's color stacked up the middle, a round stair tower at every corner, cranes on top."""
    b, W, D, T = B(), 27, 27, 4 * n
    plinth(b, 1, W - 2, 1, D - 2), glass_box(b, 3, W - 4, 3, D - 4, 0, n, PANEL)
    S = sides(b, 3, W - 4, 3, D - 4)
    for s in S:
        for q in range(4, T, 4):  # a room on every floor, its corners cut, a slot of glass right across
            recess = q % 8 == 0
            o = 1 if recess else 2
            s.box(5, 15, q, q + 3, 0, o, WALL), s.box(6, 14, q + 1, q + 2, 0, o - 1, None)
            s.box(6, 14, q + 1, q + 2, o, o, GLASS), s.box(5, 15, q, q, 1, 2, sl(BEAM, "top") if recess else WALL)
            s.box(5, 15, q + 1, q + 1, 2, 2, RAIL) if recess else None
        for u in (4, 16):
            s.box(u, u, 0, T + 1, 2, 2, FRAME), s.box(u, u, T, T, 0, 1, FRAME)
        s.box(4, 16, T, T, 0, 2, FRAME)
    b.box(3, T, 3, W - 4, T, D - 4, BEAM), ring(b, 3, W - 4, 3, D - 4, T + 1, RAIL)
    for cx, cz, up in ((3, 3, 5), (W - 4, 3, 9), (3, D - 4, 9), (W - 4, D - 4, 5)):
        drum(b, cx, cz, T + up)
    # machine rooms, higher in the middle, and a crane reaching out over the front and the back
    b.box(8, T + 1, 8, 18, T + 4, 18, WALL), b.box(8, T + 5, 8, 18, T + 5, 18, sl(BEAM))
    for s in sides(b, 8, 18, 8, 18):
        s.box(1, s.n - 2, T + 2, T + 3, 0, 0, DARK), s.box(1, s.n - 2, T + 3, T + 3, 1, 1, td("iron", "out", "top", "true"))
    for x, z0, z1 in ((11, 5, D), (17, -1, 21)):  # each stands on two posts, a weight on its short end
        near, tail = (9, z0) if z1 == D else (17, z1)
        b.box(x, T + 5, 9, x, T + 9, 9, FRAME), b.box(x, T + 5, 17, x, T + 9, 17, FRAME)
        b.box(x - 1, T + 9, min(tail, tail + (near > 9) * -1), x + 1, T + 9, tail + (near == 9), FRAME)
        for z in range(z0, z1 + 1):
            b.p(x, T + 10, z, WALL), b.p(x, T + 11, z, RAIL)
        end = z1 if z1 == D else z0
        b.box(x, T + 7, end, x, T + 9, end, "iron_chain[axis=y]"), b.p(x, T + 6, end, FRAME)
        b.box(x - 1, T + 9, near, x + 1, T + 9, near, FRAME)
    entrance(S[0], 7, 2)
    return b


def crossed(tops=(("x", 3), ("belt", 1), ("x", 3))):
    """Glass floors held by a frame with big crosses in the file's color, every so often a floor of machines behind slats."""
    b, W, D = B(), 25, 25
    n = 1 + sum(f for _, f in tops)
    T = 4 * n
    plinth(b, 0, W - 1, 0, D - 1), glass_box(b, 2, W - 3, 2, D - 3, 0, n), [b.box(x, 0, z, x, T + 3, z, FRAME) for x, z in posts(W, D, 12)]
    S, out = sides(b, 2, W - 3, 2, D - 3), sides(b, 0, W - 1, 0, D - 1)
    y = 4
    for kind, f in tops:
        for s in out:
            s.box(0, s.n - 1, y, y, -1, 0, FRAME)
            if kind == "x":
                for bay in range(0, s.n - 1, 12):
                    for i in range(1, 12):
                        s.box(bay + i, bay + i, y + i - 1, y + i, 0, 0, WALL), s.box(bay + 12 - i, bay + 12 - i, y + i - 1, y + i, 0, 0, WALL)
        if kind == "belt":
            for s in S:
                s.box(0, s.n - 1, y + 1, y + 3, 0, 0, WALL)
                for u in range(s.n):
                    if (u + 2) % 3:
                        s.box(u, u, y + 1, y + 3, 0, 0, DARK), s.box(u, u, y + 1, y + 3, 1, 1, td("iron", "out", "top", "true"))
                    elif (u + 2) % 12 == 0:  # no dark slit behind a post
                        s.box(u, u, y + 1, y + 3, 1, 1, WALL)
        y += 4 * f
    for s in out:
        s.box(0, s.n - 1, T, T, 0, 0, FRAME), s.box(0, s.n - 1, T + 3, T + 3, 0, 0, FRAME)
    b.box(1, T, 1, W - 2, T, D - 2, BEAM)
    b.box(6, T + 1, 6, W - 7, T + 5, D - 7, WALL), b.box(6, T + 6, 6, W - 7, T + 6, D - 7, sl(BEAM))
    for s in sides(b, 6, W - 7, 6, D - 7):
        s.box(1, s.n - 2, T + 3, T + 4, 0, 0, DARK), s.box(1, s.n - 2, T + 4, T + 4, 1, 1, td("iron", "out", "top", "true"))
    unit(b, 10, 10, T + 6)
    for x, z, h in ((3, 3, 18), (5, 3, 12), (3, 5, 9)):  # one group in a corner that never repeats
        mast(b, x, z, T + 1, h)
    entrance(S[0], 18, 2)
    return b
