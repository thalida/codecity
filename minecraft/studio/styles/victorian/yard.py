"""Three Victorian yards, each a whole plot. y 0 is the ground. Every thing stands inside one stretch with a
gap round it, so a building takes away only what it reaches."""

from pack import write
from vkit import sl, st

WIDE, DEEP = [6, 5, 4, 3, 1], [5, 4, 3, 1]  # stretches that repeat
SIDE, NEAR = 4, 6  # the strip along each side, and along the street and the back
LEAF, BLOOM = "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"
CURB, CAP, POST = "stone_bricks", "polished_calcite", "polished_calcite_wall"
FLOWERS = ("red_tulip", "white_tulip", "allium", "cornflower", "oxeye_daisy")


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


# ---- scenes, each marked as one piece, their back left corner at x, z; k picks a version


def flowers(y, x, z, k, w, d):
    """One kind in the middle, another round it."""
    y.box(x, x + w - 1, 0, 0, z, z + d - 1, "podzol")
    for i in range(w):
        for j in range(d):
            y.p(x + i, 1, z + j, FLOWERS[(k + (0 < i < w - 1)) % 5])


def tall(y, x, z, kind="rose_bush"):
    y.p(x, 0, z, "podzol"), y.p(x, 1, z, f"{kind}[half=lower]"), y.p(x, 2, z, f"{kind}[half=upper]")


def seat(y, x0, x1, z, way="north"):
    y.box(x0, x1, 1, 1, z, z, st("dark_oak", way))


def urn(y, x, z, k):
    y.p(x, 1, z, CAP), y.p(x, 2, z, BLOOM if k % 2 else LEAF)


def arbour(y, x, z, k):
    """A bench under a flower arch, a lantern hung over it, roses at both ends."""
    seat(y, x + 1, x + 3, z)
    for i in (0, 4):
        y.box(x + i, x + i, 1, 3, z, z, "polished_deepslate_wall"), tall(y, x + i, z + 1)
    y.box(x, x + 4, 4, 4, z, z, LEAF), y.box(x + 1, x + 3, 5, 5, z, z, BLOOM), y.p(x + 2, 3, z, "lantern[hanging=true]")


def dial_bed(y, x, z, k):
    """A sundial on a step, flowers all round it."""
    flowers(y, x, z, k, 5, 3)
    y.p(x + 2, 1, z + 1, CAP), y.p(x + 2, 2, z + 1, POST), y.p(x + 2, 3, z + 1, sl(CAP))


def rose_bed(y, x, z, k):
    """Tall roses at the back, low flowers before them."""
    flowers(y, x, z, k, 4, 2)
    for i in range(4):
        tall(y, x + i, z, ("rose_bush", "peony")[k % 2])


def clipped(y, x, z, k):
    """A clipped cone in a ring of flowers."""
    flowers(y, x, z, k, 3, 3)
    y.box(x + 1, x + 1, 1, 3, z + 1, z + 1, LEAF)
    for i, j in ((0, 1), (2, 1), (1, 0), (1, 2)):
        y.p(x + i, 1, z + j, LEAF)


def small_bed(y, x, z, k):
    flowers(y, x, z, k, 2, 2)


def fountain(y, x, z, k):
    """A bowl of water on a round stone step, a seat on each side."""
    y.box(x + 1, x + 3, 1, 1, z, z + 2, CAP), y.p(x + 2, 2, z + 1, POST), y.p(x + 2, 3, z + 1, "water_cauldron[level=3]")
    for i, j in ((1, 0), (3, 0), (1, 2), (3, 2)):
        y.p(x + i, 1, z + j, sl(CAP))
    y.box(x, x, 1, 1, z, z + 2, st("dark_oak", "west")), y.box(x + 4, x + 4, 1, 1, z, z + 2, st("dark_oak", "east"))


def seat_and_urns(y, x, z, k):
    seat(y, x + 1, x + 2, z), urn(y, x, z, k), urn(y, x + 3, z, k)


def box_tree(y, x, z, k):
    """A clipped ball in a stone tub."""
    y.box(x, x + 1, 1, 1, z, z + 1, CAP), y.box(x, x + 1, 2, 3, z, z + 1, LEAF)


def three_urns(y, x, z, k):
    for i in range(3):
        urn(y, x + i, z, k + i)


def frame(y, x, z, k):
    """A glass frame of seedlings, with a barrel and pots beside it."""
    y.box(x, x + 3, 1, 1, z, z + 2, "bricks"), y.box(x + 1, x + 2, 1, 1, z + 1, z + 1, "moss_block")
    y.box(x, x + 3, 2, 2, z, z + 2, "white_stained_glass")
    y.p(x + 4, 1, z, "barrel[facing=up]"), y.p(x + 4, 1, z + 1, "decorated_pot"), y.p(x + 4, 1, z + 2, "decorated_pot")


def vegetables(y, x, z, k):
    """Three rows in a brick edge."""
    y.box(x, x + 3, 0, 0, z, z + 2, "farmland[moisture=7]")
    for j in range(3):
        y.box(x, x + 3, 1, 1, z + j, z + j, ("wheat[age=7]", "carrots[age=7]", "beetroots[age=3]")[(j + k) % 3])


