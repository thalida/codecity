"""The corner block: shop windows below, a bowed roof with round dormers, a domed round corner."""

from vkit import *  # noqa: F403


def entrance(s, u):
    """Two doors under a stone porch four wide, standing out from the shops: columns, lanterns, a rail on top."""
    s.box(u, u + 3, 1, 3, 0, 1, None), s.box(u, u + 3, 0, 0, 0, 3, FOOT), s.box(u, u + 3, 0, 0, 4, 4, st("stone_brick", "in"))
    for i in (u, u + 3):
        s.box(i, i, 1, 3, 0, 1, TRIM), s.box(i, i, 1, 3, 3, 3, "polished_calcite_wall"), s.p(i, 3, 2, "lantern[hanging=true]")
        s.box(i, i, 5, 5, 2, 3, IRON)
    s.door(u + 1, 1), s.door(u + 2, 1, hinge="right")
    s.box(u + 1, u + 2, 3, 3, 0, 0, STAIN), s.box(u + 1, u + 2, 3, 3, -1, -1, LAMP)
    s.box(u, u + 3, 4, 4, 1, 3, TRIM), s.box(u, u + 3, 5, 5, 3, 3, IRON)


def block(across, back, floors):
    """across and back count bays of six."""
    b, T = B(), 4 * floors
    W, Z = 6 * across + 1, 6 * back
    b.box(0, -1, 0, W - 1, -1, Z, FOOT)
    S = shell(b, 0, W - 1, 0, Z, 0, T, corner=QUOIN)
    S[0].turns[1] = S[2].turns[0] = False  # the tower stands on this corner
    for s in S:
        shop = s.way in ("south", "east")
        for u in range(1, s.n - 5, 6):
            for q in range(0, T, 4):
                if q == 0 and shop:
                    s.window(u + 1, q, 3, 0, 4)
                elif q in (0, 4, T - 4):
                    s.pair(u + 1, q)
                else:  # narrow, so plain wall runs up between the windows and the floors don't read as stripes
                    s.framed(u + 2, q, 2, q % 12 > 0)
                    by_tower = (s.way, u) in (("south", s.n - 6), ("east", 1))
                    balcony(s, u + 1, u + 4, q) if q % 12 == 0 and not by_tower else None
        for u in range(0, s.n, 6):
            pier(s, u, 0, 3) if shop else None
        s.box(0, s.n - 1, 4, 4, 0, 0, TRIM), cornice(s, 0, s.n - 1, 3) if shop else band(s, 0, s.n - 1, 4)
        if T > 16:
            s.box(0, s.n - 1, T - 4, T - 4, 0, 0, TRIM), band(s, 0, s.n - 1, T - 4)
        s.box(0, s.n - 1, T, T, 0, 0, TRIM), cornice(s, 0, s.n - 1, T - 1)
    bowed(b, 0, W - 1, 0, Z, T + 1)
    for s in S:
        for u in range(1, s.n - 5, 6):
            if (s.way, u) not in (("south", s.n - 6), ("south", s.n - 12), ("east", 1), ("east", 7)):  # clear of the tower
                round_dormer(s, u + 2, T + 1, 0, 4)
    r, cx, cz = 5, W - 4, Z - 3
    drum(b, cx, cz, r, 0, T + 6)
    for x, z, rim in disc(r):  # the dark base runs on round the tower, up to where it meets both fronts
        rim and (cx + x >= W - 1 or cz + z >= Z) and b.p(cx + x, 0, cz + z, FOOT)
    b.box(cx - r + 1, 1, cz - r + 1, W - 2, T - 1, Z - 1, None)
    for q in range(4, T, 4):
        b.box(cx - r + 1, q, cz - r + 1, W - 2, q, Z - 1, FLOOR)
    outside = [(x, z) for x, z, rim in disc(r) if rim and (cx + x > W - 1 or cz + z > Z)]
    for x, z in outside:
        for q in range(0, T + 4, 4):
            tall = q == T
            if (x, z) in ((r, 0), (0, r)) or x > 0 and z > 0 and abs(x - z) <= 1 or tall and r in (x, z):
                b.box(cx + x, q + 1, cz + z, cx + x, q + 3, cz + z, "glass")
            elif {x, z} == {r - 1, r - 3}:
                b.box(cx + x, q + 1, cz + z, cx + x, q + 3, cz + z, QUOIN)
            elif q < T and 1 in (abs(x), abs(z)):  # a post on each side of a narrow window
                b.box(cx + x, q + 1, cz + z, cx + x, q + 3, cz + z, TRIM)
            if q in (4, T - 4, T) or q and q % 8 == 0:
                b.p(cx + x, q, cz + z, TRIM)
    roof = {k: v for k, v in b.d.items() if k[1] == T + 6 and (k[0] - cx) ** 2 + (k[2] - cz) ** 2 > (r + 0.35) ** 2}
    drum(b, cx, cz, r, T + 5, T + 5, TRIM), drum(b, cx, cz, r + 1, T + 6, T + 6, TRIM, TRIM)
    b.d.update(roof)  # the ledge stops where the main roof begins
    for x, z, _ in disc(r + 1):  # and none of it shows through the slates
        for q in (T + 5, T + 6):
            at = (cx + x, q, cz + z)
            if cx + x < W - 1 and cz + z < Z and b.d.get(at) == TRIM:
                b.p(*at, SLATE)
    crowned(b, cx, cz, r, T + 7)
    for h, v in ((0, FOOT), *((h, "polished_calcite_wall") for h in range(1, T + 4))):  # a slim shaft up the tower's corner
        b.p(cx + r - 1, h, cz + r - 1, TRIM if h and h % 4 == 0 else v)
    entrance(S[0], 7)
    for x in (3, W - 12):
        chimney(b, x, 2, T + 1, T + 13, 2, 3)
    return b


if __name__ == "__main__":
    save(block(4, 3, 6), "vb1"), save(block(6, 5, 14), "vb2")
