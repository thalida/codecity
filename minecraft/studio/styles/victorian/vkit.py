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
SLATE = "dark_prismarine"
SLATE_ = "dark_prismarine"
IRON = "iron_bars"
BRICK = "bricks"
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


def shell(b, x0, x1, z0, z1, y0, y1, wall=WALL, corner=None):
    """Walls and floors, hollow inside. The lowest row is stone."""
    b.box(x0, y0, z0, x1, y1, z1, wall)
    b.box(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, None)
    for q in range(y0 - y0 % 4, y1 + 1, 4):
        b.box(x0 + 1, q, z0 + 1, x1 - 1, q, z1 - 1, FLOOR)
    around = sides(b, x0, x1, z0, z1)
    if y0 == 0:
        for s in around:
            s.box(0, s.n - 1, 0, 0, 0, 0, FOOT)
    for s in around if corner else ():
        s.box(0, 0, max(y0, 1), y1, 0, 0, corner)
    return around


def cornice(s, u0, u1, y, o=1):
    """A ledge on carved supports: the heavy one goes under a roof."""
    s.box(u0, u1, y, y, o, o, st(TRIM, "in", "top"))
    s.box(u0, u1, y + 1, y + 1, o, o, TRIM)
    s.box(u0, u1, y + 1, y + 1, o + 1, o + 1, sl(TRIM, "top"))


def band(s, u0, u1, y, o=1):
    s.box(u0, u1, y, y, o, o, sl(TRIM, "top"))


def disc(r):
    """Every spot within r of the middle, and whether it is on the rim."""
    into = {
        (x, z)
        for x in range(-int(r) - 1, int(r) + 2)
        for z in range(-int(r) - 1, int(r) + 2)
        if x * x + z * z <= (r + 0.35) ** 2
    }
    for x, z in sorted(into):
        yield x, z, any((x + i, z + j) not in into for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def drum(b, cx, cz, r, y0, y1, wall=WALL, inside=None):
    """A round wall. What was inside it goes, except a floor every four rows."""
    for y in range(y0, y1 + 1):
        for x, z, rim in disc(r):
            b.p(cx + x, y, cz + z, wall if rim else inside or (FLOOR if y % 4 == 0 else None))


def spire(b, cx, cz, y, radii, v, tip=3):
    """A round roof, one radius a row, hollow, with a finial."""
    for i, r in enumerate(radii):
        up = radii[i + 1] if i + 1 < len(radii) else -1
        keep = {(x, z) for x, z, _ in disc(up)} if up >= 0 else set()
        inner = {(x, z) for x, z, rim in disc(up) if not rim} if up >= 0 else set()
        for x, z, rim in disc(r):
            hollow = (x, z) in keep and (x, z) in inner and not rim
            b.p(cx + x, y + i, cz + z, None if hollow and i else v)
    top = y + len(radii)
    b.p(cx, top, cz, "polished_calcite_wall")
    b.box(cx, top + 1, cz, cx, top + tip, cz, "lightning_rod[facing=up]")


def chimney(b, x, z, y0, y1, w=2, d=4, pots=True):
    """Brick, a pale band, a wider crown, and a row of clay pots."""
    b.box(x, y0, z, x + w - 1, y1, z + d - 1, BRICK)
    ring(b, x, x + w - 1, z, z + d - 1, y1 - 3, TRIM)
    for s in sides(b, x, x + w - 1, z, z + d - 1):
        s.box(0, s.n - 1, y1 - 1, y1 - 1, 1, 1, st("brick", "in", "top"))
        s.box(-1, s.n, y1, y1, 1, 1, sl("brick"))
    if pots:
        b.box(x, y1 + 1, z, x + w - 1, y1 + 1, z + d - 1, "flower_pot")


def ring(b, x0, x1, z0, z1, y, v):
    for s in sides(b, x0, x1, z0, z1):
        s.box(0, s.n - 1, y, y, 0, 0, v)


def slope(b, x0, x1, z0, z1, y, rows, steep=2, ends=True):
    """Slate rising inward from the edge: `steep` rows up for each one in. Returns how far in it got."""
    for i in range(rows):
        j = i // steep
        a, c = (x0 + j, x1 - j) if ends else (x0, x1)
        for s in sides(b, a, c, z0 + j, z1 - j):
            if ends or s.way in ("north", "south"):
                last = i % steep == steep - 1
                s.box(0, s.n - 1, y + i, y + i, 0, 0, st(SLATE_, "in") if last else SLATE)
                s.box(1, s.n - 2, y + i, y + i, -1, -1, SLATE) if last and i + 1 < rows else None
    return (rows - 1) // steep


def gable(s, u0, u1, y, o=0, deep=4, edge=TRIM, lights=True):
    """A pointed wall with a pale edge and a small slate roof running back from it."""
    n = (u1 - u0) // 2
    for i in range(n + 1):
        a, c = u0 + i, u1 - i
        s.box(a, c, y + i, y + i, o, o, WALL)
        for k in range(-deep, 2):
            v = edge if k == 1 else SLATE_
            s.p(a - 1, y + i, o + k, st(v, "right")), s.p(c + 1, y + i, o + k, st(v, "left"))
            if k < 0:
                s.box(a, c, y + i, y + i, o + k, o + k, None)
    odd = (u1 - u0) % 2 == 0
    for k in range(-deep, 2):
        v = edge if k == 1 else SLATE_
        if odd:
            s.p(u0 + n, y + n + 1, o + k, sl(v))
        else:
            s.p(u0 + n, y + n + 1, o + k, st(v, "right")), s.p(u1 - n, y + n + 1, o + k, st(v, "left"))
    m = u0 + n
    if lights:
        s.box(m, m + (not odd), y + 1, y + 2, o, o, GLASS)
        s.box(m, m + (not odd), y, y, o + 1, o + 1, sl(TRIM, "top"))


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
