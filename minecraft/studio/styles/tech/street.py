"""The High-tech streets: big pale slabs with lights set in the ground, and thin steel frames."""

from streets import LAMPS, Road, bulbs, doorway as door, boulders, empty_plot, mossy, overgrown, paved, pieces, plot, plot_marks, square, thing, whole

SLAB = ("light_gray_concrete", "road")
SEAM = ("smooth_stone", "road line")
EDGE = ("smooth_quartz", "road edge")
CURB = ("smooth_quartz_slab[type=bottom]", "curb")
SPOT = ("sea_lantern", "ground light")
STEEL = ("iron_block", "gate")
GLASS = ("light_gray_stained_glass", "gate glass")
POST = ("iron_bars", "lamp post")
ARM = ("smooth_quartz_slab[type=bottom]", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
RIB = ("smooth_quartz", "gate rib")
CORE = ("amethyst_block", "crystal")
SHARD = ("amethyst_cluster[facing=up]", "crystal tip")
CLEAR = ("light_blue_stained_glass", "core glass")
# What the gates are drawn with: white ribs, strips of light, and crystals kept behind glass.
KEY = {"S": STEEL, "Q": RIB, "L": LAMP, "G": CLEAR, "C": CORE, "t": SHARD, "B": POST}


def lamp(r, x, z, inward):
    """A thin mast with a flat light on one side."""
    for y in (1, 2, 3, 4):
        r.put(x, y, z, *POST)
    r.put(x, 5, z, *ARM)
    r.put(x + inward, 5, z, *LAMP)


def slabs(entrance):
    """Slabs four long with a seam between them, and a light in the edge at every seam."""

    def ground(off, near):
        seam = near > entrance and (near - entrance) % 4 == 0
        if off == 0:
            return SPOT if seam or near == 0 else EDGE
        return SEAM if seam or near == 0 or off == 3 else SLAB

    return ground


def lane():
    """One white blade, one core behind glass, and a strip of light from one to the other."""
    r = paved(5, LAMPS, 3, lambda off, near: SEAM if near == 0 else EDGE if off == 0 else SLAB, EDGE, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *STEEL)
        r.put(x, 2, z, *LAMP)
    m = r.deep - 2
    r.faces(m, 0, ["Q    ", "Q    ", "QLLLL", *["Q   C"] * 5, "S   S"], KEY)
    r.faces(m, 1, ["Q    ", "QQQQQ", *["Q   G"] * 5, "S   S"], KEY)
    r.cover()
    return r


def street():
    """A frame of light held in a white one."""
    r = paved(7, LAMPS, 3, slabs(3), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    m = r.deep - 2
    r.faces(m, 0, [
        "Q      ",
        "QQ     ",
        "QQQQQQQ",
        "QLLCLLQ",
        *["QL   LQ"] * 6,
        "SS   SS",
    ], KEY)
    r.faces(m, 1, ["QQQQQQQ", "Q  G  Q", *["Q     Q"] * 6, "S     S"], KEY)
    r.cover()
    return r


def main_street():
    """A glass roof that sweeps up from one side of the road to a tall core on the other."""
    r = paved(9, LAMPS, 5, slabs(5), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    m = r.deep - 3
    sweep = ["      QQQ", "    QQQ  ", "  QQQ    ", "QQQ      "]
    r.faces(m, 2, [
        "        Q",
        "        Q",
        *[row[:8] + "G" for row in sweep],
        *["Q       G"] * 6,
        "S       S",
    ], KEY)
    for out, over in ((1, "G"), (0, "L")):
        r.faces(m, out, [
            "        Q",
            *[row[:8].replace("Q", over) + "C" for row in sweep],
            *["        C"] * 6,
            "        S",
        ], KEY)
    r.cover()
    return r


def high_street():
    """Two fins cut at a slant with light down the inside, and a row of cores on the bridge between them."""
    r = paved(11, LAMPS, 5, slabs(5), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    m = r.deep - 3
    r.faces(m, 0, [
        "Q         Q",
        "Q         Q",
        "QL       LQ",
        "QL       LQ",
        "QLQ     QLQ",
        "QLQ t t QLQ",
        "QLQGCGCGQLQ",
        "QLQGCGCGQLQ",
        "QLSSSSSSSLQ",
        *["QL       LQ"] * 7,
        "SS       SS",
    ], KEY)
    r.faces(m, 1, [
        "Q         Q",
        "Q         Q",
        "Q         Q",
        "Q Q     Q Q",
        "Q Q     Q Q",
        "Q QGGGGGQ Q",
        "Q QGGGGGQ Q",
        "Q QQQQQQQ Q",
        *["Q         Q"] * 7,
        "S         S",
    ], KEY)
    r.faces(m, 2, [*["Q         Q"] * 9, "S         S"], KEY)
    r.cover()
    return r


def hoop(r, z, middle, up, radius, block):
    """A round of blocks standing on the road, as much of it as is above the ground."""
    for x in range(-radius, radius + 1):
        for y in range(1 - up, radius + 1):
            if radius - 0.6 < (x * x + y * y) ** 0.5 <= radius + 0.4:
                r.put(middle + x, up + y, z, *block)


def avenue():
    """A great ring over the road with light all round the inside, a core on top, and four lit masts holding it."""
    r = paved(15, LAMPS, 7, slabs(7), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    for z in range(5, 10):  # a strip of tall grass set in the slabs, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "fern", "flower bed")
    m = r.deep - 4
    for z in (m - 1, m, m + 1):
        hoop(r, z, 7, 5, 7, RIB)
    hoop(r, m, 7, 5, 6, LAMP)
    r.faces(m, 2, [
        *["Q             Q"] * 7,
        *["S             S"] * 2,
    ], KEY)
    r.faces(m, 3, [
        "L             L",
        *["B             B"] * 5,
        "Q             Q",
        *["C             C"] * 5,
        "Q             Q",
        "S             S",
    ], KEY)
    r.faces(m, 0, [
        "       t       ",
        "      GCG      ",
        "      GCG      ",
        "     QQQQQ     ",
        *["               "] * 12,
    ], KEY)
    r.faces(m, 1, [
        "       G       ",
        "       G       ",
        "      QQQ      ",
        *["               "] * 12,
    ], KEY)
    r.cover()
    return r


def crossing():
    return square(lambda a, b: SPOT if a == b == 2 else SEAM if 3 in (a, b) else SLAB, EDGE, CURB)


def doorway():
    return door(("smooth_quartz", "door path"), ("smooth_stone", "road line"), ("iron_block", "gate"), ("sea_lantern", "door lamp"))


GREEN = ("azalea_leaves[persistent=true]", "flower bed")
BOX = ("smooth_quartz", "door path")
WHITE_BOX = ("white_shulker_box[facing=south]", "parcel")
PARCEL = ("light_gray_shulker_box[facing=south]", "parcel")
SIGNAL = ("orange_shulker_box[facing=up]", "parcel")


def bench():
    """A plain slab on two steel feet."""
    top = {(x, 1, 0): ("smooth_quartz_slab[type=top]", "lamp arm") for x in (1, 2)}
    return thing(4, 1, {**top, (0, 1, 0): STEEL, (3, 1, 0): STEEL}, 3)


def planter():
    return thing(4, 1, {(x, y, 0): BOX if y == 1 else GREEN for x in range(4) for y in (1, 2)}, 3)


def lights():
    """Low lights that show where the road goes."""
    return thing(3, 1, {(x, y, 0): STEEL if y == 1 else LAMP for x in (0, 2) for y in (1, 2)}, 2)


def charger():
    """A post to charge at, with a lit face."""
    return thing(2, 1, {(0, 1, 0): BOX, (0, 2, 0): LAMP, (0, 3, 0): ARM, (1, 1, 0): POST}, 2)


def bikes():
    """A rack of steel hoops."""
    return thing(5, 1, {(x, 1, 0): ("iron_bars[north=true,south=true]", "lamp post") for x in (0, 2, 4)} | {(x, 1, 0): GREEN for x in (1, 3)}, 1)


def lockers():
    """A wall of parcel lockers with a light over it."""
    doors = {(x, y, 0): PARCEL if (x + y) % 2 else WHITE_BOX for x in range(4) for y in (1, 2)}
    return thing(4, 1, {**doors, **{(x, 3, 0): LAMP if x in (1, 2) else STEEL for x in range(4)}}, 3)


def parcels():
    """Parcels waiting on a low slab."""
    return thing(3, 1, {(0, 1, 0): WHITE_BOX, (1, 1, 0): PARCEL, (1, 2, 0): WHITE_BOX, (2, 1, 0): SIGNAL}, 2)


def info():
    """A thin screen that says where everything is."""
    glass = {(x, 2, 0): ("light_blue_stained_glass", "screen") for x in (1, 2)}
    return thing(4, 1, {**glass, **{(x, y, 0): STEEL for x in (0, 3) for y in (1, 2)}, **{(x, 3, 0): STEEL for x in range(4)}, (1, 1, 0): STEEL, (2, 1, 0): STEEL}, 2)


def shelter():
    """A glass shelter with a seat in it."""
    legs = {(x, y, 0): STEEL for x in (0, 4) for y in (1, 2, 3)}
    back = {(x, y, 0): GLASS for x in (1, 2, 3) for y in (2, 3)}
    seats = {(x, 1, 0): BOX for x in (1, 2, 3)}
    roof = {(x, 4, z): STEEL if z == 0 else ("smooth_quartz_slab[type=bottom]", "lamp arm") for x in range(5) for z in (0, 1)}
    return thing(5, 2, {**legs, **back, **seats, **roof, (2, 4, 0): LAMP}, 2)


THINGS = pieces(bench, planter, lights, charger, bikes, lockers, parcels, info, shelter)


MARKS = [
    (4, [(0, 0, 0, "diorite", "plot stone")]),
    (4, [(0, 0, 0, "diorite_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "diorite_wall", "plot post")]),
    (3, [(0, 0, 0, "diorite", "plot stone"), (0, 1, 0, "end_rod[facing=up]", "plot light")]),
    (3, [(0, 0, 0, "lightning_rod[facing=up]", "plot rod")]),
    (2, [(0, 0, 0, "diorite", "plot stone"), (1, 0, 0, "diorite_slab[type=bottom]", "plot slab")]),
    (2, [(0, 0, 0, "stone_button[face=floor,facing=north]", "plot pebbles"), (1, 0, 1, "stone_button[face=floor,facing=east]", "plot pebbles")]),
    *boulders(("diorite", "plot stone"), ("diorite_slab[type=bottom]", "plot slab")),
]


def plot_marks_a():
    return plot_marks(MARKS, 2)


def plot_marks_b():
    return plot_marks(MARKS, 13)


def plot_marks_c():
    return plot_marks(MARKS, 41)


def empty():
    return empty_plot(("smooth_quartz", "door path"), ("smooth_quartz_slab[type=bottom]", "site stones"), ("smooth_stone_slab[type=bottom]", "site step"), ("smooth_quartz", "site post"), ("smooth_quartz_slab[type=bottom]", "site stones"), lambda way: ("end_rod[facing=" + ("east" if way == "x" else "south") + "]", "site rope"), ("light_gray_concrete", "site goods"))


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty)
PALE = [("smooth_quartz", 60), ("polished_diorite", 40)], [("smooth_quartz", 20), ("polished_diorite", 35), ("diorite", 45)]


ROWS = {
    "plot filler": {"patch": 1, 0: [("air", 15), ("short_grass", 25), ("diorite", 30), ("diorite_slab", 30)], 100: [("air", 10), ("short_grass", 35), ("andesite", 25), ("andesite_slab", 30)]},
    "plot weeds": {"patch": 1, 0: [("air", 55), ("short_grass", 45)], 50: [("air", 30), ("short_grass", 55), ("fern", 15)], 100: [("short_grass", 50), ("fern", 15), ("moss_carpet", 20), ("dead_bush", 15)]},
    "plot stone": {"patch": 1, 0: [("diorite", 40), ("calcite", 35), ("light_gray_concrete", 25)], 50: [("diorite", 50), ("calcite", 20), ("andesite", 30)], 100: [("diorite", 30), ("andesite", 45), ("tuff", 25)]},
    "plot slab": {"patch": 1, 0: [("diorite_slab", 70), ("smooth_quartz_slab", 30)], 50: [("diorite_slab", 70), ("andesite_slab", 30)], 100: [("diorite_slab", 30), ("andesite_slab", 45), ("tuff_slab", 25)]},
    "plot post": {"patch": 1, 0: ["diorite_wall"], 50: [("diorite_wall", 65), ("andesite_wall", 35)], 100: [("diorite_wall", 30), ("andesite_wall", 45), ("tuff_wall", 25)]},
    "plot light": {"patch": 1, 0: ["end_rod"], 50: [("end_rod", 65), ("lightning_rod", 35)], 100: [("end_rod", 25), ("lightning_rod", 75)]},
    "plot rod": {"patch": 1, 0: ["lightning_rod"], 50: ["exposed_lightning_rod"], 100: [("weathered_lightning_rod", 50), ("oxidized_lightning_rod", 50)]},
    "plot pebbles": {"patch": 1, 0: ["stone_button"]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 2, 0: ["smooth_quartz_slab"], 50: [("smooth_quartz_slab", 65), ("polished_diorite_slab", 35)], 100: [("smooth_quartz_slab", 25), ("diorite_slab", 75)]},
    "site step": {"patch": 2, 0: ["smooth_stone_slab"], 100: [("smooth_stone_slab", 40), ("andesite_slab", 60)]},
    "site post": {"patch": 2, 0: ["smooth_quartz"], 50: [("smooth_quartz", 65), ("polished_diorite", 35)], 100: [("smooth_quartz", 25), ("diorite", 75)]},
    "site rope": {"patch": 1, 0: ["end_rod"], 100: [("end_rod", 45), ("lightning_rod", 55)]},
    "site goods": {"patch": 2, 0: ["light_gray_concrete"], 100: [("light_gray_concrete", 45), ("andesite", 55)]},
    "road": mossy(["light_gray_concrete"], [("light_gray_concrete", 70), ("andesite", 30)], [("light_gray_concrete", 35), ("andesite", 65)], 0.8),
    "road line": {50: [("smooth_stone", 65), ("stone", 35)], 100: [("smooth_stone", 20), ("stone", 35), ("cobblestone", 45)]},
    "road edge": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "ground light": bulbs("sea_lantern"),
    "lamp post": {},
    "lamp arm": {},
    "street lamp": bulbs("sea_lantern"),
    "gate rib": {50: PALE[0], 100: PALE[1]},
    "gate glass": {100: [("light_gray_stained_glass", 50), ("gray_stained_glass", 50)]},
    "core glass": {50: [("light_blue_stained_glass", 60), ("light_gray_stained_glass", 40)], 100: [("light_gray_stained_glass", 65), ("gray_stained_glass", 35)]},
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "flower bed": {},
    "door path": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "door lamp": bulbs("sea_lantern"),
    "parcel": {},
    "screen": {100: [("light_blue_stained_glass", 50), ("gray_stained_glass", 50)]},
    "curb": {
        "patch": 2,
        50: [("smooth_quartz_slab", 60), ("polished_diorite_slab", 40)],
        100: [("smooth_quartz_slab", 20), ("polished_diorite_slab", 30), ("diorite_slab", 50)],
    },
    **overgrown(0.7),
}
# What the palettes for one part of the era have instead: amber lamps on the first roads, pink lights in the last.
PARTS = {
    "Early": {
        "road line": {0: ["polished_blackstone"], 50: [("polished_blackstone", 70), ("polished_blackstone_bricks", 30)], 100: [("polished_blackstone", 25), ("polished_blackstone_bricks", 35), ("blackstone", 40)]},
        "ground light": bulbs("ochre_froglight"),
        "street lamp": bulbs("ochre_froglight"),
        "door lamp": bulbs("ochre_froglight"),
    },
    "Late": {
        "ground light": bulbs("pearlescent_froglight"),
        "curb": {"patch": 2, 0: ["polished_blackstone_slab"], 50: [("polished_blackstone_slab", 65), ("cobbled_deepslate_slab", 35)], 100: [("polished_blackstone_slab", 25), ("cobbled_deepslate_slab", 75)]},
    },
}
LABELS = [*ROWS, "gate"]


def rows(blocks):
    """The gates are the same steel as the buildings."""
    return {**ROWS, "gate": whole(blocks["frame"])}
