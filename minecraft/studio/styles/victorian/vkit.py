"""What every Victorian building is drawn with. Front is +z; a Side draws on one wall as if you stood
in front of it: u runs left to right, o is how far out of the wall."""

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../medieval"))
from kit import B, sl, st, td  # noqa: E402,F401

WALL = "cyan_concrete"  # the file's color
STAIN = "cyan_stained_glass_pane"  # the file's color, in glass
GLASS = "glass_pane"
TRIM = "polished_calcite"
QUOIN = "polished_calcite_bricks"
FOOT = "stone_bricks"
SLATE = "deepslate_tiles"
SLATE_ = "deepslate_tile"
IRON = "iron_bars"
BRICK = "bricks"
GREEN = "dark_prismarine"
FLOOR = "dark_oak_planks"
LAMP = "sea_lantern"
OPPOSITE = {"south": "north", "north": "south", "east": "west", "west": "east"}
RIGHT = {"south": "east", "north": "west", "east": "north", "west": "south"}


class Side:
    def __init__(s, b, way, plane, a, z):
        s.b, s.way, s.plane, s.a, s.z, s.n = b, way, plane, a, z, z - a + 1
        right = RIGHT[way]
        s.f = {"out": way, "in": OPPOSITE[way], "right": right, "left": OPPOSITE[right]}

    def at(s, u, y, o):
        return {
            "south": (s.a + u, y, s.plane + o),
            "north": (s.z - u, y, s.plane - o),
            "east": (s.plane + o, y, s.z - u),
            "west": (s.plane - o, y, s.a + u),
        }[s.way]

    def p(s, u, y, o, v):
        if v:
            for k, w in s.f.items():
                v = v.replace(f"facing={k}", f"facing={w}")
        s.b.p(*s.at(u, y, o), v)

    def box(s, u0, u1, y0, y1, o0, o1, v):
        for u in range(u0, u1 + 1):
            for y in range(y0, y1 + 1):
                for o in range(o0, o1 + 1):
                    s.p(u, y, o, v)

    def window(s, u, q, h=3, o=0, w=1):
        """Tall panes between pale posts, the top ones stained, with a lamp behind those."""
        s.box(u, u + w - 1, q + 1, q + h, o, o, GLASS)
        s.box(u, u + w - 1, q + h, q + h, o, o, STAIN)
        s.box(u, u + w - 1, q + h, q + h, o - 1, o - 1, LAMP)

    def hooded(s, u, q, o=0, w=1):
        """A shorter window under a stone cap on two brackets, over a sill."""
        s.window(u, q, 2, o, w)
        s.box(u, u + w - 1, q + 3, q + 3, o, o, TRIM)
        s.box(u - 1, u + w, q + 3, q + 3, o + 1, o + 1, sl(TRIM))
        s.box(u, u + w - 1, q, q, o + 1, o + 1, sl(TRIM, "top"))

    def door(s, u, y, o=0, v="dark_oak_door", hinge="left"):
        for i, half in enumerate(("lower", "upper")):
            s.p(u, y + i, o, f"{v}[facing=in,half={half},hinge={hinge}]")


def sides(b, x0, x1, z0, z1):
    return (
        Side(b, "south", z1, x0, x1),
        Side(b, "north", z0, x0, x1),
        Side(b, "east", x1, z0, z1),
        Side(b, "west", x0, z0, z1),
    )


def shell(b, x0, x1, z0, z1, y0, y1, wall=WALL, corner=QUOIN):
    """Walls and floors. The corners are pale stone from the ground up."""
    b.box(x0, y0, z0, x1, y1, z1, wall)
    b.box(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, None)
    for q in range(y0 - y0 % 4, y1 + 1, 4):
        b.box(x0 + 1, q, z0 + 1, x1 - 1, q, z1 - 1, FLOOR)
    for x in (x0, x1):
        for z in (z0, z1):
            b.box(x, y0, z, x, y1, z, corner)
    return sides(b, x0, x1, z0, z1)


def ring(b, x0, x1, z0, z1, y, v):
    for s in sides(b, x0, x1, z0, z1):
        s.box(0, s.n - 1, y, y, 0, 0, v)


def mansard(b, x0, x1, z0, z1, y, high=5, roof=SLATE_, body=SLATE, rail=True):
    """Steep slate, two up for one in, with a flat top inside an iron rail."""
    n = (high + 1) // 2
    for i in range(high):
        j = i // 2
        b.box(x0 + j, y + i, z0 + j, x1 - j, y + i, z1 - j, body)
        if i % 2:
            for s in sides(b, x0 + j, x1 - j, z0 + j, z1 - j):
                s.box(0, s.n - 1, y + i, y + i, 0, 0, st(roof, "in"))
    b.box(x0 + n, y, z0 + n, x1 - n, y + high - 2, z1 - n, None)
    j = (high - 1) // 2
    if rail:
        ring(b, x0 + j, x1 - j, z0 + j, z1 - j, y + high, IRON)
    return j


def chimney(b, x, z, y0, y1, w=3, d=1, pots=True):
    b.box(x, y0, z, x + w - 1, y1 - 1, z + d - 1, BRICK)
    b.box(x - 1, y1, z - 1, x + w, y1, z + d, sl("brick"))
    b.box(x, y1, z, x + w - 1, y1, z + d - 1, BRICK)
    if pots:
        b.box(x, y1 + 1, z, x + w - 1, y1 + 1, z + d - 1, "flower_pot")


def save(b, name):
    """A plot to look at in the game, on bare stone."""
    lo = [min(k[i] for k in b.d) for i in range(3)]
    hi = [max(k[i] for k in b.d) for i in range(3)]
    w = max(hi[0] - lo[0], hi[2] - lo[2]) + 7
    dx, dz = (w // 2 - (hi[i] + lo[i] + 1) // 2 for i in (0, 2))
    d = {(x + dx, y, z + dz): v for (x, y, z), v in b.d.items()}
    for x in range(w):
        for z in range(w):
            d.setdefault((x, -1, z), "stone")
    rows = (
        f"{x - w // 2} {y + 1} {z - w // 2} minecraft:{v}\n"
        for (x, y, z), v in sorted(d.items(), key=lambda e: (late(e[1]), e[0][1]))
    )
    with open(f"../plots/{name}.txt", "w") as f:
        f.write(f"{w} {hi[1] + 3} {w}\n" + "".join(rows))
    print(name, [hi[i] - lo[i] + 1 for i in range(3)], len(d))


LATE = ("trapdoor", "door", "lantern[", "_rod", "chain", "_wall[", "bars", "torch", "pane", "pot")


def late(v):
    return any(t in v for t in LATE)
