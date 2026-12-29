"""The Victorian streets: red brick between stone kerbs, iron gas lamps, and brick and stone gates."""

import vkit as V
from kit import B, sl, st
from streets import boulders, city_gates, court, dead_end, doorway as door, drops, empty_plot, gem_floor, gem_rows, join, LAMPS, lanterns, low_gate, mossy, octagon, overgrown, paved, pieces, plot, plot_marks, sector, slanted, square, thing
from vkit import sides

LANE = ("mud_bricks", "lane")
BRICK = ("bricks", "road")
SETT = ("stone_bricks", "road middle")
KERB = ("smooth_stone", "road edge")
TILE = ("polished_diorite", "pale tiles")
SLATE = ("polished_blackstone", "dark tiles")
CURB = ("smooth_stone_slab[type=bottom]", "curb")
FOOT = ("polished_blackstone_wall", "lamp foot")
IRON = ("nether_brick_fence", "lamp post")
LAMP = ("lantern", "street lamp")
HANGS = ("lantern[hanging=true]", "street lamp")
PIER = ("bricks", "gate")
STONE = ("polished_calcite", "gate trim")


def gas_lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *IRON)
    r.put(x, 4, z, *LAMP)


SPIKE = ("waxed_lightning_rod[facing=up]", "finial")
GEM = ("amethyst_block", "crystal")
TIP = ("amethyst_cluster[facing=up]", "crystal tip")
LINK = ("iron_chain[axis=y]", "chain")
SOIL = ("rooted_dirt", "bed")
# What the buildings' own drawing tools use, as the block it shows and the label that ages it here.
SAME = {
    "dark_prismarine": ("deepslate_tiles", "gate roof"),
    "prismarine_brick": ("waxed_weathered_cut_copper", "gate copper"),
    "polished_calcite_brick": ("polished_calcite_bricks", "corner stone"),
    "polished_calcite_wall": ("polished_calcite_wall", "post"),
    "polished_calcite": ("polished_calcite", "trim"),
    "stone_brick": ("stone_bricks", "base"),
    "iron_bars": ("iron_bars", "gate iron"),
    "lightning_rod": ("waxed_lightning_rod", "finial"),
    "glass_pane": ("glass", "gate glass"),
    "cyan_stained_glass_pane": ("glass", "gate glass"),
    "sea_lantern": ("shroomlight", "gate window"),
    "amethyst_block": GEM,
    "amethyst_cluster": ("amethyst_cluster", "crystal tip"),
}


def stand(r, b):
    """Puts what the buildings' tools drew on the road."""
    for at, block in b.d.items():
        name, _, state = block.partition("[")
        shape = next((s for s in ("_stairs", "_slab") if name.endswith(s)), "")
        shown, label = SAME[name.removesuffix(shape).removesuffix("s") if "brick" in name else name.removesuffix(shape)]
        if shape:
            shown = shown.removesuffix("s") + shape if shown.endswith(("bricks", "tiles")) else shown + shape
        assert 0 <= at[0] < r.wide and 0 <= at[2] < r.deep, (at, block)
        r.put(*at, shown + ("[" + state if state else ""), label)


def bricked(off, near):
    return KERB if off == 0 or near == 0 else SETT if off == 1 else BRICK


def beds(r, *spots):
    """Flowers in tended soil at the feet of a gate."""
    for x, z in spots:
        r.plant((x, z, SOIL, ("flowering_azalea", "potted")))


def wayside(r, *spots):
    """Small beds along the kerb. The pack picks what is planted there, if anything."""
    for z, off, right in spots:
        r.plant((r.wide - 1 - off if right else off, z, SOIL, ("allium", "bed plants")))


def strands(r, *spots):
    """Thin plants that hang from an arch: from where, and how far down. The pack says which of them glow."""
    for x, top, z, long in spots:
        for y in range(top - long + 1, top + 1):
            if (x, y, z) not in r.blocks:
                r.put(x, y, z, "cave_vines_plant[berries=true]", "tame vines")


def finish(r):
    join(r)
    r.cover()


def column(b, x, z, top):
    """A slim column on a stone foot."""
    b.p(x, 1, z, V.FOOT), b.box(x, 2, z, x, top, z, "polished_calcite_wall")


