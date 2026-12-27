"""The Art deco streets: cream stone with black chevrons, stepped pylons, and tall square lamps."""

from streets import Road, doorway as door, mossy, overgrown, paved, pieces, plot, square

CREAM = ("smooth_sandstone", "road")
BLACK = ("polished_blackstone", "road line")
KERB = ("cut_sandstone", "road edge")
FOOT = ("polished_blackstone", "lamp foot")
POST = ("polished_blackstone_wall", "lamp post")
GLOW = ("ochre_froglight", "street lamp")
CAP = ("smooth_quartz_slab[type=bottom]", "gate")
PYLON = ("smooth_quartz", "gate")
FIN = ("waxed_oxidized_cut_copper", "gate trim")


def lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *POST)
    r.put(x, 4, z, *GLOW)
    r.put(x, 5, z, *CAP)


def steps(r, z, heights):
    """Pylons that step up towards the sides, with a black foot. heights go from the side inwards."""
    for x, high in enumerate(heights):
        for y in range(1, high + 1):
            r.both(x, y, z, *(FOOT if y == 1 else PYLON))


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
    r = Road(5, 5)
    r.back = [(1, 1)]
    r.ground(lambda x, z: BLACK if z == 4 else KERB if x in (0, 4) else CREAM)
    r.both(0, 1, 4, *FOOT)
    r.both(0, 2, 4, *GLOW)
    r.both(0, 3, 4, *CAP)
    r.cover()
    return r


def street():
    r = paved(7, 12, 3, chevrons(3), KERB)
    lamp(r, 0, 7)
    for x in (0, 6):
        lamp(r, x, r.deep - 1)
    r.cover()
    return r


def main_street():
    r = paved(9, 12, 3, chevrons(3), KERB)
    lamp(r, 0, 7)
    z = r.deep - 1
    steps(r, z, (6, 4))
    r.both(1, 5, z, *GLOW)
    r.both(0, 7, z, *CAP)
    r.cover()
    return r


def high_street():
    r = paved(11, 12, 4, chevrons(4), KERB)
    for x in (0, 10):
        lamp(r, x, 7)
    z = r.deep - 1
    steps(r, z, (7, 6))
    for x in range(2, 9):
        r.put(x, 6, z, *PYLON)
    for x in range(3, 8):
        r.put(x, 7, z, *PYLON)
    r.put(5, 8, z, *PYLON)
    for y in (6, 7, 8):
        r.put(5, y, z, *FIN)
    for y in (3, 4, 5):
        r.both(1, y, z, *FIN)
    r.both(2, 5, z, *GLOW)
    r.cover()
    return r


def avenue():
    def ground(off, near):
        return BLACK if off == 5 and near > 5 else CREAM if off >= 6 else chevrons(5)(off, near)

    r = paved(15, 12, 5, ground, KERB)
    for x in (0, 14):
        lamp(r, x, 7)
    for z in (5, 6, 7, 8, 9):  # a clipped hedge in a low stone box, with room to walk on either side
        for x in (6, 7, 8):
            if z in (5, 9) or x != 7:
                r.put(x, 1, z, *CAP)
            else:
                r.put(x, 0, z, "grass_block")
                r.put(x, 1, z, "azalea_leaves[persistent=true]", "flower bed")
    front, back = r.deep - 1, r.deep - 2
    for z in (back, front):
        steps(r, z, (8, 11, 9))
        for y in range(3, 11):
            r.both(1, y, z, *FIN)
        for x in range(3, 12):
            r.put(x, 8, z, *PYLON)
        for x in range(4, 11):
            r.put(x, 9, z, *PYLON)
        for x in (6, 7, 8):
            r.put(x, 10, z, *PYLON)
        for y in range(8, 12):
            r.put(7, y, z, *FIN)
    r.both(1, 12, front, *GLOW)
    r.both(4, 7, front, *GLOW)
    r.cover()
    return r


def crossing():
    """A star in black on cream."""
    return square(lambda a, b: BLACK if a == b or a + b == 5 else CREAM, BLACK)


def doorway():
    return door(("smooth_sandstone", "door path"), BLACK, ("polished_blackstone", "lamp foot"), ("ochre_froglight", "door lamp"))


PIECES = pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
CREAMS = [("smooth_sandstone", 60), ("sandstone", 40)], [("smooth_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]
ROWS = {
    "road": mossy(["smooth_sandstone"], *CREAMS),
    "road line": {50: [("polished_blackstone", 70), ("polished_blackstone_bricks", 30)], 100: [("polished_blackstone", 25), ("polished_blackstone_bricks", 35), ("blackstone", 40)]},
    "road edge": {"patch": 1, 0: ["cut_sandstone"], 50: [("cut_sandstone", 60), ("sandstone", 40)], 100: [("cut_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]},
    "lamp foot": {100: [("polished_blackstone", 50), ("polished_blackstone_bricks", 50)]},
    "lamp post": {},
    "street lamp": {"patch": 1, 50: [("ochre_froglight", 60), ("smooth_sandstone", 40)], 100: [("ochre_froglight", 10), ("smooth_sandstone", 90)]},
    "flower bed": {50: [("azalea_leaves", 70), ("spruce_leaves", 30)], 100: [("spruce_leaves", 50), ("mangrove_roots", 50)]},
    "door path": {"patch": 1, 50: CREAMS[0], 100: CREAMS[1]},
    "door lamp": {"patch": 1, 50: [("ochre_froglight", 60), ("smooth_sandstone", 40)], 100: ["smooth_sandstone"]},
    **overgrown(0.8),
}
LABELS = [*ROWS, "gate", "gate trim"]


def rows(blocks):
    """The gates have the same stone and metal as the buildings."""
    return {**ROWS, "gate": blocks["trim"], "gate trim": blocks["metal"]}
