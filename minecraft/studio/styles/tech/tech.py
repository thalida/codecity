"""The High-tech pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from packing import Ints, every, look, stone, worn  # noqa: E402,F401

MORE, AROUND, AGES = {}, 2, None
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "light_blue_stained_glass": "glass",
    "iron_block": "frame",
    "smooth_quartz": "pipe",
    "smooth_stone": "beam",
    "light_gray_concrete": "panel",
    "gray_concrete": "slats",
    "polished_tuff": "foot",
    "polished_andesite": "stair",
    "iron_bars": "rail",
    "iron_trapdoor": "grille",
    "waxed_lightning_rod": "mast",
    "stone_bricks": "path",
    "chiseled_stone_bricks": "path edge",
    "grass_block": "lawn",
    "podzol": "soil",
    "azalea_leaves": "hedge",
    "short_grass": "grasses",
    "tall_grass": "grasses",
    "white_tulip": "flowers",
    "allium": "flowers",
    "cornflower": "flowers",
    "water": "pool",
    "sea_lantern": "garden light",
}
ROWS = {
    "glass": worn("light_blue_stained_glass", ("light_blue_stained_glass", 62), ("light_gray_stained_glass", 38), gone=(("light_blue_stained_glass", 20), ("light_gray_stained_glass", 25), ("air", 55))),
    "beam": stone("smooth_stone", "stone", "cobblestone"),
    "panel": worn("light_gray_concrete", ("light_gray_concrete", 70), ("andesite", 30), gone=(("light_gray_concrete", 30), ("andesite", 45), ("air", 25))),
    "slats": worn("gray_concrete", ("gray_concrete", 100), gone=(("gray_concrete", 60), ("gray_terracotta", 40))),
    "foot": stone("polished_tuff", "tuff", "cobblestone"),
    "stair": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars", ("iron_bars", 80), ("air", 20), gone=(("iron_bars", 40), ("air", 60))),
    "grille": worn("iron_trapdoor", ("iron_trapdoor", 85), ("air", 15), gone=(("iron_trapdoor", 45), ("air", 55))),
    "mast": worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 100), gone=(("waxed_weathered_lightning_rod", 100),)),
    "path": worn("stone_bricks", ("stone_bricks", 60), ("cracked_stone_bricks", 25), ("mossy_stone_bricks", 15), gone=(("cracked_stone_bricks", 35), ("mossy_stone_bricks", 30), ("cobblestone", 20), ("coarse_dirt", 15))),
    "path edge": worn("chiseled_stone_bricks", ("chiseled_stone_bricks", 60), ("stone_bricks", 40), gone=(("cracked_stone_bricks", 50), ("coarse_dirt", 50))),
    "lawn": worn("grass_block", ("grass_block", 72), ("coarse_dirt", 28), gone=(("coarse_dirt", 55), ("podzol", 30), ("grass_block", 15))),
    "soil": worn("podzol", ("podzol", 60), ("coarse_dirt", 40), gone=(("coarse_dirt", 100),)),
    "hedge": worn("azalea_leaves", ("azalea_leaves", 55), ("pale_oak_leaves", 45), gone=(("pale_oak_leaves", 35), ("mangrove_roots", 35), ("air", 30))),
    "grasses": worn(None, ("fern", 45), ("short_grass", 25), ("dead_bush", 30), gone=(("dead_bush", 60), ("air", 40))),
    "flowers": worn(None, ("short_grass", 45), ("fern", 30), ("dead_bush", 25), gone=(("dead_bush", 60), ("air", 40))),
    "pool": {100: ["mud"]},
    "garden light": {50: [("sea_lantern", 60), ("light_gray_concrete", 40)], 100: ["gray_concrete"]},
}


def palette(frame, pipe):
    return look({**ROWS, "frame": frame, "pipe": pipe})


# Steel dulls and then rusts; the white paint of the other one flakes to bare stone.
STEEL = worn("iron_block", ("iron_block", 58), ("light_gray_concrete", 27), ("andesite", 15), gone=(("iron_block", 22), ("andesite", 38), ("brown_terracotta", 40)))
WHITE = worn("smooth_quartz", ("smooth_quartz", 62), ("polished_diorite", 38), gone=(("polished_diorite", 34), ("diorite", 36), ("brown_terracotta", 30)))
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
PALETTES = {"Steel": palette(STEEL, QUARTZ), "White": palette(WHITE, QUARTZ)}
LABELS = list(PALETTES["Steel"]["blocks"])
MOST = {"glass_house_low": 1, "glass_house": 5, "vaults_low": 1, "vaults": 4, "mast_hall": 6, "served": 16, "drums": 24}
NAMES = ("glass_house_low", "glass_house", "vaults_low", "vaults", "mast_hall", "served", "drums", "crossed")
YARDS = ("plaza_yard", "lawn_yard", "service_yard")
BUILDINGS = every(NAMES, YARDS, MOST)
