"""The High-tech streets: big pale slabs with lights set in the ground, and thin steel frames."""

from streets import LAMPS, Road, bulbs, doorway as door, mossy, overgrown, paved, pieces, plot, square, thing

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
# What the gates are drawn with: white ribs, some of them lit from inside.
KEY = {"S": STEEL, "Q": ("smooth_quartz", "gate rib"), "L": LAMP, "g": GLASS}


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


def rib(r, z, high, lit):
    """A thin white rib over the whole road, with rounded shoulders and light along the middle."""
    span = r.wide - 4
    top = "  " + ("L" if lit else "Q") * span + "  "
    r.front(z, [top, "QQ" + " " * span + "QQ", *["Q" + " " * (span + 2) + "Q"] * (high - 2)], KEY)
    r.both(1, high, z, *KEY["Q"])


def lane():
    r = paved(5, LAMPS, 1, lambda off, near: SEAM if near == 0 else EDGE if off == 0 else SLAB, EDGE, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *STEEL)
        r.put(x, 2, z, *LAMP)
    r.front(r.deep - 1, ["SLLLS", "S   S", "S   S", "S   S"], KEY)
    r.cover()
    return r


def street():
    r = paved(7, LAMPS, 3, slabs(3), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    rib(r, r.deep - 1, 6, True)
    r.cover()
    return r


def main_street():
    r = paved(9, LAMPS, 3, slabs(3), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    rib(r, r.deep - 1, 7, True)
    rib(r, r.deep - 3, 6, True)
    r.cover()
    return r


def high_street():
    """Under a row of ribs that rise and fall like a wave."""
    r = paved(11, LAMPS, 5, slabs(5), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    for back, high in ((1, 7), (3, 9), (5, 7)):
        rib(r, r.deep - back, high, True)
    r.cover()
    return r


def avenue():
    r = paved(15, LAMPS, 7, slabs(7), EDGE, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    for z in range(5, 10):  # a strip of tall grass set in the slabs, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "fern", "flower bed")
    for back, high in ((1, 9), (3, 11), (5, 13), (7, 10)):
        rib(r, r.deep - back, high, True)
    r.cover()
    return r


def crossing():
    return square(lambda a, b: SPOT if a == b == 2 else SEAM if 3 in (a, b) else SLAB, EDGE, CURB)


def doorway():
    return door(("smooth_quartz", "door path"), ("smooth_stone", "road line"), ("iron_block", "gate"), ("sea_lantern", "door lamp"))


GREEN = ("azalea_leaves[persistent=true]", "flower bed")
BOX = ("smooth_quartz", "door path")
WHITE_BOX = ("white_shulker_box[facing=south]", "parcel")
PARCEL = ("light_gray_shulker_box[facing=south]", "parcel")
SIGNAL = ("orange_shulker_box[facing=up]", "parcel")


def bench():
    """A plain slab on two steel feet."""
    top = {(x, 1, 0): ("smooth_quartz_slab[type=top]", "lamp arm") for x in (1, 2)}
    return thing(4, 1, {**top, (0, 1, 0): STEEL, (3, 1, 0): STEEL}, 3)


def planter():
    return thing(4, 1, {(x, y, 0): BOX if y == 1 else GREEN for x in range(4) for y in (1, 2)}, 3)


def lights():
    """Low lights that show where the road goes."""
    return thing(3, 1, {(x, y, 0): STEEL if y == 1 else LAMP for x in (0, 2) for y in (1, 2)}, 2)


def charger():
    """A post to charge at, with a lit face."""
    return thing(2, 1, {(0, 1, 0): BOX, (0, 2, 0): LAMP, (0, 3, 0): ARM, (1, 1, 0): POST}, 2)


def bikes():
    """A rack of steel hoops."""
    return thing(5, 1, {(x, 1, 0): ("iron_bars[north=true,south=true]", "lamp post") for x in (0, 2, 4)} | {(x, 1, 0): GREEN for x in (1, 3)}, 1)


def lockers():
    """A wall of parcel lockers with a light over it."""
    doors = {(x, y, 0): PARCEL if (x + y) % 2 else WHITE_BOX for x in range(4) for y in (1, 2)}
    return thing(4, 1, {**doors, **{(x, 3, 0): LAMP if x in (1, 2) else STEEL for x in range(4)}}, 3)


def parcels():
    """Parcels waiting on a low slab."""
    return thing(3, 1, {(0, 1, 0): WHITE_BOX, (1, 1, 0): PARCEL, (1, 2, 0): WHITE_BOX, (2, 1, 0): SIGNAL}, 2)


def info():
    """A thin screen that says where everything is."""
    glass = {(x, 2, 0): ("light_blue_stained_glass", "screen") for x in (1, 2)}
    return thing(4, 1, {**glass, **{(x, y, 0): STEEL for x in (0, 3) for y in (1, 2)}, **{(x, 3, 0): STEEL for x in range(4)}, (1, 1, 0): STEEL, (2, 1, 0): STEEL}, 2)


def shelter():
    """A glass shelter with a seat in it."""
    legs = {(x, y, 0): STEEL for x in (0, 4) for y in (1, 2, 3)}
    back = {(x, y, 0): GLASS for x in (1, 2, 3) for y in (2, 3)}
    seats = {(x, 1, 0): BOX for x in (1, 2, 3)}
    roof = {(x, 4, z): STEEL if z == 0 else ("smooth_quartz_slab[type=bottom]", "lamp arm") for x in range(5) for z in (0, 1)}
    return thing(5, 2, {**legs, **back, **seats, **roof, (2, 4, 0): LAMP}, 2)


THINGS = pieces(bench, planter, lights, charger, bikes, lockers, parcels, info, shelter)


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
PALE = [("smooth_quartz", 60), ("polished_diorite", 40)], [("smooth_quartz", 20), ("polished_diorite", 35), ("diorite", 45)]


ROWS = {
    "road": mossy(["light_gray_concrete"], [("light_gray_concrete", 70), ("andesite", 30)], [("light_gray_concrete", 35), ("andesite", 65)], 0.8),
    "road line": {50: [("smooth_stone", 65), ("stone", 35)], 100: [("smooth_stone", 20), ("stone", 35), ("cobblestone", 45)]},
    "road edge": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "ground light": bulbs("sea_lantern"),
    "lamp post": {},
    "lamp arm": {},
    "street lamp": bulbs("sea_lantern"),
    "gate rib": {50: PALE[0], 100: PALE[1]},
    "gate glass": {50: [("light_gray_stained_glass", 85), ("air", 15)], 100: [("light_gray_stained_glass", 45), ("air", 55)]},
    "flower bed": {},
    "door path": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "door lamp": bulbs("sea_lantern"),
    "parcel": {},
    "screen": {100: [("light_blue_stained_glass", 50), ("air", 50)]},
    "curb": {
        "patch": 2,
        50: [("smooth_quartz_slab", 60), ("polished_diorite_slab", 40)],
        100: [("smooth_quartz_slab", 20), ("polished_diorite_slab", 30), ("diorite_slab", 35), ("air", 15)],
    },
    **overgrown(0.7),
}
LABELS = [*ROWS, "gate"]


def rows(blocks):
    """The gates are the same steel as the buildings."""
    return {**ROWS, "gate": blocks["frame"]}
