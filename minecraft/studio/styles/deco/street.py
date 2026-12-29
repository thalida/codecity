"""The Art deco streets: cream stone with black chevrons, stepped pylons, and tall square lamps."""

from math import atan2, pi

from streets import boulders, bulbs, city_gates, court, dead_end, doorway as door, drops, empty_plot, gem_floor, gem_rows, LAMPS, lanterns, low_gate, mossy, overgrown, paved, pieces, plot, plot_marks, ring, sector, square, stepped, thing, whole

CREAM = ("smooth_sandstone", "road")
BLACK = ("polished_blackstone", "road line")
KERB = ("cut_sandstone", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
FOOT = ("polished_blackstone", "lamp foot")
POST = ("polished_blackstone_wall", "lamp post")
GLOW = ("ochre_froglight", "street lamp")
CAP = ("smooth_quartz_slab[type=bottom]", "gate")
PYLON = ("smooth_quartz", "gate")
FIN = ("waxed_oxidized_cut_copper", "gate trim")
EDGE = ("waxed_oxidized_cut_copper_slab[type=bottom]", "gate trim")
GOLD = ("gold_block", "gold")
GEM = ("cyan_stained_glass", "gem glass")
CLEAR = ("glass", "lantern glass")
CRYSTAL = ("amethyst_block", "crystal")
SHARD = ("amethyst_cluster[facing=up]", "crystal tip")
LINK = ("iron_chain[axis=y]", "wood")
HANGS = ("lantern[hanging=true]", "gate lamp")
# What the gates are drawn with.
KEY = {"K": FOOT, "P": PYLON, "F": FIN, "e": EDGE, "G": GLOW, "c": CAP, "Y": GOLD, "A": GEM, "W": CLEAR, "C": CRYSTAL, "t": SHARD}


def lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *POST)
    r.put(x, 4, z, *GLOW)
    r.put(x, 5, z, *CAP)


def chevrons(entrance):
    """Black arrows pointing along the road. The row right behind the entrance repeats alone, so it
    has none."""

    def ground(off, near):
        if off == 0:
            return KERB
        if near <= entrance:
            return BLACK if near == 0 or off == 1 else CREAM
        return BLACK if off == 1 or (near - entrance + off) % 4 == 0 else CREAM

    return ground


def lane():
    """Two stepped posts under a thin canopy, with a drop of sea-green glass in it."""
    r = paved(5, LAMPS, 3, lambda off, near: BLACK if near == 0 else KERB if off == 0 else CREAM, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *GLOW)
        r.put(x, 3, z, *CAP)
    m = r.deep - 2
    r.faces(m, 0, [
        "  Y  ",
        " PAP ",
        "PPAPP",
        "PYYYP",
        "P   P",
        "P   P",
        "P   P",
        "P   P",
        "K   K",
    ], KEY)
    r.faces(m, 1, [
        "eeeee",
        *["F   F"] * 4,
        "K   K",
    ], KEY)
    drops(r, m, LINK, HANGS, (2, 5, 1))
    r.cover()
    return r


def street():
    """A doorway inside a doorway: gold, then green copper, then pale stone, each a step lower."""
    r = paved(7, LAMPS, 5, chevrons(5), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 6, 13)
    m = r.deep - 3
    r.faces(m, 0, [
        "   Y   ",
        "   P   ",
        "  PAP  ",
        "  PAP  ",
        " PPAPP ",
        "PPYAYPP",
        "PPYYYPP",
        *["PY   YP"] * 5,
        "KK   KK",
    ], KEY)
    r.faces(m, 1, [
        "   F   ",
        "  F F  ",
        " FF FF ",
        "FF   FF",
        "F     F",
        "F     F",
        "F     F",
        "F     F",
        "K     K",
    ], KEY)
    r.faces(m, 2, [
        "c     c",
        "P     P",
        "P     P",
        "P     P",
        "K     K",
    ], KEY)
    drops(r, m, LINK, HANGS, (3, 6, 1))
    r.cover()
    r.up = [(3, 3)]
    return r


