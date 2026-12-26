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
        for s, spots in ((R, (3, *range(8, Z - 5, 4), Z - 4)), (L, (3, *range(8, Z - 5, 4), Z - 4)), (K, (3, 9, W - 11, W - 5))):
            for u in spots:
                s.window(u, q, 3, 0, 2), s.box(u, u + 1, q, q, 1, 1, sl(TRIM, "top"))
        for u in (9, W - 11) if between else ():
            F.window(u, q, 3, 0, 2), F.box(u, u + 1, q, q, 1, 1, sl(TRIM, "top"))
        F.framed(m, q, 1) if q else None
        K.framed(m, q, 1)
    for s in S:
        for q in range(4, T, 4):
            s.box(0, s.n - 1, q, q, 0, 0, TRIM)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    top = bowed(b, 0, W - 1, 0, Z, T + 1, ROOF, rail=False)
    for u in (2, W - 8):
        for q in range(0, T, 4):
            bay(F, u, q)
        for i, o in (*ROOM, *PANES, *POSTS):
            if o:
                F.p(u + i, T, o, TRIM), F.p(u + i, T + 1, o, sl(SLATE_) if o > 1 else SLATE)
        round_dormer(F, u + 2, T + 1, 0, 4)
    round_dormer(K, m - 1, T + 1, 0, 4)
    F.box(m - 2, m + 2, 0, 0, 1, 2, FOOT), F.box(m - 1, m + 1, 0, 0, 3, 3, st("stone_brick", "in"))
    for u in (m - 2, m + 2):
        F.box(u, u, 1, 3, 2, 2, "polished_calcite_wall")
    F.box(m - 2, m + 2, 4, 4, 1, 2, TRIM), F.box(m - 2, m + 2, 5, 5, 1, 2, sl(SLATE_))
    F.box(m - 1, m + 1, 1, 3, 0, 0, TRIM), F.door(m, 1), F.p(m, 3, 0, STAIN), F.p(m, 3, -1, LAMP)
    chimney(b, 2, 6, T + 1, top + 4, 2, 3), chimney(b, W - 4, 6, T + 1, top + 4, 2, 3)
    return b


if __name__ == "__main__":
    save(house(1, 0, 16), "vs1"), save(house(3), "vs2")
