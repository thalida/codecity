"""The Victorian streets: red brick between stone kerbs, iron gas lamps, and brick and stone gates."""

import vkit as V
from kit import B, sl, st
from streets import LAMPS, bulbs, doorway as door, drops, boulders, empty_plot, join, lanterns, mossy, overgrown, paved, pieces, plot, plot_marks, seat, square, thing
from vkit import sides

LANE = ("mud_bricks", "lane")
BRICK = ("bricks", "road")
SETT = ("stone_bricks", "road middle")
KERB = ("smooth_stone", "road edge")
CURB = ("smooth_stone_slab[type=bottom]", "curb")
FOOT = ("polished_blackstone_wall", "lamp foot")
IRON = ("nether_brick_fence", "lamp post")
LAMP = ("lantern", "street lamp")
HANGS = ("lantern[hanging=true]", "street lamp")
PIER = ("bricks", "gate")
STONE = ("polished_calcite", "gate trim")


def gas_lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *IRON)
    r.put(x, 4, z, *LAMP)


SPIKE = ("waxed_lightning_rod[facing=up]", "finial")
GEM = ("amethyst_block", "crystal")
TIP = ("amethyst_cluster[facing=up]", "crystal tip")
LINK = ("iron_chain[axis=y]", "chain")
SOIL = ("rooted_dirt", "bed")
# What the buildings' own drawing tools use, as the block it shows and the label that ages it here.
SAME = {
    "dark_prismarine": ("deepslate_tiles", "gate roof"),
    "prismarine_brick": ("waxed_weathered_cut_copper", "gate copper"),
    "polished_calcite_brick": ("polished_calcite_bricks", "corner stone"),
    "polished_calcite_wall": ("polished_calcite_wall", "post"),
    "polished_calcite": ("polished_calcite", "trim"),
    "stone_brick": ("stone_bricks", "base"),
    "iron_bars": ("iron_bars", "gate iron"),
    "lightning_rod": ("waxed_lightning_rod", "finial"),
    "glass_pane": ("glass", "gate glass"),
    "cyan_stained_glass_pane": ("glass", "gate glass"),
    "sea_lantern": ("shroomlight", "gate window"),
    "amethyst_block": GEM,
    "amethyst_cluster": ("amethyst_cluster", "crystal tip"),
}


def stand(r, b):
    """Puts what the buildings' tools drew on the road."""
    for at, block in b.d.items():
        name, _, state = block.partition("[")
        shape = next((s for s in ("_stairs", "_slab") if name.endswith(s)), "")
        shown, label = SAME[name.removesuffix(shape).removesuffix("s") if "brick" in name else name.removesuffix(shape)]
        if shape:
            shown = shown.removesuffix("s") + shape if shown.endswith(("bricks", "tiles")) else shown + shape
        assert 0 <= at[0] < r.wide and 0 <= at[2] < r.deep, (at, block)
        r.put(*at, shown + ("[" + state if state else ""), label)


def bricked(off, near):
    return KERB if off == 0 or near == 0 else SETT if off == 1 else BRICK


def beds(r, *spots):
    """Flowers in tended soil at the feet of a gate."""
    for x, z in spots:
        r.plant((x, z, SOIL, ("flowering_azalea", "potted")))


def wayside(r, *spots):
    """Small beds along the kerb. The pack picks what is planted there, if anything."""
    for z, off, right in spots:
        r.plant((r.wide - 1 - off if right else off, z, SOIL, ("allium", "bed plants")))


def strands(r, *spots):
    """Thin plants that hang from an arch: from where, and how far down. The pack says which of them glow."""
    for x, top, z, long in spots:
        for y in range(top - long + 1, top + 1):
            if (x, y, z) not in r.blocks:
                r.put(x, y, z, "cave_vines_plant[berries=true]", "tame vines")


def finish(r):
    join(r)
    r.cover()


def column(b, x, z, top):
    """A slim column on a stone foot."""
    b.p(x, 1, z, V.FOOT), b.box(x, 2, z, x, top, z, "polished_calcite_wall")


