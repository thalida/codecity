"""The medieval streets, from a dirt lane to an avenue under a gate."""

from streets import Road, paved as road, pieces, plot, seat, square, thing

PATH = ("dirt_path", "path")
VERGE = ("coarse_dirt", "path edge")
PAVED = ("cobblestone", "road")
EDGE = ("stone_bricks", "road edge")
FLAGS = ("stone_bricks", "road middle")
CARVED = ("chiseled_stone_bricks", "carved stone")
CURB = ("cobblestone_slab[type=bottom]", "curb")
GRASS = ("grass_block",)
FOOT = ("cobblestone_wall", "post foot")
POST = ("spruce_fence", "post")
HANGS = ("lantern[hanging=true]", "street lamp")
STANDS = ("lantern", "street lamp")
PILLAR = ("stone_bricks", "pillar")
FOOTING = ("cobblestone", "gate foot")
TILES = ("deepslate_tiles", "roof tiles")


def beam(axis):
    return f"stripped_spruce_log[axis={axis}]", "beam"


def tile(facing):
    return f"deepslate_tile_stairs[facing={facing},half=bottom]", "roof tiles"


def stair(facing, half="bottom"):
    return f"stone_brick_stairs[facing={facing},half={half}]", "pillar"



def lamp(r, x, z, inward):
    """A post at the edge of the road with a lantern on an arm over it."""
    r.put(x, 1, z, *FOOT)
    for y in (2, 3, 4):
        r.put(x, y, z, *POST)
    r.put(x + inward, 4, z, *POST)
    r.put(x + inward, 3, z, *HANGS)


def stud(near):
    """Flagstones along a road, with cobbles between them. The row right behind an entrance is
    the one that repeats alone, so it has to be a plain one: `near` counts from there."""
    return FLAGS if near % 2 else PAVED


def lane():
    r = Road(5, 5)
    end = r.deep - 1
    r.back = [(1, 1)]

    def ground(x, z):
        side = x in (0, 4)
        if z == end:
            return EDGE if side else PAVED
        if z == 0 and side:
            return GRASS
        return VERGE if side or z == 0 else PATH

    r.ground(ground)
    r.both(0, 1, end, *FOOT)
    r.both(0, 2, end, *POST)
    r.both(0, 3, end, *STANDS)
    r.curb(CURB)
    r.cover()
    return r


def street():
    def ground(off, near):
        if near == 0:
            return FLAGS if off in (1, 2) else EDGE
        return EDGE if off == 0 else PAVED

    r = road(7, 14, 3, ground, EDGE, CURB, 2)
    lamp(r, 0, 8, 1)
    for x, inward in ((0, 1), (6, -1)):
        lamp(r, x, r.deep - 1, inward)
    r.cover()
    return r


def main_street():
    def ground(off, near):
        if near == 0:
            return EDGE
        return EDGE if off == 0 else stud(near - 3) if off == 1 else PAVED

    r = road(9, 10, 3, ground, EDGE, CURB, 2)
    lamp(r, 0, 6, 1)
    z = r.deep - 1
    for y in (1, 2):
        r.both(0, y, z, *FOOT)
    for y in (3, 4):
        r.both(0, y, z, *POST)
    for x in range(9):
        r.put(x, 5, z, *beam("x"))
    r.both(1, 4, z, "spruce_stairs[facing=west,half=top]", "beam", "spruce_stairs[facing=east,half=top]")
    r.both(3, 4, z, *HANGS)
    r.cover()
    return r


