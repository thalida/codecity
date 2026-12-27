"""The Victorian streets: red brick between stone kerbs, iron gas lamps, and brick and stone gates."""

from streets import LAMPS, Road, bulbs, doorway as door, lanterns, mossy, overgrown, paved, pieces, plot, seat, square, thing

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


def round_off(facing):
    """Where a pale stone arch curves in from the brick."""
    return f"polished_calcite_stairs[facing={facing},half=top]", "gate trim"


# What the arches are drawn with.
KEY = {
    "W": FOOT, "|": IRON, "O": LAMP, "*": HANGS, "B": PIER, "S": STONE, "(": round_off("west"), ")": round_off("east"),
    "c": ("ochre_froglight", "gate clock"),
    "s": ("polished_calcite_slab[type=bottom]", "gate trim"), "T": ("deepslate_tiles", "gate roof"),
    "/": ("deepslate_tile_stairs[facing=east,half=bottom]", "gate roof"),
    "\\": ("deepslate_tile_stairs[facing=west,half=bottom]", "gate roof"),
}


def gas_lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *IRON)
    r.put(x, 4, z, *LAMP)


def gate(r, deep, rows):
    """A brick gate with a round arch of pale stone, as thick all the way through."""
    for z in range(r.deep - deep, r.deep):
        inside = r.deep - deep < z < r.deep - 1
        r.front(z, [row.replace("*", " ") if inside else row for row in rows], KEY)


def lane():
    r = paved(5, LAMPS, 2, lambda off, near: KERB if off == 0 or near == 0 else LANE, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *IRON)
        r.put(x, 3, z, *LAMP)
    gate(r, 2, [
        " /T\\ ",
        "BSSSB",
        "S(*)S",
        "B   B",
        "B   B",
        "S   S",
    ])
    r.cover()
    return r


def bricked(off, near):
    return KERB if off == 0 or near == 0 else SETT if off == 1 else BRICK


def street():
    r = paved(7, LAMPS, 3, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 6, 13)
    gate(r, 3, [
        "  /T\\  ",
        "s/TTT\\s",
        "BBSSSBB",
        "BS(*)SB",
        "B(   )B",
        "B     B",
        "B     B",
        "S     S",
    ])
    r.cover()
    return r


def main_street():
    r = paved(9, LAMPS, 3, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 8, 13)
    gate(r, 3, [
        "   /T\\   ",
        "  /TTT\\  ",
        "O BScSB O",
        "SSSSSSSSS",
        "BBBSSSBBB",
        "BBS(*)SBB",
        "BB(   )BB",
        "BB     BB",
        "BB     BB",
        "SS     SS",
    ])
    r.cover()
    return r


def high_street():
    """Under a clock tower."""
    def ground(off, near):
        return SETT if off == 5 else bricked(off, near)

    r = paved(11, LAMPS, 5, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 10, 13)
    gate(r, 3, [
        "    /T\\    ",
        "   /TTT\\   ",
        "   BSSSB   ",
        "   BScSB   ",
        " O BSSSB O ",
        "SSSSSSSSSSS",
        "BSBBSSSBBSB",
        "BSBS(*)SBSB",
        "BSB(   )BSB",
        "BSB     BSB",
        "BSB     BSB",
        "SSS     SSS",
    ])
    r.cover()
    return r


def avenue():
    def ground(off, near):
        return SETT if off == 5 else KERB if off >= 6 else bricked(off, near)

    r = paved(15, LAMPS, 5, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 14, 13)
    for z in (6, 7, 8):  # a flower bed in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "flower bed")
    gate(r, 4, [
        "      /T\\      ",
        "     /TTT\\     ",
        "    /TTTTT\\    ",
        "    BBSSSBB    ",
        "    BBScSBB    ",
        " O  BBSSSBB  O ",
        "SSSSSSSSSSSSSSS",
        "BSBBBBSSSBBBBSB",
        "BSBBSS(*)SSBBSB",
        "BSBS(     )SBSB",
        "BSB(       )BSB",
        *["BSB         BSB"] * 3,
        "BBB         BBB",
        "SSS         SSS",
    ])
    r.cover()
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
    return thing(4, 2, {**pile, (1, 2, 0): ("coal_block", "coal"), (1, 1, 1): ("coal_block", "coal"), (3, 1, 0): ("iron_bars[south=true,north=true]", "gate iron")})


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


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
STONES = {0: ["stone_bricks"], 50: [("stone_bricks", 70), ("cracked_stone_bricks", 30)], 100: [("stone_bricks", 20), ("cracked_stone_bricks", 30), ("mossy_stone_bricks", 50)]}
ROWS = {
    "lane": mossy(["mud_bricks"], [("mud_bricks", 65), ("coarse_dirt", 35)], [("mud_bricks", 30), ("coarse_dirt", 70)]),
    "road": mossy(["bricks"], [("bricks", 75), ("mud_bricks", 25)], [("bricks", 45), ("mud_bricks", 55)]),
    "road middle": STONES,
    "road edge": {"patch": 1, 0: ["smooth_stone"], 50: [("smooth_stone", 60), ("andesite", 40)], 100: [("smooth_stone", 15), ("andesite", 45), ("mossy_cobblestone", 40)]},
    "lamp foot": {},
    "lamp post": {},
    "street lamp": lanterns(),
    "gate": {50: [("bricks", 85), ("mud_bricks", 15)], 100: [("bricks", 50), ("mud_bricks", 50)]},
    "gate roof": {50: [("deepslate_tiles", 70), ("cobbled_deepslate", 30)], 100: [("deepslate_tiles", 35), ("cobbled_deepslate", 65)]},
    "gate iron": {100: [("iron_bars", 65), ("air", 35)]},
    "gate clock": bulbs("ochre_froglight"),
    "flower bed": {50: ["azalea_leaves"], 100: [("azalea_leaves", 40), ("mangrove_roots", 60)]},
    "door path": {"patch": 1, 50: [("bricks", 70), ("mud_bricks", 30)], 100: [("bricks", 35), ("mud_bricks", 35), ("moss_block", 30)]},
    "door lamp": lanterns(),
    "curb": {
        "patch": 2,
        50: [("smooth_stone_slab", 60), ("andesite_slab", 40)],
        100: [("smooth_stone_slab", 15), ("andesite_slab", 25), ("mossy_cobblestone_slab", 45), ("air", 15)],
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
LABELS = [*ROWS, "gate trim"]


def rows(blocks):
    """The gates have the same stone as the buildings."""
    return {**ROWS, "gate trim": blocks["trim"]}