def vault(b, wide, zs, curve, rib, skin=V.GLASS):
    """A curved glass roof. curve lists where the left half of it runs, and rib(z) says what a row's frame is
    made of, or None where it is all glass."""
    for z in zs:
        for x, y in curve:
            for at in (x, wide - 1 - x):
                b.p(at, y, z, rib(z) or skin)


def leaves_open(r, z, *heights):
    """The two halves of an iron gate, standing open along the sides of the road."""
    for i, high in enumerate(heights, 1):
        r.fill([0], range(1, high + 1), [z - i], "iron_bars", "gate iron")


def lane():
    """Two pale posts with an iron arch over them, and a lamp hanging in it."""
    r = paved(5, LAMPS, 4, lambda off, near: KERB if off == 0 or near == 0 else LANE, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *IRON)
        r.put(x, 3, z, *LAMP)
    m, b = r.deep - 2, B()
    for x in (0, 4):
        column(b, x, m, 5), b.p(x, 6, m, V.TRIM), b.p(x, 7, m, "lightning_rod[facing=up]")
    for x, y in ((1, 5), (1, 6), (2, 6), (2, 7), (3, 6), (3, 5)):
        b.p(x, y, m, V.IRON)
    b.p(2, 8, m, "lightning_rod[facing=up]")
    stand(r, b)
    r.put(2, 5, m, *HANGS)
    leaves_open(r, m, 4, 3)
    beds(r, (0, m + 1), (4, m + 1))
    wayside(r, (3, 0, False), (9, 0, True), (14, 0, False))
    finish(r)
    return r


def street():
    """A small canopy of green copper and glass on slim columns, with a crystal on top."""
    r = paved(7, LAMPS, 6, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 6, 13)
    m, b = r.deep - 3, B()
    zs = range(m - 2, m + 3)
    for x in (0, 6):
        for z in (m - 2, m, m + 2):
            column(b, x, z, 6)
        b.box(x, 7, m - 2, x, 7, m + 2, V.TRIM)
        for z in (m - 1, m + 1):
            b.p(x, 6, z, V.IRON)
    vault(b, 7, zs, [(0, 8), (0, 9), (1, 10), (2, 11), (3, 11)], lambda z: None if (z - m) % 2 else V.DOME)
    for z in (m - 2, m + 2):
        for x, y in ((1, 8), (1, 9), (2, 9), (2, 10), (3, 10)):
            b.p(x, y, z, V.IRON), b.p(6 - x, y, z, V.IRON)
        b.p(3, 12, z, "lightning_rod[facing=up]")
    b.p(3, 12, m, "amethyst_block"), b.p(3, 13, m, "amethyst_cluster[facing=up]")
    stand(r, b)
    drops(r, m, LINK, HANGS, (3, 10, 2))
    strands(r, (1, 9, m, 3), (5, 9, m, 2), (2, 10, m, 1))
    wayside(r, (2, 0, True), (8, 0, False), (10, 0, True), (16, 0, False))
    finish(r)
    return r


