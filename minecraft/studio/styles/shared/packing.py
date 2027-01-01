"""What a style needs to turn its drawings, labels and palettes into files for the pack writer."""

import os
from pathlib import Path

HUES = "red orange yellow green lime cyan light_blue blue purple magenta pink".split()
# What each file color's walls wear into: a block of its own hue that is plain to tell from the new
# one. Where terracotta would turn gray or brown it is another block, as wool looks like new.
WORN = {c: f"{c}_terracotta" for c in HUES} | {
    "cyan": "prismarine",
    "light_blue": "packed_ice",
    "blue": "lapis_block",
    "purple": "amethyst_block",
    "magenta": "purpur_block",
}
FORMS = ("_slab", "_stairs", "_wall")
# How the plain backs of buildings are drawn.
CELL = 4  # the most of one sheet of glass that is a window of its own
CORNER = 4  # how far round the corner the front's own look goes on
# Which panes stay of a cell so many wide or high: from, and up to. Any other keeps all.
PANES = {"wide": {1: (0, 1), 2: (0, 1), 3: (1, 2), 4: (1, 3)}, "high": {3: (1, 3), 4: (1, 3)}}
LONG = 2 / 3  # how much of a wall a level line has to cross to stay
EAVES = 3  # how far beside the highest window what is over it stays as drawn
PLACED_LAST = ("trapdoor", "door", "lantern[", "_rod", "chain", "_wall[", "bars", "torch", "pane", "pot")


class Ints(list):
    """Written as whole numbers in one row."""


def late(v):
    """Whether a block hangs on or joins others, so has to be placed after them."""
    return any(t in v for t in PLACED_LAST)


def worn(new, *old):
    """What a label is made of when new, and what it wears into."""
    return {"new": [new], "worn": list(old)}


def stone(a, b, c, holes=0):
    return worn(a, (b, 49), (c, 51 - holes), *([("air", holes)] if holes else []))


def colored():
    """Walls and windows in every file color, which age the same in every style."""
    walls = {c: {"worn": [WORN[c]], "gone": ["air"]} for c in HUES}
    windows = {c: {"new": [f"{c}_stained_glass"], "gone": ["air"]} for c in HUES}
    return {"walls": walls, "windows": windows}


def look(rows, often=1):
    """A palette: its rows, with walls and windows in every file color."""
    blocks = {k: {a: c for a, c in ages.items() if c != [None]} for k, ages in rows.items()}
    return {"patch": 3, "often": often, "blocks": blocks, **colored()}


# Which part of its era a palette is for, from files about to leave it (0) to those that just got there (100). They overlap, so one
# look gives way to the next bit by bit.
EARLY, MIDDLE, LATE = (75, 100), (10, 90), (0, 25)


def for_part(palette, part, **rows):
    """The palette for one part of the era. It borrows one or two materials from the era next to it,
    and its main ones stay, so the era still reads as itself."""
    return {**palette, "part": part, "blocks": {**palette["blocks"], **{k.replace("_", " "): v for k, v in rows.items()}}}


def labels_of(blocks, by):
    """Every block's label: its own, or for a slab, stair or wall the one of its full block."""

    def base(v):
        n = v.split("[")[0]
        return n if n in by else next((n[: -len(t)] for t in FORMS if n.endswith(t) and n[: -len(t)] in by), n)

    return {k: by[base(v)] for k, v in blocks.items() if base(v) in by}


def write(name, blocks, by, x=(), z=(), y=(), floors=()):
    lo = [min(k[i] for k in blocks) for i in range(3)]
    at = {tuple(k[i] - lo[i] for i in range(3)): v for k, v in blocks.items()}
    rows = sorted(at.items(), key=lambda e: (late(e[1]), e[0][1]))
    os.makedirs("pk", exist_ok=True)
    with open(f"pk/{name}.run", "w") as f:
        f.writelines("%d %d %d minecraft:%s\n" % (*k, v) for k, v in rows)
    with open(f"pk/{name}.marks", "w") as f:
        f.writelines("%d %d %d %s\n" % (*k, v) for k, v in labels_of(at, by).items())
    moved = lambda parts, i: [(a - lo[i], c - lo[i]) for a, c in parts]  # noqa: E731
    grow = {"x": moved(x, 0), "z": moved(z, 2), "y": moved(y, 1), "floors": [f - lo[1] for f in floors], "below": -lo[1]}
    with open(f"pk/{name}.grow", "w") as f:
        f.write(repr(grow) + "\n")
    print(name, len(at))


def grown(src, often=1, most=None):
    """A building whose repeats and floors come from its design."""
    g = eval(Path(f"pk/{src}.grow").read_text())
    about = {"floors": Ints(g["floors"])} if g["floors"] else {}
    about |= {k: Ints(v for part in sorted(g[a]) for v in part) for k, a in (("across", "x"), ("back", "z"), ("up", "y")) if g[a]}
    return about | ({"most floors": most} if most else {}) | ({"frequency": often} if often != 1 else {})


def every(names, most):
    """All of a style's buildings, once each has been drawn."""
    if not all(os.path.exists(f"pk/{n}.grow") for n in names):
        return {}
    return {n: (n, grown(n, most=most.get(n))) for n in names}
