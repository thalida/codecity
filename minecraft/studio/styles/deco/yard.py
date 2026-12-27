"""Three Art deco yards, each a whole plot: straight lines, clipped shapes and steps. See lay() for the plan."""

from deco import BY
from dkit import FOOT, LAMP, TIP, TRIM, sl, st
from packing import write  # noqa: I001
from yards import lay

LEAF, BLOOM = "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"
ROWS = ("white_tulip", "pink_tulip", "orange_tulip", "allium", "oxeye_daisy", "cornflower")
DARK = "polished_blackstone_bricks"

# ---- scenes, each marked as one piece, their back left corner at x, z; k picks a version


def stripes(y, x, z, k, w, d):
    """Flowers in straight rows, one kind to a row."""
    y.box(x, x + w - 1, 0, 0, z, z + d - 1, "podzol")
    for i in range(w):
        for j in range(d):
            y.p(x + i, 1, z + j, ROWS[(k * 2 + (i if d > w > 1 else j)) % 6])


def pool(y, x, z, k):
    """A long pool in a pale rim, lit from below."""
    y.box(x, x + 4, 0, 0, z, z + 2, TRIM), y.box(x + 1, x + 3, -1, -1, z + 1, z + 1, LAMP), y.box(x + 1, x + 3, 0, 0, z + 1, z + 1, "water")
    for i in (0, 4):
        for j in (0, 2):
            y.p(x + i, 1, z + j, TRIM), y.p(x + i, 2, z + j, LEAF)


def cascade(y, x, z, k):
    """A stepped fountain: a wide step, a narrower one, a bowl of water on top."""
    y.box(x, x + 4, 1, 1, z, z + 2, sl(TRIM)), y.box(x + 1, x + 3, 1, 1, z, z + 2, TRIM), y.p(x + 2, 2, z + 1, TRIM)
    y.p(x + 1, 2, z + 1, sl(TIP)), y.p(x + 3, 2, z + 1, sl(TIP)), y.p(x + 2, 3, z + 1, "water_cauldron[level=3]")


def stepped_hedge(y, x, z, k):
    """A hedge cut in steps, high in the middle, a row of flowers before it."""
    y.box(x, x + 4, 0, 0, z, z + 1, "podzol")
    for i, h in enumerate((1, 2, 3, 2, 1)):
        y.box(x + i, x + i, 1, h, z, z, LEAF), y.p(x + i, 1, z + 1, ROWS[(k * 2) % 6])


def fan(y, x, z, k):
    """Half a sun: flowers in rings round a clipped ball."""
    for i in range(5):
        for j in range(3):
            r = abs(i - 2) + j
            if r < 4:
                y.p(x + i, 0, z + j, "podzol"), y.p(x + i, 1, z + j, LEAF if r == 0 else ROWS[(k * 2 + r) % 6])
    y.p(x + 2, 2, z, BLOOM)


def bench(y, x, z, k):
    """A long pale seat between two planters, or two lamps."""
    y.box(x + 1, x + 2, 1, 1, z, z, st("birch", "north"))
    for i in (0, 3):
        y.p(x + i, 1, z, TRIM), y.p(x + i, 2, z, LAMP if k % 2 else BLOOM)
        k % 2 and y.p(x + i, 3, z, sl(TIP))


def seat(y, x, z, k):
    """The bench with planters only: its lamps would stand against a post of the wall behind."""
    bench(y, x, z, 0)


def drum(y, x, z, k):
    """A round tub with a clipped ball in it."""
    for i in range(3):
        for j in range(3):
            if (i, j) in ((0, 0), (2, 0), (0, 2), (2, 2)):
                continue
            y.p(x + i, 1, z + j, sl(TRIM) if (i, j) != (1, 1) else TRIM)
    y.p(x + 1, 2, z + 1, LEAF), y.p(x + 1, 3, z + 1, BLOOM)


