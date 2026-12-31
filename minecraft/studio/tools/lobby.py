"""Draws the observatory a CodeCity world starts in, the garden around it, and the way back that stands in every
city.

All are ordinary Minecraft structures in mod/src/main/resources/data/codecity/structure/lobby.
"""

import gzip
import math
import random
import sys

import common
from nbt import state, tag

sys.path.insert(0, str(common.__file__).rsplit("/tools/", 1)[0] + "/styles/shared")
from streets import GEM_COLORS, ring, sector  # noqa: E402

OUTPUT = common.SHIPPED / "structure/lobby"
HALF = 10  # the room is this far from its middle to each side, and its wall two thicker
OUT = HALF + 2
BAND = 5  # the row of the ledge between the stone below and the plaster above
WALL = 9  # the row the dome rests on
DOOR = 2  # the way in is this far from its middle to each side
DOME = HALF + 2.4  # how far the dome is from its middle all around
SKY = 1  # the strip of glass over the whole dome is this far from its middle to each side
GARDEN = 26  # the garden is this far from the observatory's middle
BEDS = 20  # and its crystals about this far
ROCKS = 62  # smaller islands float about this far from it
REACH = (80, 34, 80)  # nothing of the garden is farther than this from the middle of the floor
SHELF = 2  # the shelves around the atlas are this far from it, so its letters fly from them


class Place(list):
    """Three numbers the game keeps together."""


