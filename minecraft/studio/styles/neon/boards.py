"""What a neon building shows a picture on: a big glowing screen with a lit edge, and vines finding their way in."""

from streets import billboard, board_lights, pieces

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
    "picture": {"patch": 1, 0: ["sea_lantern"], 50: [("sea_lantern", 80), ("gray_concrete", 20)], 100: [("sea_lantern", 25), ("black_concrete", 75)]},
    "board frame": {0: ["black_concrete"], 100: [("black_concrete", 80), ("gray_concrete", 20)]},
    "board light": board_lights("pearlescent_froglight"),
}
