"""The High-tech streets: big pale slabs with lights set in the ground, and thin steel frames."""

from streets import Road, doorway as door, mossy, overgrown, paved, pieces, plot, square

SLAB = ("light_gray_concrete", "road")
SEAM = ("smooth_stone", "road line")
EDGE = ("smooth_quartz", "road edge")
SPOT = ("sea_lantern", "ground light")
STEEL = ("iron_block", "gate")
GLASS = ("light_gray_stained_glass", "gate glass")
POST = ("iron_bars", "lamp post")
ARM = ("smooth_quartz_slab[type=top]", "lamp arm")
LAMP = ("sea_lantern", "street lamp")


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


def frame(r, zs, legs, high):
    """A steel frame with a glass roof. The legs stand at the sides."""
    for z in zs:
        for x in legs:
            for y in range(1, high):
                r.both(x, y, z, *STEEL)
        for x in range(r.wide):
            end = z in (zs[0], zs[-1])
            r.put(x, high, z, *(STEEL if end or x in (0, r.wide - 1) else GLASS))


def lane():
    r = Road(5, 5)
    r.back = [(1, 1)]
    r.ground(lambda x, z: SEAM if z == 4 else EDGE if x in (0, 4) else SLAB)
    r.both(0, 1, 4, *STEEL)
    r.both(0, 2, 4, *LAMP)
    r.cover()
    return r


def street():
    r = paved(7, 12, 3, slabs(3), EDGE)
    lamp(r, 0, 7, 1)
    for x, inward in ((0, 1), (6, -1)):
        lamp(r, x, r.deep - 1, inward)
    r.cover()
    return r


def main_street():
    r = paved(9, 12, 3, slabs(3), EDGE)
    lamp(r, 0, 7, 1)
    frame(r, [r.deep - 1], (0,), 5)
    r.both(2, 4, r.deep - 1, *LAMP)
    r.cover()
    return r


def high_street():
    r = paved(11, 12, 4, slabs(4), EDGE)
    for x, inward in ((0, 1), (10, -1)):
        lamp(r, x, 7, inward)
    rows = [r.deep - 3, r.deep - 2, r.deep - 1]
    frame(r, rows, (0,), 6)
    for z in (rows[0], rows[-1]):
        r.both(3, 5, z, *LAMP)
    r.cover()
    return r


def avenue():
    r = paved(15, 12, 5, slabs(5), EDGE)
    for x, inward in ((0, 1), (14, -1)):
        lamp(r, x, 7, inward)
    for z in range(5, 10):  # a strip of tall grass set in the slabs, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "fern", "flower bed")
    rows = list(range(r.deep - 4, r.deep))
    frame(r, rows, (0, 2), 8)
    for z in (rows[0], rows[-1]):
        for y in (3, 6):
            r.both(1, y, z, *STEEL)
        for x in range(15):
            r.put(x, 9, z, *STEEL)
        r.both(5, 7, z, *LAMP)
    r.cover()
    return r


def crossing():
    return square(lambda a, b: SPOT if a == b == 2 else SEAM if 3 in (a, b) else SLAB, EDGE)


def doorway():
    return door(("smooth_quartz", "door path"), ("smooth_stone", "road line"), ("iron_block", "gate"), ("sea_lantern", "door lamp"))


PIECES = pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
PALE = [("smooth_quartz", 60), ("polished_diorite", 40)], [("smooth_quartz", 20), ("polished_diorite", 35), ("diorite", 45)]


def dims(off):
    """A light that goes out, one at a time."""
    return {"patch": 1, 50: [("sea_lantern", 60), (off, 40)], 100: [("sea_lantern", 10), (off, 90)]}


ROWS = {
    "road": mossy(["light_gray_concrete"], [("light_gray_concrete", 70), ("andesite", 30)], [("light_gray_concrete", 35), ("andesite", 65)], 0.8),
    "road line": {50: [("smooth_stone", 65), ("stone", 35)], 100: [("smooth_stone", 20), ("stone", 35), ("cobblestone", 45)]},
    "road edge": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "ground light": dims("light_gray_concrete"),
    "lamp post": {},
    "lamp arm": {},
    "street lamp": dims("light_gray_concrete"),
    "gate glass": {50: [("light_gray_stained_glass", 85), ("air", 15)], 100: [("light_gray_stained_glass", 45), ("air", 55)]},
    "flower bed": {},
    "door path": {"patch": 1, 50: PALE[0], 100: PALE[1]},
    "door lamp": dims("light_gray_concrete"),
    **overgrown(0.7),
}
LABELS = [*ROWS, "gate"]


def rows(blocks):
    """The gates are the same steel as the buildings."""
    return {**ROWS, "gate": blocks["frame"]}