def vault(b, wide, zs, curve, rib, skin=V.GLASS):
    """A curved glass roof. curve lists where the left half of it runs, and rib(z) says what a row's frame is
    made of, or None where it is all glass."""
    for z in zs:
        for x, y in curve:
            for at in (x, wide - 1 - x):
                b.p(at, y, z, rib(z) or skin)


def leaves_open(r, z, *heights):
    """The two halves of an iron gate, standing open along the sides of the road."""
    for i, high in enumerate(heights, 1):
        r.fill([0], range(1, high + 1), [z - i], "iron_bars", "gate iron")


def lane():
    """Two pale posts with an iron arch over them, and a lamp hanging in it."""
    r = paved(5, LAMPS, 4, lambda off, near: KERB if off == 0 or near == 0 else LANE, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *IRON)
        r.put(x, 3, z, *LAMP)
    m, b = r.deep - 2, B()
    for x in (0, 4):
        column(b, x, m, 5), b.p(x, 6, m, V.TRIM), b.p(x, 7, m, "lightning_rod[facing=up]")
    for x, y in ((1, 5), (1, 6), (2, 6), (2, 7), (3, 6), (3, 5)):
        b.p(x, y, m, V.IRON)
    b.p(2, 8, m, "lightning_rod[facing=up]")
    stand(r, b)
    r.put(2, 5, m, *HANGS)
    leaves_open(r, m, 4, 3)
    beds(r, (0, m + 1), (4, m + 1))
    wayside(r, (3, 0, False), (9, 0, True), (14, 0, False))
    finish(r)
    r.up = [(3, 3)]
    return r


def street():
    """A small canopy of green copper and glass on slim columns, with a crystal on top."""
    r = paved(7, LAMPS, 6, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 6, 13)
    m, b = r.deep - 3, B()
    zs = range(m - 2, m + 3)
    for x in (0, 6):
        for z in (m - 2, m, m + 2):
            column(b, x, z, 6)
        b.box(x, 7, m - 2, x, 7, m + 2, V.TRIM)
        for z in (m - 1, m + 1):
            b.p(x, 6, z, V.IRON)
    vault(b, 7, zs, [(0, 8), (0, 9), (1, 10), (2, 11), (3, 11)], lambda z: None if (z - m) % 2 else V.DOME)
    for z in (m - 2, m + 2):
        for x, y in ((1, 8), (1, 9), (2, 9), (2, 10), (3, 10)):
            b.p(x, y, z, V.IRON), b.p(6 - x, y, z, V.IRON)
        b.p(3, 12, z, "lightning_rod[facing=up]")
    b.p(3, 12, m, "amethyst_block"), b.p(3, 13, m, "amethyst_cluster[facing=up]")
    stand(r, b)
    drops(r, m, LINK, HANGS, (3, 10, 2))
    strands(r, (1, 9, m, 3), (5, 9, m, 2), (2, 10, m, 1))
    wayside(r, (2, 0, True), (8, 0, False), (10, 0, True), (16, 0, False))
    finish(r)
    r.up = [(2, 5)]
    return r


LOW = {
    "P": ("polished_calcite_wall", "post"), "S": ("stone_bricks", "base"), "T": ("polished_calcite", "trim"),
    "I": ("iron_bars", "gate iron"), "C": ("waxed_weathered_cut_copper", "gate copper"), "G": ("glass", "gate glass"),
    "L": LAMP, "l": HANGS, "^": SPIKE,
}


def low_lane():
    """Two pale posts with a lamp on each and an iron rail across."""
    r = low_gate(lane(), ["L ^ L", "TIIIT", "P   P", "P   P", "S   S"], LOW)
    join(r)
    return r


def low_street():
    """The street's canopy of copper and glass on short posts."""
    roof = ["  CCC  ", "CCGGGCC"]
    legs = ["P     P", "P     P", "S     S"]
    return low_gate(street(), ["   ^   ", *roof, "T  l  T", *legs], LOW, [*roof, "T     T", *legs])


