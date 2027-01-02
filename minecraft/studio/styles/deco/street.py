"""The Art deco streets: plain cream stone between black curbs, stepped pylons, and tall square lamps."""

from math import atan2, pi

from streets import bulbs, city_gates, court, dead_end, doorway as door, drops, empty_plot, falls, gem_floor, gem_rows, hanging, LAMPS, low_gate, mossy, overgrown, paved, pieces, plot, ring, sector, square, stepped, tall_gate, thing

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
EDGE = ("waxed_oxidized_cut_copper_slab[type=bottom]", "gate trim")
GOLD = ("gold_block", "gold")
GEM = ("cyan_stained_glass", "gem glass")
CLEAR = ("glass", "lantern glass")
CRYSTAL = ("amethyst_block", "crystal")
SHARD = ("amethyst_cluster[facing=up]", "crystal tip")
LINK = ("iron_chain[axis=y]", "wood")
HANGS = ("lantern[hanging=true]", "gate lamp")
# What the gates are drawn with.
KEY = {"K": FOOT, "P": PYLON, "F": FIN, "e": EDGE, "G": GLOW, "c": CAP, "Y": GOLD, "A": GEM, "W": CLEAR, "C": CRYSTAL, "t": SHARD}


def lamp(r, x, z):
    r.put(x, 1, z, *FOOT)
    for y in (2, 3):
        r.put(x, y, z, *POST)
    r.put(x, 4, z, *GLOW)
    r.put(x, 5, z, *CAP)


def plain(off, near):
    """Pale stone, which its black curbs edge on both sides, and one black line across where it starts."""
    return KERB if off == 0 else BLACK if near == 0 else CREAM


def lane():
    """Two stepped posts under a thin canopy, with a drop of sea-green glass in it."""
    r = paved(5, LAMPS, 3, lambda off, near: BLACK if near == 0 else KERB if off == 0 else CREAM, KERB, CURB)
    for x, z in ((0, 5), (4, 13)):
        r.put(x, 1, z, *FOOT)
        r.put(x, 2, z, *GLOW)
        r.put(x, 3, z, *CAP)
    m = r.deep - 2
    r.faces(m, 0, [
        "  Y  ",
        " PAP ",
        "PPAPP",
        "PYYYP",
        "P   P",
        "P   P",
        "P   P",
        "P   P",
        "K   K",
    ], KEY)
    r.faces(m, 1, [
        "eeeee",
        *["F   F"] * 4,
        "K   K",
    ], KEY)
    drops(r, m, LINK, HANGS, (2, 5, 1))
    r.cover()
    return r


def street():
    """A doorway inside a doorway: gold, then green copper, then pale stone, each a step lower."""
    r = paved(7, LAMPS, 5, plain, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 6, 13)
    m = r.deep - 3
    r.faces(m, 0, [
        "   Y   ",
        "   P   ",
        "  PAP  ",
        "  PAP  ",
        " PPAPP ",
        "PPYAYPP",
        "PPYYYPP",
        *["PY   YP"] * 5,
        "KK   KK",
    ], KEY)
    r.faces(m, 1, [
        "   F   ",
        "  F F  ",
        " FF FF ",
        "FF   FF",
        "F     F",
        "F     F",
        "F     F",
        "F     F",
        "K     K",
    ], KEY)
    r.faces(m, 2, [
        "c     c",
        "P     P",
        "P     P",
        "P     P",
        "K     K",
    ], KEY)
    drops(r, m, LINK, HANGS, (3, 6, 1))
    r.cover()
    r.up = [(3, 3)]
    return r


def low_lane():
    """The lane's posts and its glass, just over your head."""
    return low_gate(lane(), [" PAP ", "PYGYP", "P   P", "P   P", "K   K"], KEY, ["eeeee", "F   F", "F   F", "K   K"])


