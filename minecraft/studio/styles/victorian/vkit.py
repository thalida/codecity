"""What every Victorian building is drawn with. Front is +z; a Side draws on one wall as if you stood
in front of it: u runs left to right, o is how far out of the wall."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from kit import B, sl, st, td  # noqa: E402,F401
from packing import late  # noqa: E402

WALL = "cyan_concrete"  # the file's color
STAIN = "cyan_stained_glass_pane"  # the file's color, in glass
GLASS = "glass_pane"
TRIM = "polished_calcite"
QUOIN = "polished_calcite_bricks"
FOOT = "stone_bricks"
SLATE = "dark_prismarine"
SLATE_ = "dark_prismarine"
DOME = "prismarine_bricks"
IRON = "iron_bars"
BRICK = "bricks"
FLOOR = "dark_oak_planks"
LAMP = "sea_lantern"
BERRIES = "cave_vines_plant[berries=true]"
POT = "potted_open_eyeblossom"
OPPOSITE = {"south": "north", "north": "south", "east": "west", "west": "east"}
RIGHT = {"south": "east", "north": "west", "east": "north", "west": "south"}


class Side:
    def __init__(s, b, way, plane, a, z):
        s.b, s.way, s.plane, s.a, s.z, s.n = b, way, plane, a, z, z - a + 1
        right = RIGHT[way]
        s.turns = [True, True]  # whether a ledge runs on round the left and the right corner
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

    def framed(s, u, q, w=2, sill=True):
        """A tall window with a pale post on each side and a ledge under it."""
        s.box(u - 1, u + w, q + 1, q + 3, 0, 0, TRIM), s.window(u, q, 3, 0, w)
        s.box(u - 1, u + w, q, q, 1, 1, sl(TRIM, "top")) if sill else None

    def capped(s, u, q):
        """A small window under a pale stone, for the sides."""
        s.window(u, q, 2), s.p(u, q + 3, 0, TRIM)

    def pair(s, u, q, head=True):
        """A window four wide with a slim column on each side of the glass, on one ledge, a second over it."""
        s.window(u, q, 3, 0, 4), s.box(u - 1, u + 4, q, q, 1, 1, sl(TRIM, "top"))
        s.box(u, u + 3, q + 3, q + 3, 1, 1, sl(TRIM, "top")) if head else None
        for i in (u - 1, u + 4):
            s.box(i, i, q + 1, q + 2, 1, 1, "polished_calcite_wall"), s.p(i, q + 3, 1, st(TRIM, "in", "top"))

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


def reach(s, u0, u1, o):
    """How far a ledge standing o out reaches, so two walls' ledges meet at a corner with no notch."""
    return u0 - o * (u0 == 0 and s.turns[0]), u1 + o * (u1 == s.n - 1 and s.turns[1])


def cornice(s, u0, u1, y, o=1):
    """A ledge on carved supports: the heavy one goes under a roof."""
    a, c = reach(s, u0, u1, o)
    s.box(a, c, y, y, o, o, st(TRIM, "in", "top")), s.box(a, c, y + 1, y + 1, o, o, TRIM)
    s.box(*reach(s, u0, u1, o + 1), y + 1, y + 1, o + 1, o + 1, sl(TRIM, "top"))


def band(s, u0, u1, y, o=1):
    s.box(*reach(s, u0, u1, o), y, y, o, o, sl(TRIM, "top"))


