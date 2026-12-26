"""The stepped house: the same on both sides, its middle rising in steps with thin lines all the way up."""

from dkit import *  # noqa: F403


def tall_middle(b, s, m, T, half=5, top=6, door=True):
    """The stepped middle: broad shoulders, then a narrower part, then three lines of glass between fins."""
    for h, up, out in ((half, top - 4, 1), (half - 2, top - 2, 1), (half - 4, top, 1)):
        s.box(m - h, m + h, T + 1, T + up, -2, out, WALL), s.box(m - h, m + h, T + up + 1, T + up + 1, -2, out, sl(TIP))
    s.box(m - half, m + half, 1, T, 1, 1, WALL), s.box(m - half, m + half, 0, 0, 1, 1, FOOT)
    for u in (m - 2, m, m + 2):
        s.box(u, u, 5, T - 1, 0, 0, None), strip(s, u, 5, T + (3 if u == m else 1), 1)
        s.box(u, u, T, T + 3, 0, 0, WALL)
    for u, up in ((m - 3, 0), (m - 1, 3), (m + 1, 3), (m + 3, 0)):
        s.box(u, u, 5, T + top - 5 + up, 2, 2, TRIM), s.p(u, T + top - 4 + up, 2, sl(TIP))
    entrance(s, m, 1, half - 1) if door else None


def stepped(floors):
    b, T, W, D = B(), 4 * floors, 29, 21
    plan = rounded(W, D, 2, "abcd")
    hollow(b, plan, 0, T)
    S, m = sides(b, 0, W - 1, 0, D - 1), W // 2
    deck(b, plan, T)
    for q in range(0, T, 4):
        for s in S:
            spots = {"south": (2, 6, 20, 24), "north": (2, 6, 13, 20, 24), "east": (2, 6, 10, 15), "west": (3, 8, 12, 16)}[s.way]
            for u in spots:
                window(s, u, q), brow(s, u, q)
    for s in S:
        for y in (T - 1, T):  # thin lines round the top
            s.box(2, s.n - 3, y + 1, y + 1, 1, 1, sl(TRIM)) if y == T else None
    tall_middle(b, S[0], m, T)
    roof_house(b, m - 4, m + 4, 4, 9, T)
    return b