def main_street():
    """A glasshouse over the road: slate dark ribs, glass between them, and glowing plants in the warmth."""
    r = paved(9, LAMPS, 9, bricked, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 8, 13)
    m, b = r.deep - 5, B()
    for z in range(m - 3, m + 4):
        rib = V.SLATE if (z - m) % 3 == 0 else V.GLASS
        for side in (lambda x: x, lambda x: 8 - x):
            b.p(side(0), 1, z, V.FOOT), b.p(side(0), 2, z, V.QUOIN), b.p(side(0), 3, z, V.TRIM)
            for x, y in [*((0, y) for y in range(4, 10)), (1, 10), (1, 11), (2, 12), (3, 13), (4, 13)]:
                b.p(side(x), y, z, rib)
        b.p(4, 14, z, V.IRON)
    for z in (m - 3, m + 3):
        for x, y in ((1, 9), (2, 10), (2, 11), (3, 11), (3, 12), (4, 12), (5, 12), (5, 11), (6, 11), (6, 10), (7, 9)):
            b.p(x, y, z, V.IRON)
        b.p(4, 14, z, V.TRIM), b.p(4, 15, z, "lightning_rod[facing=up]")
        b.p(4, 11, z, "amethyst_block")
    b.box(2, 12, m, 6, 12, m, V.SLATE)
    stand(r, b)
    for z in (m - 3, m + 3):
        r.put(4, 10, z, "amethyst_cluster[facing=down]", "crystal tip")
    drops(r, m, LINK, HANGS, (4, 11, 2))
    for x, z, long in ((2, m - 1, 3), (6, m + 1, 4), (3, m - 2, 2), (5, m + 2, 3), (6, m - 2, 2), (2, m + 2, 3)):
        top = 11 if x in (2, 6) else 12
        for y in range(top - long + 1, top + 1):
            r.put(x, y, z, "cave_vines_plant[berries=true]", "tame vines")
    beds(r, *((x, z) for x in (1, 7) for z in (m - 2, m - 1, m + 1, m + 2)))
    wayside(r, (3, 0, False), (8, 0, True), (11, 0, False), (15, 0, True))
    finish(r)
    r.up = [(4, 8)]
    return r


def high_street():
    """A bandstand over the road: a round copper dome on slim columns, with a crystal under glass at the top."""
    def ground(off, near):
        return SETT if off == 5 else bricked(off, near)

    r = paved(11, LAMPS, 11, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 10, 13)
    m, b = r.deep - 6, B()
    for x, z in ((0, 2), (2, 4)):
        for side in (x, 10 - x):
            for way in (-z, z):
                column(b, side, m + way, 7)
    rim = {(x, z) for x, z, out in V.disc(5) if out}
    for x, z in rim:
        b.p(5 + x, 8, m + z, V.TRIM), b.p(5 + x, 9, m + z, V.TRIM if (x + z) % 2 else V.QUOIN)
        beside = any((5 + x + a, 7, m + z + c) in b.d and (a, c) != (0, 0) for a in (-1, 0, 1) for c in (-1, 0, 1))
        if beside and (5 + x, 7, m + z) not in b.d and abs(x) > 1:
            b.p(5 + x, 7, m + z, V.IRON)  # the lace in the corners between a column and the ring
    for z in (-1, 0, 1):
        for x in (0, 10):
            b.p(x, 1, m + z, V.IRON)
    V.spire(b, 5, m, 10, (5, 4.6, 4, 3), V.DOME, 0)
    b.p(5, 14, m, None)
    V.crystal_room(b, 5, m, 14)
    for x, z in ((0, 2), (2, 4)):
        for side in (x, 10 - x):
            for way in (-z, z):
                b.d.setdefault((side, 10, m + way), V.DOME), b.p(side, 11, m + way, "lightning_rod[facing=up]") if (side, 11, m + way) not in b.d else None
    stand(r, b)
    drops(r, m, LINK, HANGS, (5, 13, 4))
    strands(r, *((x, 7, m + z, long) for x, z, long in ((4, 5, 2), (6, 5, 1), (4, -5, 1), (6, -5, 2), (0, 0, 2), (10, 0, 3))))
    wayside(r, (3, 0, True), (7, 0, False), (10, 0, True), (11, 0, False), (16, 0, True))
    finish(r)
    r.up = [(2, 5)]
    return r


