"""The neon streets: dark wet-looking ground, white lines of light, zebra crossings, and tall dark gates
with upturned ends, one line of light, and crystals grown into their holograms."""

from streets import bulbs, city_gates, court, dead_end, doorway as door, empty_plot, falls, gem_floor, gem_rows, LAMPS, mossy, octagon, overgrown, paved, pieces, plot, sector, slanted, square, tall_gate, thing

DARK = ("polished_deepslate", "road")
KERB = ("black_concrete", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
LINE = ("sea_lantern", "road light")
STRIPE = ("light_gray_concrete", "road paint")
POST = ("black_concrete", "lamp post")
ARM = ("gray_concrete", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
HOLES = "cobbled_deepslate_slab"  # what is left where paving fell apart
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
    """Small lights set apart along each kerb, zebra stripes at the entrance, and dashes down the middle."""

    def ground(off, near):
        if off == 0 or near == 0:
            return KERB
        if off == 1:  # none in the single row that fills up a road, or they would run together
            return LINE if (near - entrance) % 8 == 4 else DARK
        if near in (1, 2):
            return STRIPE if off % 2 == 0 else DARK
        return STRIPE if middle and off == wide // 2 and (near - entrance) % 8 in (3, 4, 5) else DARK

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


def low_street():
    """One beam with turned up ends, a crystal growing out of it, and the line of light under it."""
    return tall_gate(street(), KEY, ["   t   ", "s  C  s", "DDDDDDD", "PTTTTTP", "P    vP"], "P     P", "P     P", 1)


def low_main_street():
    """The same over a wider road, with the crystal in a little hologram."""
    return tall_gate(main_street(), KEY, ["    t    ", "s  HCH  s", "DDDDDDDDD", "PTTTTTTTP", "P v   v P"], "P       P", "P       P", 5)


def low_high_street():
    """The same, with its ends past the legs and a crystal at each foot."""
    return tall_gate(
        high_street(), KEY, ["     t     ", "s   HCH   s", "DDDDDDDDDDD", " PTTTTTTTP ", " P v     P "], " P       P ", "CP       PC", 5)


def low_avenue():
    """The same on doubled legs with a hologram in each."""
    return tall_gate(
        avenue(), KEY, ["       t       ", "      HCH      ", "s    HHCHH    s", "DDDDDDDDDDDDDDD", " PHPTTTTTTTPHP ", " PHPv     vPHP "], " PHP       PHP ",
        "CPHP       PHPC", 8)

def rune(x, z):
    """A small star of crystal."""
    return CORE if abs(x) + abs(z) < 2 else None


def avenue():
    """A grove of crystals between two sheets of hologram, on doubled legs with a hologram in each."""
    r = paved(15, LAMPS, 7, lit(15, 7), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    r.inlay(7, 3, rune)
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
    """Plain dark ground with a light in its middle."""
    return square(lambda a, b: LINE if a == b == 4 else DARK, KERB, CURB)


def doorway():
    return door(("smooth_stone", "door path"), LINE, ("black_concrete", "lamp post"), ("sea_lantern", "door lamp"))


def crystal():
    """A crystal growing out of a dark block."""
    return thing(1, 1, {(0, 1, 0): GATE, (0, 2, 0): SHARD}, 2)


def plant():
    return thing(1, 1, {(0, 1, 0): ("potted_warped_fungus", "pot")})


THINGS = pieces(crystal, plant)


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


PIECES = THINGS | pieces(low_street, low_main_street, low_high_street, low_avenue, lane, street, main_street, high_street, avenue, lane_end, street_end, main_street_end, high_street_end, avenue_end, crossing, plaza, doorway, plot, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)


ROWS = gem_rows("concrete") | {
    "pot": {"patch": 1, "worn": ["potted_dead_bush"]},
    "site cap": {"patch": 1, "new": ["polished_blackstone_slab"], "worn": ["cobbled_deepslate_slab"]},
    "site ground": {"patch": 3, "new": ["coarse_dirt"], "worn": [("grass_block", 38), ("moss_block", 62)]},
    "site stones": {"patch": 1, "new": ["pearlescent_froglight"], "worn": [("purple_concrete", 40), ("purple_terracotta", 60)]},
    "site step": {"patch": 2, "new": ["polished_blackstone_slab"], "worn": ["cobbled_deepslate_slab"]},
    "site post": {"patch": 2, "new": ["polished_blackstone"], "worn": ["cobbled_deepslate"]},
    "site goods": {"patch": 2, "new": ["amethyst_block"], "worn": ["tuff"]},
    "road": mossy(
        ["polished_deepslate"],
        [("polished_deepslate", 35), ("cobbled_deepslate", 65)],
    ),
    "road edge": {"worn": ["cobbled_deepslate"]},
    "road light": falls(bulbs("sea_lantern"), HOLES),
    "road paint": {"patch": 3, "worn": [("andesite", 50), ("cobbled_deepslate", 50)]},
    "lamp post": {},
    "lamp arm": {},
    "street lamp": falls(bulbs("sea_lantern")),
    "flower bed": {"worn": [("mangrove_roots", 60), ("pale_oak_leaves", 40)]},
    "door path": {"patch": 1, "worn": [("andesite", 50), ("cobblestone", 50)]},
    "door lamp": falls(bulbs("sea_lantern")),
    "curb": {
        "patch": 2,
        "worn": ["cobbled_deepslate_slab"],
    },
    "hologram": {"patch": 2, "worn": [("gray_stained_glass", 65), ("light_gray_stained_glass", 35)]},
    "crystal": {"worn": ["tuff"]},
    "crystal tip": {"worn": ["medium_amethyst_bud"]},
    "glow vines": {"patch": 1, "worn": ["pale_hanging_moss"]},
    **overgrown(),
}
BLUE = {"patch": 2, "new": ["light_blue_stained_glass"], "worn": [("gray_stained_glass", 65), ("light_gray_stained_glass", 35)]}
# What some palettes have instead: a blue hologram beside white light, and the first roads keep the white
# edges of the era before.
PARTS = {
    "Glacier": {"hologram": BLUE},
    "Early": {
        "hologram": BLUE,
        "road edge": {"new": ["light_gray_concrete"], "worn": ["andesite"]},
        "curb": {"patch": 2, "new": ["smooth_quartz_slab"], "worn": [("polished_diorite_slab", 38), ("diorite_slab", 62)]},
    }
}
LABELS = [*ROWS, "gate", "gate light"]


def rows(blocks):
    """The gates are the same as the buildings' frames, and their light is the palette's own."""
    return {**ROWS, "gate": blocks["frame"], "gate light": falls(bulbs(*blocks["pink light"].get("new", TUBE[:1])))}