def low_street():
    """The street's doorway without its long legs."""
    return low_gate(
        street(), ["   Y   ", "  PAP  ", " PPAPP ", "PPYGYPP", "PY   YP", "PY   YP", "KK   KK"], KEY,
        [" FF FF ", "FF   FF", "F     F", "F     F", "K     K"])


def main_street():
    """A sunrise over the road: gold rays with sea-green glass between them, in a stepped frame."""
    r = paved(9, LAMPS, 5, plain, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 8, 13)
    m = r.deep - 3
    r.faces(m, 0, [
        "    Y    ",
        "    Y    ",
        "  PPYPP  ",
        " PAAYAAP ",
        "PYAAYAAYP",
        "PAYAYAYAP",
        "PAAYYYAAP",
        "PYYYGYYYP",
        *["PP     PP"] * 5,
        "KK     KK",
    ], KEY)
    r.faces(m, 1, [
        "   FFF   ",
        "  F   F  ",
        " F     F ",
        *["F       F"] * 9,
        "K       K",
    ], KEY)
    r.faces(m, 2, [
        "c       c",
        *["P       P"] * 6,
        "K       K",
    ], KEY)
    r.cover()
    r.up = [(3, 5)]
    return r


def low_main_street():
    """The sunrise's stepped frame, low, with a light where its sun was."""
    return tall_gate(
        main_street(), KEY, ["    Y    ", "   PAP   ", " PPPAPPP ", "PPYYGYYPP"], "PY     YP", "KK     KK", 5,
        (["  FF FF  ", "FF     FF"], "F       F", "K       K"), 2)


def low_high_street():
    """The same steps, one wider."""
    return tall_gate(
        high_street(), KEY, ["     Y     ", "    PAP    ", "  PPPAPPP  ", "PPPYYGYYPPP"], "PY       YP", "KK       KK", 7,
        (["  FFF FFF  ", "FF       FF"], "F         F", "K         K"), 2)


def low_avenue():
    """The same steps between two ribbed posts."""
    return tall_gate(
        avenue(), KEY, ["       Y       ", "     PPAPP     ", "  PPPPAAAPPPP  ", "PPPPYYYGYYYPPPP"], "PPY         YPP",
        "KKK         KKK", 9,
        (["  FFFF   FFFF  ", "FFF         FFF"], "F F         F F", "K K         K K"), 2)

def rings(r, m, middle, up, layers):
    """Round arches one behind another, each a block smaller than the one before it."""
    for out, radius, block in layers:
        for z in {m - out, m + out}:
            for x in range(-radius, radius + 1):
                for y in range(radius + 1):
                    if radius - 0.6 < (x * x + y * y) ** 0.5 <= radius + 0.4:
                        r.put(middle + x, up + y, z, *block(x, y))
            for x in (middle - radius, middle + radius):
                for y in range(1, up):
                    r.put(x, y, z, *(FOOT if y == 1 else block(x - middle, 0)))


def high_street():
    """Three round arches one behind another, the innermost of light, under three ribs with a crystal."""
    r = paved(11, LAMPS, 6, plain, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 10, 13)
    m = r.deep - 3
    rings(r, m, 5, 7, [
        (2, 5, lambda x, y: PYLON),
        (1, 4, lambda x, y: FIN),
        (1, 5, lambda x, y: PYLON),
        (0, 5, lambda x, y: PYLON),
        (0, 4, lambda x, y: FIN),
        (0, 3, lambda x, y: GLOW if y and (x + y) % 2 == 0 else GOLD),
    ])
    r.faces(m, 0, [
        "     t     ",
        "     C     ",
        "    YAY    ",
        "   PYAYP   ",
        "   PPAPP   ",
        *["           "] * 12,
    ], KEY)
    r.faces(m, 1, [
        "    e e    ",
        "    P P    ",
        "  e P P e  ",
        "  P P P P  ",
        "  P     P  ",
        *["           "] * 11,
    ], KEY)
    r.cover()
    r.up = [(3, 6)]
    return r