def low_lane():
    """The lane's posts and its glass, just over your head."""
    return low_gate(lane(), [" PAP ", "PYGYP", "P   P", "P   P", "K   K"], KEY, ["eeeee", "F   F", "F   F", "K   K"])


def low_street():
    """The street's doorway without its long legs."""
    return low_gate(
        street(), ["   Y   ", "  PAP  ", " PPAPP ", "PPYGYPP", "PY   YP", "PY   YP", "KK   KK"], KEY,
        [" FF FF ", "FF   FF", "F     F", "F     F", "K     K"])


def main_street():
    """A sunrise over the road: gold rays with sea-green glass between them, in a stepped frame."""
    r = paved(9, LAMPS, 5, chevrons(5), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 8, 13)
    m = r.deep - 3
    r.faces(m, 0, [
        "    Y    ",
        "    Y    ",
        "  PPYPP  ",
        " PAAYAAP ",
        "PYAAYAAYP",
        "PAYAYAYAP",
        "PAAYYYAAP",
        "PYYYGYYYP",
        *["PP     PP"] * 5,
        "KK     KK",
    ], KEY)
    r.faces(m, 1, [
        "   FFF   ",
        "  F   F  ",
        " F     F ",
        *["F       F"] * 9,
        "K       K",
    ], KEY)
    r.faces(m, 2, [
        "c       c",
        *["P       P"] * 6,
        "K       K",
    ], KEY)
    r.cover()
    r.up = [(3, 5)]
    return r


def rings(r, m, middle, up, layers):
    """Round arches one behind another, each a block smaller than the one before it."""
    for out, radius, block in layers:
        for z in {m - out, m + out}:
            for x in range(-radius, radius + 1):
                for y in range(radius + 1):
                    if radius - 0.6 < (x * x + y * y) ** 0.5 <= radius + 0.4:
                        r.put(middle + x, up + y, z, *block(x, y))
            for x in (middle - radius, middle + radius):
                for y in range(1, up):
                    r.put(x, y, z, *(FOOT if y == 1 else block(x - middle, 0)))


def high_street():
    """Three round arches one behind another, the innermost of light, under three ribs with a crystal."""
    r = paved(11, LAMPS, 6, chevrons(6), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 10, 13)
    m = r.deep - 3
    rings(r, m, 5, 7, [
        (2, 5, lambda x, y: PYLON),
        (1, 4, lambda x, y: FIN),
        (1, 5, lambda x, y: PYLON),
        (0, 5, lambda x, y: PYLON),
        (0, 4, lambda x, y: FIN),
        (0, 3, lambda x, y: GLOW if y and (x + y) % 2 == 0 else GOLD),
    ])
    r.faces(m, 0, [
        "     t     ",
        "     C     ",
        "    YAY    ",
        "   PYAYP   ",
        "   PPAPP   ",
        *["           "] * 12,
    ], KEY)
    r.faces(m, 1, [
        "    e e    ",
        "    P P    ",
        "  e P P e  ",
        "  P P P P  ",
        "  P     P  ",
        *["           "] * 11,
    ], KEY)
    r.cover()
    r.up = [(3, 6)]
    return r