def save(name, blocks, more, reach=None):
    """Moves everything so its lowest corner is at 0, and writes it. more is what blocks
    hold, such as a sign's words. With a reach, 0 stays in the middle."""
    low = [-r for r in reach] if reach else [min(k[i] for k in blocks) for i in range(3)]
    high = reach or [max(k[i] for k in blocks) for i in range(3)]
    assert all(low[i] <= k[i] <= high[i] for k in blocks for i in range(3)), name
    size = [high[i] - low[i] + 1 for i in range(3)]
    used = sorted(set(blocks.values()))
    real = common.real_blocks()
    assert not (gone := {b.split("[")[0] for b in used} - real), gone
    said = {
        "size": size,
        "palette": [state(f"minecraft:{b}") for b in used],
        "blocks": [
            {"pos": [k[i] - low[i] for i in range(3)], "state": used.index(blocks[k])}
            | ({"nbt": more[k]} if k in more else {})
            for k in sorted(blocks, key=lambda k: (k[1], k[2], k[0]))
        ],
        "entities": [],
        "DataVersion": common.save_format(),
    }
    OUTPUT.mkdir(parents=True, exist_ok=True)
    (OUTPUT / f"{name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + tag(said, Place)[1], mtime=0))
    print(name, size, len(blocks), "blocks")


SIDES = (("west", -1, 0), ("east", 1, 0), ("north", 0, -1), ("south", 0, 1))


def inside(x, z, half):
    """An octagon this far from its middle to each side."""
    return max(abs(x), abs(z), (abs(x) + abs(z)) / math.sqrt(2)) <= half + 0.3


def floor(x, z):
    """The gem as a rose window, as where people land in a medieval city, with an orbit through its petals and
    a gold star wherever that crosses a rib."""
    far, (side, off) = ring(x, z), sector(x, z)
    if far > HALF - 1:
        return "dark_oak_planks"
    rib = off < 0.6
    if far == 6:
        return "gold_block" if rib else "polished_deepslate"
    if far in (2, HALF - 1) or far > 2 and rib:
        return "stone_bricks"
    return f"{GEM_COLORS[side]}_concrete_powder" if far > 2 else "chiseled_stone_bricks" if far == 0 else "calcite"


def stones(x, y, z, kinds):
    """One of these, mixed the same way every time."""
    return kinds[(x * 31 + y * 17 + z * 13 + x * y * 7 + y * z * 5) % len(kinds)]


def inward(x, z):
    """The way to the room from just outside its wall."""
    return ("west" if x > 0 else "east") if abs(x) >= abs(z) else ("north" if z > 0 else "south")


def corner(half):
    """How far along a straight side the corner of an octagon is."""
    return max(a for a in range(half + 1) if inside(half, a, half))


def damp(x, z):
    """How high the green gets on the wall here: a few places all around where it climbs, and none between."""
    turn = math.atan2(z, x)
    return 3.5 + 3 * math.sin(3 * turn + 1) + 2 * math.sin(7 * turn)


def masonry(x, y, z, shape="bricks"):
    """Old stone brick: mossy and rough at the foot and where the vines are, worn in patches above."""
    spot = random.Random(f"{x} {y} {z}").random()
    patch = math.sin(x * 0.9 + y * 0.7) + math.sin(z * 0.8 - y * 0.9 + 2)
    wet = damp(x, z) - y
    if shape == "stairs":
        return "mossy_cobblestone_stairs" if spot < (0.8 if wet > 2 else 0.5) else "cobblestone_stairs"
    if spot < (0.8 if wet > 1 else 0.55 if y < 3 else 0.3):
        return "mossy_cobblestone" if y < 2 else "mossy_stone_bricks"
    if y < 2 and spot < 0.75:
        return "cobblestone"
    if patch > 0.8 and spot < 0.8:
        return "stone" if spot < 0.6 else "andesite"
    if patch < -0.8 and spot < 0.75:
        return "cracked_stone_bricks"
    return "stone_bricks"


def outer(b, cells):
    """The tower: old stone between buttresses, a ledge, and a timber frame with the plaster
    set back in it."""
    for x in cells:
        for z in cells:
            at, flat = min(abs(x), abs(z)), max(abs(x), abs(z))
            if inside(x, z, OUT) and not inside(x, z, HALF):
                beam = "x" if abs(z) >= abs(x) else "z"
                skin = not inside(x, z, HALF + 1)
                half = OUT if skin else HALF + 1
                post = flat == half and at in (corner(half), 2)
                # On a slanted side only beside the window, as its corners have one already.
                frame = skin and flat != half and flat - at == 3
                for y in range(WALL + 1):
                    if y in (BAND, WALL) or y == 0 and not skin:
                        b[x, y, z] = f"stripped_dark_oak_log[axis={beam}]"
                    elif post and (y > BAND or at > 2) or frame and y > BAND:
                        b[x, y, z] = "dark_oak_log[axis=y]"
                    elif y > BAND:
                        if not skin or flat != half or at < 2:
                            b[x, y, z] = "white_terracotta"
                    else:
                        b[x, y, z] = masonry(x, y, z)
            elif inside(x, z, OUT + 1) and not inside(x, z, OUT):
                way = inward(x, z)
                b[x, 0, z] = masonry(x, 0, z)
                b[x, 1, z] = f"{masonry(x, 1, z, 'stairs')}[facing={way},half=bottom]"
                b[x, BAND, z] = f"dark_oak_stairs[facing={way},half=top]"
                b[x, WALL, z] = f"deepslate_tile_stairs[facing={way},half=top]"
                b[x, WALL + 1, z] = "deepslate_tile_slab[type=bottom]"
                if flat == OUT + 1 and at in (corner(OUT), 2):
                    for y in range(BAND):
                        b[x, y, z] = masonry(x, y, z)
                    if at > 2:
                        b[x, WALL - 1, z] = "lantern[hanging=true]"


def climb(b, cells):
    """Vines on the wall, in a few places where they get high, and thinning out to nothing between those."""
    for x in cells:
        for z in cells:
            if not inside(x, z, OUT + 1) or inside(x, z, OUT):
                continue
            for y in range(2, min(round(damp(x, z)), WALL - 1) + 1):
                sides = [w for w, i, k in SIDES if (x + i, y, z + k) in b and "glass" not in b[x + i, y, z + k]]
                if (x, y, z) not in b and sides:
                    b[x, y, z] = f"vine[{','.join(f'{w}=true' for w in sides)}]"


def windows(b):
    """One on each of the eight sides, in the gem's color for that side, with a light behind it."""
    for turn in range(8):
        a = math.radians(turn * 45)
        for x, z in {(k[0], k[2]) for k in b}:
            along = x * math.cos(a) + z * math.sin(a)
            away = x * math.sin(a) - z * math.cos(a)
            if inside(x, z, HALF) or not inside(x, z, OUT) or away < HALF - 1 or abs(along) > 1:
                continue
            for y in range(BAND + 1, WALL):
                if not inside(x, z, HALF + 1):
                    b[x, y, z] = f"{GEM_COLORS[turn]}_stained_glass"
                else:
                    b.pop((x, y, z), None)
                    if y == BAND + 1:
                        b[x, y, z] = "light[level=12]"


def copper(x, y, z):
    """Old copper, a little less green in streaks that run down from the top."""
    streak = math.sin(9 * math.atan2(z, x)) + 0.6 * math.sin(y * 0.8 + x * 0.5)
    spot = random.Random(f"{x} {y} {z} copper").random()
    if streak > 0.9:
        return "waxed_weathered_cut_copper" if spot < 0.45 else "waxed_oxidized_copper"
    return "waxed_oxidized_copper" if spot < 0.15 else "waxed_oxidized_cut_copper"


def rib(b, x, y, z):
    """Raises a rib off the dome, so it throws a shadow and shows in the outline."""
    far = math.hypot(x, z)
    out = round(x * (far + 1) / far), y, round(z * (far + 1) / far)
    b.setdefault(out, "dark_oak_planks")


def dome(b):
    """Green copper on eight ribs, open to the sky along one strip that goes all the way over, as observatories
    are, with a round window at the top for the gem that floats there."""
    far = math.ceil(DOME)
    within = lambda x, y, z: math.sqrt(x * x + y * y + z * z) <= DOME
    sides = ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0))
    for y in range(far + 1):
        for x in range(-far, far + 1):
            for z in range(-far, far + 1):
                if not within(x, y, z) or all(within(x + i, y + j, z + k) for i, j, k in sides):
                    continue
                round_ = math.hypot(x, z)
                _, off = sector(x, z)
                if 3.4 < round_ <= 4.5 and y > DOME / 2:
                    block = "gold_block"
                elif round_ <= 3.4 and y > DOME / 2 or abs(x) <= SKY and y > 1:
                    block = "glass"
                elif abs(x) == SKY + 1 and y > 0:
                    block = "waxed_cut_copper"
                elif y == 0 or off < 0.8:
                    block = "dark_oak_planks"
                elif y == 8:
                    block = "waxed_weathered_cut_copper"
                else:
                    block = copper(x, y, z)
                b[x, WALL + 1 + y, z] = block
                if off < 0.8 and abs(x) > SKY + 1 and y > 0 and round_ > 5:
                    rib(b, x, WALL + 1 + y, z)