def main_street():
    """A glasshouse over the road: slate dark ribs, glass between them, and glowing plants in the warmth."""
    r = paved(9, LAMPS, 9, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 8, 13)
    m, b = r.deep - 5, B()
    for z in range(m - 3, m + 4):
        rib = V.SLATE if (z - m) % 3 == 0 else V.GLASS
        for side in (lambda x: x, lambda x: 8 - x):
            b.p(side(0), 1, z, V.FOOT), b.p(side(0), 2, z, V.QUOIN), b.p(side(0), 3, z, V.TRIM)
            for x, y in [*((0, y) for y in range(4, 10)), (1, 10), (1, 11), (2, 12), (3, 13), (4, 13)]:
                b.p(side(x), y, z, rib)
        b.p(4, 14, z, V.IRON)
    for z in (m - 3, m + 3):
        for x, y in ((1, 9), (2, 10), (2, 11), (3, 11), (3, 12), (4, 12), (5, 12), (5, 11), (6, 11), (6, 10), (7, 9)):
            b.p(x, y, z, V.IRON)
        b.p(4, 14, z, V.TRIM), b.p(4, 15, z, "lightning_rod[facing=up]")
        b.p(4, 11, z, "amethyst_block")
    b.box(2, 12, m, 6, 12, m, V.SLATE)
    stand(r, b)
    for z in (m - 3, m + 3):
        r.put(4, 10, z, "amethyst_cluster[facing=down]", "crystal tip")
    drops(r, m, LINK, HANGS, (4, 11, 2))
    for x, z, long in ((2, m - 1, 3), (6, m + 1, 4), (3, m - 2, 2), (5, m + 2, 3), (6, m - 2, 2), (2, m + 2, 3)):
        top = 11 if x in (2, 6) else 12
        for y in range(top - long + 1, top + 1):
            r.put(x, y, z, "cave_vines_plant[berries=true]", "tame vines")
    beds(r, *((x, z) for x in (1, 7) for z in (m - 2, m - 1, m + 1, m + 2)))
    wayside(r, (3, 0, False), (8, 0, True), (11, 0, False), (15, 0, True))
    finish(r)
    return r


def high_street():
    """A bandstand over the road: a round copper dome on slim columns, with a crystal under glass at the top."""
    def ground(off, near):
        return SETT if off == 5 else bricked(off, near)

    r = paved(11, LAMPS, 11, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 10, 13)
    m, b = r.deep - 6, B()
    for x, z in ((0, 2), (2, 4)):
        for side in (x, 10 - x):
            for way in (-z, z):
                column(b, side, m + way, 7)
    rim = {(x, z) for x, z, out in V.disc(5) if out}
    for x, z in rim:
        b.p(5 + x, 8, m + z, V.TRIM), b.p(5 + x, 9, m + z, V.TRIM if (x + z) % 2 else V.QUOIN)
        beside = any((5 + x + a, 7, m + z + c) in b.d and (a, c) != (0, 0) for a in (-1, 0, 1) for c in (-1, 0, 1))
        if beside and (5 + x, 7, m + z) not in b.d and abs(x) > 1:
            b.p(5 + x, 7, m + z, V.IRON)  # the lace in the corners between a column and the ring
    for z in (-1, 0, 1):
        for x in (0, 10):
            b.p(x, 1, m + z, V.IRON)
    V.spire(b, 5, m, 10, (5, 4.6, 4, 3), V.DOME, 0)
    b.p(5, 14, m, None)
    V.crystal_room(b, 5, m, 14)
    for x, z in ((0, 2), (2, 4)):
        for side in (x, 10 - x):
            for way in (-z, z):
                b.d.setdefault((side, 10, m + way), V.DOME), b.p(side, 11, m + way, "lightning_rod[facing=up]") if (side, 11, m + way) not in b.d else None
    stand(r, b)
    drops(r, m, LINK, HANGS, (5, 13, 4))
    strands(r, *((x, 7, m + z, long) for x, z, long in ((4, 5, 2), (6, 5, 1), (4, -5, 1), (6, -5, 2), (0, 0, 2), (10, 0, 3))))
    wayside(r, (3, 0, True), (7, 0, False), (10, 0, True), (11, 0, False), (16, 0, True))
    finish(r)
    return r