def sunburst(x, z):
    """Gold rays in black stone."""
    n = ring(x, z)
    return None if n > 3 else CREAM if n == 3 else GOLD if x == 0 or z == 0 or abs(x) == abs(z) else BLACK


def avenue():
    """Two ribbed towers with a sunrise between them, a lit canopy over the road, and a crystal under glass on top."""
    r = paved(15, LAMPS, 7, plain, KERB, CURB)
    lamp(r, 0, 5)
    lamp(r, 14, 13)
    r.inlay(7, 3, sunburst)
    m = r.deep - 4
    r.faces(m, 0, [
        "       Y       ",
        "       Y       ",
        "      WCW      ",
        "      WCW      ",
        "     PYYYP     ",
        " FF  PPAPP  FF ",
        " PP PPAAAPP PP ",
        "FPPFPAAYAAPFPPF",
        "PPPPYAAYAAYPPPP",
        "PPPPAYAYAYAPPPP",
        "PPPPAAYYYAAPPPP",
        "PPPPYYYGYYYPPPP",
        *["PPPP       PPPP"] * 7,
        "KKKK       KKKK",
    ], KEY)
    r.faces(m, 1, [
        "       W       ",
        "       W       ",
        "      YYY      ",
        " FF  P   P  FF ",
        " PP PP   PP PP ",
        "FPPFP     PFPPF",
        *["PPPF       FPPP"] * 4,
        *["PPPP       PPPP"] * 7,
        "KKKK       KKKK",
    ], KEY)
    strip = ["PAPA       APAP" if (y - 1) % 4 else "PKPK       KPKP" for y in range(13, 1, -1)]
    r.faces(m, 2, ["  F         F  ", "e P         P e", *strip, "KKKK       KKKK"], KEY)
    r.faces(m, 3, [
        "   eeeeeeeee   ",
        "   PPPPPPPPP   ",
        *["               "] * 7,
    ], KEY)
    for z in {m - 3, m + 3}:
        for x in (4, 7, 10):
            r.put(x, 7, z, *HANGS)
    r.cover()
    r.up = [(3, 4), (6, 6)]
    return r


def crossing():
    """Plain cream with gold in its middle."""
    return square(lambda a, b: GOLD if a == b == 4 else CREAM, BLACK, CURB)


def doorway():
    return door(("smooth_sandstone", "door path"), BLACK, ("polished_blackstone", "lamp foot"), ("ochre_froglight", "door lamp"))


HEDGE = ("azalea_leaves[persistent=true]", "flower bed")


def urn():
    """A clipped bush on a black foot."""
    return thing(1, 1, {(0, 1, 0): FOOT, (0, 2, 0): HEDGE}, 2)


def jar():
    return thing(1, 1, {(0, 1, 0): ("decorated_pot[facing=south]", "jar")})


THINGS = pieces(urn, jar)


def empty():
    return empty_plot(("smooth_sandstone", "door path"), ("polished_blackstone_slab[type=bottom]", "site stones"), ("smooth_sandstone_slab[type=bottom]", "site step"), ("waxed_cut_copper", "site post"), ("light_weighted_pressure_plate", "site cap"), lambda way: (f"iron_chain[axis={way}]", "site rope"), ("polished_blackstone", "site goods"))


END = KEY | {"H": HEDGE}


def lane_end():
    """The lane's two posts pushed together, with its drop of glass between them."""
    return dead_end(5, ["ePYPe", "PPGPP", "KKKKK"], END, ["H A H", "K K K"])


def street_end():
    """The doorway in a doorway, shut, with a crystal in its niche."""
    return dead_end(
        7,
        ["   Y   ", " ePGPe ", "ePPGPPe", "PPPGPPP", "KKKKKKK"],
        END,
        ["  eAe  ", "  FAF  ", "H FtF H", "K KCK K"],
    )


def main_street_end():
    """The sunrise again, down on the ground."""
    return dead_end(
        9,
        ["  ePYPe  ", "ePPGGGPPe", "PPGPGPGPP", "PPPPPPPPP", "KKKKKKKKK"],
        END,
        ["e YAAAY e", "FHAYAYAHF", "FYYYGYYYF", "KKKKKKKKK"],
    )


