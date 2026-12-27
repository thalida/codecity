"""The porch house: a porch that bends round a domed corner tower, under a low bowed roof."""

from vkit import *  # noqa: F403

POST = "polished_calcite_wall"
OUT = 3  # how deep the porch is


def bracket(b, x, z, posts):
    """A carved bracket from a post up to the edge of the porch roof."""
    for way, i, j in (("south", 0, 1), ("north", 0, -1), ("east", 1, 0), ("west", -1, 0)):
        if (x + i, z + j) in posts:
            return b.p(x, 3, z, st(TRIM, way, "top"))


def villa(wide, floors, deep=19):
    b, T, Z = B(), 4 * floors, deep - 1
    cx, cz, r = wide - 2, Z - 1, 4
    porch = {(x, z) for x in range(-OUT, wide + OUT) for z in range(-OUT, Z + OUT + 1)}
    porch |= {(cx + x, cz + z) for x, z, _ in disc(r + OUT)}
    rim = {
        (x, z)
        for x, z in porch
        if any((x + i, z + j) not in porch for i in (-1, 0, 1) for j in (-1, 0, 1))
    }
    second = {k for k in porch - rim if any((k[0] + i, k[1] + j) in rim for i in (-1, 0, 1) for j in (-1, 0, 1))}
    for x, z in porch:
        b.p(x, -1, z, FOOT), b.p(x, 0, z, FOOT if (x, z) in rim else "spruce_planks")
        b.p(x, 4, z, TRIM if (x, z) in rim else sl(SLATE_, "top") if (x, z) in second else SLATE)
        by_tower = (x - cx) ** 2 + (z - cz) ** 2 <= (r + 2) ** 2
        (x, z) in rim or (x, z) in second or by_tower or b.p(x, 5, z, sl(SLATE_))
    S = shell(b, 0, wide - 1, 0, Z, 0, T, corner=QUOIN)
    F = S[0]
    S[0].turns[1] = S[2].turns[0] = False  # the tower stands on this corner
    for s in S:
        for q in range(0, T, 4):
            for u in range(3, s.n - 3, 5):
                s.framed(u, q, 2, q > 4)
        for q in range(8, T, 4):
            band(s, 0, s.n - 1, q)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    top = bowed(b, 0, wide - 1, 0, Z, T + 1, (0, 0.5, 1.5, 2.5))
    round_dormer(F, 3, T + 1, 0, 4)
    for s, u in ((S[1], 3), (S[1], wide - 5), (S[2], deep - 10), (S[3], 8)):
        round_dormer(s, u, T + 1)
    # posts along the edge, a low rail between them and a lace row under the roof
    step = {(x, Z + OUT) for x in range(2, 5)}
    posts = set()
    for x, z in rim - step:
        far = abs(x - cx) ** 2 + (z - cz) ** 2 >= (r + 2) ** 2
        turn = (x - cx) * (z - cz) == 0 or abs(x - cx) == abs(z - cz) if x > wide - 2 and z > Z - 2 else False
        corner = x in (-OUT, wide + OUT - 1) and z in (-OUT, Z + OUT)
        post = turn or corner or (z in (-OUT, Z + OUT) and x % 5 == 0) or (x in (-OUT, wide + OUT - 1) and z % 5 == 1)
        b.p(x, 1, z, IRON)
        if post and far:
            posts.add((x, z)), b.box(x, 1, z, x, 3, z, POST)
    for x, z in rim - posts:
        if any(abs(x - i) + abs(z - j) == 1 for i, j in posts):
            bracket(b, x, z, posts)
    for x, z in step:
        b.p(x, 0, z + 1, st("stone_brick", "north")), b.p(x, 0, z, FOOT)
    F.box(1, 5, 1, 3, 0, 0, TRIM), F.box(2, 4, 1, 2, 0, 0, "glass"), F.door(3, 1)
    F.box(2, 4, 3, 3, 0, 0, STAIN), F.box(2, 4, 3, 3, -1, -1, LAMP)
    for o, side, face in ((OUT, TRIM, WALL), (OUT - 1, SLATE_, SLATE)):  # a small gable marks the way in
        for y, half in ((5, 1),):
            F.p(3 - half, y, o, st(side, "right")), F.p(3 + half, y, o, st(side, "left"))
            F.box(4 - half, 2 + half, y, y, o, o, face)
    for x in (1, 5):  # low walls beside the steps
        F.p(x, 0, OUT + 1, FOOT), F.p(x, 1, OUT + 1, sl(TRIM))
    # the tower: tall panes all round, a pale ring at every floor
    drum(b, cx, cz, r, 0, T + 5)
    for q in range(0, T + 4, 4):
        h = 4 if q == T else 3
        for x, z, edge in disc(r):
            if edge:
                b.p(cx + x, q, cz + z, FOOT if q == 0 else TRIM)
                flat = r in (abs(x), abs(z))
                if {abs(x), abs(z)} == {r - 1, r - 2}:  # a pale post on each side of every window
                    b.box(cx + x, q + 1, cz + z, cx + x, q + h, cz + z, QUOIN)
                if flat and (min(abs(x), abs(z)) < 2 or q == T):
                    b.box(cx + x, q + 1, cz + z, cx + x, q + h - 1, cz + z, GLASS), b.p(cx + x, q + h, cz + z, STAIN)
                    if min(abs(x), abs(z)):  # a pane would leave a slit where the wall turns
                        b.box(cx + x, q + 1, cz + z, cx + x, q + h - 1, cz + z, "glass")
                        b.p(cx + x, q + h, cz + z, TRIM if min(abs(x), abs(z)) == 1 or q < T else QUOIN)  # an arched head
    b.box(cx - r + 1, 1, cz - r + 1, wide - 2, T - 1, Z - 1, None)
    for q in range(4, T, 4):
        b.box(cx - r + 1, q, cz - r + 1, wide - 2, q, Z - 1, FLOOR)
    for q in range(0, T + 4, 4):  # a lamp behind every colored pane
        for i, j in ((r - 1, 0), (1 - r, 0), (0, r - 1), (0, 1 - r)):
            if b.d.get((cx + i + (i > 0) - (i < 0), q + (4 if q == T else 3), cz + j + (j > 0) - (j < 0))) == STAIN:
                b.p(cx + i, q + (4 if q == T else 3), cz + j, LAMP)
    for y, o, v in ((T + 5, r, TRIM), (T + 6, r + 1, TRIM)):
        for x, z, edge in disc(o):
            b.p(cx + x, y, cz + z, v)
    crowned(b, cx, cz, r, T + 7)
    chimney(b, 3, 4, T + 1, top + 5, 2, 2), chimney(b, wide - 6, 4, T + 1, top + 5, 2, 2)
    return b


if __name__ == "__main__":
    save(villa(18, 2, 20), "vv1"), save(villa(23, 4, 25), "vv2")
