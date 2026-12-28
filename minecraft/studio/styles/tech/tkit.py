"""What every High-tech building is drawn with: a pale steel frame standing in front of glass, and the file's color
on what is added to it. Front is +z; a Side (see vkit) draws on one wall as if you stood in front of it."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../victorian"))
from vkit import B, Side, save, sides, sl, st, td  # noqa: E402,F401

WALL = "cyan_concrete"  # the file's color
STAIN = "cyan_stained_glass_pane"  # the file's color, in glass
GLASS = "light_blue_stained_glass"
FRAME = "iron_block"
BEAM = "smooth_stone"
PANEL = "light_gray_concrete"
DARK = "gray_concrete"
FOOT = "polished_tuff"
FLOOR = "polished_andesite"
RAIL = "iron_bars"
LAMP = "sea_lantern"
CRYSTAL = "amethyst_block"


def ring(b, x0, x1, z0, z1, y, v):
    b.box(x0, y, z0, x1, y, z0, v), b.box(x0, y, z1, x1, y, z1, v)
    b.box(x0, y, z0, x0, y, z1, v), b.box(x1, y, z0, x1, y, z1, v)


def glass_box(b, x0, x1, z0, z1, a, n, edge=WALL):
    """Floors a to n behind glass, a line of color at every floor, thin bars standing on the glass."""
    for f in range(a, n):
        q = 4 * f
        b.box(x0, q, z0, x1, q, z1, FLOOR), b.box(x0, q + 1, z0, x1, q + 3, z1, GLASS)
        b.box(x0 + 1, q + 1, z0 + 1, x1 - 1, q + 3, z1 - 1, None)
        ring(b, x0, x1, z0, z1, q, edge if f else FOOT)
    b.box(x0, 4 * n, z0, x1, 4 * n, z1, BEAM)
    for q in range(4 * a, 4 * n + 1, 4):  # in every floor, so no lamp has to hang in the room
        ceiling(b, x0, x1, z0, z1, q)


def ceiling(b, x0, x1, z0, z1, q):
    """Lights set into a ceiling."""
    for x in range(x0 + 2, x1 - 1, 3):
        for z in range(z0 + 2, z1 - 1, 3):
            b.p(x, q, z, LAMP)


def bars(s, spots, y0, y1):
    for u in spots:
        for y in range(y0, y1 + 1):
            if y % 4:
                s.p(u, y, 1, RAIL)


def frame(b, w, d, step, top, a=1, n=None, rail=True):
    """Posts all round, a walkway with a rail at every floor behind them, open to the air."""
    n = n or top // 4
    for f in range(a, n + 1):
        for i in (0, 1):
            ring(b, i, w - 1 - i, i, d - 1 - i, 4 * f, sl(BEAM, "top"))
        if rail and f < n:
            ring(b, 0, w - 1, 0, d - 1, 4 * f + 1, RAIL)
    for x, z in posts(w, d, step):
        b.box(x, 0, z, x, top, z, FRAME)


def posts(w, d, step):
    return [(x, z) for x in range(0, w, step) for z in range(0, d, step) if x in (0, w - 1) or z in (0, d - 1)]


def plinth(b, x0, x1, z0, z1):
    b.box(x0, -1, z0, x1, 0, z1, FOOT)


def entrance(s, m, out):
    """Two steel doors in a steel frame under a flat plate in the file's color, lit from below. out is how far the
    plinth reaches; two steps lead down from there."""
    s.box(m - 1, m + 2, 1, 3, 0, 0, FRAME), s.box(m, m + 1, 3, 3, 0, 0, STAIN), s.box(m, m + 1, 3, 3, -1, -1, LAMP)
    s.door(m, 1, 0, "iron_door"), s.door(m + 1, 1, 0, "iron_door", "right")
    s.box(m - 1, m + 2, 1, 2, 1, out, None), s.box(m - 1, m + 2, 3, 3, 1, out + 2, WALL)
    s.box(m, m + 1, 3, 3, out + 1, out + 2, LAMP)
    for u in (m - 1, m + 2):  # steel doors open only by a button, so each leaf has one outside and one inside
        s.p(u, 2, 1, "stone_button[face=wall,facing=out]"), s.p(u, 2, -1, "stone_button[face=wall,facing=in]")
    for u in (m - 1, m + 2):
        s.box(u, u, 1, 2, out + 2, out + 2, RAIL), s.p(u, 0, out + 2, FOOT)
    s.box(m - 1, m + 2, 0, 0, out + 1, out + 1, FOOT), s.box(m, m + 1, 0, 0, out + 2, out + 2, st(FOOT, "in"))


def unit(b, x, z, y, w=3, d=3, h=2):
    """An air unit on a roof: a pale box with a grille on top and slots in its sides."""
    b.box(x, y, z, x + w - 1, y + h - 1, z + d - 1, PANEL)
    b.box(x, y + h, z, x + w - 1, y + h, z + d - 1, sl(BEAM))
    for s in sides(b, x, x + w - 1, z, z + d - 1):
        s.box(1, s.n - 2, y, y + h - 1, 0, 0, DARK), s.box(1, s.n - 2, y + h - 1, y + h - 1, 1, 1, td("iron", "out", "top", "true"))


def funnel(b, x, z, y, h, way="south"):
    """An air pipe that bends at its top and opens like a horn."""
    dz = 1 if way == "south" else -1
    b.box(x, y, z, x, y + h - 1, z, PANEL), b.p(x, y + h, z, st(PANEL, way, "bottom"))
    b.p(x, y + h, z + dz, DARK)


def duct(b, spots, bands):
    """A long pipe of the file's color on short steel legs, a band round it at each one."""
    for i, (x, y, z) in enumerate(spots):
        b.p(x, y + 1, z, FRAME if bands(x, y, z) else WALL), bands(x, y, z) and b.p(x, y, z, FRAME)


def risers(b, x, way, spots, top):
    """Air pipes in the file's color climbing the outside in front of the frame, bent over the roof edge. way is inwards."""
    for z in spots:
        b.box(x, 0, z, x, top + 2, z, WALL), b.box(x, top + 3, z, x + way, top + 3, z, WALL), b.box(x + way, top + 1, z, x + way, top + 2, z, WALL)
        for y in range(0, top + 1, 4):
            b.p(x, y, z, FRAME)


def mast(b, x, z, y, h):
    """A thin mast that stands on a core: a crystal with a light on it."""
    b.p(x, y, z, FRAME), b.box(x, y + 1, z, x, y + h, z, RAIL), b.p(x, y + 1, z, CRYSTAL), b.p(x, y + 2, z, LAMP)
