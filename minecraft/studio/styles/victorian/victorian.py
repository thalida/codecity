"""The Victorian pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from packing import Ints, every, look, stone, worn  # noqa: E402,F401

MORE, AGES = {}, (64, 89)
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "glass_pane": "clear glass",
    "glass": "round glass",
    "polished_calcite": "trim",
    "polished_calcite_wall": "post",
    "polished_calcite_bricks": "corner stone",
    "stone_bricks": "base",
    "stone_brick": "base",
    "dark_prismarine": "roof",
    "prismarine_bricks": "dome",
    "prismarine_brick": "dome",
    "iron_bars": "rail",
    "bricks": "chimney",
    "brick": "chimney",
    "flower_pot": "chimney pot",
    "spruce_planks": "porch floor",
    "lightning_rod": "finial",
    "smooth_stone": "path",
    "lantern": "lamp",
}


ROWS = {
    "clear glass": worn("glass_pane", ("glass_pane", 70), ("light_gray_stained_glass_pane", 30), gone=(("light_gray_stained_glass_pane", 35), ("air", 65))),
    "round glass": worn("glass", ("glass", 70), ("light_gray_stained_glass", 30), gone=(("light_gray_stained_glass", 35), ("air", 65))),
    "chimney": worn("bricks", ("bricks", 85), ("mud_bricks", 15), gone=(("bricks", 45), ("mud_bricks", 55))),
    "chimney pot": worn("flower_pot", ("flower_pot", 100), gone=(("flower_pot", 30), ("air", 70))),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 45), ("air", 55))),
    "porch floor": worn("spruce_planks", ("spruce_planks", 80), ("mangrove_planks", 20), gone=(("spruce_planks", 45), ("mud_bricks", 30), ("coarse_dirt", 25))),
    "path": worn("smooth_stone", ("smooth_stone", 62), ("andesite", 23), ("mossy_cobblestone", 15), gone=(("andesite", 28), ("cobblestone", 24), ("mossy_cobblestone", 28), ("coarse_dirt", 20))),
    "lamp": {100: ["air"]},
}


def palette(trim, post, corner, base, dome, finial, wood):
    rail = worn(wood, (wood, 78), ("air", 22), gone=((wood, 35), ("air", 65)))
    return look({**ROWS, "trim": trim, "post": post, "corner stone": corner, "base": base, "roof": SLATE, "dome": dome, "finial": finial})


GREY = stone("stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
SLATE = worn("deepslate_tiles", ("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28), gone=(("deepslate_tiles", 28), ("cracked_deepslate_tiles", 30), ("cobbled_deepslate", 26), ("air", 16)))
COPPER = worn(
    "waxed_weathered_cut_copper",
    ("waxed_weathered_cut_copper", 40),
    ("waxed_oxidized_cut_copper", 60),
    gone=(("waxed_oxidized_cut_copper", 66), ("dark_prismarine", 18), ("air", 16)),
)
RODS = worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 50), ("waxed_weathered_lightning_rod", 50), gone=(("waxed_oxidized_lightning_rod", 100),))
PALETTES = {
    "Marble": palette(
        stone("polished_calcite", "calcite", "tuff"),
        stone("polished_calcite_wall", "diorite_wall", "tuff_wall"),
        stone("polished_calcite_bricks", "calcite", "tuff_bricks"),
        GREY,
        SLATE,
        RODS,
        "pale_oak_fence",
    ),
    "Sandstone": palette(
        stone("smooth_sandstone", "sandstone", "cobblestone"),
        stone("sandstone_wall", "granite_wall", "cobblestone_wall"),
        stone("sandstone", "smooth_sandstone", "mossy_cobblestone"),
        stone("polished_tuff", "tuff_bricks", "tuff"),
        COPPER,
        RODS,
        "birch_fence",
    ),
}
LABELS = list(PALETTES["Marble"]["blocks"])
MOST = {"terrace": 8, "porch_house": 6, "bay_house": 6, "bay_house_low": 1}
NAMES = ("terrace", "porch_house", "bay_house", "bay_house_low", "corner_block", "flats")
BUILDINGS = every(NAMES, MOST)
