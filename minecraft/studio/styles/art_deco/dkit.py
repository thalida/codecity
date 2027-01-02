"""What every Art deco building is drawn with. Front is +z; a Side (see vkit) draws on one wall as if you
stood in front of it: u runs left to right, o is how far out of the wall."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../victorian"))
from vkit import B, Side, late, save, sides, sl, st  # noqa: E402,F401

WALL = "cyan_concrete"  # the file's color
STAIN = "cyan_stained_glass_pane"  # the file's color, in glass
GLASS = "glass_pane"
TRIM = "smooth_quartz"
TIP = "waxed_oxidized_cut_copper"
PANEL = "polished_blackstone"
FOOT = "polished_deepslate"
ROOF = "polished_andesite"
FLOOR = "birch_planks"
RAIL = "iron_bars"
LAMP = "sea_lantern"
LEAF = "azalea_leaves[persistent=true]"
GOLD = "gold_block"
CRYSTAL = "amethyst_block"
SHARD = "amethyst_cluster[facing=up]"
NEAR = ((1, 0), (-1, 0), (0, 1), (0, -1))


def rounded(w, d, r, corners="ab"):
    """Every spot of a w by d plan whose named corners are rounded by r: a, b at the front, c, d at the back."""
    out = set()
    for x in range(w):
        for z in range(d):
            left, front = x < r, z >= d - r
            name = {(True, True): "a", (False, True): "b", (True, False): "c", (False, False): "d"}[left, front]
            if (left or x >= w - r) and (front or z < r) and name in corners:
                cx, cz = r - 0.5 if left else w - r - 0.5, d - r - 0.5 if front else r - 0.5
                if (x - cx) ** 2 + (z - cz) ** 2 > (r + 0.2) ** 2:
                    continue
            out.add((x, z))
    return out


def rim(plan):
    return {(x, z) for x, z in plan if any((x + i, z + j) not in plan for i, j in NEAR)}


def around(plan):
    """The spots just outside a plan, its corners too."""
    return {(x + i, z + j) for x, z in plan for i in (-1, 0, 1) for j in (-1, 0, 1)} - plan


def put(b, spots, y0, y1, v):
    for x, z in spots:
        for y in range(y0, y1 + 1):
            b.p(x, y, z, v)


def hollow(b, plan, y0, y1, wall=WALL):
    """Walls round a plan with a floor every four rows, lights set flat into it, and a stone foot under it all."""
    edge = rim(plan)
    put(b, plan - edge, y0, y1, None), put(b, edge, y0, y1, wall)
    for q in range(y0 - y0 % 4, y1 + 1, 4):
        put(b, plan - edge, q, q, FLOOR)
        put(b, {(x, z) for x, z in plan - edge if x % 4 == 0 and z % 5 == 3} if q else (), q, q, LAMP)
    if y0 == 0:
        put(b, plan, -1, -1, FOOT), put(b, edge, 0, 0, FOOT)


def deck(b, plan, y, edge=TIP):
    """A flat roof behind a low wall with a thin edge on it."""
    put(b, plan, y, y, ROOF), put(b, rim(plan), y, y, TRIM)
    put(b, rim(plan), y + 1, y + 1, WALL), put(b, rim(plan), y + 2, y + 2, sl(edge))


def strip(s, u, y0, y1, o=0, panel=lambda q: PANEL):
    """One tall line of glass from floor to floor, a dark panel at each floor, the top row stained and lit."""
    for y in range(y0, y1 + 1):
        if y % 4 == 0:
            s.p(u, y, o, panel(y))
        else:
            s.p(u, y, o, STAIN if y % 4 == 3 or y == y1 else GLASS)
            s.p(u, y, o - 1, LAMP if y % 4 == 3 or y == y1 else None)


def ribbed(s, u, T):
    """Three tall ribs with lines of glass from floor to floor between them, the middle one standing highest."""
    s.box(u, u + 4, T, T + 2, 0, 0, TRIM), s.box(u, u + 4, T + 3, T + 3, 0, 0, sl(TIP))
    for i in (1, 3):
        strip(s, u + i, 1, T - 1), s.box(u + i, u + i, 0, T, 1, 1, None)
    for i in (0, 2, 4):
        top = T + 4 if i == 2 else T + 2
        s.p(u + i, 0, 1, FOOT), s.box(u + i, u + i, 1, top, 1, 1, TRIM), s.p(u + i, top + 1, 1, GOLD if i == 2 else sl(TIP))
    s.box(u + 2, u + 2, T + 3, T + 4, 0, 0, TRIM), s.p(u + 2, T + 5, 0, GOLD)


def window(s, u, q, w=3, h=3, o=0):
    s.box(u, u + w - 1, q + 4 - h, q + 2, o, o, GLASS)
    s.box(u, u + w - 1, q + 3, q + 3, o, o, STAIN), s.box(u, u + w - 1, q + 3, q + 3, o - 1, o - 1, LAMP)


def brow(s, u, q, w=3):
    """A thin ledge over a window, a block wider each side."""
    s.box(u - 1, u + w, q + 4, q + 4, 1, 1, sl(TRIM, "top"))


def lamps(s, spots, y, o):
    """Lanterns hung under a canopy."""
    for u in spots:
        s.p(u, y, o, "lantern[hanging=true]")


def tub(s, u, o):
    """A clipped ball in a pale tub, beside a door."""
    s.p(u, 0, o, TRIM), s.p(u, 1, o, LEAF)


def piers(s, spots, y1):
    """Slim uprights between the windows, copper on their tops, so each window sits in a frame."""
    for u in spots:
        s.box(u, u, 1, y1, 1, 1, WALL), s.p(u, 0, 1, FOOT), s.p(u, y1 + 1, 1, sl(TIP))


def entrance(s, m, o=0, wide=3, row=False):
    """A door with glass each side in a pale frame, or a row of three doors on a big building, under a lit canopy
    with a copper edge, up two steps."""
    s.box(m - 2, m + 2, 1, 4, o, o, TRIM), s.box(m - 1, m + 1, 1, 2, o, o, "glass")
    s.box(m - 1, m + 1, 3, 3, o, o, STAIN), s.box(m - 1, m + 1, 3, 3, o - 1, o - 1, LAMP)
    s.box(m - 1, m + 1, 1, 2, o - 1, o - 1, None)
    for u in (m - 1, m, m + 1) if row else (m,):
        s.door(u, 1, o)
    s.box(m - 2, m + 2, 0, 0, o + 1, o + 1, FOOT), s.box(m - 1, m + 1, 0, 0, o + 2, o + 2, st(FOOT, "in"))
    s.box(m - wide, m + wide, 4, 4, o + 1, o + 1, TRIM)
    s.box(m - wide + 1, m + wide - 1, 4, 4, o + 2, o + 2, TRIM)
    s.box(m - wide, m + wide, 5, 5, o + 1, o + 1, sl(TIP)), s.box(m - wide + 1, m + wide - 1, 5, 5, o + 2, o + 2, sl(TIP))
    s.p(m, 4, o + 2, GOLD), lamps(s, (m - 2, m + 2), 3, o + 2)
    for u in (m - 3, m + 3):
        tub(s, u, o + 2)


def roof_house(b, x0, x1, z0, z1, y, h=3, steps=1, rise=1):
    """A small round-ended room on a flat roof with a band and a line of glass, its top climbing in steps."""
    plan = {(x + x0, z + z0) for x, z in rounded(x1 - x0 + 1, z1 - z0 + 1, 2, "abcd")}
    hollow(b, plan, y, y + h, WALL), put(b, plan, y, y, ROOF)
    put(b, rim(plan), y + h, y + h, TRIM), put(b, plan - rim(plan), y + h, y + h, ROOF)
    put(b, plan, y + h + 1, y + h + 1, sl(TIP))
    for i in range(1, steps + 1):
        top = {(x + x0 + 2 * i, z + z0 + 2 * i) for x, z in rounded(x1 - x0 + 1 - 4 * i, z1 - z0 + 1 - 4 * i, 1, "abcd")}
        y1 = y + h + (rise + 1) * (i - 1) + 1
        put(b, top, y1, y1 + rise - 1, WALL), put(b, top, y1 + rise, y1 + rise, TRIM), put(b, top, y1 + rise + 1, y1 + rise + 1, sl(TIP))
    for s in sides(b, x0, x1, z0, z1):
        for u in range(2, s.n - 2):
            s.p(u, y + h - 1, 0, GLASS)
    if steps == 1:  # a jewel on its top, the old town's wild crystal set in gold
        cx, cz, y1 = (x0 + x1) // 2, (z0 + z1) // 2, y + h + rise + 2
        b.p(cx, y1, cz, GOLD), b.p(cx, y1 + 1, cz, CRYSTAL), b.p(cx, y1 + 2, cz, SHARD)


def tidy(b):
    """Takes out the lamps you could see from the side, where glass meets round a corner."""
    glass = lambda k: "glass" in b.d.get(k, "")  # noqa: E731
    for (x, y, z), v in list(b.d.items()):
        if v == LAMP and sum(glass((x + i, y, z + j)) for i, j in NEAR) > 1:
            del b.d[x, y, z]
    return b