def potting(y, x, z, k):
    """A bench to work at, a barrel at one end and a heap at the other."""
    y.p(x, 1, z, "barrel[facing=up]"), y.box(x + 1, x + 2, 1, 1, z, z, sl("dark_oak", "top"))
    y.p(x + 1, 2, z, "potted_red_tulip"), y.p(x + 2, 2, z, "flower_pot"), y.p(x + 3, 1, z, "composter[level=5]")


def pots(y, x, z, k):
    y.p(x, 1, z, "decorated_pot"), y.p(x + 1, 1, z, "barrel[facing=up]"), y.p(x + 1, 2, z, "potted_red_tulip")


SIZE = {arbour: (5, 2), dial_bed: (5, 3), rose_bed: (4, 2), clipped: (3, 3), small_bed: (2, 2), urn: (1, 1)}
SIZE |= {fountain: (5, 3), seat_and_urns: (4, 1), box_tree: (2, 2), three_urns: (3, 1)}
SIZE |= {frame: (5, 3), vegetables: (4, 3), potting: (4, 1), pots: (2, 1)}


def fits(things, w, d, k):
    """One of the two widest scenes that still leave a free column and row."""
    ok = [t for t in things if SIZE[t][0] <= max(1, w - 1) and SIZE[t][1] <= max(1, d - 1)]
    ok.sort(key=lambda t: -SIZE[t][0])
    return ok[k % min(2, len(ok))] if ok else None


def railing(y, x, z, post):
    y.box(x, x, 0, 1, z, z, CURB)
    y.p(x, 2, z, POST if post else "iron_bars")
    post and y.p(x, 3, z, sl(CAP))


def low_wall(y, x, z, post):
    y.box(x, x, 0, 1, z, z, "bricks"), y.p(x, 2, z, "bricks" if post else sl(CAP))
    post and y.p(x, 3, z, sl(CAP))


def hedge(y, x, z, post):
    y.p(x, 0, z, "podzol"), y.p(x, 1, z, CURB if post else BLOOM if (x * 7 + z * 3) % 5 == 0 else LEAF)
    post and y.p(x, 2, z, sl(CAP))


def yard(name, edge, scenes, lawn, wild=None):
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
            walk = abs(x - gate) <= 1 and z >= Z // 2
            edged = abs(x - gate) == 2 and z >= Z // 2
            y.p(x, 0, z, "smooth_stone" if walk else "gravel" if edged else lawn(x, z))
    # The best places are the two rows along the street and along the back. Further in, half is left as lawn.
    for i, (x, w) in enumerate(xs):
        rows = [(Z - 4, 3, i), (1, 3, i + 1)] + [(z, d, i + j) for j, (z, d) in enumerate(zs) if (i + j) % 2 or z in (zs[0][0], zs[-2][0])]
        for z, d, k in rows:
            scene = fits(scenes, w, 4 if z in (1, Z - 4) else d, k)
            if scene is vegetables and z >= Z // 2:  # a kitchen garden belongs behind the house
                scene = rose_bed
            if scene:
                y.add(scene, x + (w - 1 - SIZE[scene][0]) // 2 if w > 1 else x, z, k)
    for x in (1, X - 3):  # a border down both sides
        for i, (z, d) in enumerate(zs):
            d > 2 and y.add(flowers, x, z, i, 2, d - 1)
    for x, z in [(x, z) for x in range(2, X - 2) for z in range(2, Z - 2) if wild and (x * 13 + z * 29) % 11 == 0]:
        if y[x, 0, z] == "grass_block" and (x, 1, z) not in y:
            y.p(x, 1, z, wild)
    posts_x, posts_z = {x + w // 2 for x, w in xs if w > 2} | {0, X - 1}, {z + d // 2 for z, d in zs if d > 2} | {0, Z - 1}
    for x in range(X):
        abs(x - gate) > 2 and edge(y, x, Z - 1, x in posts_x), edge(y, x, 0, x in posts_x)
    for z in range(1, Z - 1):
        for x in (0, X - 1):
            edge(y, x, z, z in posts_z)
    for x in (gate - 2, gate + 2):  # gate posts with a lamp on each
        y.box(x, x, 0, 2, Z - 1, Z - 1, "polished_calcite_bricks"), y.p(x, 3, Z - 1, CAP), y.p(x, 4, Z - 1, "lantern")
    for x in (gate - 1, gate + 1):
        y.p(x, 1, Z - 1, "dark_oak_fence_gate[facing=south,open=true]")
    parts = lambda line: [(a, a + n - 1) for a, n in line]  # noqa: E731
    down = lambda d: {(a, h - 1, c): v for (a, h, c), v in d.items()}  # noqa: E731
    write(name, down(y), parts(xs), parts(zs), pieces=down(y.pieces))


if __name__ == "__main__":
    grass = lambda x, z: "grass_block"  # noqa: E731
    paved = lambda x, z: "gravel" if x % 6 == 0 or z % 6 == 0 else "smooth_stone"  # noqa: E731
    yard("railing_yard", railing, [fountain, seat_and_urns, box_tree, three_urns, urn], paved)
    yard("wall_yard", low_wall, [frame, vegetables, potting, pots, urn], grass, "oxeye_daisy")
    yard("garden_yard", hedge, [arbour, dial_bed, rose_bed, clipped, small_bed, urn], grass, "white_tulip")
