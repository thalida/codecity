"""The medieval streets, from a dirt lane to an avenue under a gate."""

from streets import LAMPS, Road, lanterns, paved as road, pieces, plot, seat, square, thing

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
PILLAR = ("stone_bricks", "gate stone")
FOOTING = ("cobblestone", "gate foot")
TILES = ("deepslate_tiles", "roof tiles")
LOG = ("stripped_spruce_log[axis=y]", "beam")
PLASTER = ("white_terracotta", "plaster")


def beam(axis):
    return f"stripped_spruce_log[axis={axis}]", "beam"


def tile(facing):
    return f"deepslate_tile_stairs[facing={facing},half=bottom]", "roof tiles"


def stair(facing, half="bottom"):
    return f"stone_brick_stairs[facing={facing},half={half}]", "gate stone"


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


def bracket(facing, half="top"):
    return f"spruce_stairs[facing={facing},half={half}]", "bracket"


def cobble(facing):
    return f"cobblestone_stairs[facing={facing},half=bottom]", "gate foot"


RIDGE = ("deepslate_tile_slab[type=bottom]", "roof tiles")
SLIT = ("stone_brick_wall", "gate stone")
GLOW = ("shroomlight", "gate window")
BARS = ("iron_bars", "chain")
TOP = ("stone_brick_slab[type=bottom]", "gate stone")


def hung(r, x, y, z):
    """A lantern on an arm that sticks out of a wall."""
    r.both(x, y, z, *POST)
    r.both(x, y - 1, z, *HANGS)


def window(r, x, y, z, inside):
    """A lit opening behind a wooden grille, so the light sits back in the wall."""
    r.both(x, y, z, *POST)
    r.both(x, y, z + inside, *GLOW)


def hip(r, xs, zs, y):
    """A steep roof with four sides, over a tower on each side of the road."""
    x0, x1, z0, z1 = xs[0], xs[-1], zs[0], zs[-1]
    while x0 <= x1 and z0 <= z1:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                side = "north" if z == z1 else "south" if z == z0 else "west" if x == x1 else "east"
                rim = x in (x0, x1) or z in (z0, z1)
                r.both(x, y, z, *(tile(side) if rim and x0 < x1 else TILES))
        x0, x1, z0, z1 = x0 + 1, x1 - 1, z0 + 1, z1 - 1
        y += 1
        if x0 <= x1:
            r.fill(range(x0, x1 + 1), [y], range(z0, z1 + 1), *TILES)
            y += 1
    middle = (xs[0] + xs[-1]) // 2, (zs[0] + zs[-1]) // 2
    r.both(middle[0], y, middle[1], "deepslate_tile_wall", "roof tiles")
    for up in (1, 2):
        r.both(middle[0], y + up, middle[1], *POST)


def tower(r, wide, back, front, high, lean):
    """Stone up to `high`, then a wall-walk that sticks out, a timber room and its roof. The walk
    leans over the road by `lean`."""
    xs, zs = range(wide), range(back, front + 1)
    out, along = range(wide + lean), range(back - 1, front + 2)
    r.fill(xs, range(1, 3), zs, *FOOTING)
    r.fill(xs, range(3, high + 1), zs, *PILLAR)
    r.fill(xs, [1], [front + 1], *cobble("north"))
    r.fill(xs, [1], [back - 1], *cobble("south"))
    # A tall recess up the middle of the front, with a lit window at the back of it.
    inner = range(1, wide - 1)
    for z, behind in ((front, front - 1), (back, back + 1)):
        for x in inner:
            for y in range(3, high - 1):
                r.blocks.pop((x, y, z))
                r.blocks.pop((r.wide - 1 - x, y, z))
                r.marks.pop((x, y, z))
                r.marks.pop((r.wide - 1 - x, y, z))
            r.both(x, 3, z, *TOP)
            r.both(x, high - 3, behind, *GLOW)
            r.both(x, high - 3, z, "spruce_fence", "post")
            r.both(x, high - 4, z, *bracket("north" if z == front else "south"))
        if len(inner) == 2:
            r.both(1, high - 2, z, *stair("west", "top"))
            r.both(2, high - 2, z, *stair("east", "top"))
    y = high + 1
    r.fill(xs, [y], zs, *PILLAR)
    r.fill(out, [y], [along[-1]], *stair("north", "top"))
    r.fill(out, [y], [along[0]], *stair("south", "top"))
    if lean:
        r.fill([out[-1]], [y], zs, *stair("west", "top"))
    r.fill(out, [y + 1], along, *PILLAR)
    for x in out:
        for z in along:
            if x == out[-1] and lean or z in (along[0], along[-1]):
                r.both(x, y + 2, z, *(PILLAR if (x + z - along[-1]) % 2 == 0 else TOP))
    for x in xs:
        for z in zs:
            corner = x in (0, xs[-1]) and z in (back, front)
            if x in (0, xs[-1]) or z in (back, front):
                r.fill([x], [y + 2, y + 3], [z], *(LOG if corner else PLASTER))
    for x in inner:
        window(r, x, y + 3, front, -1)
        window(r, x, y + 3, back, 1)
    hip(r, out, along, y + 4)


