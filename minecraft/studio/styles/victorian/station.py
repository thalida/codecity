"""The station: two domed pavilions with a great fan window between them, and a low glass shed behind."""

from vkit import *  # noqa: F403

RIB = "polished_deepslate"


def station(middle, floors, sheds, wing=9):
    """middle is the odd width between the pavilions; sheds counts bays of five behind the front."""
    b, T, deep = B(), 4 * floors, 10
    W, tall = 2 * wing + middle, T + 4
    front, back = 0, -deep + 1
    b.box(0, -1, back, W - 1, -1, front, FOOT)
    F = shell(b, wing - 1, W - wing, back, front - 1, 0, T)[0]
    r = middle // 2 - 1
    c = wing - 1 + r + 2
    # the fan window, set back between the pavilions
    base = T - r if T - r >= 6 else 6
    for u in range(-r, r + 1):
        up = round(max(0, r * r - u * u) ** 0.5)
        for y in range(6, base + up + 1):
            edge = y == base + up or abs(u) == r or y > base + round(max(0, r * r - (abs(u) + 1) ** 2) ** 0.5)
            F.p(c - wing + 1 + u, y, 0, TRIM if edge else "polished_calcite_wall" if u % 3 == 0 else STAIN if y > base else GLASS)
    top = max(T, base + r + 2)
    F.box(0, F.n - 1, T, top, 0, 0, WALL) if top > T else None
    F.box(0, F.n - 1, top, top, 0, 0, TRIM), cornice(F, 0, F.n - 1, top - 1)
    for u in range(0, F.n, 2):
        F.p(u, top + 1, 0, "polished_calcite_wall")
    F.box(0, F.n - 1, top + 2, top + 2, 0, 0, sl(TRIM))
    # a glass canopy over the doors
    F.box(1, F.n - 2, 5, 5, 1, 3, "white_stained_glass"), F.box(1, F.n - 2, 5, 5, 4, 4, sl(RIB, "top"))
    for u in (-3, 0, 3):
        portal(F, c - wing + 1 + u, 1, 0)
    # the pavilions, square and capped with a bowed roof
    for x0 in (0, W - wing):
        S = shell(b, x0, x0 + wing - 1, back, front + 1, 0, tall, corner=QUOIN)
        for s in S:
            m = s.n // 2
            for q in range(0, tall, 4):
                s.window(m - 1, q, 3, 0, 3)
            for q in (4, tall - 4):
                s.box(0, s.n - 1, q, q, 0, 0, TRIM), band(s, 0, s.n - 1, q)
            s.box(0, s.n - 1, tall, tall, 0, 0, TRIM), cornice(s, 0, s.n - 1, tall - 1)
        bowed(b, x0, x0 + wing - 1, back, front + 1, tall + 1, (0, 0, 0, 0.5, 1.5, 2))
    # the shed
    for z in range(back - 5 * sheds, back):
        rib, end = (z - back) % 5 == 0, z == back - 5 * sheds
        for x in range(0, W):
            v = (x - W // 2) / (W / 2)
            up = 5 + round((1 - v * v) * 4)
            for y in range(0, up + 1):
                wall = x in (0, W - 1) or end
                b.p(x, y, z, (FOOT if y == 0 else RIB if rib or y == up and end else GLASS if y > 2 else WALL) if wall else (RIB if rib else "white_stained_glass") if y == up else FLOOR if y == 0 else None)
        b.p(W // 2, 10, z, IRON)
    return b


if __name__ == "__main__":
    save(station(13, 3, 3), "vh1"), save(station(17, 4, 4), "vh2")
