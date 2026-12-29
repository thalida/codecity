"""The medieval streets, from a dirt lane to an avenue under a gate."""

from streets import boulders, city_gates, court, dead_end, drops, empty_plot, gem_floor, gem_rows, grow, LAMPS, lanterns, low_gate, mossy, paved as road, pieces, plot, plot_marks, ring, Road, rounded, sector, Side, square, thing, toward

PATH = ("dirt_path", "path")
VERGE = ("coarse_dirt", "path edge")
PAVED = ("cobblestone", "road")
EDGE = ("stone_bricks", "road edge")
FLAGS = ("stone_bricks", "road middle")
DARK = ("cobbled_deepslate", "road inlay")
CARVED = ("chiseled_stone_bricks", "carved stone")
CURB = ("cobblestone_slab[type=bottom]", "curb")
GRASS = ("grass_block",)
FOOT = ("cobblestone_wall", "post foot")
POST = ("spruce_fence", "post")
HANGS = ("lantern[hanging=true]", "street lamp")
STANDS = ("lantern", "street lamp")
PILLAR = ("stone_bricks", "gate stone")
FOOTING = ("cobblestone", "gate foot")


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


def cobble(facing):
    return f"cobblestone_stairs[facing={facing},half=bottom]", "gate foot"


GEM = ("amethyst_block", "crystal")
LEAVES = ("azalea_leaves[persistent=true]", "climbing leaves")
SLIT = ("stone_brick_wall", "gate stone")
GLOW = ("shroomlight", "gate window")
TOP = ("stone_brick_slab[type=bottom]", "gate stone")


def window(r, x, y, z, inside):
    """A lit opening behind a wooden grille, so the light sits back in the wall."""
    r.both(x, y, z, *POST)
    r.both(x, y, z + inside, *GLOW)


def crystal(r, x, y, z, tall=2):
    """A glowing crystal growing out of the stone."""
    r.fill([x], range(y, y + tall), [z], *GEM)
    r.both(x, y + tall, z, "amethyst_cluster[facing=up]", "crystal tip")


WAYS = {"up": (0, 1, 0), "down": (0, -1, 0), "east": (1, 0, 0), "west": (-1, 0, 0), "south": (0, 0, 1), "north": (0, 0, -1)}


def burst(r, *stones, wild=False):
    """Where the stone turns to crystal: every open side of these blocks grows one, big and small. On a
    wild one the pack says whether it is there at all."""
    for x, y, z in stones:
        r.put(x, y, z, *(("stone_bricks", "wild crystal") if wild else GEM))
    for i, (x, y, z) in enumerate(stones):
        for n, (way, (a, b, c)) in enumerate(WAYS.items()):
            at = (x + a, y + b, z + c)
            if at in r.blocks or not 0 <= at[0] < r.wide or not 0 <= at[2] < r.deep:
                continue
            big = (i + n) % 2 == 0
            r.put(*at, f"{'amethyst_cluster' if big else 'medium_amethyst_bud'}[facing={way}]",
                  ("wild " if wild else "") + ("crystal tip" if big else "small crystals"))


def crown(r, x, y, z):
    """A crown of crystals of different heights."""
    r.fill([x], range(y, y + 3), [z], *GEM)
    r.both(x, y + 3, z, "amethyst_cluster[facing=up]", "crystal tip")
    for n, (a, c) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
        tall = 1 + n % 2
        r.fill([x + a], range(y, y + tall), [z + c], *GEM)
        r.both(x + a, y + tall, z + c, "amethyst_cluster[facing=up]", "crystal tip")
        r.both(x + a + c, y, z + c - a, "medium_amethyst_bud[facing=up]", "small crystals")


MOSS = ("moss_block", "flower soil")
PODZOL = ("podzol[snowy=false]", "flower soil")
def wayside(r, *spots):
    """Where small wild things may grow at the sides of a road: where along it, how far in, on which side.
    The pack picks what comes up, if anything, so no two roads are alike."""
    for i, (z, off, right) in enumerate(spots):
        x = r.wide - 1 - off if right else off
        r.plant((x, z, *((PODZOL, ("brown_mushroom", "mushrooms")) if i % 3 == 2 else (MOSS, ("wildflowers", "wayside plants")))))


def vines(r, *spots):
    """Where glowing vines may hang: under a full block, which is what holds them."""
    for x, top, z, long in spots:
        if r.marks.get((x, top + 1, z)) != "crystal":
            r.put(x, top + 1, z, *PILLAR)
        for y in range(top - long + 1, top + 1):
            r.put(x, y, z, "cave_vines_plant[berries=true]", "glow vines")


