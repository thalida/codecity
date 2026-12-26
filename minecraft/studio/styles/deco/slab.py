"""The office block: a tall middle with solid ends and lines of glass between, a lower wing each side."""

from dkit import *  # noqa: F403


def tipped(q):
    return TIP if q % 8 == 0 else PANEL


def crest(s, u0, u1, y):
    """Copper teeth along a roof edge, one on every other column."""
    s.box(u0, u1, y, y, 0, 0, TRIM)
    for u in range(u0, u1 + 1, 2):
        s.p(u, y + 1, 0, TIP), s.p(u, y + 2, 0, sl(TIP))


def slab(low, floors):
    """low counts the floors of the wings."""
    b, T, L = B(), 4 * floors, 4 * low
    W, D, A = 31, 21, 6
    wings, middle = {(x, z) for x in range(W) for z in range(2, D - 2)}, {(x, z) for x in range(A, W - A) for z in range(D)}
    hollow(b, wings | middle, 0, L), hollow(b, middle, L, T)
    put(b, {(x, z) for x, z in wings - middle}, L, L, ROOF)
    wing, main = sides(b, 0, W - 1, 2, D - 3), sides(b, A, W - A - 1, 0, D - 1)
    for s in wing:
        spots = [u for u in range(1, s.n - 1, 2) if s.way in ("east", "west") or u < A - 1 or u > W - A]
        for u in range(0, s.n) if s.way in ("east", "west") else (*range(A), *range(W - A, W)):
            s.p(u, L, 0, TRIM), s.p(u, L + 1, 0, WALL)
            s.p(u, L + 2, 0, sl(TIP)) if u % 2 == 0 else None
        for u in spots:
            window(s, u, 0, 1), strip(s, u, 5, L - 1, 0, tipped)
            s.p(u, 4, 0, TRIM)
        for u in (v for v in range(0, s.n, 2) if s.way in ("east", "west") or v < A or v > W - A - 1):
            s.box(u, u, 5, L, 1, 1, WALL), s.p(u, L + 1, 1, sl(TIP)), s.box(u, u, 0, 4, 1, 1, FOOT), s.p(u, 4, 1, TRIM)
    for s in main:
        front = s.way in ("south", "north")
        first, n = 5 if front else L + 1, s.n
        a, c = 3, n - 4  # the lines of glass run between these
        for u in range(a + 1, c, 2):
            strip(s, u, first, T - 1, 0, tipped)
            window(s, u, 0, 1) if front else None
        for u in range(a, c + 1, 2):
            s.box(u, u, first if front else L + 2, T, 1, 1, WALL)
        for q in range(4 if front else L, T, 4):
            for u in (1, n - 2):
                window(s, u, q, 1, 2), s.p(u, q + 1, 0, PANEL)
        s.box(0, n - 1, T, T, 0, 0, TRIM), s.box(0, n - 1, T + 1, T + 1, 0, 0, WALL)
        crest(s, a, c, T + 1), s.box(a, c, T + 1, T + 1, 1, 1, sl(TIP))
        for u in (*range(a), *range(c + 1, n)):
            s.p(u, T + 2, 0, sl(TIP))
        s.box(0, n - 1, 4, 4, 0, 1, TRIM) if front else None
    put(b, middle - rim(middle), T, T, ROOF)
    F = main[0]
    m = F.n // 2
    F.box(m - 2, m + 2, 5, 7, 0, 1, TRIM), F.box(m - 1, m + 1, 5, 7, 0, 1, None)
    for u in (m - 1, m, m + 1):
        window(F, u, 4, 1)
    F.box(m - 2, m + 2, 8, 8, 1, 1, TIP), entrance(F, m, row=True), F.p(m - 2, 5, 1, TRIM), F.p(m + 2, 5, 1, TRIM)
    roof_house(b, A + 2, W - A - 3, 4, D - 5, T, 4, 2, 2)  # its top step holds the whole stretch that repeats
    return b