def loungers(y, x, z, k):
    """Two chairs with a small table between them."""
    y.p(x, 1, z, st("birch", "north")), y.p(x + 2, 1, z, st("birch", "north")), y.p(x + 1, 1, z, sl(TRIM, "top")), y.p(x + 1, 2, z, "potted_allium")
    y.p(x, 1, z + 1, sl("birch")), y.p(x + 2, 1, z + 1, sl("birch"))


def urn(y, x, z, k):
    """One planter: repeated side by side it still reads as a planter."""
    y.p(x, 1, z, TRIM), y.p(x, 2, z, BLOOM if k % 2 else LEAF)


def tubs(y, x, z, k):
    for i in range(3):
        y.p(x + i, 1, z, TRIM), y.p(x + i, 2, z, LEAF if i != 1 else BLOOM)


def short_bed(y, x, z, k):
    stripes(y, x, z, k, 2, 2)


def wide_bed(y, x, z, k):
    stripes(y, x, z, k, 4, 2)


def long_row(y, x, z, k):
    """Flowers between two planters, one block deep."""
    urn(y, x, z, 1), urn(y, x + 4, z, 1), stripes(y, x + 1, z, k, 3, 1)


def short_row(y, x, z, k):
    stripes(y, x, z, k, 3, 1)


SIZE = {pool: (5, 3), cascade: (5, 3), stepped_hedge: (5, 2), fan: (5, 3), bench: (4, 1), drum: (3, 3), loungers: (3, 2)}
SIZE |= {seat: (4, 1), urn: (1, 1), tubs: (3, 1), short_bed: (2, 2), wide_bed: (4, 2), long_row: (5, 1), short_row: (3, 1)}

# ---- what stands round a yard


def banded(y, x, z, post):
    """A low pale wall with a dark band and a copper edge."""
    y.p(x, 0, z, FOOT), y.p(x, 1, z, TRIM), y.p(x, 2, z, TRIM if post else sl(TIP))
    post and y.p(x, 3, z, sl(TIP))


def tiled(y, x, z, post):
    """A dark curb with a rail between stepped posts."""
    y.p(x, 0, z, FOOT), y.p(x, 1, z, FOOT if not post else TRIM), y.p(x, 2, z, TRIM if post else "iron_bars")
    post and y.p(x, 3, z, sl(TRIM))


def clipped(y, x, z, post):
    """A clipped hedge that steps up at the posts."""
    y.p(x, 0, z, "podzol"), y.p(x, 1, z, LEAF)
    post and (y.p(x, 1, z, TRIM), y.p(x, 2, z, LEAF))


def gates(y, gate, z):
    """No gate to open: a stepped pillar with a light each side of the way in."""
    for way in (-1, 1):
        x = gate + 2 * way
        y.box(x, x, 0, 2, z, z, TRIM), y.p(x, 3, z, LAMP), y.p(x, 4, z, sl(TIP))


def yard(name, edge, scenes, lawn, walk):
    def ground(off, x, z):
        return lawn(x, z) if off is None or off > 2 else "polished_tuff" if off == 2 else walk(off, z)

    blocks, across, back, pieces = lay(ground, edge, gates, scenes, SIZE, stripes, slim=[long_row, seat, short_row, urn], middle=seat)
    lights = [(x, y, z) for (x, y, z), v in blocks.items() if v == LAMP and z == max(k[2] for k in blocks)]
    write(name, blocks, BY, across, back, pieces=pieces, ways=lights)


if __name__ == "__main__":
    grass = lambda x, z: "grass_block"  # noqa: E731
    plain = lambda off, z: "smooth_stone"  # noqa: E731
    keyed = lambda off, z: DARK if (off + z) % 2 else "smooth_quartz"  # noqa: E731
    paved = lambda x, z: "polished_andesite" if (x + z) % 2 else "smooth_stone"  # noqa: E731
    yard("pool_yard", banded, [pool, loungers, bench, drum, urn, wide_bed], grass, plain)
    yard("court_yard", tiled, [cascade, bench, drum, tubs, urn], paved, plain)
    yard("lawn_yard", clipped, [stepped_hedge, fan, wide_bed, short_bed, bench, urn], grass, keyed)
