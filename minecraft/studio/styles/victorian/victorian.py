"""The Victorian pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
from pathlib import Path


class Ints(list):
    """Written as whole numbers in one row."""


MORE, AROUND, AGES = {}, 2, None
HUES = "red orange yellow green lime cyan light_blue blue purple magenta pink".split()
FORMS = ("_slab", "_stairs", "_wall")
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "glass_pane": "clear glass",
    "glass": "round glass",
    "white_stained_glass": "roof glass",
    "polished_calcite": "trim",
    "polished_calcite_bricks": "corner stone",
    "stone_bricks": "base",
    "stone_brick": "base",
    "dark_prismarine": "roof",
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


def base(v):
    n = v.split("[")[0]
    return next((n[: -len(t)] for t in FORMS if n.endswith(t) and n[: -len(t)] in BY), n)


def worn(new, *half, gone=()):
    """What a label becomes: new, then worn, then ruined."""
    return {0: [new], 50: list(half), 100: list(gone)}


def stone(a, b, c, holes=0):
    return worn(a, (a, 68), (b, 32), gone=((a, 22), (b, 38), (c, 40 - holes), *([("air", holes)] if holes else [])))


ROWS = {
    "clear glass": worn("glass_pane", ("glass_pane", 70), ("light_gray_stained_glass_pane", 30), gone=(("light_gray_stained_glass_pane", 35), ("air", 65))),
    "round glass": worn("glass", ("glass", 70), ("light_gray_stained_glass", 30), gone=(("light_gray_stained_glass", 35), ("air", 65))),
    "roof glass": worn("white_stained_glass", ("white_stained_glass", 62), ("light_gray_stained_glass", 38), gone=(("light_gray_stained_glass", 42), ("air", 58))),
    "chimney": worn("bricks", ("bricks", 85), ("mud_bricks", 15), gone=(("bricks", 45), ("mud_bricks", 55))),
    "chimney pot": worn("flower_pot", ("flower_pot", 100), gone=(("flower_pot", 30), ("air", 70))),
    "iron": worn("polished_deepslate", ("polished_deepslate", 75), ("exposed_cut_copper", 25), gone=(("cobbled_deepslate", 45), ("polished_deepslate", 20), ("tuff_bricks", 35))),
    "rail": worn("iron_bars", ("iron_bars", 82), ("air", 18), gone=(("iron_bars", 45), ("air", 55))),
    "porch floor": worn("spruce_planks", ("spruce_planks", 80), ("mangrove_planks", 20), gone=(("spruce_planks", 45), ("mud_bricks", 30), ("coarse_dirt", 25))),
    "porch rail": worn("pale_oak_fence", ("pale_oak_fence", 78), ("air", 22), gone=(("pale_oak_fence", 35), ("air", 65))),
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


def look(trim, corner, base, roof, finial, often=1):
    rows = {**ROWS, "trim": trim, "corner stone": corner, "base": base, "roof": roof, "finial": finial}
    blocks = {k: {a: c for a, c in ages.items() if c != [None]} for k, ages in rows.items()}
    walls = {
        c: {
            50: [(f"{c}_concrete", 74), (f"{c}_terracotta", 26)],
            100: [(f"{c}_concrete", 46), (f"{c}_terracotta", 26), ("mud_bricks", 10), ("air", 18)],
        }
        for c in HUES
    }
    windows = {
        c: {
            0: [f"{c}_stained_glass_pane"],
            50: [(f"{c}_stained_glass_pane", 70), ("light_gray_stained_glass_pane", 30)],
            100: [(f"{c}_stained_glass_pane", 25), ("light_gray_stained_glass_pane", 20), ("air", 55)],
        }
        for c in HUES
    }
    return {"patch": 3, "often": often, "blocks": blocks, "walls": walls, "windows": windows}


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
    "Marble": look(stone("polished_calcite", "calcite", "tuff"), stone("polished_calcite_bricks", "calcite", "tuff_bricks"), GREY, SLATE, RODS),
    "Sandstone": look(stone("smooth_sandstone", "sandstone", "cobblestone"), stone("sandstone", "smooth_sandstone", "mossy_cobblestone"), stone("polished_tuff", "tuff_bricks", "tuff"), COPPER, RODS),
}
LABELS = list(PALETTES["Marble"]["blocks"])


def marks(blocks):
    """Every block's label."""
    return {k: BY[base(v)] for k, v in blocks.items() if base(v) in BY}


def grown(src, most=None, yard=False):
    g = eval(Path(f"pk/{src}.grow").read_text())
    about = {"floors": Ints(g["floors"])} if g["floors"] else {}
    about |= {k: Ints(v for part in sorted(g[a]) for v in part) for k, a in (("across", "x"), ("back", "z"), ("up", "y")) if g[a]}
    return about | ({"most floors": most} if most else {}) | ({"yard": True} if yard else {})


MOST = {"terrace": 8, "porch_house": 6, "station": 8, "glass_house": 4, "glass_house_two": 2, "glass_house_low": 1}
NAMES = ("terrace", "porch_house", "station", "clock_tower", "corner_block", "glass_house", "glass_house_two", "glass_house_low")
YARDS = ("railing_yard", "wall_yard", "garden_yard")
if all(os.path.exists(f"pk/{n}.grow") for n in (*NAMES, *YARDS)):
    BUILDINGS = {n: (n, grown(n, MOST.get(n))) for n in NAMES} | {n: (n, grown(n, yard=True)) for n in YARDS}
