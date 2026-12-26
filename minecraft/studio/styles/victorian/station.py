"""The station: two domed pavilions with a great fan window between them, and a low glass shed behind."""

from vkit import *  # noqa: F403

RIB = "polished_deepslate"
WING, DEEP, FAN = 7, 9, 4


def fan(F, m, y0, base, r=FAN):
    """A round topped window with thin stone bars."""
    high = lambda u: round(max(0, r * r - u * u) ** 0.5)  # noqa: E731
    for u in range(-r, r + 1):
        for y in range(y0, base + high(u) + 1):
            edge = abs(u) == r or y > base and y >= base + min(high(u), high(abs(u) + 1) + 1)
            bar = "polished_calcite_wall" if u % 2 == 0 else STAIN if y > base else GLASS
            F.p(m + u, y, 0, TRIM if edge else bar)


def shed(b, W, z0, z1):
    """Glass on iron ribs, curving up from low walls to a flat top."""
    rise = (0, 2, 3, 4, 4)
    for z in range(z0, z1 + 1):
        rib, end = (z - z0) % 5 == 0, z == z0
        for x in range(W):
            edge = min(x, W - 1 - x)
            up = 5 + rise[min(edge, 4)]
            for y in range(up + 1):
                roof = y == up or edge and y > 5 + rise[min(edge, 4) - 1]
                if roof:
                    v = RIB if rib else WALL if W // 2 - 1 <= x <= W // 2 + 1 else "white_stained_glass"
                elif y == 0:
                    v = FOOT if edge == 0 or end else FLOOR
                elif edge == 0 or end:
                    post = rib and edge == 0 or end and edge % 4 == 0
                    v = RIB if post else WALL if y < 2 else TRIM if y == 2 else GLASS
                else:
                    v = None
                b.p(x, y, z, v)


def station(gap, floors, sheds):
    """gap is how much plain wall stands each side of the fan window."""
    b, tall = B(), 4 * floors
    T, middle = tall - 4, 2 * FAN + 3 + 2 * gap
    W, back = 2 * WING + middle, -DEEP
    b.box(0, -1, back - 5 * sheds, W - 1, -1, 1, FOOT)
    F = shell(b, WING - 1, W - WING, back, 0, 0, T)[0]
    m = F.n // 2
    fan(F, m, 6, T - FAN - 2)
    for u in range(3, gap, 4):
        for v in (u, F.n - 2 - u):
            F.window(v, 0, 3, 0, 2)
            for q in range(4, T, 4):
                F.window(v, q, 3, 0, 2)
    F.box(1, F.n - 2, T, T, 0, 0, TRIM), cornice(F, 0, F.n - 1, T - 1)
    for u in range(F.n):
        F.p(u, T + 1, 0, "polished_calcite_wall" if u % 2 else None)
    F.box(0, F.n - 1, T + 2, T + 2, 0, 0, sl(TRIM))
    for u in (-3, 0, 3):
        portal(F, m + u, 1, 0)
    F.box(1, F.n - 2, 5, 5, 1, 3, "white_stained_glass"), F.box(1, F.n - 2, 5, 5, 4, 4, sl(RIB, "top"))
    shed(b, W, back - 5 * sheds, back - 1)
    for x0 in (0, W - WING):  # the pavilions, square and capped with a bowed roof
        for s in shell(b, x0, x0 + WING - 1, back, 1, 0, tall, corner=QUOIN):
            for q in range(0, tall, 4):
                s.window(2, q, 3, 0, 3) if s.n == WING else [s.window(u, q, 3, 0, 2) for u in (2, s.n - 4)]
            for q in (4, tall - 4):
                s.box(0, s.n - 1, q, q, 0, 0, TRIM), band(s, 0, s.n - 1, q)
            s.box(0, s.n - 1, tall, tall, 0, 0, TRIM), cornice(s, 0, s.n - 1, tall - 1)
        bowed(b, x0, x0 + WING - 1, back, 1, tall + 1, (0, 0, 0, 0.5, 1.5))
    return b


if __name__ == "__main__":
    save(station(0, 4, 2), "vh1"), save(station(4, 5, 4), "vh2")