def overgrow(r, first):
    grow(r, first, {"gate stone", "gate foot", "carved stone", "crystal", "wild crystal"}, LEAVES, "glow lichen")


def flowers(r, *spots):
    """Flowers at the feet of a gate, in their own bit of soil."""
    for x, z, flower in spots:
        r.put(x, 0, z, "grass_block", "flower soil")
        r.put(x, 1, z, flower, "flowers")


def lanterns_down(r, z, *spots):
    drops(r, z, ("iron_chain[axis=y]", "chain"), HANGS, *spots)


def battlement(r, x, z, y, reach):
    """The stone top of a tower: it sticks out on corbels, with gaps to look through."""
    for a in range(-reach, reach + 1):
        for b in range(-reach, reach + 1):
            rim = max(abs(a), abs(b)) == reach
            r.both(x + a, y, z + b, *(stair(toward(a, b), "top") if rim else PILLAR))
            r.both(x + a, y + 1, z + b, *(PILLAR if rim else ("spruce_planks", "bracket")))
            if rim and (a + b) % 2 == 0:
                r.both(x + a, y + 2, z + b, *PILLAR)


def tower(r, z, step, high):
    """Five blocks wide: its upper part leans one block in over the road, under a wide top."""
    around = range(z - 2, z + 3)
    r.fill(range(5), [1, 2], around, *FOOTING)
    r.fill(range(5), range(3, step), around, *PILLAR)
    r.fill([0], [step], around, *stair("east"))
    r.fill(range(1, 6), range(step, high + 1), around, *PILLAR)
    for side, inside, way in ((z + 2, -1, "north"), (z - 2, 1, "south")):
        r.fill(range(5), [1], [side - inside], *cobble(way))
        r.fill([0, 4], [2], [side - inside], *cobble(way))
        for x in (1, 2, 3):  # a tall arched niche with a window at the back of it
            for y in range(3, step - 2):
                r.clear(x, y, side)
            r.both(x, 3, side, *TOP)
        r.both(1, step - 3, side, *stair("west", "top"))
        r.both(3, step - 3, side, *stair("east", "top"))
        window(r, 2, step - 5, side + inside, inside)
        for y in range(high - 2, step + 1, -5):
            window(r, 3, y, side, inside)
            window(r, 3, y - 1, side, inside)
    battlement(r, 3, z, high + 1, 3)
    crown(r, 3, high + 2, z)


def pier(r, z, high):
    """A stone pier: a stepped foot, a shaft with a groove down each face, and a wide top."""
    around = (z - 1, z, z + 1)
    r.fill(range(3), [1, 2], around, *FOOTING)
    r.fill(range(3), range(3, high + 1), around, *PILLAR)
    for side, way in ((z + 1, "north"), (z - 1, "south")):
        for y in range(4, high - 1):
            for at in (1, r.wide - 2):
                r.blocks.pop((at, y, side))
                r.marks.pop((at, y, side))
        out = 2 * side - z
        r.fill(range(3), [1], [out], *cobble(way))
        r.fill(range(3), [high], [out], *stair(way, "top"))
        r.fill(range(3), [high + 1], [out], *PILLAR)
        r.fill([0, 2], [high + 2], [out], *PILLAR)
    r.fill(range(3), [high + 1], around, *PILLAR)
    r.fill(range(3), [high + 2], around, *TOP)
    r.both(1, high + 2, z, *PILLAR)
    crystal(r, 1, high + 3, z, 1)


def lane():
    """A small stepped arch: slim legs on stone feet, under a curved strip of roof."""
    def ground(off, near):
        return VERGE if off == 0 else PATH

    r = road(5, LAMPS, 3, ground, VERGE, CURB, 1)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *POST)
        r.put(x, 3, z, *STANDS)
    front = r.deep - 1
    m = front - 1
    r.both(0, 1, m, *FOOTING)
    r.fill([0], [2, 3, 4], [m], *SLIT)
    r.both(0, 5, m, *PILLAR)
    r.both(0, 6, m, *SLIT)
    r.both(0, 7, m, *STANDS)
    r.both(1, 5, m, *stair("west", "top"))
    r.both(1, 6, m, *stair("east"))
    r.both(2, 6, m, *PILLAR)
    r.both(2, 7, m, *SLIT)
    r.both(2, 8, m, *STANDS)
    flowers(r, (0, front, "poppy"), (4, front, "open_eyeblossom"), (4, m - 1, "cornflower"))
    wayside(r, (3, 1, False), (8, 1, True), (11, 1, False), (15, 1, True))
    burst(r, (2, 6, m))
    burst(r, (0, 5, m), (4, 5, m), wild=True)
    for x, y in ((0, 5), (0, 4), (0, 3), (1, 6), (1, 7)):  # legs too slim to grow on, so it hangs beside them
        for z in (m - 1, front):
            for at in (x, 4 - x):
                if (at, y, z) not in r.blocks:
                    r.put(at, y, z, *LEAVES)
    overgrow(r, m)
    r.cover()
    r.up = [(3, 3)]
    return r


