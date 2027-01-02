"""The High-tech streets: big pale slabs with lights set in the ground, and thin steel frames."""

from streets import BULBS, city_gates, court, dead_end, dims, doorway as door, empty_plot, falls, gem_floor, gem_rows, INSIDE, LAMPS, mossy, overgrown, paved, pieces, plot, ring, rounded, sector, square, tall_gate, thing

SLAB = ("light_gray_concrete", "road")
SEAM = ("smooth_stone", "road line")
EDGE = ("smooth_quartz", "road edge")
CURB = ("smooth_quartz_slab[type=bottom]", "curb")
SPOT = ("sea_lantern", "ground light")
STEEL = ("iron_block", "gate")
POST = ("iron_bars", "lamp post")
ARM = ("smooth_quartz_slab[type=bottom]", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
HOLES = "andesite_slab"  # what is left where paving fell apart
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
    """Slabs eight long with a seam between them, and a light in the edge at every seam."""

    def ground(off, near):
        seam = near > entrance and (near - entrance) % 8 == 0
        if off == 0:
            return SPOT if seam or near == 0 else EDGE
        return SEAM if seam or near == 0 else SLAB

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


def low_main_street():
    """The roof that sweeps up to a core on one side, just over your head."""
    return tall_gate(
        main_street(), KEY, ["        Q", "      QQQ", "   QQQL C", "QQQL    C"], "Q       C", "S       S", 5,
        (["        Q", "      QQQ", "   QQQ  G", "QQQ     G"], "Q       G", "S       S"))


def low_high_street():
    """Two fins with a row of cores on the bridge between them."""
    return tall_gate(
        high_street(), KEY, ["Q         Q", "QL GCGCG LQ", "QSSSSSSSSSQ"], "QL       LQ", "SS       SS", 7,
        (["Q         Q", "Q  GGGGG  Q", "QQQQQQQQQQQ"], "Q         Q", "S         S"), 2)


def low_avenue():
    """An arch of light between two pairs of short fins, with crystal behind glass in each, which all grow together."""
    return tall_gate(
        avenue(), KEY,
        (["QCQ    t    QCQ", "QCQ   GCG   QCQ", "QCQ QQQQQQQ QCQ", "QCQQQLLLLLQQQCQ", "QCQQL     LQQCQ"],
         ["Q             Q", "QtQ         QtQ"]),
        "QCQL       LQCQ", "SSSS       SSSS", 6,
        (["QGQ         QGQ", "QGQ   GGG   QGQ", "QGQ QQQQQQQ QGQ", "QGQQQ     QQQGQ", "QGQQ       QQGQ"], "QGQ         QGQ",
         "SSS         SSS", ["Q             Q", "Q Q         Q Q"], "QGQ         QGQ"), 1, "QCQ         QCQ", 3)


def light_ring(x, z):
    """A round of light set in white."""
    n = ring(x, z)
    return None if n > 3 else EDGE if n in (0, 3) else SPOT if n == 2 else SLAB


def avenue():
    """A great arch of light with a core on top, held between two pairs of tall slanted fins. Crystal grows behind glass
    between the two fins of a pair."""
    r = paved(15, LAMPS, 7, slabs(7), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    r.inlay(7, 3, light_ring)
    r.plant(*((x, z, ("grass_block",), ("fern", "flower bed")) for x in (1, 13) for z in range(5, 10)))
    m = r.deep - 4
    for out, (outer, inner) in enumerate(((21, 17), (20, 17), (18, 15), (12, 7))):  # how high each slice of a fin is
        for z in {m - out, m + out}:
            r.fill([0, 1, 2], [1], [z], *STEEL)
            r.fill([0], range(2, outer + 1), [z], *RIB)
            r.fill([2], range(2, inner + 1), [z], *RIB)
            if out == 0:  # a window in the outer side, onto the crystal
                r.fill([0], range(6, 14), [z], *CLEAR)
            if out < 2:
                r.fill([1], range(2, 14 - out), [z], *CORE)
                r.both(1, 14 - out, z, *SHARD)
            elif out == 2:
                r.fill([1], range(2, 15), [z], *CLEAR)
    gone = ["               "] * 8
    r.faces(m, 0, [
        "       t       ",
        "      GCG      ",
        "      GCG      ",
        "     QQQQQ     ",
        "    QQLLLQQ    ",
        "   QQL   LQQ   ",
        *["   QL     LQ   "] * 2,
        *["   L       L   "] * 7,
        "   S       S   ",
    ], KEY)
    r.faces(m, 1, ["      GGG      ", "      GGG      ", "     QQQQQ     ", "    QQ   QQ    ", "   QQ     QQ   ", *["   Q       Q   "] * 2, *gone], KEY)
    r.cover()
    r.up = [(4, 5)]
    return r


def crossing():
    return square(lambda a, b: SPOT if a == b == 2 else SLAB, EDGE, CURB)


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
    """The top of the great ring, sunk into the ground, with a burst of crystal in it, between two more."""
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
        return SLAB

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


PIECES = THINGS | ENDS | pieces(low_main_street, low_high_street, low_avenue, lane, street, main_street, high_street, avenue, crossing, plaza, doorway, plot, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)
PALE = [("smooth_quartz", 60), ("polished_diorite", 40)], [("smooth_quartz", 20), ("polished_diorite", 35), ("diorite", 45)]


def turned(new):
    """A light that goes straight to dark copper, so they turn one after another and many stay as new for long."""
    return dims(new, BULBS[-1])


ROWS = gem_rows("concrete") | {
    INSIDE[1]: turned(INSIDE[0]),
    "site ground": {"patch": 3, "new": ["coarse_dirt"], "worn": [("grass_block", 38), ("moss_block", 62)]},
    "site stones": {"patch": 2, "new": ["smooth_quartz_slab"], "worn": ["diorite_slab"]},
    "site step": {"patch": 2, "new": ["smooth_stone_slab"], "worn": ["andesite_slab"]},
    "site post": {"patch": 2, "new": ["smooth_quartz"], "worn": ["diorite"]},
    "site rope": {"patch": 1, "new": ["end_rod"], "worn": ["lightning_rod"]},
    "site goods": {"patch": 2, "new": ["light_gray_concrete"], "worn": ["andesite"]},
    "road": mossy(["light_gray_concrete"], [("light_gray_concrete", 35), ("andesite", 65)]),
    "road line": {"worn": [("stone", 44), ("cobblestone", 56)]},
    "road edge": {"patch": 3, "worn": PALE[1]},
    "ground light": falls(turned("sea_lantern"), HOLES),
    "lamp post": {},
    "lamp arm": {},
    "street lamp": falls(turned("sea_lantern")),
    "gate rib": {"worn": PALE[1]},
    "gate glass": {"worn": [("light_gray_stained_glass", 50), ("gray_stained_glass", 50)]},
    "core glass": {"worn": [("light_gray_stained_glass", 65), ("gray_stained_glass", 35)]},
    "crystal": {"worn": ["tuff"]},
    "crystal tip": {"worn": ["medium_amethyst_bud"]},
    "flower bed": {},
    "wall green": {"patch": 2, "new": ["air"], "worn": [("azalea_leaves", 90), ("air", 10)]},
    "door path": {"patch": 1, "worn": PALE[1]},
    "door lamp": falls(turned("sea_lantern")),
    "curb": {
        "patch": 2,
        "worn": [("polished_diorite_slab", 38), ("diorite_slab", 62)],
    },
    **overgrown(),
}
# What the palettes for one part of the era have instead: amber lamps on the first roads, pink lights in the last.
PARTS = {
    "Early": {
        "road line": {"new": ["polished_blackstone"], "worn": [("polished_blackstone_bricks", 47), ("blackstone", 53)]},
        "ground light": falls(turned("ochre_froglight"), HOLES),
        "street lamp": falls(turned("ochre_froglight")),
        "door lamp": falls(turned("ochre_froglight")),
    },
    "Late": {
        "ground light": falls(turned("pearlescent_froglight"), HOLES),
        "curb": {"patch": 2, "new": ["polished_blackstone_slab"], "worn": ["cobbled_deepslate_slab"]},
    },
}
LABELS = [*ROWS, "gate"]


def rows(blocks):
    """The gates are the same steel as the buildings."""
    return {**ROWS, "gate": blocks["frame"]}
