"""The Art deco pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from packing import Ints, every, look, stone, worn  # noqa: E402,F401

MORE, AGES = {}, (37, 63)
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "glass_pane": "clear glass",
    "glass": "corner glass",
    "smooth_quartz": "trim",
    "waxed_oxidized_cut_copper": "metal",
    "polished_blackstone": "panel",
    "polished_deepslate": "foot",
    "polished_andesite": "roof",
    "iron_bars": "rail",
    "lightning_rod": "mast",
    "azalea_leaves": "hedge",
    "lantern": "door light",
}
STEEL = worn("polished_deepslate", ("polished_deepslate", 68), ("deepslate_bricks", 32), gone=(("polished_deepslate", 22), ("deepslate_bricks", 33), ("cobbled_deepslate", 45)))
ROWS = {
    "clear glass": worn("glass_pane", ("glass_pane", 70), ("light_gray_stained_glass_pane", 30), gone=(("light_gray_stained_glass_pane", 35), ("air", 65))),
    "corner glass": worn("glass", ("glass", 70), ("light_gray_stained_glass", 30), gone=(("light_gray_stained_glass", 35), ("air", 65))),
    "panel": stone("polished_blackstone", "polished_blackstone_bricks", "blackstone"),
    "roof": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 45), ("air", 55))),
    "hedge": worn("azalea_leaves", ("azalea_leaves", 55), ("pale_oak_leaves", 45), gone=(("pale_oak_leaves", 35), ("mangrove_roots", 35), ("air", 30))),
    "door light": {100: [("lantern", 35), ("air", 65)]},
}
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
SAND = stone("smooth_sandstone", "sandstone", "cobblestone")
GREEN = worn("waxed_oxidized_cut_copper", ("waxed_oxidized_cut_copper", 75), ("dark_prismarine", 25), gone=(("waxed_oxidized_cut_copper", 42), ("dark_prismarine", 40), ("air", 18)))
MAST = worn("waxed_oxidized_lightning_rod", ("waxed_oxidized_lightning_rod", 100), gone=(("waxed_oxidized_lightning_rod", 100),))
RODS = worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 100), gone=(("waxed_weathered_lightning_rod", 100),))
BLACK = stone("polished_blackstone", "polished_blackstone_bricks", "blackstone")


def palette(trim, metal, foot, mast):
    return look({**ROWS, "trim": trim, "metal": metal, "foot": foot, "mast": mast})


PALETTES = {"Seaside": palette(QUARTZ, GREEN, STEEL, MAST), "Onyx": palette(SAND, BLACK, BLACK, RODS)}
LABELS = list(PALETTES["Seaside"]["blocks"])
MOST = {"corner_house_low": 1, "corner_house": 4, "stepped_house": 7, "court": 12}
NAMES = ("corner_house_low", "corner_house", "stepped_house", "court", "office", "tower")
BUILDINGS = every(NAMES, MOST)