def street():
    """A small round stone arch between two low posts, with a crystal for its keystone."""
    def ground(off, near):
        if near == 0:
            return FLAGS if off in (1, 2) else EDGE
        return EDGE if off == 0 else stud(near - 5) if off == 1 else PAVED

    r = road(7, LAMPS, 5, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 6, 13, -1)
    front = r.deep - 1
    m = front - 2
    r.fill([0, 1], [1], [m - 1, m, m + 1], *FOOTING)
    r.fill([0, 1], [2], [m], *FOOTING)
    for z, way in ((m + 1, "north"), (m - 1, "south")):
        r.both(1, 2, z, *cobble(way))
    r.fill([0], [3, 4], [m], *PILLAR)
    r.both(0, 5, m, *SLIT)
    r.both(0, 6, m, *STANDS)
    r.fill([1], range(3, 8), [m], *PILLAR)
    r.both(1, 8, m, *stair("east"))
    r.both(2, 7, m, *stair("west", "top"))
    r.fill([2], [8, 9], [m], *PILLAR)
    r.fill([3], [8, 9, 10], [m], *PILLAR)
    lanterns_down(r, m, (3, 7, 1))
    flowers(r, (0, front, "poppy"), (6, front, "open_eyeblossom"), (6, front - 4, "cornflower"))
    wayside(r, (2, 1, True), (3, 1, False), (8, 1, False), (10, 1, True), (11, 1, False), (15, 1, True))
    burst(r, (3, 10, m))
    burst(r, (6, 4, m), (0, 4, m), (1, 7, m), (5, 7, m), (3, 8, m), wild=True)
    overgrow(r, m)
    r.cover()
    r.up = [(3, 4)]
    return r


def low_lane():
    """A little stone arch with a crystal for its keystone, between two lanterns."""
    r = low_gate(lane(), ["L a L", "SSASS", "W[ ]W", "W   W", "F   F"], END)
    overgrow(r, r.deep - 3)
    return r


def low_street():
    """The street's round arch on short legs."""
    r = low_gate(street(), ["   a   ", "L sAs L", "W/SSS\\W", "SS[ ]SS", "SS   SS", "FF   FF", "FF   FF"], END)
    overgrow(r, r.deep - 5)
    return r


def main_street():
    """A round stone arch grown over with leaves, lanterns hanging under it."""
    def ground(off, near):
        if near == 0:
            return EDGE
        return EDGE if off == 0 else stud(near - 6) if off == 1 else PAVED

    r = road(9, LAMPS, 6, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 8, 13, -1)
    front = r.deep - 1
    m = front - 2
    deep = (m - 1, m, m + 1)
    r.fill([0, 1], [1, 2], deep, *FOOTING)
    r.fill([0], range(3, 8), deep, *PILLAR)
    r.fill([1], range(3, 9), deep, *PILLAR)
    r.fill([2], [9], deep, *PILLAR)
    r.fill([3, 4], [9, 10], deep, *PILLAR)
    r.fill([2], [8], deep, *stair("west", "top"))
    r.fill([0], [8], deep, *stair("east"))
    r.fill([1], [9], deep, *stair("east"))
    r.fill([2], [10], deep, *TOP)
    for z, way in ((m + 1, "north"), (m - 1, "south")):
        r.both(4, 9, z, *GEM)
        r.both(1, 5, z, *CARVED)
        r.fill([0, 1], [1], [2 * z - m], *cobble(way))
    lanterns_down(r, m, (2, 7, 2), (3, 8, 2), (4, 8, 1), (5, 8, 3), (6, 7, 1))
    flowers(r, (0, m - 3, "poppy"), (1, m - 3, "open_eyeblossom"), (8, m - 3, "allium"), (7, m - 3, "cornflower"))
    burst(r, (4, 11, m), (4, 10, m), (4, 9, m + 1), (4, 9, m - 1))
    burst(r, (7, 7, m + 1), (1, 7, m + 1), (0, 4, m + 1), (8, 4, m + 1), (5, 10, m + 1), (1, 7, m - 1), (8, 5, m - 1), wild=True)
    vines(r, (3, 8, m + 1, 2), (5, 8, m + 1, 3), (3, 8, m - 1, 3), (5, 8, m - 1, 2))
    r.lift(5, 2, range(m - 2, r.deep))
    wayside(r, (2, 1, False), (3, 1, True), (7, 1, False), (8, 1, False), (10, 1, True), (11, 1, True), (12, 1, False), (16, 1, True))
    overgrow(r, m - 1)
    r.cover()
    r.up = [(4, 6)]
    return r


