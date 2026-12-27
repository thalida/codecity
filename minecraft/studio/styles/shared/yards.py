"""How a yard is laid out, whatever its style. y 0 is the ground. Every thing stands inside one stretch with a
gap round it, so a building takes away only what it reaches."""

WIDE, DEEP = [6, 5, 4, 3, 1], [5, 4, 3, 1]  # stretches that repeat
SIDE, NEAR = 4, 6  # the strip along each side, and along the street and the back


class Yard(dict):
    def __init__(s):
        s.pieces, s.piece, s.last = {}, None, 0

    def p(s, x, y, z, v):
        s[x, y, z] = v
        if s.piece:
            s.pieces[x, y, z] = s.piece

    def add(s, thing, *at):
        """Everything one thing is made of belongs together, its soil or its water too."""
        s.last += 1
        s.piece = s.last
        thing(s, *at)
        s.piece = None

    def box(s, x0, x1, y0, y1, z0, z1, v):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    s.p(x, y, z, v)


def fits(things, size, w, d, k):
    """One of the two widest scenes that still leave a free column and row."""
    ok = [t for t in things if size[t][0] <= max(1, w - 1) and size[t][1] <= max(1, d - 1)]
    ok.sort(key=lambda t: -size[t][0])
    return ok[k % min(2, len(ok))] if ok else None


def lay(ground, edge, gates, scenes, size, border, wild=None, swap=None, slim=(), middle=None):
    """ground(off, x, z) paves a spot, off being how far it is from the way in, or None beside it; edge(yard, x,
    z, post) stands round it; gates(yard, x, z) is the way in; swap(scene, street) can trade a scene for another.
    slim names scenes one block deep for behind the building; they and the side borders then stand in single rows,
    so a narrow strip still keeps one. middle is a scene for the spot behind the building, in line with the way in."""
    y, xs, zs, at = Yard(), [], [], SIDE
    for half in range(2):
        for w in WIDE:
            xs.append((at, w))
            at += w
        if half == 0:
            gate = at + 3
            at += 7
    X, at = at + SIDE, NEAR
    for half in range(2):
        for d in DEEP:
            zs.append((at, d))
            at += d
        at += half == 0
    Z = at + NEAR
    for x in range(X):
        for z in range(Z):
            y.p(x, 0, z, ground(abs(x - gate) if z >= Z // 2 else None, x, z))
    # The best places are the two rows along the street and along the back. Further in, half is left as lawn.
    for i, (x, w) in enumerate(xs):
        behind = [(1, 2, i + 1), (3, 2, i)] if slim else [(1, 4, i + 1)]
        rows = [(Z - 4, 4, i)] + behind + [(z, d, i + j) for j, (z, d) in enumerate(zs) if (i + j) % 2 or z in (zs[0][0], zs[-2][0])]
        for z, d, k in rows:
            scene = fits(slim if slim and z < NEAR else scenes, size, w, d, k)
            scene = swap(scene, z >= Z // 2) if swap else scene
            if scene:
                y.add(scene, x + (w - 1 - size[scene][0]) // 2 if w > 1 else x, z, k)
    middle and y.add(middle, gate - size[middle][0] // 2, 1, 0)
    for x in (1, X - 3):  # a border down both sides
        for i, (z, d) in enumerate(zs):
            for j in range(2 if slim and d > 2 else 0):
                y.add(border, x + j, z, i + j, 1, d - 1)
            d > 2 and not slim and y.add(border, x, z, i, 2, d - 1)
    for x, z in [(x, z) for x in range(2, X - 2) for z in range(2, Z - 2) if wild and (x * 13 + z * 29) % 11 == 0]:
        if y[x, 0, z] == "grass_block" and (x, 1, z) not in y:
            y.p(x, 1, z, wild)
    posts_x, posts_z = {x + w // 2 for x, w in xs if w > 2} | {0, X - 1}, {z + d // 2 for z, d in zs if d > 2} | {0, Z - 1}
    for x in range(X):
        abs(x - gate) > 2 and edge(y, x, Z - 1, x in posts_x), edge(y, x, 0, x in posts_x)
    for z in range(1, Z - 1):
        for x in (0, X - 1):
            edge(y, x, z, z in posts_z)
    gates(y, gate, Z - 1)
    parts = lambda line: [(a, a + n - 1) for a, n in line]  # noqa: E731
    down = lambda d: {(a, h - 1, c): v for (a, h, c), v in d.items()}  # noqa: E731
    return down(y), parts(xs), parts(zs), down(y.pieces)
