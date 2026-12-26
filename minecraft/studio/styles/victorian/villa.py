"""The porch house: a porch that bends round a domed corner tower, under a low bowed roof."""

from vkit import *  # noqa: F403

POST = "polished_calcite_wall"
OUT = 4  # how deep the porch is


def lace(b, x, z, porch):
    """A carved bracket beside a post, under the edge of the porch roof."""
    for way, back, i, j in (("south", "north", 0, 1), ("north", "south", 0, -1), ("east", "west", 1, 0), ("west", "east", -1, 0)):
        if (x + i, z + j) not in porch:
            return b.p(x, 3, z, f"pale_oak_trapdoor[facing={back},half=top,open=true]")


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
        b.p(x, 4, z, sl(TRIM, "top") if (x, z) in rim else sl(SLATE_, "top") if (x, z) in second else SLATE)
        (x, z) in rim or (x, z) in second or b.p(x, 5, z, sl(SLATE_))
    S = shell(b, 0, wide - 1, 0, Z, 0, T, corner=QUOIN)
    F = S[0]
    for s in S:
        for q in range(0, T, 4):
            for u in range(3, s.n - 3, 5):
                s.window(u, q, 3, 0, 2) if q in (0, T - 4) else s.hooded(u, q, 0, 2)
        for q in range(8, T, 4):
            band(s, 0, s.n - 1, q)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    top = bowed(b, 0, wide - 1, 0, Z, T + 1, (0, 0.5, 1.5, 2.5))
    # posts along the edge, a low rail between them and a lace row under the roof
    step = {(x, Z + OUT) for x in range(6, 9)}
    posts = set()
    for x, z in rim - step:
        far = abs(x - cx) ** 2 + (z - cz) ** 2 >= (r + 2) ** 2
        turn = (x - cx) * (z - cz) == 0 or abs(x - cx) == abs(z - cz) if x > wide - 2 and z > Z - 2 else False
        post = turn or (z in (-OUT, Z + OUT) and (x + OUT) % 5 == 0) or (x in (-OUT, wide + 3) and (z + OUT) % 5 == 0)
        b.p(x, 1, z, "pale_oak_fence")
        if post and far:
            posts.add((x, z)), b.box(x, 1, z, x, 3, z, POST)
    for x, z in rim - posts:
        if any(abs(x - i) + abs(z - j) == 1 for i, j in posts):
            lace(b, x, z, porch)
    for x, z in step:
        b.p(x, 0, z + 1, st("stone_brick", "north")), b.p(x, 0, z, FOOT)
    F.box(6, 8, 1, 3, 0, 0, TRIM), F.door(7, 1), F.p(7, 3, 0, STAIN), F.p(7, 3, -1, LAMP)
    F.box(6, 6, 1, 2, 0, 0, GLASS), F.box(8, 8, 1, 2, 0, 0, GLASS)
    # the tower: tall panes all round, a pale ring at every floor
    drum(b, cx, cz, r, 0, T + 5)
    for q in range(0, T + 4, 4):
        h = 4 if q == T else 3
        for x, z, edge in disc(r):
            if edge:
                b.p(cx + x, q, cz + z, FOOT if q == 0 else TRIM)
                flat = r in (abs(x), abs(z))
                if flat and (x == 0 or z == 0 or q == T):
                    b.box(cx + x, q + 1, cz + z, cx + x, q + h - 1, cz + z, GLASS), b.p(cx + x, q + h, cz + z, STAIN)
    b.box(cx - r + 1, 1, cz - r + 1, wide - 2, T - 1, Z - 1, None)
    for q in range(4, T, 4):
        b.box(cx - r + 1, q, cz - r + 1, wide - 2, q, Z - 1, FLOOR)
    for y, o, v in ((T + 5, r, TRIM), (T + 6, r + 1, TRIM)):
        for x, z, edge in disc(o):
            b.p(cx + x, y, cz + z, v)
    crowned(b, cx, cz, r, T + 7)
    chimney(b, 4, 4, T + 1, top + 5, 2, 2), chimney(b, wide - 9, 4, T + 1, top + 5, 2, 2)
    return b


if __name__ == "__main__":
    save(villa(19, 2), "vv1"), save(villa(27, 4, 25), "vv2")
