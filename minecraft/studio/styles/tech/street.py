"""The High-tech streets: big pale slabs with lights set in the ground, and thin steel frames."""

from streets import boulders, bulbs, city_gates, court, dead_end, doorway as door, empty_plot, gem_floor, gem_rows, LAMPS, mossy, overgrown, paved, pieces, plot, plot_marks, ring, rounded, sector, square, thing, whole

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
    r.up = [(3, 5)]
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
    r.up = [(3, 6)]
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
    r.up = [(3, 6)]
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
    r.up = [(3, 7)]
    return r


def hoop(r, z, middle, up, radius, block):
    """A round of blocks standing on the road, as much of it as is above the ground."""
    for x in range(-radius, radius + 1):
        for y in range(1 - up, radius + 1):
            if radius - 0.6 < (x * x + y * y) ** 0.5 <= radius + 0.4:
                r.put(middle + x, up + y, z, *block)


def light_ring(x, z):
    """A round of light set in white."""
    n = ring(x, z)
    return None if n > 3 else EDGE if n in (0, 3) else SPOT if n == 2 else SLAB


def avenue():
    """A great ring over the road with light all round the inside, a core on top, and four lit masts holding it."""
    r = paved(15, LAMPS, 7, slabs(7), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    r.inlay(7, 3, light_ring)
    r.plant(*((x, z, ("grass_block",), ("fern", "flower bed")) for x in (1, 13) for z in range(5, 10)))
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
    r.up = [(4, 5)]
    return r


def crossing():
    return square(lambda a, b: SPOT if a == b == 2 else SEAM if 3 in (a, b) else SLAB, EDGE, CURB)


def doorway():
    return door(("smooth_quartz", "door path"), ("smooth_stone", "road line"), ("iron_block", "gate"), ("sea_lantern", "door lamp"))


GREEN = ("azalea_leaves[persistent=true]", "flower bed")
BOX = ("smooth_quartz", "door path")


def planter():
    return thing(1, 1, {(0, 1, 0): BOX, (0, 2, 0): GREEN}, 2)


def light():
    """A low light that shows where the road goes."""
    return thing(1, 1, {(0, 1, 0): LAMP})


THINGS = pieces(planter, light)


# The walls that close a street: b is a box to plant in, g what grows in it, v what creeps over the wall with age.
END = KEY | {"b": BOX, "g": GREEN, "v": ("azalea_leaves[persistent=true]", "wall green")}


def lane_end():
    """The blade and the core of its gate, joined by a low pane."""
    return dead_end(5, ["Q    ", "QLLLC", "QGGGC", "SSSSS"], END, [" v   ", " g  t", " b  S"])


def street_end():
    """The frame of light, closed and only as high as you can reach."""
    return dead_end(7, [
        "Q     Q",
        "QLLCLLQ",
        "QGGGGGQ",
        "QGGGGGQ",
        "SSSSSSS",
    ], END, [" v   v ", " g   g ", " b   b "])


def main_street_end():
    """The same sweep up to a tall core, with glass under it down to the ground."""
    return dead_end(9, [
        "        Q",
        "      QQC",
        "   QQQLLC",
        "QQQLLLGGC",
        "QLLGGGGGC",
        "SSSSSSSSS",
    ], END, ["         ", " v       ", " vv   t  ", " gg  tS  ", " bb  Sb  "])


def high_street_end():
    """Two low fins cut at a slant, and the row of cores between them."""
    return dead_end(11, [
        "Q         Q",
        "QL       LQ",
        "QLQ     QLQ",
        "QLQLLLLLQLQ",
        "QLQGCGCGQLQ",
        "QLQGCGCGQLQ",
        "SSSSSSSSSSS",
    ], END, [" v       v ", "    t t    ", " g  S S  g ", " b  b b  b "])


def avenue_end():
    """The top of the great ring, sunk into the ground, with a burst of crystal in it, between two lit masts."""
    return dead_end(15, [
        "     QQQQQ     ",
        "L  QQLLLLLQQ  L",
        "C QLLGGCGGLLQ C",
        "C QLGGGCGGGLQ C",
        "CQLGGCGCGCGGLQC",
        "CQLGGCCCCCGGLQC",
        "SSSSSSSSSSSSSSS",
    ], END, ["  v         v  ", "  vv  t t  vv  ", "  gg  S S  gg  ", "  bb  bbb  bb  "])


ENDS = pieces(lane_end, street_end, main_street_end, high_street_end, avenue_end)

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


FLOOR = gem_floor("concrete")


def plaza():
    """The gem as one cube inside another, the way it turns itself inside out, in color set between white
    slabs."""
    def ground(x, z):
        far, (side, off) = max(abs(x), abs(z)), sector(x, z)
        if far <= 9:
            if far in (0, 4, 9) or far > 4 and off < 0.5:
                return EDGE
            return FLOOR[side] if far > 4 else FLOOR[(side + 4) % 8]
        if abs(x) == 3:
            return SPOT if z % 4 == 1 else SEAM
        return SEAM if abs(x) > 3 and z % 6 == 0 else SLAB

    r = court(rounded(6), ground, EDGE, CURB)
    for x, z in ((1, 7), (1, 17), (4, 26)):
        r.both(x, 1, z, *STEEL)
        r.both(x, 2, z, *LAMP)
    for z in (2, r.deep - 5):
        r.both(3, 1, z, *BOX)
        r.both(3, 2, z, *GREEN)
    r.cover()
    return r


# Two thin white blades that lean in around the gem, with a line of light along the inside.
CITY_GATES = {
    15: (12, [
        "   Q    ",
        "  QL    ",
        " QL     ",
        "QL      ",
        "QL      ",
        "QL      ",
        "QL      ",
        "QQL     ",
        " QQL    ",
        "  QQQQQQ",
        " QQ1234C",
        "QQL     ",
        "QQ      ",
        "Q       ",
        "Q       ",
        "Q       ",
        "Q       ",
        "Q       ",
        "QQ      ",
    ]),
    11: (10, [
        "  Q   ",
        " QL   ",
        "QL    ",
        "QL    ",
        "QL    ",
        "QQL   ",
        " QQL  ",
        "  QQQQ",
        "Q1234C",
        "QL    ",
        "Q     ",
        "Q     ",
        "Q     ",
        "Q     ",
        "Q     ",
        "QQ    ",
    ]),
    9: (8, [
        " Q   ",
        "Q    ",
        "Q    ",
        "Q    ",
        "Q    ",
        "QQ   ",
        " QQQQ",
        "1234C",
        "QL   ",
        "Q    ",
        "Q    ",
        "Q    ",
        "Q    ",
        "Q    ",
    ]),
    7: (7, [
        " Q  ",
        "Q   ",
        "Q   ",
        "Q   ",
        "QQ  ",
        "QQQC",
        "QL  ",
        "1   ",
        "2   ",
        "3   ",
        "4   ",
        "Q   ",
    ]),
    5: (6, [
        "Q  ",
        "QQC",
        "1  ",
        "2  ",
        "3  ",
        "4  ",
        "Q  ",
    ]),
}


PIECES = THINGS | ENDS | pieces(lane, street, main_street, high_street, avenue, crossing, plaza, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)
PALE = [("smooth_quartz", 60), ("polished_diorite", 40)], [("smooth_quartz", 20), ("polished_diorite", 35), ("diorite", 45)]


ROWS = gem_rows("concrete") | {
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
    "wall green": {"patch": 2, 0: ["air"], 50: [("azalea_leaves", 55), ("air", 45)], 100: [("azalea_leaves", 90), ("air", 10)]},
    "door path": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "door lamp": bulbs("sea_lantern"),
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