def lane():
    """A small roofed gate, two posts deep in the ground with a roof across them."""
    def ground(off, near):
        return VERGE if off == 0 or near == 0 else PATH

    r = road(5, LAMPS, 5, ground, VERGE, CURB, 1)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *POST)
        r.put(x, 3, z, *STANDS)
    front = r.deep - 1
    m = front - 2
    r.both(0, 1, m, *FOOTING)
    r.fill([0], [2, 3, 4], [m], *LOG)
    r.both(1, 4, m, *bracket("west"))
    r.fill([0, 1, 2], [5], [m], *beam("x"))
    for z, way in ((m + 1, "north"), (m - 1, "south")):
        r.both(0, 1, z, *cobble(way))
        r.both(0, 5, z, *beam("z"))
        r.both(0, 4, z, *HANGS)
        r.fill([0, 1, 2], [6], [z], *tile(way))
        r.fill([0, 1, 2], [5], [2 * z - m], *tile(way))
    r.fill([0, 1, 2], [6], [m], *TILES)
    r.fill([0, 1, 2], [7], [m], *RIDGE)
    r.cover()
    return r


def street():
    """A timber porch on four posts, with a steep gable over the road."""
    def ground(off, near):
        if near == 0:
            return FLAGS if off in (1, 2) else EDGE
        return EDGE if off == 0 else stud(near - 6) if off == 1 else PAVED

    r = road(7, LAMPS, 6, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    front = r.deep - 1
    back = front - 5
    for z in (front - 1, back + 1):
        r.both(0, 1, z, *FOOTING)
        r.both(0, 2, z, *PILLAR)
        r.fill([0], [3, 4], [z], *LOG)
        r.both(1, 4, z, *bracket("west"))
        r.fill([1, 2, 3], [5], [z], *beam("x"))
        r.fill([1, 2, 3], [6], [z], *PLASTER)
        r.fill([2, 3], [7, 8], [z], *PLASTER)
        r.fill([3], [6, 7, 8, 9, 10], [z], *LOG)
        window(r, 2, 7, z, -1 if z > back + 1 else 1)
    r.both(0, 1, front, *cobble("north"))
    r.both(0, 1, back, *cobble("south"))
    r.fill([0], [1], [front - 2, front - 3], *FOOTING)
    r.fill([0], [2], [front - 2, front - 3], *POST)
    for z in range(back, front + 1):
        r.both(0, 5, z, *beam("z"))
        r.both(0, 6, z, *tile("east"))
        r.both(1, 7, z, *TILES)
        r.both(1, 8, z, *tile("east"))
        r.both(2, 9, z, *TILES)
        r.both(2, 10, z, *tile("east"))
        r.both(3, 11, z, *TILES)
    for z in (back, front):
        r.both(0, 4, z, *HANGS)
        r.both(3, 12, z, *POST)
    r.cover()
    return r


def main_street():
    """A stone gate with a timber hall behind the wall-walk on top of it."""
    def ground(off, near):
        if near == 0:
            return EDGE
        return EDGE if off == 0 else stud(near - 6) if off == 1 else PAVED

    r = road(9, LAMPS, 6, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    front = r.deep - 1
    back = front - 5
    inside = range(back + 1, front)
    r.fill([0], range(1, 7), inside, *PILLAR)
    for z, way in ((front - 1, "north"), (back + 1, "south")):
        r.fill([0, 1], [1, 2], [z], *FOOTING)
        r.fill([0, 1], [3, 4, 5, 6], [z], *PILLAR)
        r.both(2, 5, z, *stair("west", "top"))
        r.both(2, 6, z, *PILLAR)
        r.both(3, 6, z, *stair("west", "top"))
        r.both(4, 6, z, *CARVED)
    r.fill(range(5), [7], inside, *PILLAR)
    r.fill([3, 4], [6], [front - 2], *BARS)
    r.fill([2], [5, 6], [front - 2], *BARS)
    for z, way in ((front, "north"), (back, "south")):
        r.fill([0, 1], [1], [z], *cobble(way))
        r.fill([1], [2, 3, 4, 5], [z], *LOG)
        hung(r, 0, 5, z)
        r.both(1, 6, z, *bracket(way))
        r.fill(range(5), [7], [z], *stair(way, "top"))
        r.both(1, 7, z, *beam("z"))
        r.fill(range(5), [8], [z], *PILLAR)
        for x in range(5):
            r.both(x, 9, z, *(TOP if x % 2 else PILLAR))
        inward = -1 if z == front else 1
        for x in range(5):
            r.fill([x], [8, 9, 10], [z + inward], *(PLASTER if x % 2 else LOG))
        for x in (1, 3):
            window(r, x, 10, z + inward, inward)
        r.fill(range(5), [11], [z], *tile(way))
        r.fill(range(5), [11], [z + inward], *TILES)
        r.fill(range(5), [12], [z + inward], *tile(way))
        r.fill(range(5), [12], [z + 2 * inward], *TILES)
        r.fill(range(5), [13], [z + 2 * inward], *tile(way))
        r.fill([0], [8, 9, 10, 11], [z + 2 * inward], *PLASTER)
    r.cover()
    return r


def high_street():
    """Two slim towers with a covered walk between them."""
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 5) if off == 1 else FLAGS if off >= 4 else PAVED

    r = road(11, LAMPS, 5, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    front = r.deep - 1
    m = front - 2
    r.both(3, 6, m, *stair("west", "top"))
    r.both(3, 7, m, *PILLAR)
    r.both(4, 7, m, *stair("west", "top"))
    r.both(5, 7, m, *CARVED)
    span = [3, 4, 5]
    r.fill(span, [8], [m], *PILLAR)
    r.fill(span, [9], [m], *beam("x"))
    for z, way in ((m + 1, "north"), (m - 1, "south")):
        r.fill(span, [8], [z], *stair(way, "top"))
        r.fill(span, [9], [z], "spruce_planks", "bracket")
        r.fill(span, [10], [z], *POST)
        r.fill(span, [11], [z], *tile(way))
    r.fill(span, [11], [m], *TILES)
    r.fill(span, [12], [m], *RIDGE)
    tower(r, 3, m - 1, m + 1, 10, 0)
    for z in (front, front - 4):
        hung(r, 2, 6, z)
    r.cover()
    return r


def avenue():
    """The great gate: two broad towers, and a timber hall over a pointed arch."""
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 7) if off == 1 else FLAGS if off >= 6 else PAVED

    r = road(15, LAMPS, 7, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    for z in (6, 7, 8):  # a planter in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "plants")
    front = r.deep - 1
    m = front - 3
    span = [4, 5, 6, 7]
    for z in (m - 1, m, m + 1):
        r.both(4, 6, z, *stair("west", "top"))
        r.both(4, 7, z, *PILLAR)
        r.both(5, 7, z, *stair("west", "top"))
        r.fill([4, 5], [8], [z], *PILLAR)
        r.both(6, 8, z, *stair("west", "top"))
        r.fill(span, [9], [z], *PILLAR)
        r.fill(span, [10], [z], *beam("x"))
    r.both(7, 8, m, *HANGS)
    for z, way in ((m + 1, "north"), (m - 1, "south")):
        out = 2 * z - m
        r.both(7, 9, z, *CARVED)
        for x in span:
            r.fill([x], [11, 12], [z], *(LOG if x % 2 else PLASTER))
            if x % 2 == 0:
                window(r, x, 12, z, m - z)
            else:
                r.both(x, 10, out, *beam("z"))
                r.both(x, 9, out, *bracket(way))
        r.fill(span, [13], [out], *tile(way))
        r.fill(span, [13], [z], *TILES)
        r.fill(span, [14], [z], *tile(way))
    r.fill(span, [14], [m], *TILES)
    r.fill(span, [15], [m], *RIDGE)
    tower(r, 4, m - 2, m + 2, 12, 1)
    for z in (front, front - 6):
        hung(r, 3, 6, z)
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
    "street lamp": lanterns(),
    "door lamp": lanterns(),
    "chain": {},
    "curb": {
        "patch": 2,
        0: [(CO + "_slab", 65), (SB + "_slab", 35)],
        50: [(CO + "_slab", 40), (SB + "_slab", 20), ("mossy_" + CO + "_slab", 40)],
        100: [(CO + "_slab", 15), (SB + "_slab", 5), ("mossy_" + CO + "_slab", 60), ("air", 20)],
    },
    "gate stone": {
        "patch": 1,
        0: [(SB + "s", 74), ("andesite", 14), (CO, 12)],
        50: [(SB + "s", 50), ("cracked_" + SB + "s", 12), ("andesite", 10), (CO, 10), ("mossy_" + SB + "s", 18)],
        100: [(SB + "s", 22), ("cracked_" + SB + "s", 18), ("andesite", 8), (CO, 12), ("mossy_" + SB + "s", 25), ("mossy_" + CO, 15)],
    },
    "gate foot": {0: [(CO, 70), ("andesite", 30)], 50: [(CO, 45), ("andesite", 20), ("mossy_" + CO, 35)], 100: [(CO, 20), ("andesite", 10), ("mossy_" + CO, 70)]},
    "plaster": {"patch": 2, 0: ["white_terracotta"], 50: [("white_terracotta", 75), ("packed_mud", 25)], 100: [("white_terracotta", 45), ("packed_mud", 40), ("air", 15)]},
    "beam wood": {50: [("spruce_slab", 60), ("dark_oak_slab", 40)], 100: ["dark_oak_slab"]},
    "gate window": {"patch": 1, 50: [("shroomlight", 50), ("spruce_planks", 50)], 100: ["dark_oak_planks"]},
    "bracket": {50: [("spruce_planks", 60), ("dark_oak_planks", 40)], 100: ["dark_oak_planks"]},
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