def tiles(x, z):
    """A round of pale and dark floor tiles in a stone rim."""
    n = octagon(x, z)
    return None if n > 3 else KERB if n == 3 else TILE if (x + z) % 2 else SLATE


def avenue():
    """A palm house over the road: a tall glass hall between two low ones full of plants, all in white iron, with
    a crystal under glass at the top."""
    def ground(off, near):
        return SETT if off == 5 else KERB if off >= 6 else bricked(off, near)

    r = paved(15, LAMPS, 11, ground, KERB, CURB)
    gas_lamp(r, 0, 5)
    gas_lamp(r, 14, 13)
    r.inlay(7, 3, tiles)
    m, b = r.deep - 5, B()
    zs = range(m - 4, m + 5)
    white = lambda z: V.TRIM if (z - m) % 4 == 0 else None
    vault(b, 15, zs, [*((0, y) for y in range(4, 8)), (1, 8), (2, 9), (3, 9)], white)
    vault(b, 15, zs, [*((3, y) for y in range(10, 15)), (4, 15), (5, 16), (6, 16), (7, 16)], white)
    for z in zs:
        for x in (0, 14):
            b.box(x, 1, z, x, 2, z, V.FOOT), b.p(x, 3, z, V.TRIM)
        for x in (3, 11):
            b.p(x, 9, z, V.TRIM)
            if (z - m) % 4 == 0:
                column(b, x, z, 8)
    for z in (m - 4, m + 4):
        for x in (1, 2, 12, 13):  # the low halls' ends
            b.box(x, 1, z, x, 2, z, V.FOOT), b.p(x, 3, z, V.TRIM), b.box(x, 4, z, x, 7 if x in (1, 13) else 8, z, V.GLASS)
        b.box(3, 10, z, 11, 10, z, V.TRIM)
        for y, half in ((11, 3), (12, 3), (13, 3), (14, 3), (15, 2)):  # the fan window over the way in
            for x in range(-half, half + 1):
                b.p(7 + x, y, z, V.TRIM if x == 0 or y == 13 and abs(x) < 3 else V.GLASS)
        for x in (4, 5, 9, 10):
            b.p(x, 9, z, V.IRON)
        for x in (4, 10):
            b.p(x, 8, z, V.IRON)
        b.p(7, 17, z, V.TRIM), b.p(7, 18, z, "lightning_rod[facing=up]")
        b.p(7, 13, z, "amethyst_block")
    for z in zs:
        if (7, 17, z) not in b.d:
            b.p(7, 17, z, V.IRON)
    V.crystal_room(b, 7, m, 17)
    stand(r, b)
    drops(r, m, LINK, HANGS, (7, 16, 6))
    drops(r, m - 2, LINK, HANGS, (5, 15, 5))
    drops(r, m + 2, LINK, HANGS, (9, 15, 4))
    strands(r, *((x, y, m + z, long) for x, y, z, long in ((3, 8, 2, 3), (11, 8, -2, 4), (4, 14, 0, 5), (10, 14, 0, 3), (4, 14, -3, 2), (3, 8, -2, 2), (11, 8, 2, 2))))
    for x in (1, 2, 12, 13):
        for z in range(m - 3, m + 4):
            r.plant((x, z, SOIL, ("flowering_azalea", "potted")))
    wayside(r, *((z, 0, right) for right in (False, True) for z in (6, 7, 8)), (3, 0, True), (10, 0, True), (11, 0, False), (16, 0, True))
    finish(r)
    r.up = [(4, 6), (12, 12)]
    return r


def crossing():
    return square(lambda a, b: KERB if a == b == 4 else SETT if min(a, b) == 2 else BRICK, KERB, CURB)


def doorway():
    return door(("bricks", "door path"), KERB, ("bricks", "gate"), ("lantern", "door lamp"))


TUB = ("bricks", "gate")
FLOWERS = ("flowering_azalea_leaves[persistent=true]", "flower bed")


def flower_tub():
    return thing(1, 1, {(0, 1, 0): TUB, (0, 2, 0): FLOWERS}, 2)


def pot():
    return thing(1, 1, {(0, 1, 0): ("potted_flowering_azalea_bush", "pot")})


THINGS = pieces(flower_tub, pot)


