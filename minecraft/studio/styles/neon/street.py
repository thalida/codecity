"""The neon streets: dark wet-looking ground, white lines of light, zebra crossings, and tall dark gates
with upturned ends, one line of light, and crystals grown into their holograms."""

from streets import boulders, bulbs, city_gates, court, dead_end, doorway as door, empty_plot, gem_floor, gem_rows, LAMPS, mossy, octagon, overgrown, paved, pieces, plot, plot_marks, sector, slanted, square, thing

DARK = ("polished_deepslate", "road")
KERB = ("black_concrete", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
LINE = ("sea_lantern", "road light")
STRIPE = ("light_gray_concrete", "road paint")
POST = ("black_concrete", "lamp post")
ARM = ("gray_concrete", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
GATE = ("gray_concrete", "gate")
TUBE = ("pearlescent_froglight", "gate light")
TIP = ("gray_concrete_slab[type=bottom]", "gate")
HOLO = ("magenta_stained_glass", "hologram")
CORE = ("amethyst_block", "crystal")
SHARD = ("amethyst_cluster[facing=up]", "crystal tip")
VINE = ("cave_vines_plant[berries=true]", "glow vines")
# What the gates are drawn with.
KEY = {"P": POST, "D": GATE, "T": TUBE, "s": TIP, "H": HOLO, "C": CORE, "t": SHARD, "v": VINE}


def lamp(r, x, z, inward):
    """A tall dark post with a white box of light on a short arm."""
    for y in range(1, 6):
        r.put(x, y, z, *POST)
    r.put(x, 6, z, *ARM)
    r.put(x + inward, 6, z, *ARM)
    r.put(x + inward, 5, z, *LAMP)


def lit(wide, entrance, middle=False):
    """A line of light along each kerb, zebra stripes at the entrance, and dashes down the middle."""

    def ground(off, near):
        if off == 0 or near == 0:
            return KERB
        if off == 1:
            return LINE
        if near in (1, 2):
            return STRIPE if off % 2 == 0 else DARK
        return STRIPE if middle and off == wide // 2 and (near - entrance) % 4 in (1, 2) else DARK

    return ground


def lane():
    """Two posts and a beam that turns up at the ends, with a line of light under it."""
    r = paved(5, LAMPS, 3, lambda off, near: KERB if off == 0 or near == 0 else DARK, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *POST)
        r.put(x, 2, z, *LAMP)
    m = r.deep - 2
    r.faces(m, 0, ["s   s", "DDDDD", "PTTTP", "Pv  P", *["P   P"] * 3], KEY)
    r.cover()
    r.up = [(3, 3)]
    return r


def street():
    """Two beams with a hologram held between them."""
    r = paved(7, LAMPS, 3, lit(7, 3), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    m = r.deep - 2
    r.faces(m, 0, ["s     s", "DDDDDDD", *["PHHHHHP"] * 2, "DDDDDDD", "PTTTTTP", "P    vP", *["P     P"] * 4], KEY)
    r.cover()
    r.up = [(3, 4), (9, 9)]
    return r


# Crystals growing up between two sheets of hologram, for the two gates that have room for them.
GROWN = ["   C   ", " C C C ", " CCCCC ", "CCCCCCC"]
GROVE = ["     C     ", "  C  C  C  ", "  C CCC C  ", " CCCCCCCCC ", "CCCCCCCCCCC"]


def main_street():
    """Crystals growing between two sheets of hologram, over a line of light."""
    r = paved(9, LAMPS, 5, lit(9, 5), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    m = r.deep - 3
    for z, rows in ((m - 1, ["H" * 7] * 4), (m, GROWN), (m + 1, ["H" * 7] * 4)):
        mid = z == m
        r.front(z, ["s       s" if mid else "         ", "DDDDDDDDD", *["P" + row + "P" for row in rows], "DDDDDDDDD", "PTTTTTTTP" if mid else "P       P", "P v   v P" if mid else "P       P", *["P       P"] * 5], KEY)
    r.cover()
    r.up = [(3, 5)]
    return r


def high_street():
    """A hologram on the beam, with a crystal inside it."""
    r = paved(11, LAMPS, 5, lit(11, 5, middle=True), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    m = r.deep - 3
    r.faces(m, 0, [
        "     H     ",
        "    HHH    ",
        "s  HHCHH  s",
        "D   HCH   D",
        "D    H    D",
        "DDDDDDDDDDD",
        " PTTTTTTTP ",
        " P v     P ",
        *[" P       P "] * 5,
        "tP       Pt",
        "CP       PC",
    ], KEY)
    r.faces(m, 1, [
        "     H     ",
        "    HHH    ",
        "     H     ",
        "           ",
        "DDDDDDDDDDD",
        *[" P       P "] * 9,
    ], KEY)
    r.cover()
    r.up = [(3, 6)]
    return r


def avenue():
    """A grove of crystals between two sheets of hologram, on doubled legs with a hologram in each."""
    r = paved(15, LAMPS, 7, lit(15, 7), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    for z in range(5, 10):  # a dark block with light along its foot, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 1, z, *(GATE if x == 7 else ("sea_lantern", "road light")))
        r.put(7, 2, z, "azalea_leaves[persistent=true]", "flower bed")
    m = r.deep - 4
    top = ["s             s", "DD           DD", "DDDDDDDDDDDDDDD"]
    for z, rows in ((m - 1, ["H" * 11] * 5), (m, GROVE), (m + 1, ["H" * 11] * 5)):
        legs = " PHP       PHP " if z == m else " P P       P P "
        under = " PHPTTTTTTTPHP " if z == m else " P P       P P "
        vines = " PHPv     vPHP " if z == m else legs
        r.front(z, [*(top if z == m else ["               "] * 2 + top[2:]), *[" D" + row + "D " for row in rows], "DDDDDDDDDDDDDDD", under, vines, *[legs] * 6], KEY)
    r.faces(m, 2, ["t             t", "C             C"], KEY)
    r.cover()
    r.up = [(3, 5)]
    return r


# The walls that close a street also have leaves in a bed at their foot.
CLOSED = KEY | {"L": ("azalea_leaves[persistent=true]", "flower bed")}


def lane_end():
    """The gate's beam and its line of light, let into a low wall."""
    return dead_end(5, ["s   s", "DDDDD", "DTTTD", "DDDDD"], CLOSED, ["s   s", "P   P", "Pt CP"])


def street_end():
    """The same hologram between two beams, now standing on a wall."""
    return dead_end(7, ["s     s", "DDDDDDD", "PHHHHHP", "PTTTTTP", "DDDDDDD"], CLOSED, ["s     s", "P     P", "P     P", "PCt  tP"])


def main_street_end():
    """Crystals grown up against the wall, behind a sheet of hologram."""
    back = ["s       s", "DDDDDDDDD", "PPPPCPPPP", "PPCPCPCPP", "PCCCCCCCP", "DDDDDDDDD"]
    return dead_end(9, back, CLOSED, ["s       s", *["PHHHHHHHP"] * 3, "PTTTTTTTP"])


def high_street_end():
    """The gate's hologram and its crystal, half grown out of a wall with planted bays."""
    back = ["     H     ", "    HCH    ", "s  HHCHH  s", "DDDDDDDDDDD", "PTTTTTTTTTP", *["DDDDDDDDDDD"] * 2]
    return dead_end(11, back, CLOSED, ["s  s   s  s", "P  P   P  P", "PLLP t PLLP"])


def avenue_end():
    """The grove behind its hologram, between the same doubled legs."""
    grove = ["PPPPCPPPP", "PCPPCPCPP", "CCPCCCCCP"]
    back = ["s             s", "DD           DD", "DDDDDDDDDDDDDDD", *["PHP" + row + "PHP" for row in grove], "DDDDDDDDDDDDDDD"]
    return dead_end(15, back, CLOSED, ["  s         s  ", *["  PHHHHHHHHHP  "] * 3, "LLPTTTTTTTTTPLL"])


def crossing():
    """Zebra stripes on every side."""

    def ground(a, b):
        near, along = min(a, b), max(a, b)
        return STRIPE if near in (1, 2) and along > 2 and along % 2 == 0 else DARK

    return square(ground, KERB, CURB)


def doorway():
    return door(("smooth_stone", "door path"), LINE, ("black_concrete", "lamp post"), ("sea_lantern", "door lamp"))


def crystal():
    """A crystal growing out of a dark block."""
    return thing(1, 1, {(0, 1, 0): GATE, (0, 2, 0): SHARD}, 2)


def plant():
    return thing(1, 1, {(0, 1, 0): ("potted_warped_fungus", "pot")})


THINGS = pieces(crystal, plant)


MARKS = [
    (4, [(0, 0, 0, "cobbled_deepslate", "plot stone")]),
    (4, [(0, 0, 0, "cobbled_deepslate_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "cobbled_deepslate_wall", "plot post")]),
    (3, [(0, 0, 0, "crying_obsidian", "plot glow"), (0, 1, 0, "amethyst_cluster[facing=up]", "plot crystal")]),
    (2, [(0, 0, 0, "amethyst_cluster[facing=up]", "plot crystal"), (1, 0, 0, "cobbled_deepslate", "plot stone")]),
    (1, [(0, 0, 0, "cobbled_deepslate", "plot stone"), (0, 1, 0, "cobbled_deepslate_wall", "plot post"), (1, 0, 0, "cobbled_deepslate_slab[type=bottom]", "plot slab")]),
    *boulders(("cobbled_deepslate", "plot stone"), ("cobbled_deepslate_slab[type=bottom]", "plot slab"), ("amethyst_cluster[facing=up]", "plot crystal")),
]


def plot_marks_a():
    return plot_marks(MARKS, 4)


def plot_marks_b():
    return plot_marks(MARKS, 23)


def plot_marks_c():
    return plot_marks(MARKS, 43)


def empty():
    return empty_plot(("smooth_stone", "door path"), ("pearlescent_froglight", "site stones"), ("polished_blackstone_slab[type=bottom]", "site step"), ("polished_blackstone", "site post"), ("polished_blackstone_slab[type=bottom]", "site cap"), None, ("amethyst_block", "site goods"), posts=1)


FLOOR = gem_floor("concrete")


def plaza():
    """Only the gem's outline, in lines of its own light on dark ground: a small one inside a big one, joined at
    every corner."""
    def ground(x, z):
        far, (side, off) = octagon(x, z), sector(x, z)
        if far <= 9:
            if far in (4, 9) or far > 4 and off < 0.5:
                return FLOOR[side]
            return CORE if far == 0 else DARK
        if abs(x) == 3:
            return LINE
        return STRIPE if abs(x) < 3 and z < -9 and x % 2 == 0 else DARK

    r = court(slanted(6), ground, KERB, CURB)
    for x, z in ((1, 7), (1, 17), (5, 26)):
        r.both(x, 1, z, *POST)
        r.both(x, 2, z, *LAMP)
    for z in (3, r.deep - 5):
        r.both(3, 1, z, *GATE)
        r.both(3, 2, z, *SHARD)
        r.both(4, 1, z, "amethyst_cluster[facing=up]", "crystal tip")
    r.cover()
    return r


# A dark frame with four slanted sides around the gem, and one line of light along the inside.
CITY_GATES = {
    15: (10, [
        "     P  ",
        "    PT  ",
        "   PT   ",
        "  PT    ",
        " PT     ",
        "PT      ",
        "PT      ",
        " PT     ",
        "  PT    ",
        "   PT   ",
        "    DDDD",
        " DDDDDDD",
        "PPP1234C",
        "DDDDDDDD",
        "PHP     ",
        "PHP     ",
        "PHP     ",
        "PHP     ",
        "PHP     ",
        "PPP     ",
    ]),
    11: (9, [
        "   P  ",
        "  PT  ",
        " PT   ",
        "PT    ",
        "PT    ",
        " PT   ",
        "  PT  ",
        "   PPP",
        "   DDD",
        "D1234C",
        "DDDDDD",
        "PH    ",
        "PH    ",
        "PH    ",
        "PH    ",
        "PH    ",
        "PP    ",
    ]),
    9: (8, [
        "  P  ",
        " PT  ",
        "PT   ",
        "P    ",
        "P    ",
        "PT   ",
        " PP  ",
        "  DDD",
        "1234C",
        "DDDDD",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
    ]),
    7: (7, [
        " P  ",
        "P   ",
        "P   ",
        "P   ",
        " P  ",
        "DDDC",
        "P   ",
        "1   ",
        "2   ",
        "3   ",
        "4   ",
        "P   ",
    ]),
    5: (6, [
        "t  ",
        "DDC",
        "1  ",
        "2  ",
        "3  ",
        "4  ",
        "P  ",
    ]),
}


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, lane_end, street_end, main_street_end, high_street_end, avenue_end, crossing, plaza, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)


ROWS = gem_rows("concrete") | {
    "pot": {"patch": 1, 100: [("potted_warped_fungus", 40), ("potted_dead_bush", 60)]},
    "plot filler": {"patch": 1, 0: [("air", 15), ("warped_roots", 30), ("cobbled_deepslate", 30), ("cobbled_deepslate_slab", 25)], 100: [("air", 10), ("warped_roots", 40), ("cobbled_deepslate", 25), ("cobbled_deepslate_slab", 25)]},
    "plot weeds": {"patch": 1, 0: [("air", 45), ("warped_roots", 55)], 50: [("air", 25), ("warped_roots", 60), ("short_grass", 15)], 100: [("warped_roots", 55), ("short_grass", 20), ("moss_carpet", 15), ("dead_bush", 10)]},
    "plot stone": {"patch": 1, 0: [("cobbled_deepslate", 55), ("blackstone", 45)]},
    "plot slab": {"patch": 1, 0: [("cobbled_deepslate_slab", 55), ("blackstone_slab", 45)]},
    "plot post": {"patch": 1, 0: [("cobbled_deepslate_wall", 55), ("blackstone_wall", 45)]},
    "plot glow": {"patch": 1, 0: [("crying_obsidian", 70), ("amethyst_block", 30)], 50: [("crying_obsidian", 65), ("obsidian", 35)], 100: [("crying_obsidian", 30), ("obsidian", 70)]},
    "plot crystal": {"patch": 1, 0: [("amethyst_cluster", 65), ("large_amethyst_bud", 35)], 50: [("amethyst_cluster", 35), ("medium_amethyst_bud", 65)], 100: [("medium_amethyst_bud", 45), ("small_amethyst_bud", 55)]},
    "site cap": {"patch": 1, 0: ["polished_blackstone_slab"], 50: [("polished_blackstone_slab", 60), ("cobbled_deepslate_slab", 40)], 100: [("polished_blackstone_slab", 20), ("cobbled_deepslate_slab", 80)]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 1, 0: ["pearlescent_froglight"], 50: [("pearlescent_froglight", 75), ("purple_concrete", 25)], 100: [("pearlescent_froglight", 30), ("purple_concrete", 30), ("purple_terracotta", 40)]},
    "site step": {"patch": 2, 0: ["polished_blackstone_slab"], 100: [("polished_blackstone_slab", 40), ("cobbled_deepslate_slab", 60)]},
    "site post": {"patch": 2, 0: ["polished_blackstone"], 100: [("polished_blackstone", 40), ("cobbled_deepslate", 60)]},
    "site goods": {"patch": 2, 0: ["amethyst_block"], 100: [("amethyst_block", 45), ("tuff", 55)]},
    "road": mossy(
        [("polished_deepslate", 45), ("gray_concrete", 30), ("deepslate_tiles", 25)],
        [("polished_deepslate", 30), ("gray_concrete", 25), ("deepslate_tiles", 25), ("cobbled_deepslate", 20)],
        [("polished_deepslate", 10), ("gray_concrete", 15), ("deepslate_tiles", 20), ("cobbled_deepslate", 55)],
        0.6,
    ),
    "road edge": {100: [("black_concrete", 70), ("cobbled_deepslate", 30)]},
    "road light": bulbs("sea_lantern"),
    "road paint": {"patch": 1, 50: [("light_gray_concrete", 65), ("andesite", 35)], 100: [("light_gray_concrete", 20), ("andesite", 40), ("cobbled_deepslate", 40)]},
    "lamp post": {},
    "lamp arm": {},
    "street lamp": bulbs("sea_lantern"),
    "flower bed": {50: [("azalea_leaves", 60), ("mangrove_roots", 40)], 100: [("mangrove_roots", 60), ("pale_oak_leaves", 40)]},
    "door path": {"patch": 1, 50: [("smooth_stone", 65), ("andesite", 35)], 100: [("smooth_stone", 20), ("andesite", 40), ("cobblestone", 40)]},
    "door lamp": bulbs("sea_lantern"),
    "curb": {
        "patch": 2,
        50: [("polished_blackstone_slab", 65), ("cobbled_deepslate_slab", 35)],
        100: [("polished_blackstone_slab", 25), ("cobbled_deepslate_slab", 75)],
    },
    "hologram": {"patch": 2, 50: [("magenta_stained_glass", 60), ("gray_stained_glass", 40)], 100: [("gray_stained_glass", 65), ("light_gray_stained_glass", 35)]},
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "glow vines": {"patch": 1, 50: [("cave_vines_plant[berries=true]", 40), ("cave_vines_plant[berries=false]", 60)], 100: ["pale_hanging_moss"]},
    **overgrown(0.6),
}
BLUE = {"patch": 2, 0: ["light_blue_stained_glass"], 50: [("light_blue_stained_glass", 60), ("gray_stained_glass", 40)], 100: [("gray_stained_glass", 65), ("light_gray_stained_glass", 35)]}
# What some palettes have instead: a blue hologram beside white light, and the first roads keep the white
# edges of the era before.
PARTS = {
    "Glacier": {"hologram": BLUE},
    "Early": {
        "hologram": BLUE,
        "road edge": {0: ["light_gray_concrete"], 50: [("light_gray_concrete", 70), ("andesite", 30)], 100: [("light_gray_concrete", 35), ("andesite", 65)]},
        "curb": {"patch": 2, 0: ["smooth_quartz_slab"], 50: [("smooth_quartz_slab", 60), ("polished_diorite_slab", 40)], 100: [("smooth_quartz_slab", 20), ("polished_diorite_slab", 30), ("diorite_slab", 50)]},
    }
}
LABELS = [*ROWS, "gate", "gate light"]


def rows(blocks):
    """The gates are the same as the buildings' frames, and their light is the palette's own."""
    frame = {a: [c for c in v if c[0] != "air"] for a, v in blocks["frame"].items()}
    frame[100] = [(b, p + 5 * (i == 0)) for i, (b, p) in enumerate(frame[100])]
    return {**ROWS, "gate": frame, "gate light": blocks["pink light"]}
