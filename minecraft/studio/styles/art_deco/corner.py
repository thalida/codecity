"""The corner house: long bands and ribbons of glass that run round one curved corner, and a tall fin by the door."""

from dkit import *  # noqa: F403

# Wall only at the ends and behind the fin and the towers, so the glass reads as one band.
SOLID = {"south": {*range(15, 22), 26}, "west": {0, 1}, "east": {0, 1, *range(4, 10), 19, 20}, "north": {0, 1, *range(6, 13), 25, 26}}


def stair_window(s, u, T):
    """Over the door the stair shows: a tall window two wide between two ribs, from the canopy to the roof."""
    for i in (1, 2):
        strip(s, u + i, 6, T - 1), s.box(u + i, u + i, 6, T, 1, 1, None)
    for i in (0, 3):
        s.box(u + i, u + i, 5, T + 1, 1, 1, TRIM), s.p(u + i, T + 2, 1, sl(TIP))


def corner(floors):
    b, T, W, D = B(), 4 * floors, 27, 21
    plan = rounded(W, D, 7, "a")
    hollow(b, plan, 0, T)
    S = sides(b, 0, W - 1, 0, D - 1)
    solid = SOLID if floors == 1 else SOLID | {"west": {*range(6)}}  # a long left side gets a tower too
    curve = {(x, z) for x, z in rim(plan) if x < 7 and z >= D - 7}
    for q in range(0, T, 4):
        put(b, rim(plan), q, q, TRIM if q else FOOT)
        put(b, around(plan), q, q, sl(TRIM, "top")) if q else None
        for s in S:
            for u in range(s.n):
                x, _, z = s.at(u, 0, 0)
                if (x, z) in plan and (x, z) not in curve and u not in solid[s.way]:
                    window(s, u, q, 1, 2)
                    if s.way != "south" or q or u < 14:  # a second thin line, clear of the tub by the door
                        s.p(u, q + 1, 1, sl(TRIM, "top"))
        put(b, curve, q + 2, q + 3, "glass")
    put(b, around(plan), T, T, sl(TRIM, "top")), deck(b, plan, T)
    roof_house(b, 3, 17, 3, 15, T)
    F = S[0]
    ribbed(S[1], 7, T), ribbed(S[2], 5, T)
    if floors > 1:
        ribbed(S[3], 1, T), stair_window(F, 15, T)
    for o, top in ((2, T + 3), (1, T + 5), (0, T + 7), (-1, T + 7), (-2, T + 5)):
        F.box(19, 20, 1 if o > 0 else T if o < 0 else 1, top, o, o, TRIM), F.box(19, 20, top + 1, top + 1, o, o, sl(TIP))
    F.box(19, 20, 0, 0, 1, 2, FOOT)
    for y in (T - 1, T + 1, T + 3)[floors == 1:]:  # bands right round the top of the fin, clear of the canopy
        F.box(18, 18, y, y, 1, 3, sl(TIP)), F.box(21, 21, y, y, 1, 3, sl(TIP)), F.box(19, 20, y, y, 3, 3, sl(TIP))
    F.box(15, 18, 1, 3, 0, 0, TRIM), F.door(16, 1), F.door(17, 1, hinge="right")
    F.box(16, 17, 3, 3, 0, 0, STAIN), F.box(16, 17, 3, 3, -1, -1, LAMP)
    F.box(15, 18, 4, 4, 1, 2, TRIM), F.box(15, 18, 4, 4, 3, 3, TRIM)
    F.box(15, 18, 5, 5, 2, 2, sl(TIP)), F.box(15, 18, 5, 5, 3, 3, sl(TIP))
    F.box(15, 18, 0, 0, 1, 1, FOOT), F.box(15, 18, 0, 0, 2, 2, st(FOOT, "in"))
    lamps(F, (15, 18), 3, 3), tub(F, 14, 2)
    return b