def balcony(s, u0, u1, q):
    """A stone floor two out with an iron rail round it."""
    s.box(u0, u1, q, q, 0, 2, TRIM), s.box(u0, u1, q + 1, q + 1, 2, 2, IRON)
    s.p(u0, q + 1, 1, IRON), s.p(u1, q + 1, 1, IRON)
    s.p(u0 + 1, q + 1, 1, POT), s.p(u1 - 1, q + 1, 1, POT)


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
    """Brick, a pale band, and a row of clay pots around a fire. It stands on the roof, so no brick shows through a dormer."""
    for i in range(x, x + w):
        for j in range(z, z + d):
            b.box(i, max((y for y in range(y0, y1) if (i, y, j) in b.d), default=y0), j, i, y1, j, BRICK)
    ring(b, x, x + w - 1, z, z + d - 1, y1 - 3, TRIM)
    if pots:
        b.box(x, y1 + 1, z, x + w - 1, y1 + 1, z + d - 1, "flower_pot")
        b.p(x, y1 + 1, z + d // 2, "campfire[lit=true,signal_fire=true]")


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


def dome(b, cx, cz, r, y, v=DOME, tall=1.0, tip=1):
    n = int(r * tall)
    spire(b, cx, cz, y, [max(0, 1 - (i / (n + 0.5)) ** 2) ** 0.5 * r for i in range(n + 1)], v, tip)
    return y + n


def crowned(b, cx, cz, r, y):
    """A full round dome with a little glass turret on top."""
    n = r + 1
    spire(b, cx, cz, y, [max(0, 1 - (i / (n + 0.7)) ** 2) ** 0.5 * (r + 0.4) for i in range(n)], DOME, 0)
    crystal_room(b, cx, cz, y + n)


def crystal_room(b, cx, cz, top):
    """A little glass turret that keeps a glowing crystal: the wild ones of the old town, tamed."""
    b.box(cx - 1, top, cz - 1, cx + 1, top, cz + 1, TRIM)
    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            b.box(cx + i, top + 1, cz + j, cx + i, top + 2, cz + j, "polished_calcite_wall" if i and j else GLASS)
    b.p(cx, top + 1, cz, "amethyst_block"), b.p(cx, top + 2, cz, "amethyst_cluster[facing=up]")
    for w in sides(b, cx - 1, cx + 1, cz - 1, cz + 1):
        w.box(0, 2, top + 3, top + 3, 0, 0, sl("prismarine_brick"))
    b.p(cx, top + 3, cz, DOME), b.p(cx, top + 4, cz, "polished_calcite_wall")
    b.box(cx, top + 5, cz, cx, top + 6, cz, "lightning_rod[facing=up]")


def bowed(b, x0, x1, z0, z1, y, rows=(0, 0, 0.5, 1, 1.5, 2.5, 3.5), rail=True):
    """A roof that bows out and ends flat. Each row says how far in it stands, a half being stairs."""
    for i, j in enumerate(rows):
        k = int(j)
        ring_of = sides(b, x0 + k, x1 - k, z0 + k, z1 - k)
        for s in ring_of:
            s.box(0, s.n - 1, y + i, y + i, 0, 0, st(SLATE_, "in") if j != k else SLATE)
            s.box(1, s.n - 2, y + i, y + i, -1, -1, SLATE)
    e, top = int(rows[-1]) + 1, y + len(rows) - 1
    b.box(x0 + e, top, z0 + e, x1 - e, top, z1 - e, SLATE)
    if rail:
        for s in sides(b, x0 + e, x1 - e, z0 + e, z1 - e):
            s.box(0, s.n - 1, top + 1, top + 1, 0, 0, IRON)
            for u in (0, s.n - 1):
                s.p(u, top + 1, 0, SLATE), s.p(u, top + 2, 0, "polished_calcite_wall")
    return top


def round_dormer(s, u, y, o=0, deep=3):
    """A round topped window standing out of a roof, two panes wide."""
    spots = [(i, y + 3, j) for i in (u, u + 1) for j in range(o - deep, o)]
    deck = [k for k in spots if s.at(*k) in s.b.d and s.b.d.get(s.at(k[0], y + 4, k[2]), IRON) == IRON]
    s.box(u - 1, u + 2, y, y + 3, o - deep, o, SLATE), s.box(u, u + 1, y, y + 3, o - deep, o - 1, None)
    for k in deck:  # a flat roof this low runs on over the dormer's room
        s.p(*k, SLATE)
    for i, half in ((u - 1, "right"), (u + 2, "left")):
        s.box(i, i, y, y + 2, o, o, TRIM), s.p(i, y + 3, o, st(TRIM, half))
        for j in range(o - deep, o):  # only outside the roof: a stair inside it would leave a hole
            s.at(i, y + 3, j) in s.b.d or s.p(i, y + 3, j, st(SLATE_, half))
    s.box(u, u + 1, y, y, o, o, TRIM), s.box(u, u + 1, y + 1, y + 2, o, o, GLASS)
    s.box(u, u + 1, y + 3, y + 3, o, o, STAIN), peak(s, u, y + 4, o, deep)


def peak(s, u, y, o, deep):
    """The pointed top of a dormer or a gable, two wide."""
    for i, half in ((u, "right"), (u + 1, "left")):
        s.p(i, y, o, st(TRIM, half))
        for j in range(o - deep, o):  # a stair under more roof, or in a flat one, would leave a hole
            if s.at(i, y + 1, j) in s.b.d:
                s.p(i, y, j, SLATE)
            elif s.at(i, y, j) not in s.b.d:
                s.p(i, y, j, st(SLATE_, half))


def shaped(s, u0, y, o=0, deep=3, h=4):
    """A curved gable six wide: broad shoulders h rows tall, a round head, a pale edge, a window."""
    rows = ((0, 5),) * h + ((1, 4), (1, 4), (1, 4), (2, 3))
    for i, (a, c) in enumerate(rows):
        s.box(u0 + a, u0 + c, y + i, y + i, o, o, WALL)
        s.box(u0 + a, u0 + c, y + i, y + i, o - deep, o - 1, SLATE)
        s.box(u0 + 2, u0 + 3, y + i, y + i, o - deep + 1, o - 1, None) if i <= h else None
    for a, half in ((0, "right"), (5, "left")):
        s.box(u0 + a, u0 + a, y, y + h - 1, o, o, TRIM), s.p(u0 + a, y + h, o, st(TRIM, half))
    for a, half in ((1, "right"), (4, "left")):
        s.box(u0 + a, u0 + a, y + h + 1, y + h + 1, o, o, TRIM), s.p(u0 + a, y + h + 2, o, st(TRIM, half))
    peak(s, u0 + 2, y + h + 3, o, deep)
    s.box(u0 + 2, u0 + 3, y + 1, y + h - 1, o, o, GLASS), s.box(u0 + 2, u0 + 3, y + h, y + h, o, o, STAIN)
    s.box(u0 + 1, u0 + 4, y + h + 1, y + h + 1, o + 1, o + 1, sl(TRIM)), s.box(u0 + 2, u0 + 3, y, y, o + 1, o + 1, sl(TRIM, "top"))


def pier(s, u, y0, y1, o=1):
    """A flat stone pier up a wall, on a wider foot."""
    s.box(u, u, y0 + 1, y1, o, o, QUOIN), s.p(u, y0, o, FOOT)


def portal(s, u, wide=2, o=1, cap=True):
    """A front door under a round stone arch. u is the left leaf; a wide one has two leaves."""
    a, c = u - 1, u + wide
    s.box(a, c, 1, 4, 0, o, TRIM), s.box(u, c - 1, 1, 3, 0, o, None)
    s.p(u, 3, o, st(TRIM, "left", "top")), s.p(c - 1, 3, o, st(TRIM, "right", "top"))
    if wide == 1:
        s.p(u, 3, o, None)
    s.door(u, 1), s.door(c - 1, 1, hinge="right") if wide > 1 else None
    s.box(u, c - 1, 3, 3, 0, 0, STAIN), s.box(u, c - 1, 3, 3, -1, -1, LAMP)
    s.box(a, c, 0, 0, o, o, FOOT), s.box(a, c, 5, 5, o, o, sl(TRIM)) if cap else None
    s.box(u, c - 1, 0, 0, o + 1, o + 1, st("stone_brick", "in"))


def porch(s, m):
    """A wide front door with a light on each side, under a stone porch on two columns with a rail on top."""
    s.box(m - 2, m + 2, 1, 3, 0, 0, TRIM), s.box(m - 1, m + 1, 3, 3, 0, 0, STAIN), s.box(m - 1, m + 1, 3, 3, -1, -1, LAMP)
    s.box(m - 1, m + 1, 1, 2, 0, 0, "glass"), s.door(m, 1)
    s.box(m - 2, m + 2, 0, 0, 1, 2, FOOT), s.box(m - 1, m + 1, 0, 0, 3, 3, st("stone_brick", "in"))
    for i in (m - 2, m + 2):
        s.box(i, i, 1, 3, 2, 2, "polished_calcite_wall"), s.p(i, 5, 1, IRON)
    s.box(m - 2, m + 2, 4, 4, 1, 2, TRIM), s.box(m - 2, m + 2, 5, 5, 2, 2, IRON)
    s.p(m - 1, 3, 2, BERRIES), s.p(m + 1, 3, 2, BERRIES)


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
