"""The court: two round-ended wings with balconies, and the door set back between them in a stepped middle."""

from dkit import *  # noqa: F403
from stepped import tall_middle

IN = 6  # how far back the door stands


def court(floors):
    b, T, W, D = B(), 4 * floors, 33, 25
    m = W // 2
    plan = {(x, z) for x, z in rounded(W, D, 5, "ab") if abs(x - m) > 5 or z < D - IN}
    hollow(b, plan, 0, T)
    S = sides(b, 0, W - 1, 0, D - 1)
    edge, F = rim(plan), S[0]
    curve = {(x, z) for x, z in edge if (x < 5 or x >= W - 5) and z >= D - 5}
    ledge = {(x, z) for x, z in around(plan) if abs(x - m) > 4 or z < 0}
    for q in range(0, T, 4):
        put(b, edge, q, q, TRIM if q else FOOT)
        put(b, ledge, q, q, sl(TRIM, "top")) if q else None
        put(b, curve, q + 2, q + 3, "glass")
        for u in (5, 6, 7, 9, 23, 25, 26, 27):
            window(F, u, q, 1)
        for s, spots in ((S[1], (3, 7, 11, 19, 23, 27)), (S[2], (7, 11, 15)), (S[3], (7, 11, 15))):
            for u in spots:
                window(s, u, q, 3)
        for x, s in ((m - 6, Side(b, "east", m - 6, D - IN, D - 1)), (m + 6, Side(b, "west", m + 6, D - IN, D - 1))):
            window(s, 2, q, 2)
        if q and q % 8 == 0:  # every other floor has balconies
            put(b, {(x, z) for x, z in ledge if z >= D - 5 and not (abs(x - m) < 6 and z < D)}, q, q, TRIM)
            put(b, {(x, z) for x, z in ledge if z >= D - 5 and not (abs(x - m) < 6 and z < D)}, q + 1, q + 1, RAIL)
    put(b, ledge, T, T, sl(TRIM, "top")), deck(b, plan, T)
    for s, u in ((S[1], 1), (S[1], W - 2)):  # pale uprights where the back corners were bare
        s.box(u, u, 1, T + 1, 1, 1, TRIM), s.p(u, 0, 1, FOOT), s.p(u, T + 2, 1, sl(TIP))
    ribbed(S[1], m - 2, T), ribbed(S[2], D - 7, T), ribbed(S[3], 2, T)
    tall_middle(b, Side(b, "south", D - IN - 1, 0, W - 1), m, T, 5, 7, True)
    roof_house(b, 2, 11, 3, 14, T), roof_house(b, W - 12, W - 3, 3, 14, T)
    return b