def gate(r, back, front, thick, high, way):
    """A town gate: two stone towers, a pointed way in between them, and a room of timber and
    plaster over it under a steep roof. `high` is how far the stone goes, `way` how far the way in does."""
    last, mid = r.wide - 1, r.wide // 2
    rows = range(back, front + 1)
    for z in rows:
        for x in range(thick):
            for y in range(1, high + 1):
                r.both(x, y, z, *(FOOTING if y < 3 else PILLAR))
        for x in range(thick, last - thick + 1):
            # Steeper towards the middle, so the top comes to a point.
            under = way - abs(x - mid)
            for y in range(under + 1, high + 1):
                r.put(x, y, z, *PILLAR)
            if x != mid:
                r.put(x, under, z, *stair("west" if x < mid else "east", "top"))
    for z in (back, front):
        r.put(mid, way + 1, z, *CARVED)
        for y in (3, 4):  # slits to look out of
            r.both(thick // 2, y, z, "stone_brick_wall", "pillar")
    # The room sticks out over the road on both sides, on the ends of its beams.
    floor, outer = high + 1, (back - 1, front + 1)
    for z in outer:
        for x in range(r.wide):
            r.put(x, high, z, *(beam("z") if x % 2 == 0 else ("spruce_slab[type=top]", "beam wood")))
    for z in range(back - 1, front + 2):
        for x in range(r.wide):
            side = x in (0, last)
            if z not in outer and not side:
                continue
            post = x % 4 == mid % 4 or side and z in outer
            for y in (floor, floor + 1, floor + 2):
                window = y == floor + 1 and z in outer and x % 4 == (mid + 2) % 4
                r.put(x, y, z, *(beam("y") if post else ("lantern", "gate window") if window else ("white_terracotta", "plaster")))
    roof(r, back - 2, front + 2, floor + 3)


def roof(r, back, front, up):
    """Steep, with its ridge across the road and an end of timber and plaster on each side."""
    y = up
    while back < front:
        for x in range(r.wide):
            r.put(x, y, back, *tile("south"))
            r.put(x, y, front, *tile("north"))
            for z in (back + 1, front - 1):
                if back + 1 < front - 1 or z == back + 1 and back + 1 == front - 1:
                    r.put(x, y, z, *TILES)
        for z in range(back + 2, front - 1):
            for x in (0, r.wide - 1):
                r.put(x, y, z, "white_terracotta", "plaster")
        y, back, front = y + 1, back + 1, front - 1
    if back == front:
        for x in range(r.wide):
            r.put(x, y, back, "deepslate_tile_slab[type=bottom]", "roof tiles")
    r.both(0, y, back, "deepslate_tile_wall", "roof tiles")


def high_street():
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 6) if off == 1 else FLAGS if off >= 4 else PAVED

    r = road(11, 10, 6, ground, EDGE, CURB, 2)
    lamp(r, 0, 6, 1)
    lamp(r, 10, 6, -1)
    gate(r, r.deep - 4, r.deep - 3, 2, 8, 7)
    r.cover()
    return r


def avenue():
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 7) if off == 1 else FLAGS if off >= 6 else PAVED

    r = road(15, 12, 7, ground, EDGE, CURB, 2)
    lamp(r, 0, 7, 1)
    lamp(r, 14, 7, -1)
    for z in (6, 7, 8):  # a planter in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "plants")
    gate(r, r.deep - 5, r.deep - 3, 3, 10, 9)
    r.cover()
    return r


def crossing():
    def ground(a, b):
        return FLAGS if a + b > 4 and min(a, b) > 1 else PAVED

    return square(ground, EDGE, CURB)


def doorway():
    """The first row is the way over the plot, the other two lie on the road."""
    r = Road(5, 3, "doorway")
    r.across, r.back = [], [(0, 0)]
    for z in range(3):
        for x in (1, 2, 3):
            r.put(x, 0, z, "stone_bricks", "door path")
    for z in (1, 2):
        r.both(0, 0, z, *EDGE)
    r.both(0, 1, 1, *FOOT)
    r.both(0, 2, 1, "lantern", "door lamp")
    return r


BARREL = ("barrel[facing=up]", "barrel")
LYING = ("barrel[facing=south]", "barrel")
WELL = ("cobblestone", "gate foot")
BIN = ("composter[level=7]", "bin")
HAY = ("hay_block[axis=y]", "hay")
BALE = ("hay_block[axis=x]", "hay")
WOOD = ("spruce_log[axis=z]", "firewood")
FENCE = ("spruce_fence", "post")


def barrels():
    return thing(3, 1, {(0, 1, 0): BARREL, (1, 1, 0): BARREL, (0, 2, 0): LYING, (2, 1, 0): BIN}, 3)


def barrel_stack():
    return thing(3, 2, {(0, 1, 0): LYING, (1, 1, 0): LYING, (0, 2, 0): LYING, (2, 1, 0): BARREL, (2, 1, 1): BARREL}, 2)


def hay_bales():
    return thing(3, 1, {(0, 1, 0): BALE, (1, 1, 0): HAY, (1, 2, 0): BALE, (2, 1, 0): BALE}, 2)


def hay_pile():
    low = [(0, 0), (1, 0), (2, 0), (3, 0), (1, 1), (2, 1)]
    return thing(4, 2, {**{(x, 1, z): BALE if x % 2 else HAY for x, z in low}, (1, 2, 0): HAY, (2, 2, 0): BALE}, 2)


def firewood():
    return thing(4, 1, {**{(x, 1, 0): WOOD for x in range(4)}, (1, 2, 0): WOOD, (2, 2, 0): WOOD}, 2)


def bench():
    return thing(4, 1, seat(("spruce", "bench"), ("barrel[facing=up]", "barrel")), 2)