def hang(b, x, z, y, what):
    """Something on a chain from the dome, its middle in this row."""
    top = min(k[1] for k in b if k[0] == x and k[2] == z and k[1] > WALL)
    reach = max(j for i, j, k in what if (i, k) == (0, 0))
    for up in range(y + reach + 1, top):
        b[x, up, z] = "iron_chain[axis=y]"
    for (i, j, k), block in what.items():
        b[x + i, y + j, z + k] = block


def ball(radius, core, skin):
    """A world: a light with a colored shell around it."""
    r = math.ceil(radius)
    spots = [(i, j, k) for i in range(-r, r + 1) for j in range(-r, r + 1) for k in range(-r, r + 1)]
    return {p: core if math.hypot(*p) < radius - 1 else skin for p in spots if math.hypot(*p) <= radius}


def planets(b):
    """Four worlds, no two alike, at different heights."""
    glass = [f"{GEM_COLORS[2 * i + 1]}_stained_glass" for i in range(4)]
    ringed = ball(1.5, "ochre_froglight", glass[1])
    for i in range(-3, 4):
        for k in range(-3, 4):
            if 2.3 < math.hypot(i, k) <= 3.3:
                ringed[i, 0, k] = "waxed_cut_copper_slab[type=bottom]"
    moon = ball(1.1, "pearlescent_froglight", glass[2]) | {(2, 1, 0): "calcite", (1, 1, 0): glass[2]}
    worlds = [
        (5, -5, WALL + 1, ball(2.3, "pearlescent_froglight", glass[0])),
        (5, 5, WALL + 1, ringed),
        (-5, 5, WALL - 1, moon),
        (-5, -5, WALL + 2, ball(1.1, "verdant_froglight", glass[3])),
    ]
    for x, z, y, what in worlds:
        hang(b, x, z, y, what)


