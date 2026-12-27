"""The Victorian pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
from packing import Ints, every, look, stone, worn  # noqa: E402,F401

MORE, AROUND, AGES = {}, 2, (64, 89)
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "glass_pane": "clear glass",
    "glass": "round glass",
    "white_stained_glass": "roof glass",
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
    "polished_deepslate": "iron",
    "spruce_planks": "porch floor",
    "pale_oak_fence": "porch rail",
    "lightning_rod": "finial",
    "smooth_stone": "path",
    "gravel": "path edge",
    "grass_block": "lawn",
    "podzol": "soil",
    "azalea_leaves": "hedge",
    "flowering_azalea_leaves": "flowering hedge",
    "red_tulip": "flowers",
    "white_tulip": "flowers",
    "allium": "flowers",
    "cornflower": "flowers",
    "oxeye_daisy": "flowers",
    "peony": "tall flowers",
    "rose_bush": "tall flowers",
    "wheat": "crops",
    "carrots": "crops",
    "beetroots": "crops",
    "farmland": "tilled soil",
    "decorated_pot": "garden pot",
    "potted_red_tulip": "garden pot",
    "water_cauldron": "pool",
    "lantern": "lamp",
    "dark_oak_fence_gate": "gate",
    "dark_oak_trapdoor": "bench end",
}


ROWS = {
    "clear glass": worn("glass_pane", ("glass_pane", 70), ("light_gray_stained_glass_pane", 30), gone=(("light_gray_stained_glass_pane", 35), ("air", 65))),
    "round glass": worn("glass", ("glass", 70), ("light_gray_stained_glass", 30), gone=(("light_gray_stained_glass", 35), ("air", 65))),
    "roof glass": worn("white_stained_glass", ("white_stained_glass", 62), ("light_gray_stained_glass", 38), gone=(("light_gray_stained_glass", 42), ("air", 58))),
    "chimney": worn("bricks", ("bricks", 85), ("mud_bricks", 15), gone=(("bricks", 45), ("mud_bricks", 55))),
    "chimney pot": worn("flower_pot", ("flower_pot", 100), gone=(("flower_pot", 30), ("air", 70))),
    "iron": worn("polished_deepslate", ("polished_deepslate", 75), ("exposed_cut_copper", 25), gone=(("cobbled_deepslate", 45), ("polished_deepslate", 20), ("tuff_bricks", 35))),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 45), ("air", 55))),
    "porch floor": worn("spruce_planks", ("spruce_planks", 80), ("mangrove_planks", 20), gone=(("spruce_planks", 45), ("mud_bricks", 30), ("coarse_dirt", 25))),
    "path": worn("smooth_stone", ("smooth_stone", 62), ("andesite", 23), ("mossy_cobblestone", 15), gone=(("andesite", 28), ("cobblestone", 24), ("mossy_cobblestone", 28), ("coarse_dirt", 20))),
    "path edge": worn("polished_andesite", ("andesite", 70), ("mossy_cobblestone", 30), gone=(("mossy_cobblestone", 50), ("coarse_dirt", 50))),
    "lawn": worn("grass_block", ("grass_block", 72), ("coarse_dirt", 28), gone=(("coarse_dirt", 55), ("podzol", 30), ("grass_block", 15))),
    "soil": worn("podzol", ("podzol", 60), ("coarse_dirt", 40), gone=(("coarse_dirt", 100),)),
    "hedge": worn("azalea_leaves", ("azalea_leaves", 55), ("pale_oak_leaves", 45), gone=(("pale_oak_leaves", 35), ("mangrove_roots", 35), ("air", 30))),
    "flowering hedge": worn("flowering_azalea_leaves", ("azalea_leaves", 60), ("pale_oak_leaves", 40), gone=(("pale_oak_leaves", 30), ("mangrove_roots", 35), ("air", 35))),
    "tall flowers": worn(None, ("tall_grass", 45), ("large_fern", 55), gone=(("dead_bush", 60), ("air", 40))),
    "flowers": worn(None, ("short_grass", 45), ("fern", 30), ("dead_bush", 25), gone=(("dead_bush", 60), ("air", 40))),
    "crops": {100: [("dead_bush", 50), ("air", 50)]},
    "tilled soil": {100: ["coarse_dirt"]},
    "garden pot": {100: [("decorated_pot", 45), ("air", 55)]},
    "pool": {100: ["cauldron"]},
    "lamp": {100: ["air"]},
    "gate": {100: [("dark_oak_fence_gate", 50), ("air", 50)]},
    "bench end": {100: [("dark_oak_trapdoor", 40), ("air", 60)]},
}


def palette(trim, post, corner, base, dome, finial, wood):
    rail = worn(wood, (wood, 78), ("air", 22), gone=((wood, 35), ("air", 65)))
    return look({**ROWS, "porch rail": rail, "trim": trim, "post": post, "corner stone": corner, "base": base, "roof": SLATE, "dome": dome, "finial": finial})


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
YARDS = ("railing_yard", "wall_yard", "garden_yard")
BUILDINGS = every(NAMES, YARDS, MOST)
