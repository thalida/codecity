"""The Victorian pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from streets import lanterns  # noqa: E402
from packing import EARLY, LATE, MIDDLE, every, for_part, look, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': 'white_ash', 'new': 0.4, 'old': 0},
    {'particle': 'ash', 'new': 0, 'old': 1},
    {'particle': '{"type":"dust","color":[0.3,0.2,0.14],"scale":1}', 'new': 0, 'old': 0.5},
]
MORE, ERA = {"icon": "minecraft:bricks", "color": "#d9534a", "beside": 5, "air": AIR, "light": "#ffc978", "music": "music.overworld.cherry_grove", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.chime", "particle": "wax_off"}, {"blocks": "#minecraft:lanterns", "particle": "small_flame"}], "arrival": {"sound": "block.note_block.bell", "notes": [-12, -8, -5, 0, -5], "apart": 0.2, "fades": 0.85, "loud": 0.15}}, 2
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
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
    "campfire": "chimney fire",
    "spruce_planks": "porch floor",
    "lightning_rod": "finial",
    "smooth_stone": "path",
    "lantern": "lamp",
    "cave_vines_plant": "tame vines",
    "flowering_azalea_leaves": "planting",
    "potted_open_eyeblossom": "glowing pot",
    "amethyst_block": "crystal",
    "amethyst_cluster": "crystal tip",
}


ROWS = {
    "chimney": worn("bricks", ("bricks", 85), ("mud_bricks", 15), gone=(("bricks", 45), ("mud_bricks", 55))),
    "chimney pot": worn("flower_pot", ("flower_pot", 100), gone=(("flower_pot", 30), ("air", 70))),
    "chimney fire": {0: ["campfire"], 50: ["air"]},
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 75), ("air", 25))),
    "porch floor": worn("spruce_planks", ("spruce_planks", 75), ("dark_oak_planks", 25), gone=(("spruce_planks", 45), ("dark_oak_planks", 30), ("coarse_dirt", 25))),
    "path": worn("smooth_stone", ("smooth_stone", 65), ("andesite", 35), gone=(("smooth_stone", 15), ("andesite", 50), ("cobblestone", 35))),
    "lamp": lanterns(),
    "tame vines": street.ROWS["tame vines"],
    "glowing pot": {
        "patch": 1,
        0: [("potted_open_eyeblossom", 70), ("potted_flowering_azalea_bush", 30)],
        50: [("potted_open_eyeblossom", 40), ("potted_fern", 60)],
        100: [("potted_dead_bush", 40), ("flower_pot", 60)],
    },
    "planting": {
        "patch": 3,
        0: [("flowering_azalea_leaves", 70), ("azalea_leaves", 30)],
        50: [("flowering_azalea_leaves", 15), ("azalea_leaves", 57), ("air", 28)],
        100: [("azalea_leaves", 20), ("spruce_leaves", 15), ("air", 65)],
    },
    "crystal": street.ROWS["crystal"],
    "crystal tip": street.ROWS["crystal tip"],
}


def palette(trim, post, corner, base, dome, finial, wood):
    rail = worn(wood, (wood, 78), ("air", 22), gone=((wood, 35), ("air", 65)))
    return look({**ROWS, "trim": trim, "post": post, "corner stone": corner, "base": base, "roof": SLATE, "dome": dome, "finial": finial})


GREY = stone("stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
SLATE = worn("deepslate_tiles", ("deepslate_tiles", 72), ("cracked_deepslate_tiles", 28), gone=(("deepslate_tiles", 26), ("cracked_deepslate_tiles", 34), ("cobbled_deepslate", 34), ("air", 6)))
COPPER = worn(
    "waxed_weathered_cut_copper",
    ("waxed_weathered_cut_copper", 40),
    ("waxed_oxidized_cut_copper", 60),
    gone=(("waxed_oxidized_cut_copper", 66), ("dark_prismarine", 28), ("air", 6)),
)
RODS = worn("waxed_lightning_rod", ("waxed_exposed_lightning_rod", 100), gone=(("waxed_weathered_lightning_rod", 100),))
# Red brick at every corner and pier is what tells this era from the pale ones after it.
BRICK = worn("bricks", ("bricks", 80), ("mud_bricks", 20), gone=(("bricks", 45), ("mud_bricks", 55)))
PALETTES = {
    "Marble": palette(
        stone("polished_calcite", "calcite", "diorite"),
        stone("polished_calcite_wall", "diorite_wall", "andesite_wall"),
        BRICK,
        GREY,
        COPPER,
        RODS,
        "pale_oak_fence",
    ),
    "Sandstone": palette(
        stone("smooth_sandstone", "sandstone", "end_stone_bricks"),
        worn("sandstone_wall", ("sandstone_wall", 75), ("end_stone_brick_wall", 25), gone=(("sandstone_wall", 45), ("end_stone_brick_wall", 55))),
        BRICK,
        stone("polished_tuff", "tuff_bricks", "tuff"),
        COPPER,
        RODS,
        "birch_fence",
    ),
}
PALETTES = {name: for_part(p, MIDDLE) for name, p in PALETTES.items()}
# Rough stone below, slate where copper comes later, and crystals nobody has tamed yet.
RUBBLE = worn("cobblestone", ("cobblestone", 60), ("mossy_cobblestone", 40), gone=(("cobblestone", 25), ("mossy_cobblestone", 75)))
PALETTES["Early"] = for_part(
    PALETTES["Marble"],
    EARLY,
    base={
        "patch": 2,
        0: [("cobblestone", 60), ("stone_bricks", 33), ("amethyst_block", 7)],
        50: [("cobblestone", 60), ("mossy_cobblestone", 33), ("amethyst_block", 7)],
        100: [("cobblestone", 25), ("mossy_cobblestone", 68), ("tuff", 7)],
    },
    dome=SLATE,
    porch_floor=worn("dark_oak_planks", ("dark_oak_planks", 100), gone=(("dark_oak_planks", 70), ("coarse_dirt", 30))),
    path=RUBBLE,
)
# The copper has gone green, over the smooth gray stone and black posts of the stepped towers.
PALETTES["Late"] = for_part(
    PALETTES["Marble"],
    LATE,
    post=stone("polished_blackstone_wall", "polished_blackstone_brick_wall", "blackstone_wall"),
    base=stone("polished_andesite", "andesite", "cobblestone"),
    dome=worn("waxed_oxidized_cut_copper", ("waxed_oxidized_cut_copper", 75), ("dark_prismarine", 25), gone=(("waxed_oxidized_cut_copper", 52), ("dark_prismarine", 42), ("air", 6))),
    finial=worn("waxed_oxidized_lightning_rod", ("waxed_oxidized_lightning_rod", 100), gone=(("waxed_oxidized_lightning_rod", 100),)),
)
LABELS = list(PALETTES["Marble"]["blocks"])
MOST = {"terrace": 8, "porch_house": 6, "bay_house": 6, "bay_house_low": 1, "kiosk": 2, "shop": 3, "corner_shop": 3, "glasshouse": 2, "glasshouse_wide": 2, "cottage": 5, "cottage_low": 1, "works": 12}
NAMES = ("terrace", "porch_house", "bay_house", "bay_house_low", "corner_block", "flats", "kiosk", "shop", "corner_shop", "glasshouse", "glasshouse_wide", "bay_tower", "galleries", "cottage", "cottage_low", "works")
# The big ones fit few plots, so they come first wherever they do. A kiosk is one of a kind on its street.
OFTEN = {"terrace": 6, "porch_house": 6, "bay_house": 6, "bay_house_low": 6, "corner_block": 6, "flats": 6, "kiosk": 1}
BUILDINGS = {n: (src, about | {"frequency": OFTEN.get(n, 2)}) for n, (src, about) in every(NAMES, MOST).items()}

# What lies in the holes of an old road.
HOLES = "mud_brick_slab"
STREETS = street.PIECES | boards.PIECES
ROAD_LABELS = [*street.LABELS, *boards.ROWS]
for name, p in PALETTES.items():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS, **street.PARTS.get(name, {})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("trim", "rail", "post", "lamp"), "lines": ("trim", "corner stone"), "small": True},
    "side": {"off": ("trim",)},
}