def high_street():
    """A heavy stone arch between two piers, each with a crystal on top."""
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 5) if off == 1 else FLAGS if off >= 4 else PAVED

    r = road(11, LAMPS, 5, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 10, 13, -1)
    front = r.deep - 1
    m = front - 2
    for z in (m - 1, m, m + 1):
        r.both(3, 7, z, *stair("west", "top"))
        r.both(3, 8, z, *PILLAR)
        r.both(4, 8, z, *stair("west", "top"))
        r.fill([3, 4], [9], [z], *PILLAR)
        r.both(5, 9, z, *(PILLAR if z == m else GEM))
        r.fill([3, 4, 5], [10], [z], *(PILLAR if z == m else TOP))
    r.fill([3, 4, 5], [11], [m], *TOP)
    pier(r, m, 11)
    lanterns_down(r, m, (3, 6, 1), (4, 7, 2), (6, 7, 1), (7, 6, 2))
    r.put(5, 8, m, "spore_blossom", "hanging flower")
    flowers(r, (0, m - 4, "flowering_azalea"), (10, m - 4, "poppy"), (9, m - 4, "allium"))
    wayside(r, (2, 1, False), (3, 1, True), (7, 1, False), (8, 1, False), (10, 1, True), (11, 1, True), (12, 1, False), (15, 1, False), (16, 1, True))
    burst(r, (1, 14, m), (9, 14, m), (9, 15, m), (5, 9, m + 1), (5, 9, m - 1))
    burst(r, (2, 9, m + 1), (2, 8, m + 1), (8, 8, m + 1), (0, 5, m + 1), (10, 4, m + 1), (10, 5, m + 1), (0, 6, m - 1), (8, 9, m - 1), (10, 9, m + 1), wild=True)
    vines(r, (0, 10, m + 2, 5), (2, 10, m + 2, 3), (8, 10, m + 2, 4), (10, 10, m + 2, 3), (5, 8, m + 1, 2), (5, 8, m - 1, 3), (9, 10, m - 2, 3), (1, 10, m - 2, 4))
    overgrow(r, m - 1)
    r.cover()
    r.up = [(4, 4)]
    return r


def compass(x, z):
    """A star of dark stone in a ring of pale ones."""
    n = ring(x, z)
    if n > 3:
        return None
    return FLAGS if n == 3 else CARVED if n == 0 else DARK if 0 in (x, z) else PAVED if abs(x) != abs(z) else FLAGS


def avenue():
    """The great gate: two towers of different heights, with an arch between them."""
    def ground(off, near):
        if off == 0 or near == 0:
            return EDGE
        return stud(near - 7) if off == 1 else FLAGS if off >= 6 else PAVED

    r = road(15, LAMPS, 7, ground, EDGE, CURB, 2)
    lamp(r, 0, 5, 1)
    lamp(r, 14, 13, -1)
    r.inlay(7, 3, compass)
    front = r.deep - 1
    m = front - 3
    for z in range(m - 2, m + 3):
        r.both(5, 8, z, *stair("west", "top"))
        r.both(5, 9, z, *PILLAR)
    for z in (m - 1, m, m + 1):
        r.both(6, 9, z, *stair("west", "top"))
        r.fill([6, 7], [10, 11], [z], *PILLAR)
        r.both(7, 10, z, *(PILLAR if z == m else GEM))
        r.both(6, 12, z, *PILLAR)
    tower(Side(r, False), m, 10, 13)
    tower(Side(r, True), m, 10, 16)
    lanterns_down(r, m, (5, 7, 1), (6, 8, 3), (8, 8, 2), (9, 7, 2))
    r.put(7, 9, m, "spore_blossom", "hanging flower")
    flowers(r, (0, m - 3, "flowering_azalea"), (1, m - 3, "open_eyeblossom"), (14, m - 3, "allium"), (13, m - 3, "flowering_azalea"))
    wayside(r, (2, 1, False), (2, 1, True), (3, 1, False), (3, 1, True), (7, 1, False), (8, 1, True), (10, 1, True), (11, 1, False), (12, 1, False), (15, 1, False), (16, 1, True))
    burst(r, (7, 10, m + 1), (7, 11, m + 1), (7, 10, m - 1))
    burst(r, (5, 12, m + 2), (5, 13, m + 2), (1, 12, m + 2), (0, 5, m + 2), (0, 4, m + 2), (4, 6, m + 2), (13, 13, m + 2), (10, 14, m + 2), (14, 4, m + 2), (14, 5, m + 2), (10, 6, m + 2), (4, 6, m - 2), (14, 7, m - 2), (1, 11, m - 2), wild=True)
    vines(r, (0, 13, m + 3, 4), (4, 13, m + 3, 2), (2, 13, m + 3, 3), (14, 16, m + 3, 5), (9, 16, m + 3, 2), (12, 16, m + 3, 3), (6, 13, m - 3, 2), (12, 16, m - 3, 4),
          (2, 13, m - 3, 3), (7, 9, m + 1, 2))
    overgrow(r, m - 2)
    r.cover()
    return r