def avenue():
    """A palm house over the road: a tall glass hall between two low ones full of plants, all in white iron, with
    a crystal under glass at the top."""
    def ground(off, near):
        return SETT if off == 5 else KERB if off >= 6 else bricked(off, near)

    r = paved(15, LAMPS, 11, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 14, 13)
    for z in (6, 7, 8):  # a flower bed in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "flower bed")
    m, b = r.deep - 5, B()
    zs = range(m - 4, m + 5)
    white = lambda z: V.TRIM if (z - m) % 4 == 0 else None
    vault(b, 15, zs, [*((0, y) for y in range(4, 8)), (1, 8), (2, 9), (3, 9)], white)
    vault(b, 15, zs, [*((3, y) for y in range(10, 15)), (4, 15), (5, 16), (6, 16), (7, 16)], white)
    for z in zs:
        for x in (0, 14):
            b.box(x, 1, z, x, 2, z, V.FOOT), b.p(x, 3, z, V.TRIM)
        for x in (3, 11):
            b.p(x, 9, z, V.TRIM)
            if (z - m) % 4 == 0:
                column(b, x, z, 8)
    for z in (m - 4, m + 4):
        for x in (1, 2, 12, 13):  # the low halls' ends
            b.box(x, 1, z, x, 2, z, V.FOOT), b.p(x, 3, z, V.TRIM), b.box(x, 4, z, x, 7 if x in (1, 13) else 8, z, V.GLASS)
        b.box(3, 10, z, 11, 10, z, V.TRIM)
        for y, half in ((11, 3), (12, 3), (13, 3), (14, 3), (15, 2)):  # the fan window over the way in
            for x in range(-half, half + 1):
                b.p(7 + x, y, z, V.TRIM if x == 0 or y == 13 and abs(x) < 3 else V.GLASS)
        for x in (4, 5, 9, 10):
            b.p(x, 9, z, V.IRON)
        for x in (4, 10):
            b.p(x, 8, z, V.IRON)
        b.p(7, 17, z, V.TRIM), b.p(7, 18, z, "lightning_rod[facing=up]")
        b.p(7, 13, z, "amethyst_block")
    for z in zs:
        if (7, 17, z) not in b.d:
            b.p(7, 17, z, V.IRON)
    V.crystal_room(b, 7, m, 17)
    stand(r, b)
    drops(r, m, LINK, HANGS, (7, 16, 6))
    drops(r, m - 2, LINK, HANGS, (5, 15, 5))
    drops(r, m + 2, LINK, HANGS, (9, 15, 4))
    strands(r, *((x, y, m + z, long) for x, y, z, long in ((3, 8, 2, 3), (11, 8, -2, 4), (4, 14, 0, 5), (10, 14, 0, 3), (4, 14, -3, 2), (3, 8, -2, 2), (11, 8, 2, 2))))
    for x in (1, 2, 12, 13):
        for z in range(m - 3, m + 4):
            r.plant((x, z, SOIL, ("flowering_azalea", "potted")))
    wayside(r, (3, 0, True), (7, 0, False), (10, 0, True), (11, 0, False), (16, 0, True))
    finish(r)
    return r


def crossing():
    return square(lambda a, b: KERB if a == b == 4 else SETT if min(a, b) == 2 else BRICK, KERB, CURB)


def doorway():
    return door(("bricks", "door path"), KERB, ("bricks", "gate"), ("lantern", "door lamp"))


TRUNK = ("chest[facing=south]", "crate")
BOOKS = ("bookshelf", "books")
CHEST = ("spruce_planks", "trunk")
TUB = ("bricks", "gate")
FLOWERS = ("flowering_azalea_leaves[persistent=true]", "flower bed")
ARM_REST = ("polished_blackstone_wall", "lamp foot")


def luggage():
    """Trunks left at the side of the road."""
    return thing(3, 1, {(0, 1, 0): TRUNK, (1, 1, 0): CHEST, (1, 2, 0): TRUNK, (2, 1, 0): TRUNK}, 2)


def book_barrow():
    """A bookseller's barrow under a small awning."""
    shelf = {(x, 1, 0): BOOKS for x in (0, 1, 2)} | {(x, 2, 0): BOOKS for x in (0, 1)}
    top = {(x, 3, 0): ("dark_oak_slab[type=bottom]", "bench") for x in (0, 1)}
    return thing(3, 1, {**shelf, **top, (2, 2, 0): ("lantern", "street lamp")}, 2)


def railing():
    """Iron railings around a bush."""
    return thing(4, 1, {(0, 1, 0): IRON, (3, 1, 0): IRON, (1, 1, 0): FLOWERS, (2, 1, 0): FLOWERS}, 2)


def bench():
    return thing(4, 1, seat(("dark_oak", "bench"), ARM_REST), 3)