MARKS = [
    (4, [(0, 0, 0, "brick_wall", "plot post")]),
    (3, [(0, 0, 0, "bricks", "plot stone"), (0, 1, 0, "brick_slab[type=bottom]", "plot slab")]),
    (3, [(0, 0, 0, "brick_slab[type=bottom]", "plot slab")]),
    (4, [(0, 0, 0, "nether_brick_fence", "plot stake"), (1, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "brick_wall", "plot post"), (1, 0, 0, "nether_brick_fence", "plot stake")]),
    (2, [(0, 0, 0, "azalea", "plot bush")]),
    *boulders(("bricks", "plot stone"), ("brick_slab[type=bottom]", "plot slab")),
]


def plot_marks_a():
    return plot_marks(MARKS, 5)


def plot_marks_b():
    return plot_marks(MARKS, 17)


def plot_marks_c():
    return plot_marks(MARKS, 31)


def empty():
    return empty_plot(("bricks", "door path"), ("bricks", "site stones"), ("smooth_stone_slab[type=bottom]", "site step"), ("nether_brick_fence", "site post"), ("lantern", "door lamp"), lambda way: ("nether_brick_fence", "site post"), ("bricks", "site stones"))


# What closes a street: the materials of its gate, one letter each.
END = {
    "F": ("stone_bricks", "base"),
    "B": PIER,
    "Q": ("polished_calcite_bricks", "corner stone"),
    "T": STONE,
    "t": ("polished_calcite_slab[type=bottom]", "gate trim"),
    "P": ("polished_calcite_wall", "post"),
    "i": ("iron_bars", "gate iron"),
    "g": ("glass", "gate glass"),
    "S": ("deepslate_tiles", "gate roof"),
    "(": ("deepslate_tile_stairs[facing=east]", "gate roof"),
    ")": ("deepslate_tile_stairs[facing=west]", "gate roof"),
    "D": ("waxed_weathered_cut_copper", "gate copper"),
    "[": ("waxed_weathered_cut_copper_stairs[facing=east]", "gate copper"),
    "]": ("waxed_weathered_cut_copper_stairs[facing=west]", "gate copper"),
    "d": ("waxed_weathered_cut_copper_slab[type=bottom]", "gate copper"),
    "e": ("waxed_weathered_cut_copper_stairs[facing=north]", "gate copper"),
    "^": SPIKE,
    "A": GEM,
    "*": TIP,
    "L": LAMP,
    "l": HANGS,
    "f": FOOT,
    "I": IRON,
    "b": ("flowering_azalea_leaves[persistent=true]", "flower bed"),
    "p": ("potted_flowering_azalea_bush", "pot"),
    "v": ("cave_vines_plant[berries=true]", "tame vines"),
}


def closed(rows, front):
    r = dead_end(len(rows[0]), rows, END, front)
    join(r)
    return r


def lane_end():
    """Garden railings between pale posts, with a lamp on the middle one."""
    return closed(["  L  ", "^ P ^", "TiPiT", "PiPiP", "FBFBF"], ["p   p"])


def street_end():
    """A glazed niche with a crystal, under a little copper roof, between railings."""
    return closed(
        ["   ^   ", "  [D]  ", "^TTTTT^", "PiPgPiP", "PiPgPiP", "FBFFFBF"],
        ["  eee  ", "       ", "   *   ", "b  A  b"],
    )


def main_street_end():
    """The end wall of a glasshouse, dark ribs on a pale foot, with plants in the warmth."""
    return closed(
        ["    ^    ", "  (SSS)  ", " (SgSgS) ", "(SggSggS)", "SgSgSgSgS", "SgSgSgSgS", "QQQQQQQQQ"],
        ["  S   S  ", "  v   v  ", "  v   v  ", "    *    ", "p  bAb  p"],
    )


def high_street_end():
    """Half a bandstand: a copper dome over a crystal, with railings curving away to both sides."""
    return closed(
        ["     ^     ", "    [D]    ", "   DDDDD   ", "^ TTQTQTT ^", "TTPgggggPTT", "PiPgggggPiP", "PiPgggggPiP", "FBFFFFFFFBF"],
        ["           ", "    [D]    ", "   TQTQT   ", "   P   P   ", "   P * P   ", "b  F A F  b"],
    )


