"""The bay house: a door in the middle, a bay window each side, a sloping roof with a chimney at each end."""

from terrace import PANES, POSTS, ROOM, bay
from vkit import *  # noqa: F403

ROOF = (0.5, 1.5, 2.5, 3.5, 4.5, 5.5)


def house(floors, between=4, deep=20):
    """between is how much wall stands from each bay to the middle."""
    b, T, Z = B(), 4 * floors, deep - 1
    W = 2 * (8 + between) + 5
    m = W // 2
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    F, K, R, L = S = shell(b, 0, W - 1, 0, Z, 0, T, corner=QUOIN)
    for q in range(0, T, 4):
        for s, spots in ((R, (3, 9, Z - 4)), (L, (3, 9, Z - 4)), (K, (3, 9, W - 11, W - 5))):
            for u in spots:
                s.framed(u, q, 2, q > 0)
        for u in (9, W - 11) if between else ():
            F.framed(u, q, 2, q > 0)
        F.framed(m, q, 1) if q else None
        K.framed(m - 1, q, 3, q > 0)
    if floors == 1:  # a low house stands on a stone step
        for s in (K, R, L):
            s.box(-1 if s is K else 0, s.n if s is K else s.n - 1, 0, 0, 1, 1, st("stone_brick", "in"))
    for s in S:
        for q in range(4, T, 4):
            s.box(0, s.n - 1, q, q, 0, 0, TRIM)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), band(s, 0, s.n - 1, T)
    top = bowed(b, 0, W - 1, 0, Z, T + 1, ROOF)
    for s in (R, L):
        round_dormer(s, 9, T + 1, 0, 4)
    for u in (2, W - 8):
        for q in range(0, T, 4):
            bay(F, u, q)
        for i, o in (*ROOM, *PANES, *POSTS):
            if o:
                F.p(u + i, T, o, TRIM), F.p(u + i, T + 1, o, sl(SLATE_) if o > 1 else SLATE)
        round_dormer(F, u + 2, T + 1, 0, 4) if floors > 1 else shaped(F, u, T + 1, 0, 5, 2)  # a low house needs a skyline
    round_dormer(K, m - 1, T + 1, 0, 4)
    porch(F, m)
    up, thick = (3, 2) if floors == 1 else (5, 3)  # a low house carries smaller chimneys
    for u in (2, W - 4):
        chimney(b, u, 3, T + 1, top + up, 2, thick)
    return b


if __name__ == "__main__":
    save(house(1, 0, 16), "vs1"), save(house(3), "vs2")
