"""The medieval streets, from a dirt lane to an avenue under a gate."""

from streets import Road

PATH = ("dirt_path", "path")
VERGE = ("coarse_dirt", "path edge")
PAVED = ("cobblestone", "road")
EDGE = ("stone_bricks", "road edge")
FINE = ("polished_andesite", "road middle")
COLOR = ("cyan_concrete", "trim color")
GRASS = ("grass_block",)
FOOT = ("cobblestone_wall", "post foot")
POST = ("spruce_fence", "post")
HANGS = ("lantern[hanging=true]", "street lamp")
STANDS = ("lantern", "street lamp")
PILLAR = ("stone_bricks", "pillar")


def beam(axis):
    return f"stripped_spruce_log[axis={axis}]", "beam"


def stair(facing, half="bottom"):
    return f"stone_brick_stairs[facing={facing},half={half}]", "pillar"


def slab(kind="bottom"):
    return f"stone_brick_slab[type={kind}]", "pillar"


def lamp(r, x, z, inward):
    """A post at the edge of the road with a lantern on an arm over it."""
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *POST)
    r.put(x, 4, z, *beam("x"))
    r.put(x + inward, 4, z, "spruce_slab[type=top]", "beam")
    r.put(x + inward, 3, z, *HANGS)


def stud(near, of=PAVED):
    """Colored stones along a road, with plain ones between them. The row right behind an entrance is
    the one that repeats alone, so it has to be a plain one: `near` counts from there."""
    return COLOR if near % 2 else of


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
    r.cover()
    return r


def paved(wide, stretch, entrance, ground):
    """A road that ends rounded, then repeats a stretch with lamps, then single rows to fit."""
    r = Road(wide, 2 + stretch + 1 + entrance)
    r.back = [(2, 1 + stretch), (2 + stretch, 2 + stretch)]
    last = wide - 1

    def of(x, z):
        off = min(x, last - x)
        if z + off < 2:
            return GRASS
        if z + off == 2 or z == 0:
            return EDGE
        return ground(off, r.deep - 1 - z)

    r.ground(of)
    return r


def street():
    def ground(off, near):
        if near == 0:
            return COLOR if off in (1, 2) else EDGE
        return EDGE if off == 0 else PAVED

    r = paved(7, 14, 3, ground)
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

    r = paved(9, 10, 3, ground)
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


def arch(r, thick, rows, high):
    """Two pillars with a round arch between them, over the last rows of the road."""
    last = r.wide - 1
    front, back = r.deep - 1, r.deep - rows
    for z in range(back, front + 1):
        for x in range(thick):
            for y in range(1, high + 1):
                r.both(x, y, z, *PILLAR)
        for x in range(thick, last - thick + 1):
            r.put(x, high, z, *PILLAR)
        r.both(thick, high - 1, z, *stair("west", "top"), other=stair("east", "top")[0])
        r.both(thick + 1, high, z, *PILLAR)
    middle = r.wide // 2
    for z in (back, front):
        r.put(middle, high, z, *COLOR)
    return front, back


def high_street():
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 4) if off == 1 else FINE if off >= 4 else PAVED

    r = paved(11, 10, 4, ground)
    lamp(r, 0, 6, 1)
    lamp(r, 10, 6, -1)
    front, back = arch(r, 2, 2, 6)
    for x in range(11):
        r.put(x, 7, front, *stair("north"))
        r.put(x, 7, back, *stair("south"))
    for z in (back, front):
        for y in (3, 4):
            r.both(0 if z == back else 1, y, z, *PILLAR)
    for y in (3, 4):
        r.both(1, y, front, *COLOR)
    r.both(3, 5, front, *HANGS)
    r.cover()
    return r


def avenue():
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 5) if off == 1 else stud(near - 5, FINE) if off == 6 else FINE if off == 7 else PAVED

    r = paved(15, 12, 5, ground)
    lamp(r, 0, 7, 1)
    lamp(r, 14, 7, -1)
    for z in (6, 7, 8):  # a planter in the middle, with room to walk on either side
        for x in (6, 7, 8):
            r.put(x, 0, z, "grass_block")
            r.put(x, 1, z, "flowering_azalea_leaves[persistent=true]", "plants")
    front, back = arch(r, 3, 3, 8)
    for y in (3, 4, 5, 6):
        for z in (front, back):
            r.both(1, y, z, *COLOR)
    for x in range(15):
        off = min(x, 14 - x)
        r.put(x, 9, front - 1, *PILLAR)
        if off % 2 == 0:
            for z in (front, back):
                r.put(x, 9, z, *PILLAR)
    for x in range(3):
        for z in range(back, front + 1):
            r.both(x, 9, z, *PILLAR)
    for z in (front, back):
        for x in (0, 2):
            r.both(x, 10, z, "stone_brick_wall", "pillar")
    r.both(1, 10, front - 1, *PILLAR)
    r.both(1, 11, front - 1, *STANDS)
    r.both(5, 7, front - 1, *HANGS)
    r.cover()
    return r


def crossing():
    r = Road(9, 9, "crossing")
    r.back = [(4, 4)]

    def ground(x, z):
        a, b = min(x, 8 - x), min(z, 8 - z)
        if min(a, b) == 0:
            return EDGE
        far = (4 - a) + (4 - b)
        # The outline is left open where it repeats, or it would be one long line.
        return COLOR if far == 3 and min(a, b) > 1 else FINE if far < 4 and min(a, b) > 1 else PAVED

    r.ground(ground)
    r.cover()
    return r


def doorway():
    """The first row is the way over the plot, the other two lie on the road."""
    r = Road(5, 3, "doorway")
    r.across, r.back = [], [(0, 0)]
    for z in range(3):
        for x in (1, 2, 3):
            r.put(x, 0, z, "polished_andesite", "door path")
    for z in (1, 2):
        r.both(0, 0, z, *COLOR)
    r.both(0, 1, 1, *FOOT)
    r.both(0, 2, 1, "lantern", "door lamp")
    return r


def plot():
    """The ground a building leaves free. It stays grass until moss gets into it."""
    r = Road(9, 9, "plot")
    r.across = r.back = [(1, 7), (8, 8)]
    r.ground(lambda x, z: ("grass_block", "plot ground"))
    r.cover(edge=r.wide)
    return r


PIECES = {f.__name__: f for f in (lane, street, main_street, high_street, avenue, crossing, doorway, plot)}
