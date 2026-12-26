"""Three High-tech yards, each a whole plot: a paved square, a lawn, a neat service court."""

from tech import BY
from tkit import BEAM, DARK, FOOT, FRAME, LAMP, PANEL, RAIL, WALL, sl, st, td
from packing import write  # noqa: I001
from yards import lay

LEAF, PIPE_BLOCK = "azalea_leaves[persistent=true]", "smooth_quartz"
ROWS = ("white_tulip", "allium", "cornflower")
PATH, LINE = "stone_bricks", "chiseled_stone_bricks"

# ---- scenes, each marked as one piece, their back left corner at x, z; k picks a version


def bed(y, x, z, k, w, d):
    """Grasses in a flat steel rim, a line of one kind of flower through them."""
    y.box(x, x + w - 1, 0, 0, z, z + d - 1, "podzol")
    for i in range(w):
        for j in range(d):
            line = (i if d >= w else j) == 0
            y.p(x + i, 1, z + j, ROWS[k % 3] if line else "short_grass")


def pool(y, x, z, k):
    """A flat pool, its water level with the ground and lit from below, a low seat at each end."""
    y.box(x, x + 6, 0, 0, z, z + 3, BEAM), y.box(x + 1, x + 5, -1, -1, z + 1, z + 2, LAMP), y.box(x + 1, x + 5, 0, 0, z + 1, z + 2, "water")
    for i in (0, 6):
        y.box(x + i, x + i, 1, 1, z, z + 3, sl(FOOT))


def funnels(y, x, z, k):
    """Three air pipes for the rooms below, of three heights, their mouths to the street."""
    y.box(x, x + 4, 0, 0, z, z + 1, FOOT)
    for i, h in ((0, 2), (2, 3), (4, 2)):
        y.box(x + i, x + i, 1, h, z, z, PIPE_BLOCK), y.p(x + i, h + 1, z, st(PIPE_BLOCK, "south")), y.p(x + i, h + 1, z + 1, DARK)


def rack(y, x, z, k):
    """A glass roof on two posts over a rail to lock bikes to."""
    for i in (0, 4):
        y.box(x + i, x + i, 1, 2, z, z, FRAME)
    y.box(x, x + 4, 3, 3, z, z + 2, "light_blue_stained_glass"), y.box(x, x + 4, 3, 3, z, z, FRAME), y.box(x + 1, x + 3, 1, 1, z, z, RAIL)


def seat(y, x, z, k):
    """A long bench of steel slabs, a light in each foot."""
    y.p(x, 1, z, LAMP if k % 2 else FRAME), y.p(x + 3, 1, z, LAMP if k % 2 else FRAME), y.box(x + 1, x + 2, 1, 1, z, z, sl(BEAM, "top"))


def shelter(y, x, z, k):
    """A place to wait: a glass back, a bench along it, a flat stone roof on thin posts."""
    y.box(x, x + 3, 1, 3, z, z, "light_blue_stained_glass"), y.box(x, x + 3, 1, 1, z + 1, z + 1, sl(BEAM))
    for i in (0, 3):
        y.box(x + i, x + i, 1, 3, z, z, FRAME), y.box(x + i, x + i, 1, 3, z + 2, z + 2, RAIL)
    y.box(x, x + 3, 4, 4, z, z + 2, sl(BEAM))


def cooler(y, x, z, k):
    """An air unit: slots all round, a grille on top."""
    y.box(x, x + 2, 1, 2, z, z + 1, PANEL), y.box(x, x + 2, 1, 1, z, z + 1, DARK), y.box(x, x + 2, 3, 3, z, z + 1, td("iron", "south", "bottom", "false"))


def tank(y, x, z, k):
    """A round tank lying in two steel straps, a pipe out of its top."""
    for j, way in ((0, "south"), (1, "north")):
        y.box(x, x + 4, 1, 1, z + j, z + j, st(PIPE_BLOCK, way, "top")), y.box(x, x + 4, 2, 2, z + j, z + j, st(PIPE_BLOCK, way))
        for i in (1, 3):
            y.box(x + i, x + i, 1, 2, z + j, z + j, FRAME)
    y.box(x + 2, x + 2, 3, 3, z, z, FRAME), y.p(x + 2, 4, z, st(PIPE_BLOCK, "south", "bottom")), y.p(x + 2, 4, z + 1, DARK)


def planter(y, x, z, k):
    """A steel box with a clipped hedge in it."""
    for i in range(3):
        for j in range(2):
            y.p(x + i, 1, z + j, FRAME), y.p(x + i, 2, z + j, LEAF)


def tub(y, x, z, k):
    y.p(x, 1, z, FRAME), y.p(x, 2, z, LEAF)


def small_bed(y, x, z, k):
    bed(y, x, z, k, 2, 2)


def wide_bed(y, x, z, k):
    bed(y, x, z, k, 4, 2)


SIZE = {pool: (7, 4), funnels: (5, 2), rack: (5, 3), seat: (4, 1), shelter: (4, 3), cooler: (3, 2), tank: (5, 2), planter: (3, 2)}
SIZE |= {tub: (1, 1), small_bed: (2, 2), wide_bed: (4, 2)}

# ---- what stands round a yard


def low_wall(y, x, z, post):
    """A low pale wall, a steel post with a light at every stretch."""
    y.p(x, 0, z, FOOT), y.p(x, 1, z, sl(FOOT) if not post else FRAME)
    post and y.p(x, 2, z, sl(BEAM))


def hedge(y, x, z, post):
    y.p(x, 0, z, "podzol"), y.p(x, 1, z, LEAF)
    post and (y.p(x, 1, z, FRAME), y.p(x, 2, z, sl(BEAM)))


def fence(y, x, z, post):
    """Thin bars between steel posts."""
    y.p(x, 0, z, FOOT), y.p(x, 1, z, RAIL if not post else FRAME)
    post and y.p(x, 2, z, FRAME), post and y.p(x, 3, z, sl(BEAM))


def gates(y, gate, z):
    """An open steel portal, its top in the building's color with a light in the middle."""
    for way in (-1, 1):
        x = gate + 2 * way
        y.box(x, x, 0, 3, z, z, FRAME)
    y.box(gate - 2, gate + 2, 4, 4, z, z, WALL), y.p(gate, 4, z, LAMP)


def yard(name, edge, scenes, lawn, walk, wild=None):
    def ground(off, x, z):
        return lawn(x, z) if off is None or off > 2 else LINE if off == 2 else walk(off, z)

    blocks, across, back, pieces = lay(ground, edge, gates, scenes, SIZE, bed, wild, slim=True)
    front = max(z for _, _, z in blocks)
    ways = [(x, y, z) for (x, y, z), v in blocks.items() if v == LAMP and z == front]
    write(name, blocks, BY, across, back, pieces=pieces, ways=ways)


if __name__ == "__main__":
    plain = lambda off, z: PATH if (z % 4) or off else LAMP  # noqa: E731
    paved = lambda x, z: LINE if x % 6 == 0 or z % 6 == 0 else PATH  # noqa: E731
    grass = lambda x, z: "grass_block"  # noqa: E731
    court = lambda x, z: BEAM if (x // 3 + z // 3) % 2 else PATH  # noqa: E731
    yard("plaza_yard", low_wall, [pool, shelter, seat, planter, small_bed, tub], paved, plain)
    yard("lawn_yard", hedge, [rack, cooler, wide_bed, funnels, seat, small_bed, tub], grass, plain, "white_tulip")
    yard("service_yard", fence, [tank, funnels, cooler, planter, small_bed, tub], court, plain)
