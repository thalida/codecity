"""The flats: bay windows up both ends to curved gables, stone strips between, a smaller floor set back above."""

from terrace import PANES, POSTS, ROOM, bay
from vkit import *  # noqa: F403

IN = 4  # how far back the top floor stands


def arched(s, u, q):
    """A window three wide whose top corners are rounded off."""
    s.window(u, q, 3, 0, 3), s.box(u, u + 2, q + 4, q + 4, 0, 0, TRIM)
    s.p(u, q + 3, 0, st(TRIM, "left", "top")), s.p(u + 2, q + 3, 0, st(TRIM, "right", "top"))


def storey(s, u, q):
    """What sets a floor apart, so a tall one isn't the same all the way up: a balcony, a stone cap, or neither."""
    if q % 12 == 0:
        s.box(u - 1, u + 3, q, q, 0, 1, TRIM), s.box(u - 1, u + 3, q + 1, q + 1, 1, 1, IRON)
    elif q % 12 == 4:
        s.window(u, q, 2, 0, 3), s.box(u, u + 2, q + 3, q + 3, 0, 0, TRIM)
        s.box(u - 1, u + 3, q + 3, q + 3, 1, 1, sl(TRIM))


def flats(across, back, floors):
    """across and back count bays of six; the set back floor is one of the floors."""
    b, T = B(), 4 * (floors - 1)
    W, Z = 6 * across + 1, 6 * back
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    S = shell(b, 0, W - 1, 0, Z, 0, T, corner=QUOIN)
    for s in S:
        ends = (0, s.n - 7) if s is S[0] else ()  # where the bays go
        s.box(0, s.n - 1, 1, 3, 0, 0, QUOIN)
        for u in range(0, s.n - 1, 6):
            s.window(u + 2, 0, 3, 0, 3)
            for q in range(4, T, 4):
                arched(s, u + 2, q) if q == T - 4 else s.window(u + 2, q, 3, 0, 3)
                s.box(u + 2, u + 4, q, q, 0, 0, WALL)
                s.box(u + 2, u + 4, q, q, 1, 1, sl(TRIM, "top"))
                if u not in ends and q < T - 4:
                    storey(s, u + 2, q)
        for u in range(0, s.n, 6):
            s.box(u, u, 5, T - 2, 1, 1, QUOIN), s.p(u, T - 2, 1, TRIM)
        s.box(0, s.n - 1, 4, 4, 0, 1, TRIM)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
        s.box(0, s.n - 1, T + 1, T + 1, 0, 0, "polished_calcite_wall")
        s.box(0, s.n - 1, T + 2, T + 2, 0, 0, sl(TRIM))
    for s in shell(b, IN, W - 1 - IN, IN, Z - IN, T, T + 4, corner=QUOIN):
        for u in range(3, s.n - 3, 6):
            s.window(u + 1, T, 3, 0, 2)
        s.box(0, s.n - 1, T + 4, T + 4, 0, 0, TRIM), band(s, 0, s.n - 1, T + 4)
    top = bowed(b, IN, W - 1 - IN, IN, Z - IN, T + 5, (0.5, 1), rail=False)
    for x in (IN, W - 2 - IN):
        chimney(b, x, IN + 1, T + 5, top + 4, 2, 4)
    F, m = S[0], 6 * (across // 2) + 3
    for u in (0, W - 6):
        for q in range(0, T, 4):
            bay(F, u, q)
        for i, o in (*ROOM, *PANES, *POSTS):
            if o:
                F.p(u + i, T, o, TRIM), F.p(u + i, T + 1, o, "polished_calcite_wall" if o > 1 else TRIM)
        shaped(F, u, T + 1)
    porch(F, m)
    return b


if __name__ == "__main__":
    save(flats(3, 3, 5), "vf1"), save(flats(5, 5, 9), "vf2")
