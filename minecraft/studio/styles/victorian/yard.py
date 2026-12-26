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
    def p(s, x, y, z, v):
        s[x, y, z] = v

    def box(s, x0, x1, y0, y1, z0, z1, v):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    s.p(x, y, z, v)


# ---- things, their back left corner at x, z; k picks a version


def bed(y, x, z, k, w=4, d=3):
    """Rows of flowers round one tall one, in a stone edge."""
    y.box(x, x + w - 1, 0, 0, z, z + d - 1, "podzol")
    for i in range(w):
        for j in range(d):
            y.p(x + i, 1, z + j, FLOWERS[(k + (0 < i < w - 1 and 0 < j < d - 1) * 2 + (i + j) % 2) % 5])


def small_bed(y, x, z, k):
    bed(y, x, z, k, 3, 2)


def urn(y, x, z, k):
    y.p(x, 1, z, CAP), y.p(x, 2, z, POST), y.p(x, 3, z, BLOOM if k % 2 else LEAF)


def lamp(y, x, z, k):
    y.p(x, 1, z, CURB), y.box(x, x, 2, 4, z, z, "polished_deepslate_wall"), y.p(x, 5, z, "lantern")


def clipped(y, x, z, k):
    """A clipped bush: a wide foot and a ball on it."""
    y.box(x, x + 1, 1, 2, z, z + 1, LEAF)


def cone(y, x, z, k):
    """Three clipped tiers."""
    y.box(x, x + 2, 1, 1, z, z + 2, LEAF), y.p(x + 1, 2, z + 1, LEAF)
    for i, j in ((0, 1), (2, 1), (1, 0), (1, 2)):
        y.p(x + i, 2, z + j, LEAF)
    y.p(x + 1, 3, z + 1, BLOOM)


def bench(y, x, z, k):
    for i in range(3):
        y.p(x + i, 1, z, st("dark_oak", "north"))


def fountain(y, x, z, k):
    """A stone basin with a bowl on a post."""
    y.box(x, x + 4, 1, 1, z, z + 3, CAP), y.box(x + 1, x + 3, 0, 0, z + 1, z + 2, CURB)
    y.box(x + 1, x + 3, 1, 1, z + 1, z + 2, "water")
    y.box(x + 2, x + 2, 1, 2, z + 1, z + 1, POST), y.p(x + 2, 3, z + 1, sl(CAP))


def dial(y, x, z, k):
    """A sundial on a round step."""
    y.box(x, x + 2, 1, 1, z, z + 2, sl("stone_brick")), y.p(x + 1, 1, z + 1, CAP), y.p(x + 1, 2, z + 1, POST), y.p(x + 1, 3, z + 1, sl(CAP))


def frame(y, x, z, k):
    """A low glass box for seedlings."""
    y.box(x, x + 3, 1, 1, z, z + 2, "bricks"), y.box(x + 1, x + 2, 1, 1, z + 1, z + 1, "moss_block")
    y.box(x, x + 3, 2, 2, z, z + 2, "white_stained_glass")


def arch(y, x, z, k):
    """An iron arch grown over with flowers."""
    for i in (0, 2):
        y.box(x + i, x + i, 1, 3, z, z, "polished_deepslate_wall")
    y.box(x, x + 2, 4, 4, z, z, BLOOM), y.p(x + 1, 5, z, LEAF)


SIZE = {bed: (4, 3), small_bed: (3, 2), urn: (1, 1), lamp: (1, 1), clipped: (2, 2), cone: (3, 3), bench: (3, 1)}
SIZE |= {fountain: (5, 4), dial: (3, 3), frame: (4, 3), arch: (3, 1)}


def fits(things, w, d, k):
    """One of the three biggest things that still leave a free column and row."""
    ok = [t for t in things if SIZE[t][0] <= max(1, w - 1) and SIZE[t][1] <= max(1, d - 1)]
    ok.sort(key=lambda t: -SIZE[t][0] * SIZE[t][1])
    return ok[k % min(3, len(ok))] if ok else None


def railing(y, x, z, post):
    y.box(x, x, 0, 1, z, z, CURB)
    y.p(x, 2, z, POST if post else "iron_bars")
    post and y.p(x, 3, z, sl(CAP))


def low_wall(y, x, z, post):
    y.box(x, x, 0, 1, z, z, "bricks"), y.p(x, 2, z, "bricks" if post else sl(CAP))
    post and y.p(x, 3, z, sl(CAP))


def hedge(y, x, z, post):
    y.p(x, 0, z, "podzol"), y.p(x, 1, z, CURB if post else LEAF), y.p(x, 2, z, POST if post else BLOOM if (x * 7 + z * 3) % 5 == 0 else LEAF)
    post and y.p(x, 3, z, sl(CAP))


def yard(name, edge, things, front, small, lawn):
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
    cols, rows = {a + w - 1 for a, w in xs if w > 2}, {a + d - 1 for a, d in zs if d > 2} | {4, Z - 5}
    for x in range(X):
        for z in range(Z):
            walk = abs(x - gate) <= 1 and z >= Z // 2
            cross = x in cols or z in rows or x in (1, X - 2) or abs(x - gate) == 2 and z >= Z // 2
            y.p(x, 0, z, "smooth_stone" if walk else "gravel" if cross else lawn(x, z))
    k = 0
    for x, w in xs:
        for z, d, some in [(z, d, things) for z, d in zs] + [(Z - 4, 3, front), (1, 3, things)]:
            k += 1
            thing = fits(some, w, d if 1 < z < Z - 4 else 4, k)
            if thing:
                a, c = SIZE[thing]
                thing(y, x + max(0, (w - 1 - a) // 2), z + max(0, (3 - c) // 2 if z in (1, Z - 4) else 0), k)
    for x in (2, X - 3):
        for i, (z, d) in enumerate(zs):
            d > 2 and small[(i + x) % len(small)](y, x, z + d // 2, i)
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
    write(name, y, parts(xs), parts(zs))


if __name__ == "__main__":
    grass = lambda x, z: "grass_block"  # noqa: E731
    paved = lambda x, z: "smooth_stone" if (x + z) % 2 else "gravel"  # noqa: E731
    yard("railing_yard", railing, [bed, small_bed, cone, urn, bench, clipped, lamp], [bed, cone, bench, small_bed, urn], [urn, lamp], grass)
    yard("wall_yard", low_wall, [frame, small_bed, dial, clipped, bench, urn, lamp], [small_bed, dial, bench, urn, frame], [lamp, urn], paved)
    yard("garden_yard", hedge, [fountain, bed, arch, dial, cone, small_bed, urn], [fountain, bed, arch, small_bed, lamp], [urn, lamp], grass)
