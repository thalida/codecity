"""What an Aetherpunk building shows a picture on: a big glowing screen with a lit edge, and vines finding their way in."""

from streets import billboard, bulbs, pieces

SCREEN = ("sea_lantern", "picture")
CASE = ("black_concrete", "board frame")
EDGE = ("pearlescent_froglight", "board light")
VINE = ("cave_vines_plant[berries=true]", "glow vines")
TIP = ("cave_vines[berries=true]", "glow vines")
KEY = {"P": SCREEN, "f": CASE, "l": EDGE, "v": VINE, "t": TIP}


def big_screen():
    return billboard(
        KEY,
        ["fffffff", "fPPPPPf", "fPPPPPf", "fPPPPPf", "fffffff", "       ", "       "],
        ["lllllll", "l     l", "l     l", "l     l", "lllllll", " v   v ", " t     "],
    )


PIECES = pieces(big_screen)
ROWS = {
    "picture": {"patch": 1, "new": ["sea_lantern"], "worn": ["black_concrete"]},
    "board frame": {"new": ["black_concrete"], "worn": ["gray_concrete"]},
    "board light": bulbs("pearlescent_froglight"),
}
