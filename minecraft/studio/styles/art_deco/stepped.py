"""The stepped house: the same on both sides, its middle rising in steps with thin lines all the way up."""

from dkit import *  # noqa: F403


def tall_middle(b, s, m, T, half=5, top=6, row=False):
    """The stepped middle: broad shoulders, then a narrower part, then three lines of glass between fins."""
    for h, up, out in ((half, top - 4, 1), (half - 2, top - 2, 1), (half - 4, top, 1)):
        s.box(m - h, m + h, T + 1, T + up, -2, out, WALL), s.box(m - h, m + h, T + up + 1, T + up + 1, -2, out, sl(TIP))
    s.box(m - half, m + half, 1, T, 1, 1, WALL), s.box(m - half, m + half, 0, 0, 1, 1, FOOT)
    for u in (m - 2, m, m + 2):
        s.box(u, u, 5, T - 1, 0, 0, None), strip(s, u, 5, T + (3 if u == m else 1), 1)
        s.box(u, u, T, T + 3, 0, 0, WALL)
    for u, up in ((m - 3, 0), (m - 1, 3), (m + 1, 3), (m + 3, 0)):
        s.box(u, u, 5, T + top - 5 + up, 2, 2, TRIM), s.p(u, T + top - 4 + up, 2, GOLD if up else sl(TIP))
    for u, up in ((m - 3, top - 2), (m - 1, top), (m + 1, top), (m + 3, top - 2)):  # the same lines down its back
        s.box(u, u, T + 1, T + up, -2, -2, TRIM)
    entrance(s, m, 1, half - 1, row)
    for u in (m - 3, m - 1, m + 1, m + 3):  # the lines stand on the canopy
        s.p(u, 5, 2, TRIM)


def stepped(floors):
    b, T, W, D = B(), 4 * floors, 29, 21
    plan = rounded(W, D, 2, "abcd")
    hollow(b, plan, 0, T)
    S, m = sides(b, 0, W - 1, 0, D - 1), W // 2
    deck(b, plan, T)
    for q in range(0, T, 4):
        for s in S:
            spots = {"south": (2, 6, 20, 24), "north": (2, 6, 13, 20, 24), "east": (3, 7, 11, 15), "west": (3, 7, 11, 15)}[s.way]
            for u in spots:
                window(s, u, q), (brow(s, u, q) if q < T - 4 else None)
        for u in (10, 17):  # the two narrow bays at the back
            window(S[1], u, q, 2), (brow(S[1], u, q, 2) if q < T - 4 else None)
    for q in range(4, T, 4):  # the window ledges run on round the corners
        put(b, {(x, z) for x, z in around(plan) if min(x, W - 1 - x) < 2 and min(z, D - 1 - z) < 2}, q, q, sl(TRIM, "top"))
    put(b, around(plan), T, T, sl(TRIM, "top"))
    for s, spots in zip(S, ((1, 5, 23, 27), (1, 5, 9, 12, 16, 19, 23, 27), (2, 6, 10, 14, 18), (2, 6, 10, 14, 18))):
        piers(s, spots, T + 1)
    tall_middle(b, S[0], m, T, row=True)
    roof_house(b, m - 4, m + 4, 3, 14, T)
    return b
