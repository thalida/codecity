"""The Art deco pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from packing import Ints, every, look, stone, worn  # noqa: E402,F401

MORE, AROUND, AGES = {}, 2, None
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
    "smooth_stone": "path",
    "polished_tuff": "path edge",
    "polished_blackstone_bricks": "path pattern",
    "grass_block": "lawn",
    "podzol": "soil",
    "azalea_leaves": "hedge",
    "flowering_azalea_leaves": "flowering hedge",
    "white_tulip": "flowers",
    "pink_tulip": "flowers",
    "orange_tulip": "flowers",
    "allium": "flowers",
    "oxeye_daisy": "flowers",
    "cornflower": "flowers",
    "water": "pool",
    "water_cauldron": "basin",
    "sea_lantern": "garden light",
    "potted_allium": "pot",
    "lantern": "door light",
}
STEEL = worn("polished_deepslate", ("polished_deepslate", 68), ("deepslate_bricks", 32), gone=(("polished_deepslate", 22), ("deepslate_bricks", 33), ("cobbled_deepslate", 45)))
ROWS = {
    "clear glass": worn("glass_pane", ("glass_pane", 70), ("light_gray_stained_glass_pane", 30), gone=(("light_gray_stained_glass_pane", 35), ("air", 65))),
    "corner glass": worn("glass", ("glass", 70), ("light_gray_stained_glass", 30), gone=(("light_gray_stained_glass", 35), ("air", 65))),
    "panel": stone("polished_blackstone", "polished_blackstone_bricks", "blackstone"),
    "roof": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 45), ("air", 55))),
    "path": worn("smooth_stone", ("smooth_stone", 62), ("andesite", 23), ("mossy_cobblestone", 15), gone=(("andesite", 28), ("cobblestone", 24), ("mossy_cobblestone", 28), ("coarse_dirt", 20))),
    "path edge": worn("polished_tuff", ("polished_tuff", 60), ("tuff", 40), gone=(("tuff", 50), ("coarse_dirt", 50))),
    "path pattern": worn("polished_blackstone_bricks", ("polished_blackstone_bricks", 60), ("cracked_polished_blackstone_bricks", 40), gone=(("cracked_polished_blackstone_bricks", 40), ("blackstone", 35), ("coarse_dirt", 25))),
    "lawn": worn("grass_block", ("grass_block", 72), ("coarse_dirt", 28), gone=(("coarse_dirt", 55), ("podzol", 30), ("grass_block", 15))),
    "soil": worn("podzol", ("podzol", 60), ("coarse_dirt", 40), gone=(("coarse_dirt", 100),)),
    "hedge": worn("azalea_leaves", ("azalea_leaves", 55), ("pale_oak_leaves", 45), gone=(("pale_oak_leaves", 35), ("mangrove_roots", 35), ("air", 30))),
    "flowering hedge": worn("flowering_azalea_leaves", ("azalea_leaves", 60), ("pale_oak_leaves", 40), gone=(("pale_oak_leaves", 30), ("mangrove_roots", 35), ("air", 35))),
    "flowers": worn(None, ("short_grass", 45), ("fern", 30), ("dead_bush", 25), gone=(("dead_bush", 60), ("air", 40))),
    "pool": {100: ["mud"]},
    "basin": {100: ["cauldron"]},
    "garden light": {50: [("sea_lantern", 60), ("light_gray_concrete", 40)], 100: ["gray_concrete"]},
    "door light": {100: [("lantern", 35), ("air", 65)]},
    "pot": {100: [("flower_pot", 50), ("air", 50)]},
}
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
SAND = stone("smooth_sandstone", "sandstone", "cobblestone")
GREEN = worn("waxed_oxidized_cut_copper", ("waxed_oxidized_cut_copper", 75), ("dark_prismarine", 25), gone=(("waxed_oxidized_cut_copper", 42), ("dark_prismarine", 40), ("air", 18)))
WARM = worn("waxed_cut_copper", ("waxed_cut_copper", 25), ("waxed_exposed_cut_copper", 75), gone=(("waxed_exposed_cut_copper", 30), ("waxed_weathered_cut_copper", 54), ("air", 16)))
MAST = worn("waxed_oxidized_lightning_rod", ("waxed_oxidized_lightning_rod", 100), gone=(("waxed_oxidized_lightning_rod", 100),))
RODS = worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 100), gone=(("waxed_weathered_lightning_rod", 100),))
BLACK = stone("polished_blackstone", "polished_blackstone_bricks", "blackstone")


def palette(trim, metal, foot, mast):
    return look({**ROWS, "trim": trim, "metal": metal, "foot": foot, "mast": mast})


PALETTES = {"Seaside": palette(QUARTZ, GREEN, STEEL, MAST), "Brass": palette(SAND, WARM, BLACK, RODS)}
LABELS = list(PALETTES["Seaside"]["blocks"])
MOST = {"corner_house_low": 1, "corner_house": 4, "stepped_house": 7, "court": 12}
NAMES = ("corner_house_low", "corner_house", "stepped_house", "court", "office", "tower")
YARDS = ("pool_yard", "court_yard", "lawn_yard")
BUILDINGS = every(NAMES, YARDS, MOST)
