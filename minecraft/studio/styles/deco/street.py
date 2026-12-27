"""The Art deco streets: cream stone with black chevrons, stepped pylons, and tall square lamps."""

from streets import LAMPS, Road, bulbs, doorway as door, mossy, overgrown, paved, pieces, plot, seat, square, thing

CREAM = ("smooth_sandstone", "road")
BLACK = ("polished_blackstone", "road line")
KERB = ("cut_sandstone", "road edge")
CURB = ("polished_blackstone_slab[type=bottom]", "curb")
FOOT = ("polished_blackstone", "lamp foot")
POST = ("polished_blackstone_wall", "lamp post")
GLOW = ("ochre_froglight", "street lamp")
CAP = ("smooth_quartz_slab[type=bottom]", "gate")
PYLON = ("smooth_quartz", "gate")
FIN = ("waxed_oxidized_cut_copper", "gate trim")
# What the gates are drawn with.
KEY = {"K": FOOT, "P": PYLON, "F": FIN, "G": GLOW, "c": CAP}


def lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *POST)
    r.put(x, 4, z, *GLOW)
    r.put(x, 5, z, *CAP)


def chevrons(entrance):
    """Black arrows pointing along the road. The row right behind the entrance repeats alone, so it
    has none."""

    def ground(off, near):
        if off == 0:
            return KERB
        if near <= entrance:
            return BLACK if near == 0 or off == 1 else CREAM
        return BLACK if off == 1 or (near - entrance + off) % 4 == 0 else CREAM

    return ground


def lane():
    r = paved(5, LAMPS, 1, lambda off, near: BLACK if near == 0 else KERB if off == 0 else CREAM, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *GLOW)
        r.put(x, 3, z, *CAP)
    r.front(r.deep - 1, [
        "  F  ",
        "PPGPP",
        "P   P",
        "P   P",
        "K   K",
    ], KEY)
    r.cover()
    return r


def street():
    r = paved(7, LAMPS, 3, chevrons(3), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 6, 13)
    r.front(r.deep - 1, [
        "   F   ",
        "  PFP  ",
        "PPPFPPP",
        "PG   GP",
        "P     P",
        "P     P",
        "K     K",
    ], KEY)
    r.cover()
    return r


def main_street():
    r = paved(9, LAMPS, 3, chevrons(3), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 8, 13)
    r.front(r.deep - 1, [
        "    F    ",
        "   PFP   ",
        "  PPFPP  ",
        "PPPFFFPPP",
        "FPG   GPF",
        "FP     PF",
        "FP     PF",
        "FP     PF",
        "KK     KK",
    ], KEY)
    r.cover()
    return r


def high_street():
    """Copper rays spread over the way in, like a rising sun."""
    r = paved(11, LAMPS, 4, chevrons(4), KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 10, 13)
    for z in (r.deep - 1, r.deep - 2):
        r.front(z, [
            "     F     ",
            "    PFP    ",
            "   PPFPP   ",
            " PFPPFPPFP ",
            "PPPFPFPFPPP",
            "PPPPFFFPPPP",
            "FPG     GPF",
            "FP       PF",
            "FP       PF",
            "FP       PF",
            "KK       KK",
        ], KEY)
    r.cover()
    return r


def avenue():
    def ground(off, near):
        return BLACK if off == 5 and near > 5 else CREAM if off >= 6 else chevrons(5)(off, near)

    r = paved(15, LAMPS, 5, ground, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 14, 13)
    for z in (5, 6, 7, 8, 9):  # a clipped hedge in a low stone box, with room to walk on either side
        for x in (6, 7, 8):
            if z in (5, 9) or x != 7:
                r.put(x, 1, z, *CAP)
            else:
                r.put(x, 0, z, "grass_block")
                r.put(x, 1, z, "azalea_leaves[persistent=true]", "flower bed")
    for z in (r.deep - 1, r.deep - 2, r.deep - 3):
        inner = z == r.deep - 2
        r.front(z, [
            "       F       ",
            "      PFP      ",
            " G   PPFPP   G ",
            "PFP PPFFFPP PFP",
            "PFPPPFPFPFPPPFP",
            "PFPPFPPFPPFPPFP",
            "PFPPPPPPPPPPPFP",
            "PFPG       GPFP",
            *["PFP         PFP"] * 5,
            "KKK         KKK",
        ] if not inner else [
            "       P       ",
            "      PPP      ",
            " P   PPPPP   P ",
            "PPP PPPPPPP PPP",
            "PPPPPPPPPPPPPPP",
            "PPPPPPPPPPPPPPP",
            "PPPPPPPPPPPPPPP",
            *["PPP         PPP"] * 6,
            "KKK         KKK",
        ], KEY)
    r.cover()
    return r


def crossing():
    """A star in black on cream."""
    return square(lambda a, b: BLACK if a == b or a + b == 5 else CREAM, BLACK, CURB)


def doorway():
    return door(("smooth_sandstone", "door path"), BLACK, ("polished_blackstone", "lamp foot"), ("ochre_froglight", "door lamp"))


STONE = ("smooth_quartz", "gate")
BRASS = ("waxed_cut_copper", "brass")
HEDGE = ("azalea_leaves[persistent=true]", "flower bed")


def bench():
    return thing(4, 1, seat(("smooth_quartz", "gate"), FOOT), 3)


