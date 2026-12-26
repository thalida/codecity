"""What a style needs to turn its drawings, labels and palettes into files for the pack writer."""

import os
from pathlib import Path

HUES = "red orange yellow green lime cyan light_blue blue purple magenta pink".split()
FORMS = ("_slab", "_stairs", "_wall")
LATE = ("trapdoor", "door", "lantern[", "_rod", "chain", "_wall[", "bars", "torch", "pane", "pot")


class Ints(list):
    """Written as whole numbers in one row."""


def late(v):
    """Whether a block hangs on or joins others, so has to be placed after them."""
    return any(t in v for t in LATE)


def worn(new, *half, gone=()):
    """What a label becomes: new, then worn, then ruined."""
    return {0: [new], 50: list(half), 100: list(gone)}


def stone(a, b, c, holes=0):
    return worn(a, (a, 68), (b, 32), gone=((a, 22), (b, 38), (c, 40 - holes), *([("air", holes)] if holes else [])))


def look(rows, often=1):
    """A palette: its rows, with walls and windows in every file color."""
    blocks = {k: {a: c for a, c in ages.items() if c != [None]} for k, ages in rows.items()}
    walls = {
        c: {
            50: [(f"{c}_concrete", 74), (f"{c}_terracotta", 26)],
            100: [(f"{c}_concrete", 46), (f"{c}_terracotta", 26), ("mud_bricks", 10), ("air", 18)],
        }
        for c in HUES
    }
    windows = {
        c: {
            0: [f"{c}_stained_glass_pane"],
            50: [(f"{c}_stained_glass_pane", 70), ("light_gray_stained_glass_pane", 30)],
            100: [(f"{c}_stained_glass_pane", 25), ("light_gray_stained_glass_pane", 20), ("air", 55)],
        }
        for c in HUES
    }
    return {"patch": 3, "often": often, "blocks": blocks, "walls": walls, "windows": windows}


def labels_of(blocks, by):
    """Every block's label: its own, or for a slab, stair or wall the one of its full block."""

    def base(v):
        n = v.split("[")[0]
        return n if n in by else next((n[: -len(t)] for t in FORMS if n.endswith(t) and n[: -len(t)] in by), n)

    return {k: by[base(v)] for k, v in blocks.items() if base(v) in by}


def write(name, blocks, by, x=(), z=(), y=(), floors=(), pieces=None, ways=()):
    """ways are the spots people come in at, where that isn't a door or a gate."""
    lo = [min(k[i] for k in blocks) for i in range(3)]
    at = {tuple(k[i] - lo[i] for i in range(3)): v for k, v in blocks.items()}
    rows = sorted(at.items(), key=lambda e: (late(e[1]), e[0][1]))
    os.makedirs("pk", exist_ok=True)
    with open(f"pk/{name}.run", "w") as f:
        f.writelines("%d %d %d minecraft:%s\n" % (*k, v) for k, v in rows)
    with open(f"pk/{name}.marks", "w") as f:
        f.writelines("%d %d %d %s\n" % (*k, v) for k, v in labels_of(at, by).items())
    with open(f"pk/{name}.ways", "w") as f:
        f.writelines("%d %d %d\n" % tuple(k[i] - lo[i] for i in range(3)) for k in ways)
    if pieces is not None:
        with open(f"pk/{name}.pieces", "w") as f:
            f.writelines("%d %d %d %d\n" % (*(k[i] - lo[i] for i in range(3)), n) for k, n in pieces.items())
    moved = lambda parts, i: [(a - lo[i], c - lo[i]) for a, c in parts]  # noqa: E731
    grow = {"x": moved(x, 0), "z": moved(z, 2), "y": moved(y, 1), "floors": [f - lo[1] for f in floors], "below": -lo[1]}
    with open(f"pk/{name}.grow", "w") as f:
        f.write(repr(grow) + "\n")
    print(name, len(at))


def grown(src, most=None, yard=False):
    g = eval(Path(f"pk/{src}.grow").read_text())
    about = {"floors": Ints(g["floors"])} if g["floors"] else {}
    about |= {k: Ints(v for part in sorted(g[a]) for v in part) for k, a in (("across", "x"), ("back", "z"), ("up", "y")) if g[a]}
    return about | ({"most floors": most} if most else {}) | ({"yard": True} if yard else {})


def every(names, yards, most):
    """All of a style's buildings and yards, once each has been drawn."""
    if not all(os.path.exists(f"pk/{n}.grow") for n in (*names, *yards)):
        return {}
    return {n: (n, grown(n, most.get(n))) for n in names} | {n: (n, grown(n, yard=True)) for n in yards}
