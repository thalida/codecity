"""Draws the pieces a style lays on its streets. x runs across the road, z from its open end to its
entrance, and y is 0 at the ground. The middle column repeats, so a road can have any width."""

import random
import re
from math import atan2, hypot, pi

GRASS = ("grass_block",)
LEAF = "leaf_litter[segment_amount="


def mirrored(block):
    return block.replace("=east", "=?").replace("=west", "=east").replace("=?", "=west")


class Road:
    def __init__(self, wide, deep, use="street"):
        self.wide, self.deep, self.use = wide, deep, use
        self.blocks, self.marks, self.often = {}, {}, 1
        self.swept = set()  # spots where nothing gathers
        self.across, self.back, self.up = [(wide // 2, wide // 2)], [], []
        self.below = 1  # rows that replace the ground

    def put(self, x, y, z, block, label=None):
        self.blocks[x, y, z] = "minecraft:" + block
        self.marks.pop((x, y, z), None)
        if label:
            self.marks[x, y, z] = label

    def both(self, x, y, z, block, label=None, other=None):
        """The same on the other side, turned around if it has a direction."""
        self.put(x, y, z, block, label)
        self.put(self.wide - 1 - x, y, z, other or mirrored(block), label)

    def fill(self, xs, ys, zs, block, label=None):
        """A box of one block, and the same on the other side."""
        for x in xs:
            for y in ys:
                for z in zs:
                    self.both(x, y, z, block, label)

    def ground(self, of):
        """of(x, z) says the block and label for each spot."""
        for x in range(self.wide):
            for z in range(self.deep):
                if spot := of(x, z):
                    self.put(x, 0, z, *spot)

    def cover(self, edge=1):
        """What gathers on it wherever nothing stands: leaves on some spots, moss on the others. Within
        `edge` of a side it gets thicker."""
        for x, y, z in list(self.blocks):
            lawn = self.blocks[x, y, z] == "minecraft:" + GRASS[0] and (x, y, z) not in self.marks
            if y or lawn or (x, z) in self.swept or (x, 1, z) in self.blocks or self.marks.get((x, y, z)) in GEM_FLOOR:
                continue
            side = "edge" if min(x, self.wide - 1 - x) < edge else "road"
            if (x * 7 + z * 13 + x * z * 5) % 11 < 6:
                self.put(x, 1, z, "leaf_litter", side + " leaves")
            else:
                self.put(x, 1, z, "moss_carpet", side + " moss")

    def flipped(self):
        """The same road seen in a mirror, for a gate whose sides differ."""
        r = Road(self.wide, self.deep, self.use)
        r.often, r.across, r.back, r.up = self.often, self.across, self.back, self.up
        r.swept = {(self.wide - 1 - x, z) for x, z in self.swept}
        for (x, y, z), block in self.blocks.items():
            r.put(self.wide - 1 - x, y, z, mirrored(block).removeprefix("minecraft:"), self.marks.get((x, y, z)))
        return r

    def plant(self, *spots):
        """Plants set into the road, each in its own soil so it can grow there."""
        for x, z, soil, plant in spots:
            self.put(x, 0, z, *soil)
            self.put(x, 1, z, *plant)

    def inlay(self, z, radius, spot):
        """A pattern set flat into the middle of the road, which stays swept so it can be seen. spot(x, z)
        says each spot's block, counting from its middle, or None to leave the road as it is."""
        for a in range(-radius, radius + 1):
            for b in range(-radius, radius + 1):
                if block := spot(a, b):
                    self.put(self.wide // 2 + a, 0, z + b, *block)
                    self.swept.add((self.wide // 2 + a, z + b))

    def lift(self, y, by, zs):
        """Makes what stands in these rows taller: from y up it moves up, over copies of the layer below."""
        old = {c: (b, self.marks.get(c)) for c, b in self.blocks.items() if c[1] >= y - 1 and c[2] in zs}
        for c in old:
            if c[1] >= y:
                del self.blocks[c]
                self.marks.pop(c, None)
        for (x, at, z), (block, label) in old.items():
            for to in range(y, y + by) if at == y - 1 else [at + by]:
                self.put(x, to, z, block.removeprefix("minecraft:"), label)

    def curb(self, block, ends=True):
        """A raised edge along both sides, and around the open end, for whatever is not there yet."""
        for x in range(self.wide):
            for z in range(self.deep):
                sides = [(x - 1, z), (x + 1, z), (x, z - 1)] if ends else [(x - 1, z), (x + 1, z)]
                road = lambda c: (c[0], 0, c[1]) in self.blocks and self.blocks[c[0], 0, c[1]] != "minecraft:" + GRASS[0]
                if road((x, z)) and not all(map(road, sides)) and (x, 1, z) not in self.blocks:
                    self.put(x, 1, z, *block)

    def front(self, z, rows, key):
        """What stands across the road, drawn the way it looks from the front: rows from the top down to
        the ground, a letter for each block. The key says which block that is."""
        for y, row in enumerate(reversed(rows), 1):
            assert len(row) == self.wide, (row, self.wide)
            for x, letter in enumerate(row):
                if letter != " ":
                    self.put(x, y, z, *key[letter])

    def faces(self, middle, out, rows, key):
        """The same drawing on the front and on the back, so many blocks out from the middle."""
        for z in {middle - out, middle + out}:
            self.front(z, rows, key)

    def about(self, ints):
        out = {"use": self.use}
        if self.often != 1:
            out["frequency"] = self.often
        for key, spans in (("across", self.across), ("back", self.back), ("up", self.up)):
            if spans:
                out[key] = ints(v for s in sorted(spans) for v in s)
        return out


INWARD = {(-1, 0): "east", (1, 0): "west", (0, -1): "south", (0, 1): "north"}


def toward(a, b):
    """Which way a stair faces to climb to the middle from this far off it."""
    return INWARD[(0, (b > 0) - (b < 0))] if abs(b) >= abs(a) else INWARD[((a > 0) - (a < 0), 0)]


class Side:
    """Draws on one side of the road only, so a gate's two towers can differ."""

    def __init__(self, r, right):
        self.r, self.right = r, right

    def both(self, x, y, z, block, label=None):
        if self.right:
            self.r.put(self.r.wide - 1 - x, y, z, mirrored(block), label)
        else:
            self.r.put(x, y, z, block, label)

    def fill(self, xs, ys, zs, block, label=None):
        for x in xs:
            for y in ys:
                for z in zs:
                    self.both(x, y, z, block, label)

    def clear(self, x, y, z):
        at = (self.r.wide - 1 - x if self.right else x, y, z)
        self.r.blocks.pop(at)
        self.r.marks.pop(at, None)


def grow(r, first, stone, leaves, lichen):
    """Everywhere on a gate that something may grow. The pack says how much of it does, in clumps, so each
    street's gate has its own: leaves and lichen on the faces of its stone, leaves only from its shoulders up.
    `stone` names the labels it may grow on."""
    gate = {c for c in r.blocks if c[2] >= first and c[1] > 0 and r.marks.get(c) in stone}
    whole = {c for c in gate if not re.search("stairs|slab|wall", r.blocks[c])}
    free = lambda c: c not in r.blocks and 0 <= c[0] < r.wide and 0 <= c[2] < r.deep
    high = max(y for _, y, _ in gate)
    for x, y, z in sorted(gate):
        for way, wall in ((1, "north"), (-1, "south")):
            at = (x, y, z + way)
            walled = all((x + side, y, z + way) in gate for side in (-1, 1))
            if y < 3 or not free(at) or walled or (x, y, z) not in whole:
                continue
            if (x + 2 * y) % 5 == 0:
                r.put(*at, f"glow_lichen[{wall}=true]", lichen)
            elif y > high * 0.4:
                r.put(*at, *leaves)
        if y > 5 and free((x, y + 1, z)) and (x, y, z) in whole:
            r.put(x, y + 1, z, *leaves)


def drops(r, z, chain, lamp, *spots):
    """Lanterns on chains of different lengths: where each hangs from, and how far down."""
    for x, top, long in spots:
        for y in range(top - long + 1, top + 1):
            r.put(x, y, z, *chain)
        r.put(x, top - long, z, *lamp)


def join(r):
    """Turns bars toward what they touch, the way the game does when somebody builds with them."""
    loose = re.compile("lantern|chain|leaves|vines|lichen|rod|cluster|bud|slab|carpet|litter|azalea|bush|stairs|flower|petals")
    for (x, y, z), block in list(r.blocks.items()):
        if block.split("[")[0].endswith("_bars"):
            near = {"east": (x + 1, y, z), "west": (x - 1, y, z), "south": (x, y, z + 1), "north": (x, y, z - 1)}
            on = [way for way, at in near.items() if at in r.blocks and not loose.search(r.blocks[at])]
            r.blocks[x, y, z] = block.split("[")[0] + ("[" + ",".join(f"{w}=true" for w in on) + "]" if on else "")


LAMPS = 16  # rows of a road that repeat, with a lamp on one side and halfway on the other


def paved(wide, stretch, entrance, ground, edge, curb, rounded=0):
    """A road that repeats a stretch with lamps, then single rows to fit. ground(off, near) says each
    spot's block, by how far it is from the side and from the entrance."""
    r = Road(wide, 2 + stretch + 1 + entrance)
    r.back = [(2, 1 + stretch), (2 + stretch, 2 + stretch)]

    def of(x, z):
        off = min(x, wide - 1 - x)
        if z + off < rounded:
            return GRASS
        if z + off == rounded or z == 0:
            return edge
        return ground(off, r.deep - 1 - z)

    r.ground(of)
    r.curb(curb)
    return r


def square(ground, edge, curb):
    """Where another road joins. ground(a, b) counts from the nearest sides, up to 4 in the middle."""
    r = Road(9, 9, "crossing")
    r.back = [(4, 4)]
    r.ground(lambda x, z: edge if x in (0, 8) or z in (0, 8) else ground(min(x, 8 - x), min(z, 8 - z)))
    r.curb(curb, ends=False)
    r.cover()
    return r


COURT = (25, 28)  # as wide and as deep as the place people arrive is unless a setting changes it
COURT_RING = 12  # the row its middle is on, with the gate at row 0 and people arriving at the far end


def rounded(radius):
    """Corners cut in a curve, for `court`."""
    return lambda a, b: a >= radius or b >= radius or (radius - a - 0.5) ** 2 + (radius - b - 0.5) ** 2 <= radius**2


def slanted(cut):
    return lambda a, b: a + b >= cut


def stepped(steps, size):
    return lambda a, b: a // size + b // size >= steps


def court(shape, ground, edge, curb):
    """The open place before the main gate. shape(a, b) says what is part of it, counting from the nearest
    sides, and ground(x, z) says each spot's block, counting from its middle. The kerb leaves the widest gate
    open."""
    wide, deep = COURT
    r = Road(wide, deep, "plaza")
    r.across, r.back = [(4, 4), (20, 20)], [(4, 4), (22, 22)]
    mid = wide // 2

    def inside(x, z):
        if z < 0 and abs(x - mid) < 9:
            return True
        return 0 <= x < wide and 0 <= z < deep and shape(min(x, wide - 1 - x), min(z, deep - 1 - z))

    for x in range(wide):
        for z in range(deep):
            if not inside(x, z):
                r.put(x, 0, z, *GRASS)
            elif all(inside(*c) for c in ((x - 1, z), (x + 1, z), (x, z - 1), (x, z + 1))):
                r.put(x, 0, z, *ground(x - mid, z - COURT_RING))
            else:
                r.put(x, 0, z, *edge)
                r.put(x, 1, z, *curb)
            if r.marks.get((x, 0, z)) in GEM_FLOOR and (x + z) % 3 == 0:
                r.put(x, 1, z, *OVER)  # nobody sees it, but the colors stay bright at night
    return r


# The colors of CodeCity's gem, the way they go around it.
GEM_COLORS = ("pink", "orange", "yellow", "lime", "cyan", "light_blue", "blue", "magenta")
GEM_LABELS = [f"gem {c.replace('_', ' ')}" for c in GEM_COLORS]
GEM_SIDES = [(f"{c}_stained_glass", label) for c, label in zip(GEM_COLORS, GEM_LABELS)]
GEM_FLOOR = [f"{label} floor" for label in GEM_LABELS]
INSIDE = ("sea_lantern", "light in the gem")
OVER = ("light[level=15,waterlogged=false]", "light over the gem")


def gem_floor(material):
    """The gem's colors for the ground, in concrete or what else comes in all of them."""
    return [(f"{c}_{material}", label) for c, label in zip(GEM_COLORS, GEM_FLOOR)]


def gem_rows(material):
    """What age does to the gem's colors: glass clouds over, the ground fades, and the lights over it dim."""
    clouded = lambda c: {"patch": 1, 0: [c], 50: [(c, 85), ("gray_stained_glass", 15)], 100: [(c, 60), ("gray_stained_glass", 40)]}
    faded = lambda c, old: {"patch": 1, 0: [c], 50: [(c, 80), (old, 20)], 100: [(c, 35), (old, 65)]}
    lit = {0: ["light[level=15]"], 50: ["light[level=13]"], 100: ["light[level=9]"]}
    floor = {label: faded(new, f"{c}_terracotta") for c, (new, label) in zip(GEM_COLORS, gem_floor(material))}
    return {label: clouded(glass) for glass, label in GEM_SIDES} | floor | {OVER[1]: lit, INSIDE[1]: bulbs(INSIDE[0])}


TURN = str.maketrans("12345678/\\[]", "87654321\\/][")


def city_gates(roads, drawings, key, finish=None):
    """The main street's own gates, one for each width: each holds the city's gem over it the way a ring holds
    its stone. They stand where the ordinary gate of that road was. A drawing is only the left half and
    the middle column, from the top down, with 1 to 8 for the gem's colors, lit from inside, and how many of its
    lowest rows are three blocks thick."""
    out = {}
    for road in roads:
        wide = road().wide
        out[f"city_gate_{wide}"] = lambda road=road: city_gate(road(), *drawings[road().wide], key, finish)
    return out


def bare(r):
    """Takes the gate off a road, but not what is planted there, and says which row its middle stood on."""
    first = max(end for _, end in r.back) + 1
    planted = lambda x, y, z: y == 1 and "soil" in r.marks.get((x, 0, z), "")
    for at in [c for c in r.blocks if c[2] >= first and c[1] > 0 and not planted(*c)]:
        del r.blocks[at]
        r.marks.pop(at, None)
    r.up = []
    return (first + r.deep - 1) // 2


def low_gate(r, rows, key, sides=()):
    """The same road with a gate just high enough to walk through, for a street with very little on it. sides
    is what stands right before and behind it."""
    m = bare(r)
    r.front(m, rows, key)
    if sides:
        r.faces(m, 1, sides, key)
    r.cover()
    return r


def city_gate(r, thick, half, key, finish):
    m = bare(r)
    rows = [h + h[-2::-1].translate(TURN) for h in half]
    sides = {str(i): side for i, side in enumerate(GEM_SIDES, 1)}
    r.front(m, rows, key | {i: INSIDE for i in sides})
    for z in (m - 1, m + 1):
        r.front(z, rows[-thick:], key | sides)
    if finish:
        finish(r, m - 1)
    r.use = "main"
    r.cover()
    return r


def sector(x, z):
    """Which of the gem's eight sides a spot is on, seen from above, and how far it is from the nearest line
    between two of them."""
    turn = (atan2(x, -z) / (2 * pi) * 8) % 8
    off = hypot(x, z) * abs(((turn + 0.5) % 1 - 0.5)) * pi / 4
    return int(turn), off


def ring(x, z):
    """How far off the middle a spot is, for round rings."""
    return round(hypot(x, z))


def octagon(x, z):
    """How far off the middle a spot is, for rings with eight sides."""
    return max(abs(x), abs(z), round((abs(x) + abs(z)) * 0.7071))


def doorway(path, side, foot, lamp):
    """The first row is the way over the plot, the other two lie on the road."""
    r = Road(5, 3, "doorway")
    r.across, r.back = [], [(0, 0)]
    for z in range(3):
        for x in (1, 2, 3):
            r.put(x, 0, z, *path)
    for z in (1, 2):
        r.both(0, 0, z, *side)
    r.both(0, 1, 1, *foot)
    r.both(0, 2, 1, *lamp)
    return r


def plot():
    """The ground a building leaves free. It stays grass until moss gets into it."""
    r = Road(9, 9, "plot")
    r.across = r.back = [(1, 7), (8, 8)]
    r.ground(lambda x, z: ("grass_block", "plot ground"))
    r.cover(edge=r.wide)
    return r


MARKS_WIDE = 28
MARKS_REACH = 3  # how far into the plot a mark can step


def plot_marks(kinds, seed):
    """What marks where a plot ends: loose things along its sides and back, that step in and out of the
    plot with weeds around them. kinds is (how often, parts) for each; a part is (steps along, blocks up,
    steps in, block, label). "plot filler" and "plot weeds" are up to the style's rows."""
    dice = random.Random(seed)
    r = Road(MARKS_WIDE, MARKS_WIDE, "wall")
    r.below = 0
    grow = (MARKS_WIDE // 3, 2 * MARKS_WIDE // 3)
    r.across = r.back = [(i, i) for i in grow]
    last = MARKS_WIDE - 1
    for place in (lambda i, inward: (i, inward), lambda i, inward: (inward, i), lambda i, inward: (last - inward, i)):
        i = inward = 0
        taken = {(x, z) for x, _, z in r.blocks}  # by the side before, at a corner
        while i <= last:
            if i in grow:
                # This comes out several times in a row, so only blocks that differ each time.
                for step in (0, 1):
                    x, z = place(i, step)
                    r.put(x, 0, z, "short_grass", "plot filler")
                i += 1
                continue
            parts = dice.choices([k[1] for k in kinds], [k[0] for k in kinds])[0]
            spots = {i + p[0] for p in parts}
            if spots & set(grow) or max(spots) > last:
                parts = kinds[0][1]
                spots = {i}
            for along, y, deeper, *spot in parts:
                x, z = place(i + along, inward + deeper)
                if (x, z) not in taken:
                    r.put(x, y, z, *spot)
            i = max(spots) + 1 + dice.choice((0, 0, 0, 1, 1, 2))
            inward = dice.choice([n for n in range(MARKS_REACH + 1) if n != inward and abs(n - inward) < 3])
    marks = {(x, z) for x, y, z in r.blocks if (x, y, z) in r.marks and r.marks[x, y, z] != "plot weeds"}
    for x, z in sorted(marks):
        for by, on in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)):
            inside = 0 <= by <= last and 0 <= on <= last and by not in grow and on not in grow
            if inside and (by, 0, on) not in r.blocks and dice.random() < 0.6:
                r.put(by, 0, on, "short_grass", "plot weeds")
    return r


def boulders(stone, slab, crown=None):
    """Lumps two and three blocks across, for plot_marks. crown grows on top of the biggest."""
    top = crown or slab
    return [
        (3, [(0, 0, 0, *stone), (1, 0, 0, *stone), (0, 0, 1, *stone), (1, 0, 1, *slab), (0, 1, 0, *slab)]),
        (2, [(0, 0, 0, *slab), (1, 0, 0, *stone), (2, 0, 0, *stone), (1, 0, 1, *stone), (2, 0, 1, *slab), (1, 1, 0, *stone), (1, 2, 0, *top), (2, 1, 0, *slab)]),
        (2, [(0, 0, 0, *stone), (1, 0, 0, *slab), (0, 0, 1, *stone), (0, 1, 1, *top)]),
    ]


def empty_plot(path, stones, step, post, top, rope, goods, posts=2):
    """The plot of a file with nothing in it: the lowest stones of a house, roped off and waiting to be
    built on. rope(way) is the rope along x or z. Margins and stones grow together, so it stays centered.
    It fits a plot from 9 blocks up: a file with nothing in it gets the smallest one there is."""
    r = Road(13, 13, "empty")
    r.across = r.back = [(1, 1), (4, 4), (8, 8), (11, 11)]
    low, high = 2, 10
    path_at = (5, 6, 7)
    for x in range(low, high + 1):
        for z in range(low, high + 1):
            r.put(x, 0, z, "coarse_dirt", "site ground")
            if x in (low, high) or z in (low, high):
                r.put(x, 1, z, *stones)
    for z in range(high + 1, r.deep):
        for x in path_at:
            r.put(x, 0, z, *path)
    for x in path_at:
        r.put(x, 1, high, *step)
    corners = [(x, z) for x in (low, high) for z in (low, high)]
    for x, z in corners:
        for y in range(1, posts + 1):
            r.put(x, y, z, *post)
        r.put(x, posts + 1, z, *top)
    for i in range(low + 1, high):
        for at, way in (((i, low), "x"), ((low, i), "z"), ((high, i), "z")):
            if rope:
                r.put(at[0], posts, at[1], *rope(way))
    for x, y, z in ((6, 1, 5), (7, 1, 5), (6, 1, 6), (6, 2, 5)):
        r.put(x, y, z, *goods)
    return r


def lanterns():
    """A lantern burns lower as its road gets old, and some go out."""
    old = "codecity:old_lantern[level="
    return {"patch": 1, 0: ["lantern"], 50: [("lantern", 40), (old + "10]", 35), (old + "6]", 25)], 100: [(old + "6]", 30), (old + "3]", 30), (old + "0]", 40)]}


def bulbs(new):
    """The same for a block of light: copper bulbs dim as they weather, and some go out."""
    weathered, oxidized = "waxed_weathered_copper_bulb[lit=true]", "waxed_oxidized_copper_bulb[lit="
    return {"patch": 1, 0: [new], 50: [(new, 60), (weathered, 40)], 100: [(new, 5), (weathered, 25), (oxidized + "true]", 35), (oxidized + "false]", 35)]}


def board_lights(new):
    """The same for the frame of a billboard, which goes dark sooner, like the picture in it."""
    weathered, oxidized = "waxed_weathered_copper_bulb[lit=true]", "waxed_oxidized_copper_bulb[lit="
    return {"patch": 1, 0: [new], 50: [(weathered, 30), (oxidized + "true]", 35), (oxidized + "false]", 35)], 100: [(oxidized + "true]", 10), (oxidized + "false]", 90)]}


def thing(wide, deep, blocks, often=1):
    """Something that stands along a road. blocks says what is where: x runs along the road, y is 1 on
    the ground, and z counts from the edge of the road, which it has its back to."""
    r = Road(wide, deep, "thing")
    r.across, r.often = [], often
    for at, block in blocks.items():
        r.put(*at, *block)
    return r


def billboard(key, *layers):
    """A frame for a picture, hung on a wall. Each layer is drawn as you see it, from the top row down, the
    one against the wall first. The middle column and the middle row of the picture (P) repeat."""
    r = Road(len(layers[0][0]), len(layers), "billboard")
    r.below = 0
    for z, rows in enumerate(layers):
        assert len(rows) == len(layers[0]), (len(rows), len(layers[0]))
        for y, row in enumerate(reversed(rows)):
            assert len(row) == r.wide, (row, r.wide)
            for x, letter in enumerate(row):
                if letter != " ":
                    r.put(x, y, z, *key[letter])
    rows = sorted({y for (_, y, _), label in r.marks.items() if label == "picture"})
    r.up = [(rows[len(rows) // 2],) * 2]
    return r


def dead_end(wide, rows, key, front=None):
    """The wall that closes a road where its folder ends, drawn the way you see it walking up to it: rows from
    the top down to the ground, a letter for each block. front is the same for what stands right before it."""
    r = Road(wide, 2 if front else 1, "end")
    r.back = []
    for z, drawn in enumerate([rows, front] if front else [rows]):
        r.front(z, drawn, key)
    return r


def pieces(*drawings):
    return {f.__name__: f for f in drawings}


def overgrown(much=1.0):
    """How what gathers on a street comes up with age. Less of `much` is a street kept cleaner."""

    def leaves(new, half, old):
        rows = {}
        for age, (few, some, many) in ((0, (new, 0, 0)), (50, (half // 3, half // 3, half // 3)), (100, (0, old // 3, old - old // 3))):
            few, some, many = (round(n * much) for n in (few, some, many))
            found = [(LEAF + n, p) for n, p in (("1]", few), ("2]", some), ("4]", many)) if p]
            rows[age] = [("air", 100 - few - some - many), *found]
        return {"patch": 1, **rows}

    def moss(half, old):
        half, old = round(half * much), round(old * much)
        return {"patch": 3, 0: ["air"], 50: [("air", 100 - half), ("moss_carpet", half)], 100: [("air", 100 - old), ("moss_carpet", old)]}

    return {
        "road moss": moss(20, 50),
        "edge moss": moss(35, 70),
        "road leaves": leaves(16, 45, 75),
        "edge leaves": leaves(40, 75, 92),
        "plot ground": {
            "patch": 3,
            0: ["air"],
            50: [("air", 75), ("coarse_dirt", 10), ("moss_block", 15)],
            100: [("air", 40), ("coarse_dirt", 20), ("moss_block", 40)],
        },
    }


def mossy(new, half, old, moss=1.0):
    """A road block's ageing. Moss blocks are part of the road, level with it, and come up in the same
    patches as the carpet over them."""

    def with_moss(blocks, share):
        share = round(share * moss)
        left = 100 - share
        out = [(b, p * left // 100) for b, p in blocks]
        out[0] = (out[0][0], out[0][1] + left - sum(p for _, p in out))
        return [*out, ("moss_block", share)] if share else out

    return {"patch": 3, 0: new, 50: with_moss(half, 10), 100: with_moss(old, 30)}


def whole(row):
    """The same wear without what falls out, for a gate: it gets old, but keeps every part."""
    return {age: full(blocks) if isinstance(blocks, list) else blocks for age, blocks in row.items()}


def full(blocks):
    """The other blocks take the share of the empty ones."""
    kept = [b for b in blocks if b[0] != "air"]
    if len(kept) == len(blocks):
        return blocks
    total = sum(share for _, share in kept)
    shares = [share * 100 // total for _, share in kept]
    shares[0] += 100 - sum(shares)
    return [(name, share) for (name, _), share in zip(kept, shares)]