def candle(i, many):
    """Lit candles, in the gem's colors one after the other with a plain one after every third."""
    color = "" if i % 4 == 3 else f"{GEM_COLORS[(i - i // 4) % 8]}_"
    return f"{color}candle[candles={many},lit=true]"


def lights(b):
    """Warm and blue lanterns on chains of different lengths, and candles floating up into the dome in a spiral around the atlas."""
    spots = [(0, 7), (3, 8), (8, 3), (7, 0), (8, -3), (3, -8), (0, -7), (-3, -8), (-8, -3), (-7, 0), (-8, 3), (-3, 8)]
    for i, (x, z) in enumerate(spots):
        hang(b, x, z, WALL - 2 + (i * 5) % 6, {(0, 0, 0): f"{'soul_' if i % 5 in (1, 3) else ''}lantern[hanging=true]"})
    for i in range(26):
        turn, far = i * 0.62, 2.2 + 2.6 * math.sin(math.pi * i / 25)
        at = round(far * math.cos(turn)), 5 + round(i * 0.42), round(far * math.sin(turn))
        # Nothing carries them: Minecraft only checks that when something next to one changes.
        b.setdefault(at, candle(i, 1 + i * 7 % 3))


def way_in(b):
    """An arch as wide as wings need, in carved stone with a gold keystone."""
    for z in range(HALF, OUT + 2):
        for x in range(-DOOR - 1, DOOR + 2):
            for y in range(1, 6):
                arch = abs(x) > DOOR or y == 5 and abs(x) == DOOR
                if not arch:
                    b.pop((x, y, z), None)
                elif z == OUT + 1:
                    b[x, y, z] = "chiseled_stone_bricks" if y in (1, 5) else masonry(x, y, z)
        for x in range(-DOOR, DOOR + 1):
            b[x, 0, z] = "stone_bricks"
    for x in range(-DOOR, DOOR + 1):
        b[x, 6, OUT + 1] = "stone_bricks"
        b[x, 7, OUT + 1] = "stone_brick_slab[type=bottom]"
    for x, way in ((-DOOR - 1, "east"), (DOOR + 1, "west")):
        b[x, 6, OUT + 1] = f"stone_brick_stairs[facing={way},half=bottom]"
    b[0, 6, OUT + 1] = "gold_block"
    b[0, 7, OUT + 1] = "amethyst_cluster[facing=up]"