def avenue_end():
    """The far wall of a palm house: a tall middle between two low halls, in white iron and glass."""
    return closed(
        [
            "       ^       ",
            "     TTTTT     ",
            "   TTggTggTT   ",
            "^  TgggTgggT  ^",
            "TTTTTTTTTTTTTTT",
            "TggTgggTgggTggT",
            "TggTgggTgggTggT",
            "FFFFFFFFFFFFFFF",
        ],
        ["               ", "   L       L   ", "   P   *   P   ", "   P   A   P   ", "bb F bbFbb F bb"],
    )


FLOOR = gem_floor("concrete")


def plaza():
    """The gem in colored tiles, with eight sides and a smaller one turned inside it, in a brick court."""
    def ground(x, z):
        far, (side, off) = octagon(x, z), sector(x, z)
        if far <= 9:
            if far in (4, 9) or far > 4 and off < 0.6:
                return KERB
            return SETT if far == 0 else FLOOR[side if far > 4 else (side + 4) % 8]
        return KERB if abs(x) == 3 else SETT if abs(x) < 2 and z == 13 else BRICK

    r = court(slanted(5), ground, KERB, CURB)
    for x, z in ((1, 7), (1, 17), (5, 26)):
        gas_lamp(r, x, z), gas_lamp(r, r.wide - 1 - x, z)
    for x in (2, r.wide - 3):
        beds(r, (x, 4), (x, 21), (x, 22))
    for x in (3, r.wide - 4):
        beds(r, (x, 3), (x, 23))
    finish(r)
    return r


HELD = {"T": ("polished_calcite", "trim"), "F": ("stone_bricks", "base"), "B": PIER, "I": ("nether_brick_fence", "lamp post"),
        "g": ("glass", "gate glass"), "^": SPIKE, "C": GEM}


# A slender white iron ring around the gem, on a gate of brick, glass and white iron.
CITY_GATES = {
    15: (8, [
        "     ^  ",
        "     T  ",
        "   TT   ",
        "  T     ",
        " T      ",
        " T      ",
        "T       ",
        "T       ",
        "T       ",
        "T       ",
        " T      ",
        "  T     ",
        "   TT   ",
        "   TTTTT",
        "TTT1234C",
        "TTTTTTTT",
        "TgTI    ",
        "TgT     ",
        "TgT     ",
        "TgT     ",
        "TgT     ",
        "FFF     ",
    ]),
    11: (7, [
        "   ^  ",
        "   T  ",
        " TT   ",
        " T    ",
        "T     ",
        "T     ",
        "T     ",
        "T     ",
        " T    ",
        " TT   ",
        "  TTTT",
        "T1234C",
        "TTTTTT",
        "BTI   ",
        "BT    ",
        "BT    ",
        "BT    ",
        "FF    ",
    ]),
    9: (7, [
        "  ^  ",
        "  T  ",
        " T   ",
        "T    ",
        "T    ",
        "T    ",
        "T    ",
        " T   ",
        "  TTT",
        "1234C",
        "TTTTT",
        "TI   ",
        "T    ",
        "T    ",
        "T    ",
        "F    ",
    ]),
    7: (6, [
        " ^  ",
        " T  ",
        "T   ",
        "T   ",
        "T   ",
        " T  ",
        "TTTC",
        "1I  ",
        "2   ",
        "3   ",
        "4   ",
        "T   ",
        "F   ",
    ]),
    5: (6, [
        "^  ",
        "TTC",
        "1  ",
        "2  ",
        "3  ",
        "4  ",
        "F  ",
    ]),
}