def cart():
    """A hay cart. Its wheels are the open trapdoors on its side."""
    bed = {(x, 1, z): ("spruce_slab[type=top]", "bench") for x in range(1, 5) for z in (0, 1)}
    load = {(x, 2, z): HAY for x in (2, 3) for z in (0, 1)} | {(1, 2, 0): BALE, (2, 3, 0): BALE}
    wheels = {(x, 1, 2): ("dark_oak_trapdoor[facing=south,half=bottom,open=true]", "wheel") for x in (1, 4)}
    ends = {(4, 2, z): ("spruce_trapdoor[facing=west,half=bottom,open=true]", "bench") for z in (0, 1)}
    return thing(6, 3, {**bed, **load, **wheels, **ends, (0, 1, 0): FENCE, (0, 1, 1): FENCE})


def stall():
    """A market stall under striped cloth."""
    posts = {(x, y, z): FENCE for x in (0, 4) for y in (2, 3) for z in (0, 2)}
    counter = {(x, 1, 2): (BIN if x % 2 else BARREL) for x in range(5)}
    cloth = {(x, 4, z): (("white_wool" if x % 2 else "brown_wool"), "cloth" if x % 2 else "dark cloth") for x in range(5) for z in range(3)}
    legs = {(x, 1, 0): FENCE for x in (0, 4)}
    return thing(5, 3, {**legs, **counter, **posts, **cloth, (1, 2, 2): ("pumpkin", "goods"), (2, 3, 1): HANGS, (3, 1, 0): BALE})


def well():
    ring = {(x, 1, z): WELL for x in range(3) for z in range(3) if (x, z) != (1, 1)}
    posts = {(x, y, 1): FENCE for x in (0, 2) for y in (2, 3)}
    roof = {(x, 4, z): (f"spruce_stairs[facing={'south' if z == 0 else 'north'},half=bottom]", "bench") for x in range(3) for z in (0, 2)}
    ridge = {(x, 5, 1): ("spruce_slab[type=bottom]", "bench") for x in range(3)} | {(x, 4, 1): ("spruce_planks", "bench") for x in range(3)}
    return thing(3, 3, {**ring, **posts, **roof, **ridge, (1, 1, 1): ("cauldron",), (1, 3, 1): ("iron_chain[axis=y]",)})


THINGS = pieces(barrels, barrel_stack, hay_bales, hay_pile, firewood, bench, cart, stall, well)
PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
SB, CO = "stone_brick", "cobblestone"
# What a road's own rows don't need: these are listed newest first already.
ROWS = {
    "curb": {
        "patch": 2,
        0: [(CO + "_slab", 65), (SB + "_slab", 35)],
        50: [(CO + "_slab", 40), (SB + "_slab", 20), ("mossy_" + CO + "_slab", 40)],
        100: [(CO + "_slab", 15), (SB + "_slab", 5), ("mossy_" + CO + "_slab", 60), ("air", 20)],
    },
    "gate foot": {0: [(CO, 70), ("andesite", 30)], 50: [(CO, 45), ("andesite", 20), ("mossy_" + CO, 35)], 100: [(CO, 20), ("andesite", 10), ("mossy_" + CO, 70)]},
    "plaster": {"patch": 2, 0: ["white_terracotta"], 50: [("white_terracotta", 75), ("packed_mud", 25)], 100: [("white_terracotta", 45), ("packed_mud", 40), ("air", 15)]},
    "beam wood": {50: [("spruce_slab", 60), ("dark_oak_slab", 40)], 100: ["dark_oak_slab"]},
    "gate window": {"patch": 1, 50: [("lantern", 60), ("air", 40)], 100: ["air"]},
    "roof tiles": {"patch": 2, 50: [("deepslate_tiles", 60), ("cobbled_deepslate", 40)], 100: [("deepslate_tiles", 25), ("cobbled_deepslate", 75)]},
    "barrel": {"patch": 1, 100: [("barrel", 75), ("air", 25)]},
    "bin": {"patch": 1, 100: [("composter", 70), ("air", 30)]},
    "hay": {"patch": 2, 50: [("hay_block", 80), ("moss_block", 20)], 100: [("hay_block", 35), ("moss_block", 45), ("air", 20)]},
    "firewood": {"patch": 1, 50: [("spruce_log", 70), ("dark_oak_log", 30)], 100: [("spruce_log", 25), ("dark_oak_log", 50), ("moss_block", 25)]},
    "bench": {50: [("spruce_planks", 60), ("dark_oak_planks", 40)], 100: ["dark_oak_planks"]},
    "wheel": {},
    "cloth": {50: ["light_gray_wool"], 100: [("light_gray_wool", 60), ("air", 40)]},
    "dark cloth": {50: ["brown_wool"], 100: [("brown_wool", 60), ("air", 40)]},
    "goods": {50: ["carved_pumpkin"], 100: ["air"]},
}
