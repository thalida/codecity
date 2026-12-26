"""Row houses: a round bay to every home, curved gables or round dormers above, pots between them."""

from vkit import *  # noqa: F403

HOME, HALF = 10, 5
# a bay from above, as (across, out): what is glass, what is a thin post, and what is inside
PANES = ((0, 1), (1, 2), (2, 3), (3, 3), (4, 2), (5, 1))
POSTS = ((0, 2), (1, 3), (4, 3), (5, 2))
ROOM = [(i, o) for i in range(1, 5) for o in (0, 1)] + [(2, 2), (3, 2)]


def bay(F, u, q):
    F.box(u + 1, u + 4, q + 1, q + 3, 0, 0, None)
    for i, o in ROOM:
        F.p(u + i, q, o, FLOOR)
    for i, o in PANES:
        F.p(u + i, q, o, WALL if q else FOOT), F.window(u + i, q, 3, o)
    for i, o in PANES:
        F.b.d.pop(F.at(u + i, q + 3, o - 1), None)
    for i in (0, 5):
        F.p(u + i, q + 3, 0, WALL)
    for i in (2, 3):
        F.p(u + i, q + 3, 2, LAMP)
    for i, o in POSTS:
        F.p(u + i, q, o, TRIM if q else FOOT), F.box(u + i, u + i, q + 1, q + 3, o, o, "polished_calcite_wall")


def front_door(F, u):
    F.door(u, 1), F.p(u, 3, 0, STAIN), F.p(u, 3, -1, LAMP)
    for i in (u - 1, u + 1):
        F.p(i, 0, 1, FOOT), F.box(i, i, 1, 3, 1, 1, "polished_calcite_wall")
        F.p(i, 0, 2, "stone_brick_wall"), F.p(i, 1, 2, IRON)
    F.box(u - 1, u + 1, 4, 4, 1, 1, TRIM)
    F.p(u, 0, 1, FOOT), F.p(u, 0, 2, st("stone_brick", "in"))


def terrace(kinds, floors, deep=16):
    b, T = B(), 4 * floors
    W, Z = sum(HALF if k == "half" else HOME for k in kinds) + 3, deep - 1
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    F, K, R, L = shell(b, 0, W - 1, 0, Z, 0, T, corner=QUOIN)
    for s in (R, L):
        for q in range(0, T, 4):
            for z in (3, 9, Z - 4):
                s.framed(z, q, 2, q > 0)
    for s in (K, R, L):
        s.box(0, s.n - 1, 4, 4, 0, 0, TRIM)
    for s in (F, K, R, L):
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    top = bowed(b, 0, W - 1, 0, Z, T + 1, (0, 0, 0.5, 1, 1.5))
    for s in (R, L):
        round_dormer(s, 9, T + 1)
    u = 0
    for kind in (*kinds, "end"):
        chimney(b, W - 2 if kind == "end" else u, 4, T + 1, top + 6, 2, 3)
        if kind == "end":
            break
        # a path past every door keeps the way to each one free of the yard's things
        lane, step = (u if u else HOME - 3, u + (HALF if kind == "half" else HOME) - 1), u + 7
        for a, c, o in ((*lane, 5), (*lane, 4), *(() if kind == "half" else ((step, step + 2, 3),))):
            F.box(a, c, -1, -1, o, o, "smooth_stone")
            b.d.update({F.at(i, y, o): "air" for i in range(a, c + 1) for y in range(3)})
        for q in range(0, T, 4):
            for x in (3,) if kind == "half" else (3, 7):
                K.framed(W - 1 - u - x, q, 2, q > 0)
            if kind == "half":
                F.framed(u + 2, q, 2, q > 0)
                continue
            bay(F, u + 1, q)
            F.framed(u + 8, q, 1, q > 4) if q else None
        if kind == "half":
            round_dormer(F, u + 2, T + 1)
        else:
            front_door(F, u + 8), round_dormer(K, W - 6 - u, T + 1)
            for i, o in (*ROOM, *PANES, *POSTS):
                o and F.p(u + 1 + i, T, o, TRIM)
            for i, o in (*PANES, *POSTS):
                F.p(u + 1 + i, T + 1, o, "polished_calcite_wall" if o > 1 else TRIM)
            shaped(F, u + 1, T + 1) if kind == "gable" else round_dormer(F, u + 3, T + 1)
        u += HALF if kind == "half" else HOME
    F.box(W - 2, W - 2, 1, T - 2, 0, 0, QUOIN)  # a broad stone end, where a home has no window
    return b


if __name__ == "__main__":
    save(terrace(("gable", "half", "dormer"), 2), "vt1")
    save(terrace(("gable", "dormer", "half", "gable"), 5, 24), "vt2")
