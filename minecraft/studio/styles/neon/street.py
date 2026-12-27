"""The neon streets: dark wet-looking ground, white lines of light, zebra crossings, and tall dark gates
edged in light."""

from streets import LAMPS, Road, bulbs, doorway as door, mossy, overgrown, paved, pieces, plot, seat, square, thing

DARK = ("polished_deepslate", "road")
KERB = ("black_concrete", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
LINE = ("sea_lantern", "road light")
STRIPE = ("light_gray_concrete", "road paint")
POST = ("black_concrete", "lamp post")
ARM = ("gray_concrete", "lamp arm")
LAMP = ("sea_lantern", "street lamp")
GATE = ("gray_concrete", "gate")
TUBE = ("pearlescent_froglight", "gate light")
# What the gates are drawn with.
KEY = {"P": POST, "D": GATE, "T": TUBE, "L": LAMP}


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
    r = paved(5, LAMPS, 1, lambda off, near: KERB if off == 0 or near == 0 else DARK, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *POST)
        r.put(x, 2, z, *LAMP)
    r.front(r.deep - 1, ["DDDDD", "DTTTD", "P   P", "P   P", "P   P"], KEY)
    r.cover()
    return r


def street():
    r = paved(7, LAMPS, 3, lit(7, 3), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    r.front(r.deep - 1, [
        "DDDDDDD",
        "DTTTTTD",
        "P     P",
        "P     P",
        "P     P",
        "P     P",
    ], KEY)
    r.cover()
    return r


def main_street():
    r = paved(9, LAMPS, 3, lit(9, 3), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    portal(r, r.deep - 1, 1, 6)
    r.cover()
    return r


def high_street():
    r = paved(11, LAMPS, 4, lit(11, 4, middle=True), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    z = r.deep - 1
    portal(r, z, 2, 7)
    for x in range(1, 10):
        r.put(x, 8, z, *GATE)
    r.cover()
    return r


def avenue():
    r = paved(15, LAMPS, 5, lit(15, 5), KERB, CURB)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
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

    return square(ground, KERB, CURB)


def doorway():
    return door(("smooth_stone", "door path"), LINE, ("black_concrete", "lamp post"), ("sea_lantern", "door lamp"))


STEEL = ("light_gray_concrete", "road paint")
GRILLE = ("iron_trapdoor[facing=south,half=bottom,open=true]", "lamp arm")
DARK_BOX = ("black_shulker_box[facing=up]", "box")
BOX = ("gray_shulker_box[facing=up]", "box")
BRIGHT = ("magenta_shulker_box[facing=up]", "bright box")
CYAN = ("cyan_shulker_box[facing=up]", "bright box")
DATA = ("ender_chest[facing=south]", "terminal")
ROD = ("end_rod[facing=up]", "light stick")


def deliveries():
    """Sealed boxes left by whatever brings them."""
    return thing(3, 1, {(0, 1, 0): DARK_BOX, (1, 1, 0): BOX, (0, 2, 0): BRIGHT, (2, 1, 0): DARK_BOX}, 3)


def pallet():
    return thing(3, 2, {**{(x, 1, z): DARK_BOX if (x + z) % 2 else BOX for x in range(3) for z in range(2)}, (0, 2, 0): BOX, (1, 2, 0): CYAN}, 2)


def terminals():
    """Two ender chests to plug into, with a stick of light between them."""
    return thing(3, 1, {(0, 1, 0): DATA, (2, 1, 0): DATA, (1, 1, 0): GATE, (1, 2, 0): ROD}, 2)


def machine():
    """A vending machine: a dark box with a lit front."""
    dark = {(x, y, 0): GATE for x in range(3) for y in (1, 2, 3)}
    return thing(3, 1, {**dark, (0, 2, 0): TUBE, (1, 2, 0): TUBE, (2, 2, 0): BRIGHT}, 3)


def dock():
    """Where small machines charge: a lit pad with a post at each end."""
    pad = {(x, 1, 0): ("polished_blackstone_slab[type=bottom]", "seat") for x in (1, 2)}
    return thing(4, 1, {**pad, (0, 1, 0): GATE, (3, 1, 0): GATE, (0, 2, 0): LAMP, (3, 2, 0): LAMP}, 2)


def cooler():
    """A fan box off a building, with a grille in front."""
    return thing(3, 2, {**{(x, 1, 0): STEEL for x in range(3)}, (1, 2, 0): STEEL, **{(x, 1, 1): GRILLE for x in range(3)}}, 1)


def bench():
    return thing(4, 1, seat(("polished_blackstone", "seat"), LAMP), 2)


def barrier():
    """A low wall with a line of light along its top."""
    return thing(4, 1, {(x, y, 0): GATE if y == 1 or x in (0, 3) else TUBE for x in range(4) for y in (1, 2)}, 1)


def stand():
    """A street stand under a flat roof with light along its edge."""
    counter = {(x, 1, 1): GATE for x in range(4)}
    legs = {(x, y, 0): POST for x in (0, 3) for y in (1, 2, 3)}
    roof = {(x, 4, z): GATE if z < 2 else TUBE for x in range(4) for z in range(3)}
    back = {(x, 1, 0): DATA for x in (1, 2)}
    return thing(4, 3, {**counter, **legs, **roof, **back, (0, 2, 1): BRIGHT, (1, 2, 1): CYAN, (2, 3, 1): LAMP}, 2)


THINGS = pieces(deliveries, pallet, terminals, machine, dock, cooler, bench, barrier, stand)


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)


ROWS = {
    "road": mossy(
        [("polished_deepslate", 45), ("gray_concrete", 30), ("deepslate_tiles", 25)],
        [("polished_deepslate", 30), ("gray_concrete", 25), ("deepslate_tiles", 25), ("cobbled_deepslate", 20)],
        [("polished_deepslate", 10), ("gray_concrete", 15), ("deepslate_tiles", 20), ("cobbled_deepslate", 55)],
        0.6,
    ),
    "road edge": {100: [("black_concrete", 70), ("cobbled_deepslate", 30)]},
    "road light": bulbs("sea_lantern"),
    "road paint": {"patch": 1, 50: [("light_gray_concrete", 65), ("andesite", 35)], 100: [("light_gray_concrete", 20), ("andesite", 40), ("cobbled_deepslate", 40)]},
    "lamp post": {},
    "lamp arm": {},
    "street lamp": bulbs("sea_lantern"),
    "flower bed": {50: [("azalea_leaves", 60), ("mangrove_roots", 40)], 100: [("mangrove_roots", 60), ("air", 40)]},
    "door path": {"patch": 1, 50: [("smooth_stone", 65), ("andesite", 35)], 100: [("smooth_stone", 20), ("andesite", 40), ("cobblestone", 40)]},
    "door lamp": bulbs("sea_lantern"),
    "curb": {
        "patch": 2,
        50: [("polished_blackstone_slab", 65), ("cobbled_deepslate_slab", 35)],
        100: [("polished_blackstone_slab", 25), ("cobbled_deepslate_slab", 60), ("air", 15)],
    },
    "box": {},
    "bright box": {},
    "terminal": {},
    "light stick": {100: ["air"]},
    "seat": {100: [("polished_blackstone", 50), ("polished_blackstone_bricks", 50)]},
    **overgrown(0.6),
}
LABELS = [*ROWS, "gate", "gate light"]


def rows(blocks):
    """The gates are the same as the buildings' frames, and their light is the palette's own."""
    frame = {a: [c for c in v if c[0] != "air"] for a, v in blocks["frame"].items()}
    frame[100] = [(b, p + 5 * (i == 0)) for i, (b, p) in enumerate(frame[100])]
    return {**ROWS, "gate": frame, "gate light": blocks["pink light"]}