def planter():
    """A stepped box with a clipped hedge."""
    return thing(3, 1, {(0, 1, 0): FOOT, (1, 1, 0): STONE, (2, 1, 0): FOOT, (0, 2, 0): CAP, (1, 2, 0): HEDGE, (2, 2, 0): CAP}, 3)


def urns():
    """Two clipped bushes on black feet."""
    return thing(3, 1, {(x, y, 0): FOOT if y == 1 else HEDGE for x in (0, 2) for y in (1, 2, 3)}, 2)


def luggage():
    """Leather trunks with brass at the corners, waiting for a car."""
    leather, dark = ("brown_shulker_box[facing=south]", "luggage"), ("black_shulker_box[facing=south]", "luggage")
    return thing(3, 1, {(0, 1, 0): leather, (1, 1, 0): dark, (1, 2, 0): leather, (2, 1, 0): BRASS}, 2)


def pots():
    """Two tall jars either side of a clipped bush."""
    jar = ("decorated_pot[facing=south]", "jar")
    return thing(3, 1, {(0, 1, 0): jar, (2, 1, 0): jar, (1, 1, 0): FOOT, (1, 2, 0): HEDGE}, 2)


def telephone():
    """A telephone box: brass and glass with a lit top."""
    glass = ("yellow_stained_glass", "box glass")
    return thing(1, 1, {(0, 1, 0): FOOT, (0, 2, 0): glass, (0, 3, 0): glass, (0, 4, 0): GLOW, (0, 5, 0): CAP}, 2)


def barrier():
    """Brass posts with a chain between them, as in front of a theater."""
    chain = {(x, 2, 0): ("iron_chain[axis=x]", "wood") for x in (1, 2)}
    return thing(4, 1, {**{(x, y, 0): BRASS for x in (0, 3) for y in (1, 2)}, **chain}, 2)


def clock():
    """A small lit pylon, like the ones at the way into a street."""
    return thing(3, 1, {(0, 1, 0): FOOT, (2, 1, 0): FOOT, (1, 1, 0): FOOT, (1, 2, 0): FIN, (1, 3, 0): GLOW, (1, 4, 0): CAP}, 1)


def kiosk():
    """A rounded kiosk with a lit band under its roof."""
    corners = {(x, y, 0): PYLON for x in (0, 4) for y in (1, 2, 3)}
    back = {(x, y, 0): PYLON for x in (1, 2, 3) for y in (1, 2, 3)}
    counter = {(x, 1, 1): FOOT for x in range(5)} | {(x, 1, 2): FOOT for x in (1, 2, 3)}
    posts = {(x, y, 1): FIN for x in (0, 4) for y in (2, 3)}
    band = {(x, 4, z): GLOW if z == 2 else PYLON for x in range(5) for z in range(3) if z < 2 or 0 < x < 4}
    top = {(x, 5, z): CAP for x in (1, 2, 3) for z in (0, 1)}
    return thing(5, 3, {**back, **corners, **counter, **posts, **band, **top}, 2)


THINGS = pieces(bench, planter, urns, luggage, pots, telephone, barrier, clock, kiosk)


PIECES = THINGS | pieces(lane, street, main_street, high_street, avenue, crossing, doorway, plot)
CREAMS = [("smooth_sandstone", 60), ("sandstone", 40)], [("smooth_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]
ROWS = {
    "road": mossy(["smooth_sandstone"], *CREAMS),
    "road line": {50: [("polished_blackstone", 70), ("polished_blackstone_bricks", 30)], 100: [("polished_blackstone", 25), ("polished_blackstone_bricks", 35), ("blackstone", 40)]},
    "road edge": {"patch": 1, 0: ["cut_sandstone"], 50: [("cut_sandstone", 60), ("sandstone", 40)], 100: [("cut_sandstone", 20), ("sandstone", 40), ("end_stone_bricks", 40)]},
    "lamp foot": {100: [("polished_blackstone", 50), ("polished_blackstone_bricks", 50)]},
    "lamp post": {},
    "street lamp": bulbs("ochre_froglight"),
    "flower bed": {50: [("azalea_leaves", 70), ("spruce_leaves", 30)], 100: [("spruce_leaves", 50), ("mangrove_roots", 50)]},
    "door path": {"patch": 1, 50: CREAMS[0], 100: CREAMS[1]},
    "door lamp": bulbs("ochre_froglight"),
    "curb": {
        "patch": 2,
        50: [("polished_blackstone_slab", 70), ("polished_blackstone_brick_slab", 30)],
        100: [("polished_blackstone_slab", 25), ("polished_blackstone_brick_slab", 30), ("blackstone_slab", 30), ("air", 15)],
    },
    "luggage": {},
    "jar": {100: [("decorated_pot", 50), ("air", 50)]},
    "box glass": {100: [("yellow_stained_glass", 50), ("air", 50)]},
    "brass": {50: [("waxed_cut_copper", 40), ("waxed_exposed_cut_copper", 60)], 100: [("waxed_exposed_cut_copper", 40), ("waxed_weathered_cut_copper", 60)]},
    "wood": {},
    **overgrown(0.8),
}
LABELS = [*ROWS, "gate", "gate trim"]


def rows(blocks):
    """The gates have the same stone and metal as the buildings."""
    return {**ROWS, "gate": blocks["trim"], "gate trim": blocks["metal"]}