def high_street_end():
    """The round arch, closed up, with a crystal glowing in what is left of it."""
    return dead_end(
        11,
        ["   ePPPe   ", " ePPPPPPPe ", "ePPPGGGPPPe", "PPPPYGYPPPP", "PPPPYGYPPPP", "KKKKKKKKKKK"],
        END,
        ["   eFFFe   ", "c  FAAAF  c", "G  F t F  G", "P HF C FH P", "K KK K KK K"],
    )


def avenue_end():
    """The two ribbed towers, cut low, and a sunrise with a crystal for its sun walled in between them."""
    return dead_end(
        15,
        [
            "eFFe  eYe  eFFe",
            "PPPPePPPPPePPPP",
            "PGPPPPGGGPPPPGP",
            "PGPPPGPGPGPPPGP",
            "PGPPGPPGPPGPPGP",
            "PGPPPPPGPPPPPGP",
            "KKKKKKKKKKKKKKK",
        ],
        END,
        [
            "eFe         eFe",
            "PAP  YAAAY  PAP",
            "PAP YAYAYAY PAP",
            "PAPHAYYtYYAHPAP",
            "PAPKYYYCYYYKPAP",
            "KKKKKKKKKKKKKKK",
        ],
    )


FLOOR = gem_floor("concrete")


def plaza():
    """The gem as a sunburst: eight rays of its colors in black, with gold around the middle, and a plain way to
    the gate between two black lines."""
    def ground(x, z):
        far = ring(x, z)
        side, off = sector(x, z)
        if far <= 9:
            if far in (0, 3):
                return GOLD
            middle = abs((atan2(x, -z) / (2 * pi) * 8) % 1 - 0.5)
            return BLACK if far == 9 or middle > 0.27 or far < 3 else FLOOR[side]
        if abs(x) < 4:
            return BLACK if abs(x) == 3 else CREAM
        return KERB if abs(x) == 10 else CREAM

    r = court(stepped(2, 2), ground, BLACK, CURB)
    for x, z in ((1, 7), (1, 17), (5, 26)):
        r.both(x, 1, z, *FOOT)
        r.both(x, 2, z, *GLOW)
        r.both(x, 3, z, *CAP)
    for z in (2, r.deep - 5):
        r.both(3, 1, z, *FOOT)
        r.both(3, 2, z, *HEDGE)
    r.cover()
    return r


# Fluted pylons whose steps open upward around the gem like a fan, edged in gold.
CITY_GATES = {
    15: (11, [
        "Y       ",
        "P       ",
        "PF      ",
        "PF      ",
        "PFY     ",
        "PFY     ",
        "PFY     ",
        "PFY     ",
        "PFPY    ",
        "PFPPY   ",
        "PFPPPYYY",
        "PFP1234C",
        "PFPPPPPP",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "PFP     ",
        "KKK     ",
    ]),
    11: (9, [
        "Y     ",
        "P     ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PFY   ",
        "PFPY  ",
        "PFPPYY",
        "P1234C",
        "PFPPPP",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "PF    ",
        "KK    ",
    ]),
    9: (8, [
        "Y    ",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "PF   ",
        "PFY  ",
        "PFPYY",
        "1234C",
        "PPPPP",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "P    ",
        "K    ",
    ]),
    7: (7, [
        "Y   ",
        "P   ",
        "P   ",
        "P   ",
        "PY  ",
        "PPYC",
        "P   ",
        "1   ",
        "2   ",
        "3   ",
        "4   ",
        "P   ",
        "K   ",
    ]),
    5: (6, [
        "Y  ",
        "PPC",
        "1  ",
        "2  ",
        "3  ",
        "4  ",
        "K  ",
    ]),
}


