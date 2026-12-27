"""Three Victorian yards, each a whole plot. See lay() for how one is put together."""

from victorian import BY
from vkit import sl, st
from packing import write  # noqa: I001
from yards import lay

LEAF, BLOOM = "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"
CURB, CAP, POST = "stone_bricks", "polished_calcite", "polished_calcite_wall"
FLOWERS = ("red_tulip", "white_tulip", "allium", "cornflower", "oxeye_daisy")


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
    """Low clipped box in a wide stone tub, in flower at two corners: any higher and it hides a window."""
    for i in (0, 1):
        for j in (0, 1):
            y.p(x + i, 1, z + j, CAP), y.p(x + i, 2, z + j, BLOOM if i == j else LEAF)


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


def long_row(y, x, z, k):
    """Flowers between two urns, one block deep."""
    urn(y, x, z, k), urn(y, x + 4, z, k), flowers(y, x + 1, z, k, 3, 1)


def rose_row(y, x, z, k):
    """Tall roses between two urns, one block deep, so they show over a wall."""
    urn(y, x, z, k), urn(y, x + 4, z, k)
    for i in (1, 2, 3):
        tall(y, x + i, z, ("rose_bush", "peony")[k % 2])


def short_row(y, x, z, k):
    flowers(y, x, z, k, 3, 1)


SIZE = {arbour: (5, 2), dial_bed: (5, 3), rose_bed: (4, 2), clipped: (3, 3), small_bed: (2, 2), urn: (1, 1)}
SIZE |= {long_row: (5, 1), rose_row: (5, 1), short_row: (3, 1)}
SIZE |= {fountain: (5, 3), seat_and_urns: (4, 1), box_tree: (2, 2), three_urns: (3, 1)}
SIZE |= {frame: (5, 3), vegetables: (4, 3), potting: (4, 1), pots: (2, 1)}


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


def gates(y, gate, z):
    """Gate posts with a lamp on each, the gate standing open."""
    for x in (gate - 2, gate + 2):
        y.box(x, x, 0, 2, z, z, "polished_calcite_bricks"), y.p(x, 3, z, CAP), y.p(x, 4, z, "lantern")
    for x in (gate - 1, gate + 1):
        y.p(x, 1, z, "dark_oak_fence_gate[facing=south,open=true]")


def yard(name, edge, scenes, narrow, lawn, wild=None):
    ground = lambda off, x, z: lawn(x, z) if off is None or off > 2 else "gravel" if off == 2 else "smooth_stone"  # noqa: E731
    # Towards the street things stay low, so every door shows from the gate, and vegetables stay behind the house.
    front = {vegetables: rose_bed, box_tree: small_bed, clipped: small_bed, arbour: dial_bed}
    show = lambda scene, street: front.get(scene, scene) if street else scene  # noqa: E731
    blocks, across, back, pieces = lay(ground, edge, gates, scenes, SIZE, flowers, wild, show, narrow, rose_row)
    write(name, blocks, BY, across, back, pieces=pieces)


if __name__ == "__main__":
    grass = lambda x, z: "grass_block"  # noqa: E731
    paved = lambda x, z: "gravel" if x % 6 == 0 or z % 6 == 0 else "smooth_stone"  # noqa: E731
    yard("railing_yard", railing, [fountain, seat_and_urns, box_tree, three_urns, urn], [long_row, seat_and_urns, three_urns, urn], paved)
    yard("wall_yard", low_wall, [frame, vegetables, potting, small_bed, pots, urn], [rose_row, seat_and_urns, short_row, pots, urn], grass, "oxeye_daisy")
    yard("garden_yard", hedge, [arbour, dial_bed, seat_and_urns, rose_bed, clipped, small_bed, urn], [long_row, seat_and_urns, short_row, urn], grass, "white_tulip")