def avenue():
    """Two ribbed towers with a sunrise between them, a lit canopy over the road, and a crystal under glass on top."""
    def ground(off, near):
        return BLACK if off == 5 and near > 7 else CREAM if off >= 6 else chevrons(7)(off, near)

    r = paved(15, LAMPS, 7, ground, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 14, 13)
    for z in (5, 6, 7, 8, 9):  # a clipped hedge in a low stone box, with room to walk on either side
        for x in (6, 7, 8):
            if z in (5, 9) or x != 7:
                r.put(x, 1, z, *CAP)
            else:
                r.put(x, 0, z, "grass_block")
                r.put(x, 1, z, "azalea_leaves[persistent=true]", "flower bed")
    m = r.deep - 4
    r.faces(m, 0, [
        "       Y       ",
        "       Y       ",
        "      WtW      ",
        "      WCW      ",
        "     PYYYP     ",
        " FF  PPAPP  FF ",
        " PP PPAAAPP PP ",
        "FPPFPAAYAAPFPPF",
        "PPPPYAAYAAYPPPP",
        "PPPPAYAYAYAPPPP",
        "PPPPAAYYYAAPPPP",
        "PPPPYYYGYYYPPPP",
        *["PPPP       PPPP"] * 7,
        "KKKK       KKKK",
    ], KEY)
    r.faces(m, 1, [
        "       W       ",
        "       W       ",
        "      YYY      ",
        " FF  P   P  FF ",
        " PP PP   PP PP ",
        "FPPFP     PFPPF",
        *["PPPF       FPPP"] * 4,
        *["PPPP       PPPP"] * 7,
        "KKKK       KKKK",
    ], KEY)
    strip = ["PAPA       APAP" if (y - 1) % 4 else "PKPK       KPKP" for y in range(13, 1, -1)]
    r.faces(m, 2, ["  F         F  ", "e P         P e", *strip, "KKKK       KKKK"], KEY)
    r.faces(m, 3, [
        "   eeeeeeeee   ",
        "   PPPPPPPPP   ",
        *["               "] * 7,
    ], KEY)
    for z in {m - 3, m + 3}:
        for x in (4, 7, 10):
            r.put(x, 7, z, *HANGS)
    r.cover()
    r.up = [(3, 4), (6, 6)]
    return r


def crossing():
    """A star in black on cream."""
    return square(lambda a, b: BLACK if a == b or a + b == 5 else CREAM, BLACK, CURB)


def doorway():
    return door(("smooth_sandstone", "door path"), BLACK, ("polished_blackstone", "lamp foot"), ("ochre_froglight", "door lamp"))


HEDGE = ("azalea_leaves[persistent=true]", "flower bed")


def urn():
    """A clipped bush on a black foot."""
    return thing(1, 1, {(0, 1, 0): FOOT, (0, 2, 0): HEDGE}, 2)


def jar():
    return thing(1, 1, {(0, 1, 0): ("decorated_pot[facing=south]", "jar")})


THINGS = pieces(urn, jar)


MARKS = [
    (4, [(0, 0, 0, "blackstone", "plot stone")]),
    (3, [(0, 0, 0, "blackstone", "plot stone"), (0, 1, 0, "blackstone_slab[type=bottom]", "plot slab")]),
    (4, [(0, 0, 0, "blackstone_slab[type=bottom]", "plot slab")]),
    (4, [(0, 0, 0, "blackstone_wall", "plot post")]),
    (2, [(0, 0, 0, "gilded_blackstone", "plot gold"), (1, 0, 0, "blackstone_slab[type=bottom]", "plot slab")]),
    (2, [(0, 0, 0, "waxed_cut_copper_slab[type=bottom]", "plot brass")]),
    (1, [(0, 0, 0, "blackstone", "plot stone"), (0, 1, 0, "blackstone_wall", "plot post"), (1, 0, 0, "blackstone_wall", "plot post")]),
    *boulders(("blackstone", "plot stone"), ("blackstone_slab[type=bottom]", "plot slab")),
]


def plot_marks_a():
    return plot_marks(MARKS, 7)


def plot_marks_b():
    return plot_marks(MARKS, 19)


def plot_marks_c():
    return plot_marks(MARKS, 37)


def empty():
    return empty_plot(("smooth_sandstone", "door path"), ("polished_blackstone_slab[type=bottom]", "site stones"), ("smooth_sandstone_slab[type=bottom]", "site step"), ("waxed_cut_copper", "site post"), ("light_weighted_pressure_plate", "site cap"), lambda way: (f"iron_chain[axis={way}]", "site rope"), ("polished_blackstone", "site goods"))


