"""The Victorian streets: red brick between stone kerbs, iron gas lamps, and brick and stone gates."""

from streets import Road, doorway as door, mossy, overgrown, paved, pieces, plot, square

LANE = ("mud_bricks", "lane")
BRICK = ("bricks", "road")
SETT = ("stone_bricks", "road middle")
KERB = ("smooth_stone", "road edge")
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
    r.cover()
    return r


def bricked(off, near):
    return KERB if off == 0 or near == 0 else SETT if off == 1 else BRICK


def street():
    r = paved(7, 14, 3, bricked, KERB)
    gas_lamp(r, 0, 8)
    for x in (0, 6):
        gas_lamp(r, x, r.deep - 1)
    r.cover()
    return r


def main_street():
    r = paved(9, 10, 3, bricked, KERB)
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

    r = paved(11, 10, 4, ground, KERB)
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

    r = paved(15, 12, 5, ground, KERB)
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
    return square(lambda a, b: KERB if a == b == 4 else SETT if min(a, b) == 2 else BRICK, KERB)


def doorway():
    return door(("bricks", "door path"), KERB, ("bricks", "gate"), ("lantern", "door lamp"))


PIECES = pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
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
    **overgrown(),
}
LABELS = [*ROWS, "gate trim"]


def rows(blocks):
    """The gates have the same stone as the buildings."""
    return {**ROWS, "gate trim": blocks["trim"]}
