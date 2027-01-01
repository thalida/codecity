"""The High-tech pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from packing import EARLY, LATE, MIDDLE, every, for_part, look, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': 'end_rod', 'new': 0.08, 'old': 0},
    {'particle': 'ash', 'new': 0, 'old': 0.6},
    {'particle': '{"type":"dust","color":[0.55,0.27,0.1],"scale":0.8}', 'new': 0, 'old': 0.6},
]
MORE, ERA = {"name": "Modern", "icon": "minecraft:sea_lantern", "color": "#58cbe8", "beside": 5, "air": AIR, "light": "#c4e4ff", "music": "music.end", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.resonate", "loud": 0.35, "particle": "end_rod"}], "arrival": {"sound": "block.note_block.pling", "notes": [0, 7], "apart": 0.2, "fades": 0.8, "loud": 0.18}}, 4
BY = {
    "cyan_concrete": "wall color",
    "cyan_stained_glass_pane": "window",
    "iron_block": "frame",
    "smooth_stone": "beam",
    "light_gray_concrete": "panel",
    "gray_concrete": "slats",
    "polished_tuff": "foot",
    "polished_andesite": "stair",
    "iron_bars": "rail",
    "iron_trapdoor": "grille",
    "sea_lantern": "garden light",
    "amethyst_block": "crystal",
}
ROWS = {
    "beam": stone("smooth_stone", "stone", "cobblestone"),
    "panel": worn("light_gray_concrete", "andesite"),
    "slats": worn("gray_concrete", "deepslate_tiles"),
    "foot": stone("polished_tuff", "tuff", "cobblestone"),
    "stair": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars"),
    "grille": worn("iron_trapdoor"),
    "crystal": {"new": ["amethyst_block"], **street.ROWS["crystal"]},
    "garden light": {"worn": ["gray_concrete"]},
}


def palette(frame):
    return look({**ROWS, "frame": frame})


# Bare gray metal, never white: white trim is what the era before it has.
STEEL = worn("light_gray_concrete", ("polished_andesite", 51), ("andesite", 49))
ZINC = stone("smooth_stone", "stone", "andesite")
PALETTES = {"Steel": palette(STEEL), "Zinc": palette(ZINC)}
PALETTES = {name: for_part(p, MIDDLE) for name, p in PALETTES.items()}
# Cream stone between the steel, still lit in amber.
PALETTES["Early"] = for_part(
    PALETTES["Steel"],
    EARLY,
    panel=stone("smooth_sandstone", "sandstone", "end_stone_bricks"),
    garden_light={"new": ["ochre_froglight"], "worn": ["gray_concrete"]},
)
# The panels between the steel go dark, and the first pink lights come on.
PALETTES["Late"] = for_part(
    PALETTES["Steel"],
    LATE,
    panel=worn("gray_concrete", "tuff"),
    slats=worn("black_concrete", "gray_concrete"),
    garden_light={"new": ["pearlescent_froglight"], "worn": ["gray_concrete"]},
)
LABELS = list(PALETTES["Steel"]["blocks"])
MOST = {"glass_house_low": 1, "glass_house": 5, "vaults_low": 1, "vaults": 4, "mast_hall": 6, "served": 16, "drums": 24, "capsule": 1, "workshop": 3, "gallery": 12}
NAMES = ("glass_house_low", "glass_house", "vaults_low", "vaults", "mast_hall", "served", "drums", "crossed", "capsule", "workshop", "lift_house", "stair_house", "gallery", "rounded")
BUILDINGS = every(NAMES, MOST)

# What lies in the holes of an old road.
HOLES = "andesite_slab"
STREETS = street.PIECES | boards.PIECES
ROAD_LABELS = [*street.LABELS, *boards.ROWS]
for name, p in PALETTES.items():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS, **street.PARTS.get(name, {})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("grille",), "small": True, "fill": ("wall color", "panel")},
    "side": {"off": ("grille",)},
}