END = KEY | {"H": HEDGE}


def lane_end():
    """The lane's two posts pushed together, with its drop of glass between them."""
    return dead_end(5, ["ePYPe", "PPGPP", "KKKKK"], END, ["H A H", "K K K"])


def street_end():
    """The doorway in a doorway, shut, with a crystal in its niche."""
    return dead_end(
        7,
        ["   Y   ", " ePGPe ", "ePPGPPe", "PPPGPPP", "KKKKKKK"],
        END,
        ["  eAe  ", "  FAF  ", "H FtF H", "K KCK K"],
    )


def main_street_end():
    """The sunrise again, down on the ground."""
    return dead_end(
        9,
        ["  ePYPe  ", "ePPGGGPPe", "PPGPGPGPP", "PPPPPPPPP", "KKKKKKKKK"],
        END,
        ["e YAAAY e", "FHAYAYAHF", "FYYYGYYYF", "KKKKKKKKK"],
    )


def high_street_end():
    """The round arch, closed up, with a crystal glowing in what is left of it."""
    return dead_end(
        11,
        ["   ePPPe   ", " ePPPPPPPe ", "ePPPGGGPPPe", "PPPPYGYPPPP", "PPPPYGYPPPP", "KKKKKKKKKKK"],
        END,
        ["   eFFFe   ", "c  FAAAF  c", "G  F t F  G", "P HF C FH P", "K KK K KK K"],
    )


def avenue_end():
    """The two ribbed towers, cut low, and a sunrise with a crystal for its sun walled in between them."""
    return dead_end(
        15,
        [
            "eFFe  eYe  eFFe",
            "PPPPePPPPPePPPP",
            "PGPPPPGGGPPPPGP",
            "PGPPPGPGPGPPPGP",
            "PGPPGPPGPPGPPGP",
            "PGPPPPPGPPPPPGP",
            "KKKKKKKKKKKKKKK",
        ],
        END,
        [
            "eFe         eFe",
            "PAP  YAAAY  PAP",
            "PAP YAYAYAY PAP",
            "PAPHAYYtYYAHPAP",
            "PAPKYYYCYYYKPAP",
            "KKKKKKKKKKKKKKK",
        ],
    )


FLOOR = gem_floor("concrete")


def plaza():
    """The gem as a sunburst: eight rays of its colors in black, with gold around the middle, and black arrows that
    point to the gate."""
    def ground(x, z):
        far = ring(x, z)
        side, off = sector(x, z)
        if far <= 9:
            if far in (0, 3):
                return GOLD
            middle = abs((atan2(x, -z) / (2 * pi) * 8) % 1 - 0.5)
            return BLACK if far == 9 or middle > 0.27 or far < 3 else FLOOR[side]
        if abs(x) < 4:
            return BLACK if abs(x) == 3 or (z + abs(x)) % 4 == 3 else CREAM
        return KERB if abs(x) == 10 else CREAM

    r = court(stepped(2, 2), ground, BLACK, CURB)
    for x, z in ((1, 7), (1, 17), (5, 26)):
        r.both(x, 1, z, *FOOT)
        r.both(x, 2, z, *GLOW)
        r.both(x, 3, z, *CAP)
    for z in (2, r.deep - 5):
        r.both(3, 1, z, *FOOT)
        r.both(3, 2, z, *HEDGE)
    r.cover()
    return r


