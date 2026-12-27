"""The Victorian streets: red brick between stone kerbs, iron gas lamps, and brick and stone gates."""

from streets import Road, doorway as door, mossy, overgrown, paved, pieces, plot, seat, square, thing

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
BARS = ("iron_bars[east=true,west=true]", "gate iron")


def gas_lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *IRON)
    r.put(x, 4, z, *LAMP)


def pier(r, xs, z, high):
    """Brick with a band of stone at its foot and a stone cap."""
    for x in xs:
        for y in range(1, high):
            r.both(x, y, z, *(STONE if y == 1 else PIER))
        r.both(x, high, z, *STONE)


def lane():
    r = Road(5, 5)
    r.back = [(1, 1)]
    r.ground(lambda x, z: KERB if x in (0, 4) or z == 4 else LANE)
    r.both(0, 1, 4, *PIER)
    r.both(0, 2, 4, *STONE)
    r.both(0, 3, 4, *LAMP)
    r.curb(CURB)
    r.cover()
    return r


def bricked(off, near):
    return KERB if off == 0 or near == 0 else SETT if off == 1 else BRICK


def street():
    r = paved(7, 14, 3, bricked, KERB, CURB)
    gas_lamp(r, 0, 8)
    for x in (0, 6):
        gas_lamp(r, x, r.deep - 1)
    r.cover()
    return r


def main_street():
    r = paved(9, 10, 3, bricked, KERB, CURB)
    gas_lamp(r, 0, 6)
    z = r.deep - 1
    pier(r, (0,), z, 4)
    for x in range(9):
        r.put(x, 5, z, *BARS)
    for x in (3, 4, 5):
        r.put(x, 6, z, *BARS)
    r.put(4, 4, z, *HANGS)
    r.cover()
    return r


def high_street():
    def ground(off, near):
        return SETT if off == 5 else bricked(off, near)

    r = paved(11, 10, 4, ground, KERB, CURB)
    for x in (0, 10):
        gas_lamp(r, x, 6)
    z = r.deep - 1
    pier(r, (0, 1), z, 5)
    r.both(0, 6, z, *LAMP)
    for x in range(1, 10):
        r.put(x, 6, z, *BARS)
    for x in range(3, 8):
        r.put(x, 7, z, *BARS)
    r.put(5, 8, z, *BARS)
    r.both(3, 5, z, *HANGS)
    r.cover()
    return r


def avenue():
    def ground(off, near):
        return SETT if off == 5 else KERB if off >= 6 else bricked(off, near)

    r = paved(15, 12, 5, ground, KERB, CURB)
    for x in (0, 14):
        gas_lamp(r, x, 7)
    for z in (6, 7, 8):  # a flower bed in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "flower bed")
    front, back = r.deep - 1, r.deep - 2
    for z in (back, front):
        pier(r, (0, 1, 2), z, 8)
        for y in (3, 4, 5):
            r.both(1, y, z, *STONE)
        for x in range(3, 12):
            r.put(x, 8, z, *(STONE if x == 7 else PIER))
            r.put(x, 9, z, *STONE)
        for x in (3, 4):
            r.both(x, 7, z, *PIER)
        r.both(3, 6, z, *PIER)
        for x in (6, 7, 8):
            r.put(x, 10, z, *PIER)
        r.put(7, 11, z, *STONE)
        r.both(1, 9, z, *PIER)
    for x in (1, 13):
        r.put(x, 10, front, *LAMP)
    r.both(5, 7, front, *HANGS)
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
    "street lamp": {"patch": 1, 50: [("lantern", 70), ("air", 30)], 100: [("lantern", 15), ("air", 85)]},
    "gate": {50: [("bricks", 85), ("mud_bricks", 15)], 100: [("bricks", 50), ("mud_bricks", 50)]},
    "gate iron": {100: [("iron_bars", 65), ("air", 35)]},
    "flower bed": {50: ["azalea_leaves"], 100: [("azalea_leaves", 40), ("mangrove_roots", 60)]},
    "door path": {"patch": 1, 50: [("bricks", 70), ("mud_bricks", 30)], 100: [("bricks", 35), ("mud_bricks", 35), ("moss_block", 30)]},
    "door lamp": {"patch": 1, 50: [("lantern", 65), ("air", 35)], 100: ["air"]},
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