def high_street_turned():
    return high_street().flipped()


def avenue_turned():
    return avenue().flipped()


END = {
    "F": FOOTING, "S": PILLAR, "C": CARVED, "W": SLIT, "s": TOP, "A": GEM, "G": GLOW, "p": POST, "L": STANDS, "l": HANGS,
    "a": ("amethyst_cluster[facing=up]", "crystal tip"), "_": cobble("north"), "/": stair("east"), "\\": stair("west"),
    "[": stair("west", "top"), "]": stair("east", "top"),
}


def ended(wide, rows, front, wild, hung=(), blooms=()):
    """A wall across a road with what may grow on it: wild crystals, hanging vines, and flowers at its foot."""
    r = dead_end(wide, rows, END, front)
    vines(r, *hung)
    flowers(r, *((x, 1, flower) for x, flower in blooms))
    burst(r, *wild, wild=True)
    overgrow(r, 0)
    return r


def lane_end():
    """A low field wall between two lamps, with a crystal grown through the middle."""
    return ended(5, ["L a L", "WsAsW", "FSASF", "FFFFF"], [" _ _ "], [(1, 2, 0)], blooms=((0, "poppy"), (4, "cornflower")))


def street_end():
    """The street's little arch again, walled up, with a lamp in the niche."""
    return ended(7, ["   a   ", "L sAs L", "W/SSS\\W", "SSSSSSS", "SSSSSSS", "FFFFFFF"],
                 [" sssss ", " S[S]S ", " S l S ", "_F   F_"], [(5, 3, 1), (0, 2, 0)], blooms=((2, "open_eyeblossom"), (4, "poppy")))


def main_street_end():
    """Two walled-up arches under battlements, grown over like the arch at the other end."""
    return ended(9, ["    a    ", "L  /A\\  L", "SWsSSSsWS", "SSSSSSSSS", "SSSSSSSSS", "SSSSSSSSS", "FFFFFFFFF"],
                 ["s       s", "SSSSCSSSS", "S[l]S[l]S", "S   S   S", "F   F   F"], [(0, 4, 1), (8, 2, 1)],
                 blooms=((1, "poppy"), (3, "open_eyeblossom"), (5, "allium"), (7, "cornflower")))


def high_street_end():
    """The two grooved piers with a crystal on each, and a crystal standing in the niche between them."""
    return ended(11, [" a       a ", " A       A ", "SSS     SSS", "SSSs/S\\sSSS", "SSSSSSSSSSS", "SSSSSSSSSSS", "SSSSSSSSSSS", "FFFFFFFFFFF"],
                 ["sss     sss", "SSS sss SSS", "S S[SCS]S S", "S S l l S S", "SSS  a  SSS", "FFF_ A _FFF"],
                 [(2, 5, 1), (8, 4, 1), (10, 2, 1)], ((1, 4, 1, 2), (9, 4, 1, 1)), ((4, "flowering_azalea"), (6, "poppy")))


