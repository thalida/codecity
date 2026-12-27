"""The neon streets: dark wet-looking ground, white lines of light, zebra crossings, and tall dark gates
edged in light."""

from streets import Road, doorway as door, mossy, overgrown, paved, pieces, plot, square

DARK = ("polished_deepslate", "road")
KERB = ("black_concrete", "road edge")
LINE = ("sea_lantern", "road light")
STRIPE = ("light_gray_concrete", "road paint")
POST = ("black_concrete", "lamp post")
ARM = ("gray_concrete", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
GATE = ("gray_concrete", "gate")
TUBE = ("pearlescent_froglight", "gate light")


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


def portal(r, z, thick, high):
    """A dark gate with a line of light around the way in."""
    last = r.wide - 1
    for x in range(thick):
        for y in range(1, high + 1):
            r.both(x, y, z, *GATE)
    for x in range(thick, last - thick + 1):
        r.put(x, high, z, *GATE)
        r.put(x, high - 1, z, *TUBE)
    for y in range(1, high):
        r.both(thick - 1, y, z, *TUBE)


def lane():
    r = Road(5, 5)
    r.back = [(1, 1)]
    r.ground(lambda x, z: KERB if x in (0, 4) or z == 4 else DARK)
    r.both(0, 1, 4, *POST)
    r.both(0, 2, 4, *LAMP)
    r.cover()
    return r


def street():
    r = paved(7, 12, 3, lit(7, 3), KERB)
    lamp(r, 0, 7, 1)
    for x, inward in ((0, 1), (6, -1)):
        lamp(r, x, r.deep - 1, inward)
    r.cover()
    return r


def main_street():
    r = paved(9, 12, 3, lit(9, 3), KERB)
    lamp(r, 0, 7, 1)
    portal(r, r.deep - 1, 1, 6)
    r.cover()
    return r


def high_street():
    r = paved(11, 12, 4, lit(11, 4, middle=True), KERB)
    for x, inward in ((0, 1), (10, -1)):
        lamp(r, x, 7, inward)
    z = r.deep - 1
    portal(r, z, 2, 7)
    for x in range(1, 10):
        r.put(x, 8, z, *GATE)
    r.cover()
    return r


def avenue():
    r = paved(15, 12, 5, lit(15, 5), KERB)
    for x, inward in ((0, 1), (14, -1)):
        lamp(r, x, 7, inward)
    for z in range(5, 10):  # a dark block with light along its foot, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 1, z, *(GATE if x == 7 else ("sea_lantern", "road light")))
        r.put(7, 2, z, "azalea_leaves[persistent=true]", "flower bed")
    front, back = r.deep - 1, r.deep - 2
    for z in (back, front):
        portal(r, z, 3, 9)
        for x in range(15):
            r.put(x, 10, z, *GATE)
        for y in (11, 12):
            r.both(1, y, z, *GATE)
        for y in range(3, 12):
            r.both(0, y, z, *(TUBE if y % 3 else GATE))
        for x in range(4, 11):
            r.put(x, 11, z, *(TUBE if z == front else GATE))
    r.cover()
    return r


def crossing():
    """Zebra stripes on every side."""

    def ground(a, b):
        near, along = min(a, b), max(a, b)
        return STRIPE if near in (1, 2) and along > 2 and along % 2 == 0 else DARK

    return square(ground, KERB)


def doorway():
    return door(("smooth_stone", "door path"), LINE, ("black_concrete", "lamp post"), ("sea_lantern", "door lamp"))


PIECES = pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)


def dims(light, off):
    """A light that goes out, one at a time."""
    return {"patch": 1, 50: [(light, 55), (off, 45)], 100: [(light, 8), (off, 92)]}


ROWS = {
    "road": mossy(
        [("polished_deepslate", 45), ("gray_concrete", 30), ("deepslate_tiles", 25)],
        [("polished_deepslate", 30), ("gray_concrete", 25), ("deepslate_tiles", 25), ("cobbled_deepslate", 20)],
        [("polished_deepslate", 10), ("gray_concrete", 15), ("deepslate_tiles", 20), ("cobbled_deepslate", 55)],
        0.6,
    ),
    "road edge": {100: [("black_concrete", 70), ("cobbled_deepslate", 30)]},
    "road light": dims("sea_lantern", "gray_concrete"),
    "road paint": {"patch": 1, 50: [("light_gray_concrete", 65), ("andesite", 35)], 100: [("light_gray_concrete", 20), ("andesite", 40), ("cobbled_deepslate", 40)]},
    "lamp post": {},
    "lamp arm": {},
    "street lamp": dims("sea_lantern", "gray_concrete"),
    "flower bed": {50: [("azalea_leaves", 60), ("mangrove_roots", 40)], 100: [("mangrove_roots", 60), ("air", 40)]},
    "door path": {"patch": 1, 50: [("smooth_stone", 65), ("andesite", 35)], 100: [("smooth_stone", 20), ("andesite", 40), ("cobblestone", 40)]},
    "door lamp": dims("sea_lantern", "gray_concrete"),
    **overgrown(0.6),
}
LABELS = [*ROWS, "gate", "gate light"]


def rows(blocks):
    """The gates are the same as the buildings' frames, and their light is the palette's own."""
    frame = {a: [c for c in v if c[0] != "air"] for a, v in blocks["frame"].items()}
    frame[100] = [(b, p + 5 * (i == 0)) for i, (b, p) in enumerate(frame[100])]
    return {**ROWS, "gate": frame, "gate light": blocks["pink light"]}
