"""The Modern pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from packing import every, look, onward, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': 'end_rod', 'worn': False},
    {'particle': 'ash', 'worn': True},
    {'particle': '{"type":"dust","color":[0.55,0.27,0.1],"scale":0.8}', 'worn': True},
]
MORE, ERA = {"name": "Modern", "icon": "minecraft:sea_lantern", "color": "#58cbe8", "beside": 5, "air": AIR, "light": "#c4e4ff", "music": "music.end", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.resonate", "particle": "end_rod"}], "arrival": {"sound": "block.note_block.pling", "notes": [0, 7], "apart": 0.2, "fades": 0.8}}, 4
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
LABELS = list(PALETTES["Steel"]["blocks"])
MOST = {"glass_house_low": 1, "glass_house": 5, "vaults_low": 1, "vaults": 4, "mast_hall": 6, "served": 16, "drums": 24, "capsule": 1, "workshop": 3, "gallery": 12}
NAMES = ("glass_house_low", "glass_house", "vaults_low", "vaults", "mast_hall", "served", "drums", "crossed", "capsule", "workshop", "lift_house", "stair_house", "gallery", "rounded")
BUILDINGS = every(NAMES, MOST)

# What lies in the holes of an old road.
HOLES = street.HOLES
STREETS = street.PIECES | boards.PIECES
ROAD_LABELS = [*street.LABELS, *boards.ROWS]
for p in PALETTES.values():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS})
# Aetherpunk comes closer: the first pink lights, dark curbs, then dark stone from the ground up, and the frame at last.
TILES = worn("deepslate_tiles", ("cracked_deepslate_tiles", 50), ("cobbled_deepslate", 50))
PALETTES["Next"] = onward({
    "garden light": {"new": ["pearlescent_froglight"], "worn": ["gray_concrete"]},
    "ground light": street.falls(street.turned("pearlescent_froglight"), HOLES),
    "curb": {"patch": 2, "new": ["polished_blackstone_slab"], "worn": ["cobbled_deepslate_slab"]},
    "slats": worn("black_concrete", "gray_concrete"),
    "panel": worn("gray_concrete", "tuff"),
    "road edge": {"patch": 3, "new": ["black_concrete"], "worn": ["cobbled_deepslate"]},
    "foot": stone("polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "blackstone"),
    "road": street.mossy(["polished_deepslate"], [("polished_deepslate", 35), ("cobbled_deepslate", 65)]),
    "stair": stone("polished_deepslate", "deepslate_bricks", "cobbled_deepslate"),
    "gate rib": TILES,
    "frame": TILES,
})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("grille",), "small": True, "fill": ("wall color", "panel")},
    "side": {"off": ("grille",)},
}