def avenue_end():
    """Two squat towers with a lit window each, and a crystal shrine in the wall between them."""
    return ended(15, ["  a         a  ", "SsAsS  a  SsAsS", "SSSSS /A\\ SSSSS", "SSGSSSSSSSSSGSS", "SSGSSSSSSSSSGSS", "SSSSSSSSSSSSSSS", "SSSSSSSSSSSSSSS", "FFFFFFFFFFFFFFF"],
                 ["s s s     s s s", "SSSSS     SSSSS", "[ p ]sssss[ p ]", "S p S[SCS]S p S", "SSSSS l l SSSSS", "SSSSS  a  SSSSS", "FFFFF_ A _FFFFF"],
                 [(4, 6, 1), (0, 3, 1), (10, 3, 1), (14, 6, 1)], ((1, 5, 1, 2), (3, 5, 1, 1), (13, 5, 1, 2)), ((6, "flowering_azalea"), (8, "allium")))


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
BALE = ("hay_block[axis=x]", "hay")


def barrel():
    return thing(1, 1, {(0, 1, 0): BARREL}, 3)


def bale():
    return thing(1, 1, {(0, 1, 0): BALE})


def pot():
    return thing(1, 1, {(0, 1, 0): ("potted_poppy", "pot")}, 2)


THINGS = pieces(barrel, bale, pot)
MARKS = [
    (4, [(0, 0, 0, "cobblestone", "plot stone")]),
    (4, [(0, 0, 0, "cobblestone_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "cobblestone_wall", "plot post")]),
    (2, [(0, 0, 0, "cobblestone", "plot stone"), (0, 1, 0, "cobblestone_slab[type=bottom]", "plot slab")]),
    (2, [(0, 0, 0, "cobblestone", "plot stone"), (1, 0, 0, "cobblestone_slab[type=bottom]", "plot slab")]),
    (1, [(0, 0, 0, "cobblestone", "plot stone"), (0, 1, 0, "cobblestone_wall", "plot post"), (1, 0, 1, "cobblestone_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "spruce_fence", "plot stake")]),
    (2, [(0, 0, 0, "stone_button[face=floor,facing=north]", "plot pebbles"), (1, 0, 1, "stone_button[face=floor,facing=east]", "plot pebbles")]),
    *boulders(("cobblestone", "plot stone"), ("cobblestone_slab[type=bottom]", "plot slab")),
]


def plot_marks_a():
    return plot_marks(MARKS, 3)


def plot_marks_b():
    return plot_marks(MARKS, 11)


def plot_marks_c():
    return plot_marks(MARKS, 29)


def empty():
    return empty_plot(("dirt_path", "door path"), ("cobblestone_slab[type=bottom]", "site stones"), ("cobblestone_stairs[facing=north]", "site step"), ("spruce_log", "site post"), ("lantern", "door lamp"), lambda way: (f"iron_chain[axis={way}]", "site rope"), ("spruce_log[axis=x]", "site goods"))


FLOOR = gem_floor("concrete_powder")


def plaza():
    """The gem as a rose window laid in the ground: eight petals of bright pigment between ribs of stone."""
    def ground(x, z):
        far, (side, off) = ring(x, z), sector(x, z)
        if far <= 9:
            if far in (2, 9) or far > 2 and off < 0.6:
                return FLAGS
            return FLOOR[side] if far > 2 else CARVED if far == 0 else ("calcite", "gem middle")
        if abs(x) < 3:
            return FLAGS if abs(x) == 2 or z % 3 == 0 else PAVED
        return VERGE if (x * 7 + z * 13 + x * z * 3) % 17 < 2 else PAVED

    r = court(rounded(8), ground, EDGE, CURB)
    for x, z in ((1, 7), (1, 17), (4, 24)):
        r.both(x, 1, z, *FOOT)
        r.both(x, 2, z, *STANDS)
    crystal(r, 3, 1, 3, tall=1)
    r.both(4, 1, 3, "medium_amethyst_bud[facing=up]", "small crystals")
    wayside(r, (20, 2, False), (21, 3, True), (22, 2, True), (23, 4, False), (4, 4, True), (4, 3, False))
    r.cover()
    return r


def braced(r, first):
    """What grows on a gate, and wild crystals breaking out of its shoulders."""
    top = max(y for x, y, z in r.blocks if z == first and x == 0)
    burst(r, (0, top - 1, first), (r.wide - 1, 4, first), wild=True)
    overgrow(r, first)


# What holds the gem in medieval times: rough horns of stone that turn to crystal at their tips.
CITY_GATES = {
    15: (13, [
        "   a    ",
        "  AA    ",
        " AA     ",
        "SA      ",
        "SS      ",
        "SS      ",
        "SS      ",
        "]SS     ",
        " ]SS    ",
        "  ]SSSSS",
        " /1234SA",
        " /SSSSSS",
        "/SSS[ l ",
        "SSS[    ",
        "SSS     ",
        "SSS     ",
        "SSS     ",
        "FSS     ",
        "FFF     ",
    ]),
    11: (10, [
        "  a   ",
        " AA   ",
        "SA    ",
        "SS    ",
        "SS    ",
        "]S    ",
        " ]SS  ",
        "  ]SSS",
        "/1234A",
        "SS[   ",
        "SS    ",
        "SS    ",
        "SS    ",
        "SS    ",
        "FS    ",
        "FF    ",
    ]),
    9: (9, [
        " a   ",
        " A   ",
        "SA   ",
        "S    ",
        "S    ",
        "]S   ",
        " ]SSS",
        "1234A",
        "S[   ",
        "S    ",
        "S    ",
        "S    ",
        "S    ",
        "F    ",
        "F    ",
    ]),
    7: (8, [
        "a   ",
        "A   ",
        "A   ",
        "S   ",
        "SS  ",
        "]SSA",
        "S[  ",
        "1   ",
        "2   ",
        "3   ",
        "4   ",
        "S   ",
        "F   ",
    ]),
    5: (7, [
        "a  ",
        "SSA",
        "1[ ",
        "2  ",
        "3  ",
        "4  ",
        "F  ",
    ]),
}


PIECES = THINGS | pieces(lane, low_lane, street, low_street, main_street, high_street, high_street_turned, avenue, avenue_turned, lane_end, street_end, main_street_end, high_street_end, avenue_end, crossing, plaza, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, END | {"C": CARVED}, braced)
SB, CO = "stone_brick", "cobblestone"
# What a road's own rows don't need: these are listed newest first already.
ROWS = gem_rows("concrete_powder") | {
    "gem middle": {50: [("calcite", 75), ("diorite", 25)], 100: [("calcite", 30), ("diorite", 70)]},
    "pot": {"patch": 1, 50: [("potted_poppy", 40), ("potted_fern", 60)], 100: [("potted_fern", 30), ("potted_dead_bush", 70)]},
    "plot filler": {"patch": 1, 0: [("air", 15), ("short_grass", 25), ("cobblestone", 25), ("andesite_slab", 20), ("stone_slab", 15)], 100: [("air", 10), ("short_grass", 30), ("mossy_cobblestone", 30), ("mossy_cobblestone_slab", 30)]},
    "plot weeds": {"patch": 1, 0: [("air", 45), ("short_grass", 30), ("fern", 15), ("oxeye_daisy", 10)], 50: [("air", 25), ("short_grass", 35), ("fern", 25), ("moss_carpet", 15)], 100: [("short_grass", 25), ("fern", 30), ("moss_carpet", 25), ("dead_bush", 8), ("brown_mushroom", 12)]},
    "plot stone": {"patch": 1, 0: [("cobblestone", 40), ("andesite", 30), ("stone", 30)], 50: [("cobblestone", 25), ("andesite", 30), ("mossy_cobblestone", 45)], 100: [("andesite", 20), ("mossy_cobblestone", 80)]},
    "plot slab": {"patch": 1, 0: [("cobblestone_slab", 40), ("andesite_slab", 30), ("stone_slab", 30)], 50: [("cobblestone_slab", 30), ("andesite_slab", 25), ("mossy_cobblestone_slab", 45)], 100: [("andesite_slab", 20), ("mossy_cobblestone_slab", 80)]},
    "plot post": {"patch": 1, 0: [("cobblestone_wall", 55), ("andesite_wall", 45)], 50: [("andesite_wall", 45), ("mossy_cobblestone_wall", 55)], 100: [("andesite_wall", 20), ("mossy_cobblestone_wall", 80)]},
    "plot stake": {"patch": 1, 0: ["spruce_fence"], 100: [("spruce_fence", 50), ("dark_oak_fence", 50)]},
    "plot pebbles": {"patch": 1, 0: ["stone_button"]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 2, 0: ["cobblestone_slab"], 50: [("cobblestone_slab", 60), ("mossy_cobblestone_slab", 40)], 100: [("cobblestone_slab", 20), ("mossy_cobblestone_slab", 80)]},
    "site step": {"patch": 2, 0: ["cobblestone_stairs"], 50: [("cobblestone_stairs", 60), ("mossy_cobblestone_stairs", 40)], 100: [("cobblestone_stairs", 20), ("mossy_cobblestone_stairs", 80)]},
    "site post": {"patch": 2, 0: ["spruce_log"], 100: [("spruce_log", 40), ("dark_oak_log", 60)]},
    "site rope": {"patch": 2, 0: ["iron_chain"]},
    "site goods": {"patch": 2, 0: ["spruce_log"], 100: [("spruce_log", 40), ("dark_oak_log", 60)]},
    "street lamp": lanterns(),
    "door lamp": lanterns(),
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
    "gate window": {"patch": 1, 50: [("shroomlight", 50), ("spruce_planks", 50)], 100: ["dark_oak_planks"]},
    "bracket": {50: [("spruce_planks", 60), ("dark_oak_planks", 40)], 100: ["dark_oak_planks"]},
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "small crystals": {100: ["small_amethyst_bud"]},
    "hanging flower": {100: ["air"]},
    "glow vines": {"patch": 3, 0: [("cave_vines_plant[berries=true]", 60), ("air", 40)], 50: [("cave_vines_plant[berries=true]", 35), ("cave_vines_plant[berries=false]", 25), ("air", 40)], 100: [("pale_hanging_moss", 60), ("air", 40)]},
    "glow lichen": {"patch": 2, 0: [("glow_lichen", 35), ("air", 65)], 50: [("glow_lichen", 45), ("air", 55)], 100: [("glow_lichen", 60), ("air", 40)]},
    "mushrooms": {"patch": 1, 0: [("brown_mushroom", 35), ("red_mushroom", 30), ("air", 35)]},
    "road inlay": mossy(["cobbled_deepslate"], [("cobbled_deepslate", 100)], [("cobbled_deepslate", 60), ("tuff", 40)]),
    "wayside plants": {
        "patch": 1,
        0: [("pink_petals[flower_amount=3]", 20), ("wildflowers[flower_amount=4]", 15), ("open_eyeblossom", 20), ("medium_amethyst_bud[facing=up]", 10), ("flowering_azalea", 10), ("air", 25)],
        50: [("pink_petals[flower_amount=2]", 15), ("open_eyeblossom", 10), ("fern", 20), ("azalea", 15), ("leaf_litter", 20), ("air", 20)],
        100: [("fern", 40), ("azalea", 15), ("leaf_litter", 30), ("air", 15)],
    },
    "wild crystal": {"patch": 3, 0: [("amethyst_block", 40), ("stone_bricks", 60)], 100: [("amethyst_block", 20), ("tuff", 20), ("mossy_stone_bricks", 60)]},
    "wild crystal tip": {"patch": 3, 0: [("amethyst_cluster", 40), ("air", 60)], 50: [("large_amethyst_bud", 40), ("air", 60)], 100: [("medium_amethyst_bud", 40), ("air", 60)]},
    "wild small crystals": {"patch": 3, 0: [("medium_amethyst_bud", 40), ("air", 60)], 100: [("small_amethyst_bud", 40), ("air", 60)]},
    "climbing leaves": {
        "patch": 5,
        0: [("azalea_leaves[persistent=true]", 19), ("flowering_azalea_leaves[persistent=true]", 14), ("air", 67)],
        50: [("azalea_leaves[persistent=true]", 16), ("flowering_azalea_leaves[persistent=true]", 4), ("pale_oak_leaves[persistent=true]", 16), ("air", 64)],
        100: [("pale_oak_leaves[persistent=true]", 41), ("air", 59)],
    },
    "flower soil": {},
    "flowers": {"patch": 1, 0: [("poppy", 25), ("open_eyeblossom", 30), ("allium", 20), ("cornflower", 25)], 50: [("poppy", 25), ("open_eyeblossom", 25), ("fern", 50)], 100: ["fern"]},
    "chain": {},
    "barrel": {"patch": 1, 100: [("barrel", 75), ("air", 25)]},
    "hay": {"patch": 2, 50: [("hay_block", 80), ("moss_block", 20)], 100: [("hay_block", 35), ("moss_block", 45), ("air", 20)]},
}
# What the palettes for one part of the era have instead: the last medieval roads already have some brick.
PARTS = {
    "Late": {
        "road": mossy([(CO, 50), (SB + "s", 30), ("bricks", 20)], [(CO, 55), (SB + "s", 25), ("bricks", 20)], [(CO, 60), ("cracked_" + SB + "s", 25), ("bricks", 15)]),
        "curb": {"patch": 2, 0: [(SB + "_slab", 100)], 50: [(SB + "_slab", 65), ("mossy_" + SB + "_slab", 35)], 100: [(SB + "_slab", 30), ("mossy_" + SB + "_slab", 70)]},
        "gate foot": {0: ["bricks"], 50: [("bricks", 80), ("mud_bricks", 20)], 100: [("bricks", 50), ("mud_bricks", 50)]},
    }
}