def flower_tubs():
    return thing(3, 1, {(0, 1, 0): TUB, (0, 2, 0): FLOWERS, (2, 1, 0): TUB, (2, 2, 0): FLOWERS}, 2)


def post_box():
    """A round red box on a dark foot."""
    return thing(1, 1, {(0, 1, 0): ("polished_blackstone", "box foot"), (0, 2, 0): ("red_concrete", "post box"), (0, 3, 0): ("polished_blackstone_slab[type=bottom]", "box foot")}, 2)


def coal():
    pile = {(x, 1, 0): ("coal_block", "coal") for x in (0, 1, 2)}
    return thing(4, 2, {**pile, (1, 2, 0): ("coal_block", "coal"), (1, 1, 1): ("coal_block", "coal"), (3, 1, 0): ("iron_bars[south=true,north=true]", "rail")})


def barrow():
    """A flower seller's barrow. Its wheels are the open trapdoors on its side."""
    bed = {(x, 1, z): ("spruce_slab[type=top]", "trunk") for x in (1, 2, 3) for z in (0, 1)}
    wheels = {(x, 1, 2): ("dark_oak_trapdoor[facing=south,half=bottom,open=true]", "wheel") for x in (1, 3)}
    return thing(5, 3, {**bed, **wheels, **{(x, 2, z): FLOWERS for x in (1, 3) for z in (0, 1)}, (2, 2, 0): FLOWERS, (0, 1, 0): IRON, (0, 1, 1): IRON}, 2)


def news_stand():
    """A small dark hut with an awning over its counter."""
    wood, cloth = ("dark_oak_planks", "bench"), ("white_wool", "awning")
    walls = {(x, y, 0): wood for x in range(4) for y in (1, 2, 3)} | {(x, y, 1): wood for x in (0, 3) for y in (1, 2, 3)}
    counter = {(1, 1, 1): wood, (2, 1, 1): wood, (1, 2, 1): ("dark_oak_slab[type=bottom]", "bench")}
    top = {(x, 4, z): ("dark_oak_slab[type=bottom]", "bench") for x in range(4) for z in (0, 1)}
    return thing(4, 3, {**walls, **counter, **top, **{(x, 3, 2): cloth if x % 2 else ("red_wool", "red awning") for x in range(4)}, (2, 3, 1): HANGS})


THINGS = pieces(luggage, book_barrow, railing, bench, flower_tubs, post_box, coal, barrow, news_stand)