PIECES = THINGS | pieces(low_main_street, low_high_street, low_avenue, lane, low_lane, street, low_street, main_street, high_street, avenue, crossing, plaza, doorway, lane_end, street_end, main_street_end, high_street_end, avenue_end, plot, empty) | city_gates([lane, street, main_street, high_street, avenue], CITY_GATES, KEY)
CREAMS = [("smooth_sandstone", 25), ("sandstone", 45), ("cut_sandstone", 30)]
ROWS = gem_rows("concrete") | {
    "site cap": {"patch": 1, "new": ["light_weighted_pressure_plate"], "worn": ["polished_blackstone_pressure_plate"]},
    "site ground": {"patch": 3, "new": ["coarse_dirt"], "worn": [("grass_block", 38), ("moss_block", 62)]},
    "site stones": {"patch": 2, "new": ["polished_blackstone_slab"], "worn": [("polished_blackstone_brick_slab", 40), ("blackstone_slab", 60)]},
    "site step": {"patch": 2, "new": ["smooth_sandstone_slab"], "worn": ["sandstone_slab"]},
    "site post": {"patch": 1, "new": ["waxed_cut_copper"], "worn": [("waxed_weathered_cut_copper", 60), ("waxed_oxidized_cut_copper", 40)]},
    "site rope": {"patch": 2, "new": ["iron_chain"]},
    "site goods": {"patch": 2, "new": ["polished_blackstone"], "worn": ["blackstone"]},
    "road": mossy(["smooth_sandstone"], CREAMS),
    "road line": {"worn": [("polished_blackstone_bricks", 47), ("blackstone", 53)]},
    "road edge": {"patch": 3, "new": ["cut_sandstone"], "worn": ["sandstone"]},
    "lamp foot": {"worn": ["polished_blackstone_bricks"]},
    "lamp post": {},
    "street lamp": falls(bulbs("ochre_froglight")),
    "flower bed": {"worn": [("spruce_leaves", 50), ("pale_oak_leaves", 50)]},
    "door path": {"patch": 1, "worn": CREAMS},
    "door lamp": falls(bulbs("ochre_froglight")),
    "curb": {
        "patch": 2,
        "worn": [("polished_blackstone_brick_slab", 40), ("blackstone_slab", 60)],
    },
    "gold": {
        "patch": 2,
        "worn": [("raw_gold_block", 25), ("waxed_exposed_cut_copper", 40), ("waxed_weathered_cut_copper", 35)],
    },
    "gem glass": {
        "patch": 2,
        "new": [("cyan_stained_glass", 70), ("green_stained_glass", 30)],
        "worn": [("gray_stained_glass", 56), ("light_gray_stained_glass", 44)],
    },
    "lantern glass": {"worn": ["light_gray_stained_glass"]},
    "gate lamp": falls(hanging()),
    "crystal": {"worn": ["tuff"]},
    "crystal tip": {"worn": ["medium_amethyst_bud"]},
    "jar": {},
    "brass": {"worn": [("waxed_exposed_cut_copper", 40), ("waxed_weathered_cut_copper", 60)]},
    "wood": {},
    **overgrown(),
}
# What the palettes for one part of the era have instead: brick along the first roads, white curbs along the last.
PARTS = {
    "Early": {
        "road edge": {"patch": 3, "new": ["bricks"], "worn": ["mud_bricks"]},
        "gem glass": {"patch": 2, "new": ["glass"], "worn": [("white_stained_glass", 46), ("light_gray_stained_glass", 54)]},
    },
    "Late": {
        "curb": {"patch": 2, "new": ["smooth_quartz_slab"], "worn": [("polished_diorite_slab", 38), ("diorite_slab", 62)]},
        "gem glass": {"patch": 2, "new": ["light_blue_stained_glass"], "worn": [("light_gray_stained_glass", 65), ("gray_stained_glass", 35)]},
    },
}
LABELS = [*ROWS, "gate", "gate trim"]


def rows(blocks):
    """The gates have the same stone and metal as the buildings."""
    return {**ROWS, "gate": blocks["trim"], "gate trim": blocks["metal"]}
