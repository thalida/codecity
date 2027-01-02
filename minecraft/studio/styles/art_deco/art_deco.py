"""The Art deco pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from streets import bulbs, falls, lanterns, mossy  # noqa: E402
from small import SMALL  # noqa: E402
from packing import every, look, onward, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': '{"type":"dust","color":[1,0.8,0.3],"scale":0.6}', 'worn': False},
    {'particle': '{"type":"dust","color":[0.42,0.26,0.1],"scale":0.9}', 'worn': True},
    {'particle': '{"type":"dust","color":[0.45,0.12,0.08],"scale":0.8}', 'worn': True},
]
MORE, ERA = {"name": "Art deco", "icon": "minecraft:clock", "color": "#f5d04e", "beside": 3, "air": AIR, "light": "#ffe3a6", "music": "music.overworld.desert", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.chime", "particle": "wax_on"}], "arrival": {"sound": "block.note_block.iron_xylophone", "notes": [-5, -1, 2, 6], "apart": 0.1, "fades": 1}}, 3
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
STEEL = worn("polished_deepslate", ("deepslate_bricks", 42), ("cobbled_deepslate", 58))
ROWS = {
    "panel": stone("polished_blackstone", "polished_blackstone_bricks", "blackstone"),
    "roof": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars"),
    "hedge": worn("azalea_leaves", ("spruce_leaves", 63), ("mangrove_roots", 37)),
    "door light": lanterns(),
    **{label: {"new": [first], **street.ROWS[label]} for label, first in (("gold", "gold_block"), ("crystal", "amethyst_block"), ("crystal tip", "amethyst_cluster"))},
}
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
SAND = stone("smooth_sandstone", "sandstone", "end_stone_bricks")
GREEN = worn("waxed_oxidized_cut_copper", "dark_prismarine")
MAST = worn("waxed_oxidized_lightning_rod")
RODS = worn("waxed_lightning_rod", ("waxed_weathered_lightning_rod", 100))
BRONZE = worn("waxed_cut_copper", ("waxed_exposed_cut_copper", 60), ("waxed_weathered_cut_copper", 40))
BLACK = stone("polished_blackstone", "polished_blackstone_bricks", "blackstone")


def palette(trim, metal, foot, mast):
    return look({**ROWS, "trim": trim, "metal": metal, "foot": foot, "mast": mast})


PALETTES = {"Seaside": palette(QUARTZ, GREEN, STEEL, MAST), "Onyx": palette(SAND, BRONZE, BLACK, RODS)}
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
for p in PALETTES.values():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS})
# Modern comes closer: white curbs and lights, steel masts, the dark stone turns to pale gray, and copper to plain stone at last.
PALE = worn("light_gray_concrete", "andesite")
STONE = worn("smooth_stone", "andesite")
PALETTES["Next"] = onward({
    "curb": {"patch": 2, "new": ["smooth_quartz_slab"], "worn": [("polished_diorite_slab", 38), ("diorite_slab", 62)]},
    "mast": RODS,
    "gem glass": {"patch": 2, "new": ["light_blue_stained_glass"], "worn": [("light_gray_stained_glass", 65), ("gray_stained_glass", 35)]},
    "street lamp": falls(bulbs("sea_lantern")),
    "panel": PALE,
    "road edge": {"patch": 3, **stone("smooth_quartz", "polished_diorite", "diorite")},
    "foot": stone("polished_tuff", "tuff", "cobblestone"),
    "road line": worn("smooth_stone", ("stone", 44), ("cobblestone", 56)),
    "road": mossy(["light_gray_concrete"], [("light_gray_concrete", 35), ("andesite", 65)]),
    "roof": STONE,
    "gate trim": STONE,
    "metal": STONE,
})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("metal", "trim", "rail", "door light", "hedge"), "flat": ("panel",), "lines": ("trim", "metal"), "small": True},
    "side": {"off": ("metal", "hedge")},
}