MARKS = [
    (4, [(0, 0, 0, "brick_wall", "plot post")]),
    (3, [(0, 0, 0, "bricks", "plot stone"), (0, 1, 0, "brick_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "brick_slab[type=bottom]", "plot slab")]),
    (4, [(0, 0, 0, "nether_brick_fence", "plot stake"), (1, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "brick_wall", "plot post"), (1, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "azalea", "plot bush")]),
    *boulders(("bricks", "plot stone"), ("brick_slab[type=bottom]", "plot slab")),
]


def plot_marks_a():
    return plot_marks(MARKS, 5)


def plot_marks_b():
    return plot_marks(MARKS, 17)


def plot_marks_c():
    return plot_marks(MARKS, 31)


def empty():
    return empty_plot(("bricks", "door path"), ("bricks", "site stones"), ("smooth_stone_slab[type=bottom]", "site step"), ("nether_brick_fence", "site post"), ("lantern", "door lamp"), lambda way: ("nether_brick_fence", "site post"), ("bricks", "site stones"))


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty)
STONES = {0: ["stone_bricks"], 50: [("stone_bricks", 70), ("cracked_stone_bricks", 30)], 100: [("stone_bricks", 20), ("cracked_stone_bricks", 30), ("mossy_stone_bricks", 50)]}
ROWS = {
    "plot filler": {"patch": 1, 0: [("air", 15), ("fern", 25), ("bricks", 25), ("brick_slab", 20), ("azalea", 15)], 100: [("air", 10), ("fern", 30), ("mud_bricks", 30), ("mossy_stone_brick_slab", 30)]},
    "plot weeds": {"patch": 1, 0: [("air", 45), ("fern", 35), ("azure_bluet", 10), ("pink_tulip", 10)], 50: [("air", 25), ("fern", 45), ("short_grass", 20), ("moss_carpet", 10)], 100: [("fern", 45), ("short_grass", 20), ("moss_carpet", 20), ("dead_bush", 15)]},
    "plot stone": {"patch": 1, 0: [("bricks", 75), ("mud_bricks", 25)], 50: [("bricks", 50), ("mud_bricks", 50)], 100: [("bricks", 25), ("mud_bricks", 45), ("mossy_stone_bricks", 30)]},
    "plot slab": {"patch": 1, 0: [("brick_slab", 75), ("mud_brick_slab", 25)], 50: [("brick_slab", 50), ("mud_brick_slab", 50)], 100: [("brick_slab", 25), ("mud_brick_slab", 45), ("mossy_stone_brick_slab", 30)]},
    "plot post": {"patch": 1, 0: [("brick_wall", 75), ("granite_wall", 25)], 50: [("brick_wall", 50), ("granite_wall", 50)], 100: [("brick_wall", 25), ("granite_wall", 45), ("mossy_stone_brick_wall", 30)]},
    "plot stake": {"patch": 1, 0: ["nether_brick_fence"]},
    "plot bush": {"patch": 1, 0: [("azalea", 55), ("flowering_azalea", 45)], 50: ["azalea"], 100: [("azalea", 60), ("dead_bush", 40)]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 2, 0: ["bricks"], 50: [("bricks", 75), ("mud_bricks", 25)], 100: [("bricks", 45), ("mud_bricks", 35), ("mossy_stone_bricks", 20)]},
    "site step": {"patch": 2, 0: ["smooth_stone_slab"], 50: [("smooth_stone_slab", 50), ("cobblestone_slab", 50)], 100: [("cobblestone_slab", 40), ("mossy_cobblestone_slab", 60)]},
    "site post": {"patch": 2, 0: ["nether_brick_fence"]},
    "lane": mossy(["mud_bricks"], [("mud_bricks", 65), ("coarse_dirt", 35)], [("mud_bricks", 30), ("coarse_dirt", 70)]),
    "road": mossy(["bricks"], [("bricks", 75), ("mud_bricks", 25)], [("bricks", 45), ("mud_bricks", 55)]),
    "road middle": STONES,
    "road edge": {"patch": 1, 0: ["smooth_stone"], 50: [("smooth_stone", 60), ("andesite", 40)], 100: [("smooth_stone", 15), ("andesite", 45), ("mossy_cobblestone", 40)]},
    "lamp foot": {},
    "lamp post": {},
    "street lamp": lanterns(),
    "gate": {50: [("bricks", 85), ("mud_bricks", 15)], 100: [("bricks", 50), ("mud_bricks", 50)]},
    "chain": {},
    "gate roof": {
        "patch": 2,
        50: [("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28)],
        100: [("deepslate_tiles", 40), ("cracked_deepslate_tiles", 35), ("cobbled_deepslate", 25)],
    },
    "gate copper": {
        "patch": 2,
        50: [("waxed_weathered_cut_copper", 40), ("waxed_oxidized_cut_copper", 60)],
        100: [("waxed_oxidized_cut_copper", 80), ("dark_prismarine", 20)],
    },
    "gate iron": {},
    "gate glass": {"patch": 2, 50: [("glass", 75), ("white_stained_glass", 25)], 100: [("glass", 35), ("white_stained_glass", 30), ("light_gray_stained_glass", 35)]},
    "gate window": {"patch": 1, 50: [("shroomlight", 50), ("spruce_planks", 50)], 100: ["dark_oak_planks"]},
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "tame vines": {"patch": 2, 0: [("cave_vines_plant[berries=true]", 65), ("cave_vines_plant[berries=false]", 35)], 50: [("cave_vines_plant[berries=true]", 30), ("cave_vines_plant[berries=false]", 70)], 100: [("pale_hanging_moss", 70), ("air", 30)]},
    "bed": {},
    "potted": {"patch": 1, 0: [("flowering_azalea", 60), ("open_eyeblossom", 40)], 50: [("azalea", 60), ("fern", 40)], 100: ["fern"]},
    "bed plants": {
        "patch": 1,
        0: [("allium", 25), ("open_eyeblossom", 25), ("medium_amethyst_bud[facing=up]", 20), ("flowering_azalea", 30)],
        50: [("azalea", 30), ("fern", 30), ("open_eyeblossom", 15), ("air", 25)],
        100: [("fern", 50), ("leaf_litter", 30), ("air", 20)],
    },
    "flower bed": {50: ["azalea_leaves"], 100: [("azalea_leaves", 50), ("pale_oak_leaves", 50)]},
    "door path": {"patch": 1, 50: [("bricks", 70), ("mud_bricks", 30)], 100: [("bricks", 35), ("mud_bricks", 35), ("moss_block", 30)]},
    "door lamp": lanterns(),
    "curb": {
        "patch": 2,
        50: [("smooth_stone_slab", 60), ("andesite_slab", 40)],
        100: [("smooth_stone_slab", 15), ("andesite_slab", 25), ("mossy_cobblestone_slab", 60)],
    },
    "crate": {"patch": 1, 100: [("chest", 70), ("air", 30)]},
    "books": {"patch": 1, 50: [("bookshelf", 75), ("chiseled_bookshelf", 25)], 100: [("bookshelf", 25), ("chiseled_bookshelf", 75)]},
    "trunk": {50: [("spruce_planks", 60), ("dark_oak_planks", 40)], 100: ["dark_oak_planks"]},
    "bench": {},
    "wheel": {},
    "box foot": {100: ["polished_blackstone_bricks"]},
    "post box": {50: [("red_concrete", 60), ("red_terracotta", 40)], 100: ["red_terracotta"]},
    "coal": {"patch": 1, 100: [("coal_block", 70), ("moss_block", 30)]},
    "awning": {50: ["light_gray_wool"], 100: [("light_gray_wool", 60), ("air", 40)]},
    "red awning": {50: ["red_wool"], 100: [("red_wool", 60), ("air", 40)]},
    **overgrown(),
}
# What the palettes for one part of the era have instead: rough stone among the first bricks, cream edges by the last.
PARTS = {
    "Early": {
        "road": mossy([("bricks", 75), ("cobblestone", 25)], [("bricks", 65), ("cobblestone", 35)], [("bricks", 45), ("cobblestone", 55)]),
        "road edge": {"patch": 1, 0: [("cobblestone", 60), ("stone_bricks", 40)], 50: [("cobblestone", 45), ("stone_bricks", 25), ("mossy_cobblestone", 30)], 100: [("cobblestone", 25), ("mossy_cobblestone", 75)]},
        "gate copper": {"patch": 2, 0: ["deepslate_tiles"], 50: [("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28)], 100: [("deepslate_tiles", 40), ("cracked_deepslate_tiles", 60)]},
        "curb": {"patch": 2, 0: ["cobblestone_slab"], 50: [("cobblestone_slab", 65), ("mossy_cobblestone_slab", 35)], 100: [("cobblestone_slab", 30), ("mossy_cobblestone_slab", 70)]},
    },
    "Late": {
        "road edge": {"patch": 1, 0: ["cut_sandstone"], 50: [("cut_sandstone", 60), ("sandstone", 40)], 100: [("cut_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]},
        "gate copper": {"patch": 2, 0: ["waxed_oxidized_cut_copper"], 50: [("waxed_oxidized_cut_copper", 80), ("dark_prismarine", 20)], 100: [("waxed_oxidized_cut_copper", 55), ("dark_prismarine", 45)]},
    },
}
LABELS = [*ROWS, "gate trim"]


def rows(blocks):
    """The gates have the same stone as the buildings."""
    return {**ROWS, "gate trim": blocks["trim"]}
