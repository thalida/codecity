"""What a high-tech building shows a picture on: a thin screen set into its wall."""

from streets import billboard, board_lights, pieces

SCREEN = ("sea_lantern", "picture")
STEEL = ("light_gray_concrete", "board frame")
STRIP = ("verdant_froglight", "board light")
KEY = {"P": SCREEN, "f": STEEL, "l": STRIP}


def wall_screen():
    """One line of light runs under it."""
    return billboard(KEY, ["fffff", "fPPPf", "fPPPf", "fPPPf", "fffff", "lllll"])


PIECES = pieces(wall_screen)
ROWS = {
    "picture": {"patch": 1, 0: ["sea_lantern"], 50: [("sea_lantern", 80), ("gray_concrete", 20)], 100: [("sea_lantern", 25), ("gray_concrete", 75)]},
    "board frame": {0: ["light_gray_concrete"], 50: [("light_gray_concrete", 70), ("andesite", 30)], 100: [("light_gray_concrete", 30), ("andesite", 40), ("tuff", 30)]},
    "board light": board_lights("verdant_froglight"),
}
