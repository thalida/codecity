"""What a high-tech building shows a picture on: a thin screen set into its wall."""

from street import turned
from streets import billboard, pieces

SCREEN = ("sea_lantern", "picture")
STEEL = ("light_gray_concrete", "board frame")
STRIP = ("verdant_froglight", "board light")
KEY = {"P": SCREEN, "f": STEEL, "l": STRIP}


def wall_screen():
    """One line of light runs under it."""
    return billboard(KEY, ["fffff", "fPPPf", "fPPPf", "fPPPf", "fffff", "lllll"])


PIECES = pieces(wall_screen)
ROWS = {
    "picture": {"patch": 1, "new": ["sea_lantern"], "worn": ["gray_concrete"]},
    "board frame": {"new": ["light_gray_concrete"], "worn": [("andesite", 57), ("tuff", 43)]},
    "board light": turned("verdant_froglight"),
}
