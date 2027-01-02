"""The Aetherpunk streets: calm dark ground between two veins of crystal, and dark round gates with a line of light along
the inside, slim spires, and a big glowing jewel over the way in."""

from streets import bulbs, city_gates, court, dead_end, doorway as door, empty_plot, falls, gem_floor, gem_rows, LAMPS, mossy, octagon, overgrown, paved, pieces, plot, sector, slanted, square, tall_gate, thing

DARK = ("polished_deepslate", "road")
KERB = ("black_concrete", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
LINE = ("sea_lantern", "road light")
POST = ("polished_blackstone", "lamp post")
LAMP = ("sea_lantern", "street lamp")
GATE = ("crying_obsidian", "gate")
STONE = ("polished_blackstone", "gate stone")
HOLES = "cobbled_deepslate_slab"  # what is left where paving fell apart
TUBE = ("pearlescent_froglight", "gate light")
HOLO = ("magenta_stained_glass", "hologram")
CORE = ("amethyst_block", "crystal")
SHARD = ("amethyst_cluster[facing=up]", "crystal tip")
VINE = ("cave_vines_plant[berries=true]", "glow vines")
# What the gates are drawn with.
KEY = {"P": STONE, "D": GATE, "T": TUBE, "H": HOLO, "C": CORE, "t": SHARD, "v": VINE}


def lamp(r, x, z):
    """A slim dark post that ends in light, with a crystal on top."""
    for y in range(1, 5):
        r.put(x, y, z, *POST)
    r.put(x, 5, z, *LAMP)
    r.put(x, 6, z, *SHARD)


def veins(entrance):
    """A vein of crystal along each side, with small lights in it far apart."""

    def ground(off, near):
        if off == 0 or near == 0:
            return KERB
        if off == 1:  # no light in the single row that fills up a road, or they would run together
            return LINE if (near - entrance) % 8 == 4 else CORE
        return DARK

    return ground


def lane():
    """A little round arch with a crystal for its keystone."""
    r = paved(5, LAMPS, 3, lambda off, near: KERB if off == 0 or near == 0 else DARK, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *POST)
        r.put(x, 2, z, *LAMP)
    r.faces(r.deep - 2, 0, ["  t  ", "t C t", "PDCDP", "PT TP", *["P   P"] * 4], KEY)
    r.cover()
    r.up = [(3, 3)]
    return r


def street():
    """A round arch with light along its inside and a crystal growing out of its top."""
    r = paved(7, LAMPS, 3, veins(3), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 6, 13)
    r.faces(r.deep - 2, 0, ["   t   ", "   C   ", "t DCD t", "PPDCDPP", "PPTTTPP", "PT   TP", *["P     P"] * 6], KEY)
    r.cover()
    r.up = [(3, 5)]
    return r


def main_street():
    """A round arch with a jewel over it."""
    r = paved(9, LAMPS, 5, veins(5), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 8, 13)
    return jeweled(
        r, 3, ["    t    ", "    D    ", "   DCD   ", "  DCCCD  ", "tDCCTCCDt", "PPDCCCDPP", "PPPTCTPPP", "PPT   TPP", "PTv   vTP"], "PT     TP",
        ["   DCD   ", "  DCCCD  ", " DCCHCCD ", " PDCCCDP ", " PP C PP ", "PP     PP", "P       P"], "P       P", 7)


def high_street():
    """A round arch with a jewel over it, and crystals at its feet."""
    r = paved(11, LAMPS, 5, veins(5), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 10, 13)
    return jeweled(
        r, 3, ["     t     ", "     D     ", "    DCD    ", " t DCCCD t ", " CDCCTCCDC ", " PPDCCCDPP ", " PPPTCTPPP ", " PPT   TPP ",
               " PTv   vTP "], " PT     TP ",
        ["    DCD    ", "   DCCCD   ", "  DCCHCCD  ", "  PDCCCDP  ", "  PP C PP  ", " PP     PP ", " P       P "], " P       P ", 9,
        ["tP       Pt", "CP       PC"])


def jeweled(r, back, rows, leg, face, side, legs, feet=()):
    """A gate `back` blocks in from the entrance, with what stands right before and behind it, and a buttress at each leg.
    Two rows of its legs are for a busier street."""
    m = r.deep - back
    r.front(m, [*rows, *[leg] * legs], KEY)
    r.faces(m, 1, [*face, *[side] * (legs - len(feet)), *feet], KEY)
    r.faces(m, 2, [side.replace("P", "t"), *[side] * legs], KEY)
    r.cover()
    r.up = [(3, 4)]
    return r


def low_street():
    """The same arch on short legs."""
    return tall_gate(street(), KEY, ["   t   ", "t DCD t", "PPTCTPP", "PT   TP"], "P     P", "P     P", 3)


def low_main_street():
    """A round arch with a crystal for its keystone, where the jewel will be."""
    return tall_gate(
        main_street(), KEY, ["    t    ", "t   C   t", "PPPDCDPPP", "PPT   TPP"], "PT     TP", "PT     TP", 7,
        (["    C    ", " PPDCDPP ", "PP     PP"], "P       P", "P       P"))


def low_high_street():
    """The same with its feet grown over by crystals."""
    return tall_gate(
        high_street(), KEY, ["     t     ", " t   C   t ", " PPPDCDPPP ", " PPT   TPP "], " PT     TP ", " PT     TP ", 7,
        (["     C     ", "  PPDCDPP  ", " PP     PP "], " P       P ", "CP       PC"))


def low_avenue():
    """Two stout towers with tall windows and an arch between them, which all grow together up to the great ones."""
    return tall_gate(
        avenue(), KEY,
        (["PTTP   t   PTTP", "PTTPPPDCDPPPTTP", "PTTPPT   TPPTTP", "PTTPT     TPTTP"], [" t           t ", " CC         CC ", "DDDDD     DDDDD"]),
        "PTTT       TTTP", "PTTT       TTTP", 5,
        (["PHHP       PHHP", "PHHPPPDCDPPPHHP", "PHHPPP   PPPHHP", "PHHPP     PPHHP"], "PHHP       PHHP", "PPPP       PPPP",
         ["t  t       t  t", "DDDDD     DDDDD"], "PHHP       PHHP"), 1, "PTTP       PTTP", 4)


def rune(x, z):
    """A small star of crystal."""
    return CORE if abs(x) + abs(z) < 2 else None


def avenue():
    """Two great towers with buttresses, tall lit windows and crystals on top. Between them hangs a round arch with the
    jewel over the way in."""
    r = paved(15, LAMPS, 7, veins(7), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 14, 13)
    r.inlay(7, 3, rune)
    m = r.deep - 4

    def towers(*rows):
        """Each row is a tower, seen from the front, what hangs next to it, and how often it repeats."""
        return [tower + middle + tower[::-1] for tower, middle, times in rows for _ in range(times)]

    none = " " * 7
    jewel = [("DDDD", "P  D  P"), ("DDDD", "  DCD  "), ("DDDD", " DCCCD "), ("DDDD", "DCCTCCD"), ("DDDD", "PDCCCDP"), ("DDDD", "PPDCDPP")]
    r.front(m, towers(
        ("  t ", none, 1), (" tC ", none, 1), (" CC ", none, 1), (" CC ", "   t   ", 1), *[(*row, 1) for row in jewel],
        ("DDDD", "PT   TP", 1), ("DDDD", "T     T", 1), ("DDDT", none, 9)), KEY)
    r.faces(m, 1, towers(
        (" tt ", none, 1), ("DDDD", "P     P", 1), ("PDDP", "  DCD  ", 1), ("PTTP", " DCCCD ", 1), ("PTTP", "DCCHCCD", 1),
        ("PTTP", "PDCCCDP", 1), ("PTTP", "PPDCDPP", 1), ("PTTP", "PP   PP", 1), ("PTTP", "P     P", 1), ("PTTP", none, 7),
        ("PDDP", none, 2)), KEY)
    r.faces(m, 2, towers(
        ("t  t", none, 1), ("C  C", none, 1), ("DDDD", "P     P", 1), ("DDDD", none, 1), ("PDDP", none, 1), ("PHHP", none, 6),
        ("PDDP", none, 1), ("PHHP", none, 5), ("PDDP", none, 2)), KEY)
    r.faces(m, 3, towers(("t  t", none, 1), ("P  P", none, 9), ("PttP", none, 1)), KEY)
    r.cover()
    r.up = [(4, 5)]
    return r


# The walls that close a street also have leaves in a bed at their foot.
CLOSED = KEY | {"B": ("deepslate_tiles", "base"), "L": ("azalea_leaves[persistent=true]", "flower bed")}


def lane_end():
    """The little arch, walled up, with crystals in its niche."""
    return dead_end(5, ["  t  ", "t C t", "BBCBB", "BBBBB", "BBBBB"], CLOSED, ["PT TP", "P   P", "Pt CP"])


def street_end():
    """The same a size bigger."""
    return dead_end(7, ["   t   ", "t DCD t", "BBBCBBB", "BBBCBBB", "BBCCCBB", "BBBBBBB"], CLOSED, ["PPTTTPP", "PT   TP", "P     P", "PCt  tP"])


def main_street_end():
    """Crystals grown up inside the walled-up arch."""
    back = ["    t    ", "t   C   t", "BBBBCBBBB", "BBBBCBBBB", "BBCBCBBBB", "BBCCCBCBB", "BCCCCCCCB", "BBBBBBBBB"]
    return dead_end(9, back, CLOSED, ["PPTTTTTPP", "PT     TP", "P       P", "P       P", "PLt   tLP"])


def high_street_end():
    """The jewel over a walled-up arch with planted corners."""
    back = ["     t     ", "    BCB    ", "t  BCCCB  t", "B BCCTCCB B", "BBBBCCCBBBB", "BBBBBCBBBBB", "BBCBBCBBBBB", "BBCCBCBCCBB", "BCCCCCCCCCB", "BBBBBBBBBBB"]
    return dead_end(11, back, CLOSED, ["PPTTTTTTTPP", "PT       TP", "P         P", "P         P", "PLLt   tLLP"])


def avenue_end():
    """The great jewel between its spires, over a grove of crystals."""
    back = ["       t       ", " t    BCB    t ", " C   BCCCB   C ", " B  BCCTCCB  B ", "BBBBBBCCCBBBBBB", "BBBBBBBCBBBBBBB",
            "BBBCBBBCBBCBBBB", "BBBCCBCCBCCBCBB", "BBCCCCCCCCCCCBB", "BBBBBBBBBBBBBBB"]
    return dead_end(15, back, CLOSED, ["PPPTTTTTTTTTPPP", "PTT         TTP", "PT           TP", "P             P", "PLLt       tLLP"])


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
        return DARK

    r = court(slanted(6), ground, KERB, CURB)
    for x, z in ((1, 7), (1, 17), (5, 26)):
        r.both(x, 1, z, *POST)
        r.both(x, 2, z, *LAMP)
        r.both(x, 3, z, *SHARD)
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
    "lamp post": {},
    "gate stone": {"patch": 2, "worn": [("cobbled_deepslate", 60), ("blackstone", 40)]},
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
GLOWING = {"worn": [("obsidian", 60), ("cobbled_deepslate", 40)]}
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
    """The gates are of a stone with a glow of its own, which goes out with age. Their light is the palette's own."""
    return {**ROWS, "gate": GLOWING, "gate light": falls(bulbs(*blocks["pink light"].get("new", TUBE[:1])))}