# Fluted pylons whose steps open upward around the gem like a fan, edged in gold.
CITY_GATES = {
    15: (11, [
        "Y       ",
        "P       ",
        "PF      ",
        "PF      ",
        "PFY     ",
        "PFY     ",
        "PFY     ",
        "PFY     ",
        "PFPY    ",
        "PFPPY   ",
        "PFPPPYYY",
        "PFP1234C",
        "PFPPPPPP",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "KKK     ",
    ]),
    11: (9, [
        "Y     ",
        "P     ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PFY   ",
        "PFPY  ",
        "PFPPYY",
        "P1234C",
        "PFPPPP",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "KK    ",
    ]),
    9: (8, [
        "Y    ",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "PF   ",
        "PFY  ",
        "PFPYY",
        "1234C",
        "PPPPP",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "K    ",
    ]),
    7: (7, [
        "Y   ",
        "P   ",
        "P   ",
        "P   ",
        "PY  ",
        "PPYC",
        "P   ",
        "1   ",
        "2   ",
        "3   ",
        "4   ",
        "P   ",
        "K   ",
    ]),
    5: (6, [
        "Y  ",
        "PPC",
        "1  ",
        "2  ",
        "3  ",
        "4  ",
        "K  ",
    ]),
}


PIECES = THINGS | pieces(lane, low_lane, street, low_street, main_street, high_street, avenue, crossing, plaza, doorway, lane_end, street_end, main_street_end, high_street_end, avenue_end, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)
CREAMS = [("smooth_sandstone", 60), ("sandstone", 40)], [("smooth_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]
ROWS = gem_rows("concrete") | {
    "plot filler": {"patch": 1, 0: [("air", 15), ("short_grass", 25), ("blackstone", 30), ("blackstone_slab", 30)], 100: [("air", 10), ("short_grass", 35), ("blackstone", 25), ("blackstone_slab", 30)]},
    "plot weeds": {"patch": 1, 0: [("air", 50), ("short_grass", 40), ("dandelion", 10)], 50: [("air", 30), ("short_grass", 50), ("fern", 20)], 100: [("short_grass", 45), ("fern", 20), ("moss_carpet", 20), ("dead_bush", 15)]},
    "plot stone": {"patch": 1, 0: [("blackstone", 55), ("polished_blackstone_bricks", 25), ("gilded_blackstone", 20)], 50: [("blackstone", 70), ("cracked_polished_blackstone_bricks", 20), ("gilded_blackstone", 10)], 100: [("blackstone", 65), ("cracked_polished_blackstone_bricks", 35)]},
    "plot slab": {"patch": 1, 0: [("blackstone_slab", 60), ("polished_blackstone_brick_slab", 40)], 100: [("blackstone_slab", 85), ("polished_blackstone_brick_slab", 15)]},
    "plot post": {"patch": 1, 0: [("blackstone_wall", 60), ("polished_blackstone_brick_wall", 40)], 100: [("blackstone_wall", 85), ("polished_blackstone_brick_wall", 15)]},
    "plot gold": {"patch": 1, 0: ["gilded_blackstone"]},
    "plot brass": {"patch": 1, 0: ["waxed_cut_copper_slab"], 50: [("waxed_cut_copper_slab", 40), ("waxed_exposed_cut_copper_slab", 60)], 100: [("waxed_weathered_cut_copper_slab", 55), ("waxed_oxidized_cut_copper_slab", 45)]},
    "site cap": {"patch": 1, 0: ["light_weighted_pressure_plate"], 100: [("light_weighted_pressure_plate", 55), ("polished_blackstone_pressure_plate", 45)]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 2, 0: ["polished_blackstone_slab"], 50: [("polished_blackstone_slab", 55), ("polished_blackstone_brick_slab", 45)], 100: [("polished_blackstone_brick_slab", 40), ("blackstone_slab", 60)]},
    "site step": {"patch": 2, 0: ["smooth_sandstone_slab"], 100: [("smooth_sandstone_slab", 40), ("sandstone_slab", 60)]},
    "site post": {"patch": 1, 0: ["waxed_cut_copper"], 50: [("waxed_cut_copper", 50), ("waxed_exposed_cut_copper", 50)], 100: [("waxed_weathered_cut_copper", 60), ("waxed_oxidized_cut_copper", 40)]},
    "site rope": {"patch": 2, 0: ["iron_chain"]},
    "site goods": {"patch": 2, 0: ["polished_blackstone"], 100: [("polished_blackstone", 40), ("blackstone", 60)]},
    "road": mossy(["smooth_sandstone"], *CREAMS),
    "road line": {50: [("polished_blackstone", 70), ("polished_blackstone_bricks", 30)], 100: [("polished_blackstone", 25), ("polished_blackstone_bricks", 35), ("blackstone", 40)]},
    "road edge": {"patch": 1, 0: ["cut_sandstone"], 50: [("cut_sandstone", 60), ("sandstone", 40)], 100: [("cut_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]},
    "lamp foot": {100: [("polished_blackstone", 50), ("polished_blackstone_bricks", 50)]},
    "lamp post": {},
    "street lamp": bulbs("ochre_froglight"),
    "flower bed": {50: [("azalea_leaves", 70), ("spruce_leaves", 30)], 100: [("spruce_leaves", 50), ("pale_oak_leaves", 50)]},
    "door path": {"patch": 1, 50: CREAMS[0], 100: CREAMS[1]},
    "door lamp": bulbs("ochre_froglight"),
    "curb": {
        "patch": 2,
        50: [("polished_blackstone_slab", 70), ("polished_blackstone_brick_slab", 30)],
        100: [("polished_blackstone_slab", 25), ("polished_blackstone_brick_slab", 30), ("blackstone_slab", 45)],
    },
    "gold": {
        "patch": 2,
        50: [("gold_block", 45), ("raw_gold_block", 30), ("waxed_exposed_cut_copper", 25)],
        100: [("raw_gold_block", 25), ("waxed_exposed_cut_copper", 40), ("waxed_weathered_cut_copper", 35)],
    },
    "gem glass": {
        "patch": 2,
        0: [("cyan_stained_glass", 70), ("green_stained_glass", 30)],
        50: [("cyan_stained_glass", 40), ("green_stained_glass", 30), ("gray_stained_glass", 30)],
        100: [("green_stained_glass", 20), ("gray_stained_glass", 45), ("light_gray_stained_glass", 35)],
    },
    "lantern glass": {50: [("glass", 50), ("light_gray_stained_glass", 50)], 100: ["light_gray_stained_glass"]},
    "gate lamp": lanterns(),
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "jar": {100: [("decorated_pot", 50), ("air", 50)]},
    "brass": {50: [("waxed_cut_copper", 40), ("waxed_exposed_cut_copper", 60)], 100: [("waxed_exposed_cut_copper", 40), ("waxed_weathered_cut_copper", 60)]},
    "wood": {},
    **overgrown(0.8),
}
# What the palettes for one part of the era have instead: brick along the first roads, white curbs along the last.
PARTS = {
    "Early": {
        "road edge": {"patch": 1, 0: ["bricks"], 50: [("bricks", 75), ("mud_bricks", 25)], 100: [("bricks", 45), ("mud_bricks", 55)]},
        "gem glass": {"patch": 2, 0: ["glass"], 50: [("glass", 75), ("white_stained_glass", 25)], 100: [("glass", 35), ("white_stained_glass", 30), ("light_gray_stained_glass", 35)]},
    },
    "Late": {
        "curb": {"patch": 2, 0: ["smooth_quartz_slab"], 50: [("smooth_quartz_slab", 60), ("polished_diorite_slab", 40)], 100: [("smooth_quartz_slab", 20), ("polished_diorite_slab", 30), ("diorite_slab", 50)]},
        "gem glass": {"patch": 2, 0: ["light_blue_stained_glass"], 50: [("light_blue_stained_glass", 60), ("light_gray_stained_glass", 40)], 100: [("light_gray_stained_glass", 65), ("gray_stained_glass", 35)]},
    },
}
LABELS = [*ROWS, "gate", "gate trim"]


def rows(blocks):
    """The gates have the same stone and metal as the buildings."""
    return {**ROWS, "gate": blocks["trim"], "gate trim": whole(blocks["metal"])}
