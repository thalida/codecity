"""The tower: a broad base, a long shaft, steps close to the top, copper on every step and a mast."""

from dkit import *  # noqa: F403

HALF = (14, 12, 10, 8)


def tower(tops):
    """tops says on which floor each of the four parts ends."""
    b, m, low = B(), 14, 0
    for part, (half, top) in enumerate(zip(HALF, tops)):
        T, c = 4 * top, (m - half, m + half)
        plan = {(x, z) for x in range(c[0], c[1] + 1) for z in range(c[0], c[1] + 1)}
        plan -= {(x, z) for x in c for z in c}  # corners taken in
        hollow(b, plan, low, T)
        put(b, plan - rim(plan), T, T, ROOF)
        for s in sides(b, c[0], c[1], c[0], c[1]):
            for u in range(s.n):
                off = abs(u - half)
                if off % 3 < 2 and off < half - 1:  # a bay of glass, then a pier
                    strip(s, u, max(low, 4) + 1, T - 1, 0, lambda q: TIP if q % 12 == 0 else WALL)
                    window(s, u, 0, 1) if part == 0 else None
                elif 0 < off < half:
                    s.box(u, u, low + (5 if part == 0 else 1), T, 1, 1, WALL)
                    s.p(u, T + 1, 1, sl(TIP)), s.p(u, T + 1, 0, TIP)
                    s.p(u, T + 2, 0, sl(TIP))
                    if part == 0:
                        s.box(u, u, 0, 3, 1, 1, FOOT)
                s.p(u, T, 0, TRIM) if 0 < u < s.n - 1 else None
                s.p(u, T + 1, 0, TRIM) if off % 3 < 2 and off < half - 1 else None
            if part == 0:
                s.box(1, s.n - 2, 4, 4, 0, 1, TRIM)
            if part == 1:  # one pale line round the shaft halfway
                q = 4 * ((tops[0] + top) // 2)
                for u in range(1, s.n - 1):
                    s.p(u, q, 1 if abs(u - half) % 3 == 2 or abs(u - half) >= half - 1 else 0, TRIM)
        low = T
    for half, up in ((6, 2), (3, 6), (2, 9), (1, 12)):  # no step ends inside a stretch that repeats
        b.box(m - half, low + 1, m - half, m + half, low + up, m + half, WALL)
        for s in sides(b, m - half, m + half, m - half, m + half):
            s.box(0, s.n - 1, low + up, low + up, 0, 0, TRIM), s.box(half, half, low + 1, low + up, 0, 0, TIP)
        b.box(m - half, low + up + 1, m - half, m + half, low + up + 1, m + half, sl(TIP))
    b.p(m, low + 13, m, GOLD), b.box(m, low + 14, m, m, low + 18, m, "lightning_rod[facing=up]")
    F = sides(b, 0, 2 * m, 0, 2 * m)[0]
    F.box(m - 2, m + 2, 5, 11, 0, 1, TRIM)
    for q in (4, 8):
        window(F, m - 1, q, 3), F.box(m - 1, m + 1, q + 1, q + 3, 1, 1, None)
    F.box(m - 1, m + 1, 8, 8, 0, 1, TIP), F.box(m - 1, m + 1, 12, 12, 0, 1, TRIM), entrance(F, m, 0, row=True)
    F.p(m - 2, 5, 1, TRIM), F.p(m + 2, 5, 1, TRIM)
    return b
