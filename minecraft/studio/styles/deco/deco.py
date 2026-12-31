"""The Art deco pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from streets import lanterns  # noqa: E402
from small import SMALL  # noqa: E402
from packing import EARLY, LATE, MIDDLE, every, for_part, look, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': '{"type":"dust","color":[1,0.8,0.3],"scale":0.6}', 'new': 0.2, 'old': 0},
    {'particle': '{"type":"dust","color":[0.42,0.26,0.1],"scale":0.9}', 'new': 0, 'old': 0.6},
    {'particle': '{"type":"dust","color":[0.45,0.12,0.08],"scale":0.8}', 'new': 0, 'old': 0.4},
]
MORE, ERA = {"name": "Art deco", "icon": "minecraft:clock", "color": "#f5d04e", "beside": 3, "air": AIR, "light": "#ffe3a6", "music": "music.overworld.desert", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.chime", "loud": 0.7, "particle": "wax_on"}], "arrival": {"sound": "block.note_block.iron_xylophone", "notes": [-5, -1, 2, 6], "apart": 0.1, "fades": 1, "loud": 0.3}}, 3
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "smooth_quartz": "trim",
    "waxed_oxidized_cut_copper": "metal",
    "polished_blackstone": "panel",
    "polished_deepslate": "foot",
    "polished_andesite": "roof",
    "iron_bars": "rail",
    "lightning_rod": "mast",
    "azalea_leaves": "hedge",
    "lantern": "door light",
    "gold_block": "gold",
    "amethyst_block": "crystal",
    "amethyst_cluster": "crystal tip",
}
STEEL = worn("polished_deepslate", ("polished_deepslate", 68), ("deepslate_bricks", 32), gone=(("polished_deepslate", 22), ("deepslate_bricks", 33), ("cobbled_deepslate", 45)))
ROWS = {
    "panel": stone("polished_blackstone", "polished_blackstone_bricks", "blackstone"),
    "roof": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 75), ("air", 25))),
    "hedge": worn("azalea_leaves", ("azalea_leaves", 55), ("spruce_leaves", 20), ("air", 25), gone=(("spruce_leaves", 22), ("mangrove_roots", 13), ("air", 65))),
    "door light": lanterns(),
    **{label: {0: [first], **street.ROWS[label]} for label, first in (("gold", "gold_block"), ("crystal", "amethyst_block"), ("crystal tip", "amethyst_cluster"))},
}
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
SAND = stone("smooth_sandstone", "sandstone", "end_stone_bricks")
GREEN = worn("waxed_oxidized_cut_copper", ("waxed_oxidized_cut_copper", 75), ("dark_prismarine", 25), gone=(("waxed_oxidized_cut_copper", 50), ("dark_prismarine", 42), ("air", 8)))
MAST = worn("waxed_oxidized_lightning_rod", ("waxed_oxidized_lightning_rod", 100), gone=(("waxed_oxidized_lightning_rod", 100),))
RODS = worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 100), gone=(("waxed_weathered_lightning_rod", 100),))
BRONZE = worn("waxed_cut_copper", ("waxed_cut_copper", 45), ("waxed_exposed_cut_copper", 55), gone=(("waxed_exposed_cut_copper", 55), ("waxed_weathered_cut_copper", 37), ("air", 8)))
BLACK = stone("polished_blackstone", "polished_blackstone_bricks", "blackstone")


def palette(trim, metal, foot, mast):
    return look({**ROWS, "trim": trim, "metal": metal, "foot": foot, "mast": mast})


PALETTES = {"Seaside": palette(QUARTZ, GREEN, STEEL, MAST), "Onyx": palette(SAND, BRONZE, BLACK, RODS)}
PALETTES = {name: for_part(p, MIDDLE) for name, p in PALETTES.items()}
# Brick between the windows, under copper that hasn't gone green yet.
PALETTES["Early"] = for_part(
    PALETTES["Seaside"],
    EARLY,
    metal=worn("waxed_weathered_cut_copper", ("waxed_weathered_cut_copper", 45), ("waxed_oxidized_cut_copper", 55), gone=(("waxed_oxidized_cut_copper", 66), ("dark_prismarine", 26), ("air", 8))),
    panel=worn("bricks", ("bricks", 85), ("mud_bricks", 15), gone=(("bricks", 45), ("mud_bricks", 55))),
)
# The dark stone turns pale, and the mast is steel.
PALETTES["Late"] = for_part(
    PALETTES["Seaside"],
    LATE,
    panel=worn("light_gray_concrete", ("light_gray_concrete", 70), ("andesite", 30), gone=(("light_gray_concrete", 35), ("andesite", 65))),
    foot=stone("polished_tuff", "tuff", "cobblestone"),
    mast=RODS,
)
LABELS = list(PALETTES["Seaside"]["blocks"])
MOST = {"corner_house_low": 1, "corner_house": 4, "stepped_house": 7, "court": 12}
NAMES = ("corner_house_low", "corner_house", "stepped_house", "court", "office", "tower")
BUILDINGS = every([*NAMES, *SMALL], MOST | {name: most for name, (*_, most) in SMALL.items() if most})
for name in NAMES if BUILDINGS else ():  # where a small one fits as well, the bigger ones come up more
    BUILDINGS[name][1]["frequency"] = 3

# What lies in the holes of an old road.
HOLES = "sandstone_slab"
STREETS = street.PIECES | boards.PIECES
ROAD_LABELS = [*street.LABELS, *boards.ROWS]
for name, p in PALETTES.items():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS, **street.PARTS.get(name, {})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("metal", "trim", "rail", "door light", "hedge"), "flat": ("panel",), "lines": ("trim", "metal"), "small": True},
    "side": {"off": ("metal", "hedge")},
}