PIECES = THINGS | pieces(lane_end, street_end, main_street_end, high_street_end, avenue_end, lane, low_lane, street, low_street, main_street, high_street, avenue, crossing, plaza, doorway, plot, plot_marks_a, plot_marks_b, plot_marks_c, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, HELD)
STONES = {0: ["stone_bricks"], 50: [("stone_bricks", 70), ("cracked_stone_bricks", 30)], 100: [("stone_bricks", 20), ("cracked_stone_bricks", 30), ("mossy_stone_bricks", 50)]}
ROWS = gem_rows("concrete") | {
    "pot": {"patch": 1, 50: [("potted_flowering_azalea_bush", 40), ("potted_azalea_bush", 60)], 100: [("potted_azalea_bush", 30), ("potted_dead_bush", 70)]},
    "plot filler": {"patch": 1, 0: [("air", 15), ("fern", 25), ("bricks", 25), ("brick_slab", 20), ("azalea", 15)], 100: [("air", 10), ("fern", 30), ("mud_bricks", 30), ("mossy_stone_brick_slab", 30)]},
    "plot weeds": {"patch": 1, 0: [("air", 45), ("fern", 35), ("azure_bluet", 10), ("pink_tulip", 10)], 50: [("air", 25), ("fern", 45), ("short_grass", 20), ("moss_carpet", 10)], 100: [("fern", 45), ("short_grass", 20), ("moss_carpet", 20), ("dead_bush", 15)]},
    "plot stone": {"patch": 1, 0: [("bricks", 75), ("mud_bricks", 25)], 50: [("bricks", 50), ("mud_bricks", 50)], 100: [("bricks", 25), ("mud_bricks", 45), ("mossy_stone_bricks", 30)]},
    "plot slab": {"patch": 1, 0: [("brick_slab", 75), ("mud_brick_slab", 25)], 50: [("brick_slab", 50), ("mud_brick_slab", 50)], 100: [("brick_slab", 25), ("mud_brick_slab", 45), ("mossy_stone_brick_slab", 30)]},
    "plot post": {"patch": 1, 0: [("brick_wall", 75), ("granite_wall", 25)], 50: [("brick_wall", 50), ("granite_wall", 50)], 100: [("brick_wall", 25), ("granite_wall", 45), ("mossy_stone_brick_wall", 30)]},
    "plot stake": {"patch": 1, 0: ["nether_brick_fence"]},
    "plot bush": {"patch": 1, 0: [("azalea", 55), ("flowering_azalea", 45)], 50: ["azalea"], 100: [("azalea", 60), ("dead_bush", 40)]},
    "site ground": {"patch": 3, 0: ["coarse_dirt"], 50: [("coarse_dirt", 65), ("grass_block", 35)], 100: [("coarse_dirt", 20), ("grass_block", 30), ("moss_block", 50)]},
    "site stones": {"patch": 2, 0: ["bricks"], 50: [("bricks", 75), ("mud_bricks", 25)], 100: [("bricks", 45), ("mud_bricks", 35), ("mossy_stone_bricks", 20)]},
    "site step": {"patch": 2, 0: ["smooth_stone_slab"], 50: [("smooth_stone_slab", 50), ("cobblestone_slab", 50)], 100: [("cobblestone_slab", 40), ("mossy_cobblestone_slab", 60)]},
    "site post": {"patch": 2, 0: ["nether_brick_fence"]},
    "lane": mossy(["mud_bricks"], [("mud_bricks", 65), ("coarse_dirt", 35)], [("mud_bricks", 30), ("coarse_dirt", 70)]),
    "road": mossy(["bricks"], [("bricks", 75), ("mud_bricks", 25)], [("bricks", 45), ("mud_bricks", 55)]),
    "road middle": STONES,
    "road edge": {"patch": 1, 0: ["smooth_stone"], 50: [("smooth_stone", 60), ("andesite", 40)], 100: [("smooth_stone", 15), ("andesite", 45), ("mossy_cobblestone", 40)]},
    "pale tiles": mossy(["polished_diorite"], [("polished_diorite", 80), ("diorite", 20)], [("polished_diorite", 30), ("diorite", 70)]),
    "dark tiles": mossy(["polished_blackstone"], [("polished_blackstone", 80), ("blackstone", 20)], [("polished_blackstone", 40), ("blackstone", 60)]),
    "lamp foot": {},
    "lamp post": {},
    "street lamp": lanterns(),
    "gate": {50: [("bricks", 85), ("mud_bricks", 15)], 100: [("bricks", 50), ("mud_bricks", 50)]},
    "chain": {},
    "gate roof": {
        "patch": 2,
        50: [("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28)],
        100: [("deepslate_tiles", 40), ("cracked_deepslate_tiles", 35), ("cobbled_deepslate", 25)],
    },
    "gate copper": {
        "patch": 2,
        50: [("waxed_weathered_cut_copper", 40), ("waxed_oxidized_cut_copper", 60)],
        100: [("waxed_oxidized_cut_copper", 80), ("dark_prismarine", 20)],
    },
    "gate iron": {},
    "gate glass": {"patch": 2, 50: [("glass", 75), ("white_stained_glass", 25)], 100: [("glass", 35), ("white_stained_glass", 30), ("light_gray_stained_glass", 35)]},
    "gate window": {"patch": 1, 50: [("shroomlight", 50), ("spruce_planks", 50)], 100: ["dark_oak_planks"]},
    "crystal": {100: [("amethyst_block", 50), ("tuff", 50)]},
    "crystal tip": {50: [("amethyst_cluster", 50), ("large_amethyst_bud", 50)], 100: ["medium_amethyst_bud"]},
    "tame vines": {"patch": 2, 0: [("cave_vines_plant[berries=true]", 65), ("cave_vines_plant[berries=false]", 35)], 50: [("cave_vines_plant[berries=true]", 30), ("cave_vines_plant[berries=false]", 70)], 100: [("pale_hanging_moss", 70), ("air", 30)]},
    "bed": {},
    "potted": {"patch": 1, 0: [("flowering_azalea", 60), ("open_eyeblossom", 40)], 50: [("azalea", 60), ("fern", 40)], 100: ["fern"]},
    "bed plants": {
        "patch": 1,
        0: [("allium", 25), ("open_eyeblossom", 25), ("medium_amethyst_bud[facing=up]", 20), ("flowering_azalea", 30)],
        50: [("azalea", 30), ("fern", 30), ("open_eyeblossom", 15), ("air", 25)],
        100: [("fern", 50), ("leaf_litter", 30), ("air", 20)],
    },
    "flower bed": {50: ["azalea_leaves"], 100: [("azalea_leaves", 50), ("pale_oak_leaves", 50)]},
    "door path": {"patch": 1, 50: [("bricks", 70), ("mud_bricks", 30)], 100: [("bricks", 35), ("mud_bricks", 35), ("moss_block", 30)]},
    "door lamp": lanterns(),
    "curb": {
        "patch": 2,
        50: [("smooth_stone_slab", 60), ("andesite_slab", 40)],
        100: [("smooth_stone_slab", 15), ("andesite_slab", 25), ("mossy_cobblestone_slab", 60)],
    },
    **overgrown(),
}
# What the palettes for one part of the era have instead: rough stone among the first bricks, cream edges by the last.
PARTS = {
    "Early": {
        "road": mossy([("bricks", 75), ("cobblestone", 25)], [("bricks", 65), ("cobblestone", 35)], [("bricks", 45), ("cobblestone", 55)]),
        "road edge": {"patch": 1, 0: [("cobblestone", 60), ("stone_bricks", 40)], 50: [("cobblestone", 45), ("stone_bricks", 25), ("mossy_cobblestone", 30)], 100: [("cobblestone", 25), ("mossy_cobblestone", 75)]},
        "gate copper": {"patch": 2, 0: ["deepslate_tiles"], 50: [("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28)], 100: [("deepslate_tiles", 40), ("cracked_deepslate_tiles", 60)]},
        "curb": {"patch": 2, 0: ["cobblestone_slab"], 50: [("cobblestone_slab", 65), ("mossy_cobblestone_slab", 35)], 100: [("cobblestone_slab", 30), ("mossy_cobblestone_slab", 70)]},
    },
    "Late": {
        "road edge": {"patch": 1, 0: ["cut_sandstone"], 50: [("cut_sandstone", 60), ("sandstone", 40)], 100: [("cut_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]},
        "gate copper": {"patch": 2, 0: ["waxed_oxidized_cut_copper"], 50: [("waxed_oxidized_cut_copper", 80), ("dark_prismarine", 20)], 100: [("waxed_oxidized_cut_copper", 55), ("dark_prismarine", 45)]},
    },
}
LABELS = [*ROWS, "gate trim"]


def rows(blocks):
    """The gates have the same stone as the buildings."""
    return {**ROWS, "gate trim": blocks["trim"]}
