"""The clock tower: a broad base, a shaft with a bay on every face, clocks, open columns, a dome."""

from vkit import *  # noqa: F403


def face(s, m, y):
    """A clock seven wide."""
    for x, z, rim in disc(3):
        s.p(m + x, y + 3 + z, 1, "polished_deepslate" if rim else TRIM)
    s.box(m, m, y + 3, y + 5, 1, 1, "polished_deepslate"), s.p(m + 1, y + 3, 1, "polished_deepslate")


def stage(b, h, y0, y1, corner=QUOIN):
    S = shell(b, -h, h, -h, h, y0, y1)
    for s in S:
        s.box(0, 0, y0, y1, 0, 0, corner)
    return S


def clock(floors, wide=9, base=3, h=5):
    b, T, low = B(), 4 * floors, 4 * base
    b.box(-wide, -1, -wide, wide, -1, wide, FOOT)
    S = stage(b, wide, 0, low)
    for s in S:
        for q in range(0, low, 4):
            for u in range(3, s.n - 3, 4):
                if q == 0:
                    s.window(u - 1, q, 3, 0, 3), s.box(u - 1, u + 1, 1, 1, 0, 0, WALL)
                else:
                    s.hooded(u, q) if q == 4 else s.window(u, q)
            for u in range(1, s.n, 4):
                s.box(u, u, 1, low - 2, 0, 0, QUOIN)
            q and band(s, 0, s.n - 1, q)
        for u in range(0, s.n, 2):
            s.p(u, low + 2, 0, "polished_calcite_wall")
        s.box(0, s.n - 1, low, low + 1, 0, 0, TRIM), cornice(s, 0, s.n - 1, low - 1), s.box(0, s.n - 1, low + 3, low + 3, 0, 0, sl(TRIM))
    b.box(1 - wide, low, 1 - wide, wide - 1, low, wide - 1, SLATE)
    portal(S[0], wide, 1, 1)
    S = stage(b, h, low, T)
    for s in S:
        m = h
        for q in range(low, T, 4):  # the bay, three wide with angled sides
            s.box(m - 1, m + 1, q, q + 3, 0, 1, None)
            s.box(m - 2, m + 2, q, q, 1, 1, TRIM), s.box(m - 1, m + 1, q, q, 2, 2, WALL)
            s.box(m - 1, m + 1, q, q, 0, 1, FLOOR), s.window(m - 1, q, 3, 2, 3)
            for u in (m - 2, m + 2):
                s.box(u, u, q, q + 3, 1, 2, TRIM)
        s.box(m - 2, m + 2, T, T, 1, 2, TRIM), s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    y = T + 1
    for s in stage(b, h, y, y + 7):
        s.box(1, s.n - 2, y, y + 7, 0, 0, WALL), face(s, h, y)
        s.box(0, s.n - 1, y + 8, y + 8, 0, 0, TRIM), cornice(s, 0, s.n - 1, y + 7)
    y += 9
    b.box(-h, y - 1, -h, h, y - 1, h, TRIM)
    for i in (-h, h):  # an urn on every corner
        for j in (-h, h):
            b.box(i, y, j, i, y + 1, j, "polished_calcite_wall")
    drum(b, 0, 0, 3, y, y, TRIM, TRIM)
    for x, z, rim in disc(3):
        if rim and (0 in (x, z) or abs(x) == abs(z) or 3 in (abs(x), abs(z)) and 2 in (abs(x), abs(z))):
            b.box(x, y + 1, z, x, y + 5, z, QUOIN)
    drum(b, 0, 0, 4, y + 6, y + 6, TRIM, TRIM)
    crowned(b, 0, 0, 3, y + 7)
    return b


if __name__ == "__main__":
    save(clock(7), "vl1"), save(clock(22, 13), "vl2")
