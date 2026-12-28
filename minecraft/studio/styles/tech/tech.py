"""The High-tech pack: which buildings, what every block is, and what each palette and age turns it into."""

import os
import sys

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../shared"))
import boards  # noqa: E402
import street  # noqa: E402
from packing import EARLY, LATE, MIDDLE, Ints, every, for_part, look, stone, worn  # noqa: E402,F401

AIR = [
    {'particle': 'end_rod', 'new': 0.08, 'old': 0},
    {'particle': 'ash', 'new': 0, 'old': 0.6},
    {'particle': '{"type":"dust","color":[0.55,0.27,0.1],"scale":0.8}', 'new': 0, 'old': 0.6},
]
MORE, AGES = {"beside": 5, "air": AIR, "light": "#c4e4ff", "music": "music.end", "touch": [{"blocks": "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster", "sound": "block.amethyst_block.resonate", "loud": 0.35, "particle": "end_rod"}], "arrival": {"sound": "block.note_block.pling", "notes": [0, 7], "apart": 0.2, "fades": 0.8, "loud": 0.18}}, (11, 36)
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
    "panel": worn("light_gray_concrete", ("light_gray_concrete", 70), ("andesite", 30), gone=(("light_gray_concrete", 32), ("andesite", 60), ("air", 8))),
    "slats": worn("gray_concrete", ("gray_concrete", 100), gone=(("gray_concrete", 55), ("deepslate_tiles", 45))),
    "foot": stone("polished_tuff", "tuff", "cobblestone"),
    "stair": stone("polished_andesite", "andesite", "cobblestone"),
    "rail": worn("iron_bars", ("iron_bars", 80), ("air", 20), gone=(("iron_bars", 75), ("air", 25))),
    "grille": worn("iron_trapdoor", ("iron_trapdoor", 85), ("air", 15), gone=(("iron_trapdoor", 70), ("air", 30))),
    "crystal": {0: ["amethyst_block"], **street.ROWS["crystal"]},
    "garden light": {50: [("sea_lantern", 60), ("light_gray_concrete", 40)], 100: ["gray_concrete"]},
}


def palette(frame, pipe):
    return look({**ROWS, "frame": frame})


# Steel dulls and the white paint of the other one flakes, both to pale stone.
STEEL = worn("iron_block", ("iron_block", 62), ("polished_diorite", 38), gone=(("iron_block", 22), ("polished_diorite", 40), ("andesite", 38)))
WHITE = worn("smooth_quartz", ("smooth_quartz", 62), ("polished_diorite", 38), gone=(("smooth_quartz", 20), ("polished_diorite", 38), ("diorite", 42)))
QUARTZ = stone("smooth_quartz", "polished_diorite", "diorite")
PALETTES = {"Steel": palette(STEEL, QUARTZ), "White": palette(WHITE, QUARTZ)}
PALETTES = {name: for_part(p, MIDDLE) for name, p in PALETTES.items()}
# Cream stone between the steel, still lit in amber.
PALETTES["Early"] = for_part(
    PALETTES["Steel"],
    EARLY,
    panel=stone("smooth_sandstone", "sandstone", "end_stone_bricks"),
    garden_light={0: ["ochre_froglight"], 50: [("ochre_froglight", 60), ("light_gray_concrete", 40)], 100: ["gray_concrete"]},
)
# The panels between the steel go dark, and the first pink lights come on.
PALETTES["Late"] = for_part(
    PALETTES["Steel"],
    LATE,
    panel=worn("gray_concrete", ("gray_concrete", 80), ("tuff", 20), gone=(("gray_concrete", 50), ("tuff", 50))),
    slats=worn("black_concrete", ("black_concrete", 100), gone=(("black_concrete", 80), ("gray_concrete", 20))),
    garden_light={0: ["pearlescent_froglight"], 50: [("pearlescent_froglight", 50), ("gray_concrete", 50)], 100: ["gray_concrete"]},
)
LABELS = list(PALETTES["Steel"]["blocks"])
MOST = {"glass_house_low": 1, "glass_house": 5, "vaults_low": 1, "vaults": 4, "mast_hall": 6, "served": 16, "drums": 24, "capsule": 1, "workshop": 3, "gallery": 12}
NAMES = ("glass_house_low", "glass_house", "vaults_low", "vaults", "mast_hall", "served", "drums", "crossed", "capsule", "workshop", "lift_house", "stair_house", "gallery", "rounded")
BUILDINGS = every(NAMES, MOST)

STREETS = street.PIECES | boards.PIECES
ROAD_LABELS = [*street.LABELS, *boards.ROWS]
for name, p in PALETTES.items():
    p["blocks"].update({**street.rows(p["blocks"]), **boards.ROWS, **street.PARTS.get(name, {})})

# The front is the side to find, so the others are plainer: what goes, what turns to plain wall, and smaller windows.
PLAIN = {
    "back": {"off": ("grille",), "small": True, "fill": ("wall color", "panel")},
    "side": {"off": ("grille",)},
}