def furnish(b):
    """The atlas in the middle, open on its table, with shelves around it and in the slanted corners."""
    b[0, 1, 0] = "enchanting_table"
    for x in (-SHELF, SHELF):
        for z in (-SHELF, SHELF):
            b[x, 1, z] = "bookshelf"
            b[x, 2, z] = candle((x + 2 * z) // SHELF + 4, 3)
    tops = ["potted_fern", "", "decorated_pot[facing=south]", "potted_azalea_bush",
            "dark_oak_slab[type=bottom]", "potted_allium"]
    count = 0
    for x in range(-HALF, HALF + 1):
        for z in range(-HALF, HALF + 1):
            if inside(x, z, HALF) and not inside(x, z, HALF - 1) and max(abs(x), abs(z)) < HALF:
                count += 1
                tops[1] = candle(count // 7, 2)
                high = 3 if abs(x) == abs(z) else 1 + count % 3
                for y in range(1, high + 1):
                    some = (count + 2 * y) % 5 < 2
                    b[x, y, z] = shelf(inward(x, z), count + y) if some else "bookshelf"
                b[x, high + 1, z] = "amethyst_cluster[facing=up]" if abs(x) == abs(z) else tops[count % len(tops)]


def shelf(way, some):
    """A shelf with a few books missing."""
    books = ",".join(f"slot_{i}_occupied={'false' if (some * 5 + i * 3) % 7 < 2 else 'true'}" for i in range(6))
    return f"chiseled_bookshelf[facing={way},{books}]"


def niches(b):
    """A lit hollow with something growing in it, in every straight wall but the one with the door."""
    for i, k, plants in ((1, 0, ("potted_fern", "potted_flowering_azalea_bush")),
                         (-1, 0, ("potted_azalea_bush", "potted_blue_orchid")),
                         (0, -1, ("potted_allium", "potted_fern"))):
        for a in range(-2, 3):
            for y in range(1, BAND):
                at = (i * (HALF + 1) or a, y, k * (HALF + 1) or a)
                if abs(a) == 2 or y == 1:
                    b[at] = "chiseled_stone_bricks" if y in (1, 4) else "stone_bricks"
                elif y == 4 and abs(a) == 1:
                    side = ("south" if a > 0 else "north") if i else ("east" if a > 0 else "west")
                    b[at] = f"stone_brick_stairs[facing={side},half=top]"
                else:
                    b.pop(at, None)
        for a, what in ((-1, plants[0]), (0, "amethyst_cluster[facing=up]"), (1, plants[1])):
            b[i * (HALF + 1) or a, 2, k * (HALF + 1) or a] = what
        b[i * (HALF + 1), 4, k * (HALF + 1)] = "light[level=11]"


def room():
    b = {}
    cells = range(-OUT - 1, OUT + 2)
    for x in cells:
        for z in cells:
            if inside(x, z, HALF):
                b[x, 0, z] = floor(x, z)
    outer(b, cells)
    windows(b)
    dome(b)
    way_in(b)
    climb(b, cells)
    niches(b)
    furnish(b)
    planets(b)
    lights(b)
    # The name is what makes the table the atlas, see Atlas.java.
    save("room", b, {(0, 1, 0): {"id": "minecraft:enchanting_table", "CustomName": "Atlas"}})
    return b


def crystal(b, x, y, z, tall, wide, lean, tint):
    """One big crystal, leaning, with a tip of colored glass that shines."""
    last = None
    for t in range(tall + 1):
        i, k = x + lean[0] * t, z + lean[1] * t
        # As wide as it gets, then a slim cross, then a single block to the tip, the only part in color.
        far = wide if t < tall * 0.4 else min(wide, 1) if t < tall * 0.65 else 0
        i, k = round(i), round(k)
        for a in range(-2, 3):
            for c in range(-2, 3):
                if math.hypot(a, c) <= far:
                    b[i + a, y + t, k + c] = "amethyst_block" if far else f"{tint}_stained_glass"
        if not far:
            b.setdefault((i + 1, y + t, k), "light[level=14]")
        # Where it steps to the side, both blocks stay, so nothing hangs loose.
        if last and last != (round(i), round(k)):
            b[last[0], y + t, last[1]] = b[round(i), y + t, round(k)]
        last = round(i), round(k)
    b[last[0], y + tall + 1, last[1]] = "amethyst_cluster[facing=up]"


def grow(b, x, y, z, pick, near):
    """What grows on one block, lusher and brighter the nearer to a crystal."""
    if (x, y + 1, z) in b or pick.random() > 0.35 + 0.5 * near:
        return
    low = ["short_grass", "fern", "moss_carpet", "bush"]
    lush = ["flowering_azalea", "azalea", "fern", "firefly_bush", "open_eyeblossom", "allium", "torchflower"]
    what = pick.choice(lush if pick.random() < 0.25 + 0.6 * near else low + ["large_fern"])
    if what == "large_fern":
        b[x, y + 2, z] = "large_fern[half=upper]"
        what += "[half=lower]"
    b[x, y + 1, z] = what


def bed(b, x, z, pick, turn, tall, tint):
    """Crystals growing out of moss, with a soft light on everything around them."""
    out = (math.cos(turn), math.sin(turn))
    crystal(b, x, 0, z, tall, 1.5, (out[0] * 0.15, out[1] * 0.15), tint)
    for side in (-1, 1):
        i, k = x - side * out[1] * 2.2, z + side * out[0] * 2.2
        lean = (-side * out[1] * 0.2, side * out[0] * 0.2)
        crystal(b, i, 0, k, pick.randint(3, tall // 2 + 1), 1, lean, tint)
    for a in range(-6, 7):
        for c in range(-6, 7):
            i, k, far = round(x) + a, round(z) + c, math.hypot(a, c)
            if far > 5.5 + pick.random() or inside(i, k, OUT + 1) or on_path(i, k):
                continue
            b.setdefault((i, 0, k), "calcite" if far < 2.6 else "moss_block")
            if b[i, 0, k] == "moss_block":
                grow(b, i, 0, k, pick, 1 - far / 7)
    for a, c in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        b.setdefault((round(x) + a, 2, round(z) + c), "light[level=12]")


def on_path(x, z):
    """Around the observatory, and from its door to a round place to look out from."""
    around = inside(x, z, OUT + 4) and not inside(x, z, OUT + 2)
    return around or z > OUT + 1 and abs(x) <= DOOR and z <= GARDEN or math.hypot(x, z - GARDEN + 3) <= 4.3


def paving(x, z):
    """Worn stones, grown over at the edges, and a gold star in the floor of the lookout."""
    i, k = abs(x), abs(z - GARDEN + 3)
    if i + k <= 1 or min(i, k) == 0 and i + k == 2:
        return "gold_block" if i + k < 2 else "calcite"
    spot = random.Random(f"{x} {z} path").random()
    edge = any(not on_path(x + a, z + c) for _, a, c in SIDES)
    if edge and spot < 0.55:
        return "mossy_cobblestone" if spot < 0.35 else "moss_block"
    return "cobblestone" if spot < 0.4 else "stone" if spot < 0.65 else "andesite" if spot < 0.85 else "stone_bricks"


def rock(b, x, y, z, wide, pick, tint):
    """A smaller island broken off the big one: a ragged edge, a rough underside that hangs lowest off its middle, and
    a crystal bed on top."""
    shift = pick.uniform(0, 6)
    wave = lambda a, c, size: math.sin(a / size + shift) + math.sin(c / size * 1.3 - shift) + math.sin((a + c) / size)
    ground = {}
    for a in range(-wide - 3, wide + 4):
        for c in range(-wide - 3, wide + 4):
            turn = math.atan2(c, a)
            edge = wide * (1 + 0.16 * math.sin(2 * turn + shift) + 0.13 * math.sin(5 * turn - shift))
            far = math.hypot(a, c) / edge
            if far > 1:
                continue
            up = 1 if wave(a, c, 3.5) > 1.2 and far < 0.75 else 0
            crag = 1 + 0.22 * wave(a, c, 1.6)
            deep = max(1, round((1 - far) ** 0.8 * wide * 1.7 * crag) + (1 if far < 0.8 else 0))
            ground[a, c] = up
            for d in range(-up, deep + 1):
                kind = "grass_block[snowy=false]" if d == -up else "dirt" if d < 2 and far < 0.9 else "stone"
                b[x + a, y - d, z + c] = "deepslate" if d > wide * 0.8 else kind
            if far > 0.55 and pick.random() < 0.12:
                b[x + a, y - deep - 1, z + c] = "hanging_roots"
    turn = pick.uniform(0, 2 * math.pi)
    i, k = wide * 0.35 * math.cos(turn), wide * 0.35 * math.sin(turn)
    crystal(b, x + i, y, z + k, round(wide * 0.9), max(1, wide / 6), (0.12 * math.cos(turn), 0.12 * math.sin(turn)), tint)
    crystal(b, x + i - 2, y, z + k + 2, wide // 3, 1, (-0.15, 0.15), tint)
    for (a, c), up in ground.items():
        near = 1 - min(1, math.hypot(a - i, c - k) / wide)
        if b[x + a, y + up, z + c] != "amethyst_block":
            if near > 0.62:
                b[x + a, y + up, z + c] = "moss_block"
            grow(b, x + a, y + up, z + c, pick, near)
    b.setdefault((round(x + i) + 2, y + 4, round(z + k) - 2), "light[level=13]")


def garden():
    """Eight crystals around the observatory, one between every two windows, in beds that run into each other, and a few
    smaller islands around this one."""
    b, pick = {}, random.Random(8)
    cells = range(-GARDEN - 2, GARDEN + 3)
    for x in cells:
        for z in cells:
            if on_path(x, z):
                b[x, 0, z] = paving(x, z)
    for i in range(8):
        turn = math.radians(22.5 + 45 * i)
        far = BEDS + (1.5 if i % 2 else 0)
        bed(b, far * math.cos(turn), far * math.sin(turn), pick, turn, (11, 7, 9, 6)[i % 4], GEM_COLORS[(i + 2) % 8])
    for x in cells:
        for z in cells:
            if math.hypot(x, z) <= GARDEN and not inside(x, z, OUT + 1) and (x, 0, z) not in b:
                b[x, 0, z] = "grass_block[snowy=false]"
                grow(b, x, 0, z, pick, 0.15)
    for i, (y, wide) in enumerate([(-7, 8), (6, 5), (-13, 6), (11, 6), (-2, 5)]):
        turn = math.radians(35 + 72 * i + 14 * math.sin(4 * i))
        far = ROCKS + 6 * math.sin(5 * i)
        rock(b, round(far * math.cos(turn)), y, round(far * math.sin(turn)), wide, pick, GEM_COLORS[(3 * i) % 8])
    save("garden", b, {}, REACH)
    return b


def way_back():
    """A moon gate: a ring of old dark stone around Minecraft's own portal, with crystals growing out of its cracks, a
    gold star on top, and a sign beside it on the side people arrive at."""
    old = ["deepslate_bricks"] * 3 + ["cracked_deepslate_bricks", "polished_deepslate", "deepslate_tiles"]
    b = {}
    for x in range(-3, 4):
        for y in range(6):
            far = math.hypot(x, y - 2)
            if far <= 2.4:
                b[x, y, 0] = "nether_portal[axis=x]"
            elif far <= 3.4:
                b[x, y, 0] = stones(x, y, 3, old)
    for x, y in ((-3, 3), (2, 4), (3, 1), (-2, 0)):
        b[x, y, 0] = "amethyst_block"
    b[0, 5, 0] = "gold_block"
    b |= {
        (-3, 3, -1): "amethyst_cluster[facing=north]",
        (2, 4, -1): "large_amethyst_bud[facing=north]",
        (2, 5, 0): "amethyst_cluster[facing=up]",
        (-2, 0, -1): "medium_amethyst_bud[facing=north]",
        (-3, 4, 0): "large_amethyst_bud[facing=up]",
        (0, 6, 0): "amethyst_cluster[facing=up]",
        (3, 2, -1): "dark_oak_wall_sign[facing=north]",
    }
    says = {"messages": ["", "Back to", "the lobby", ""], "color": "white", "has_glowing_text": True}
    sign = {"id": "minecraft:sign", "is_waxed": True, "front_text": says}
    save("way_back", b, {(3, 2, -1): sign})
    return b


if __name__ == "__main__":
    room()
    garden()
    way_back()
