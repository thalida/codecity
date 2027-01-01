"""What a medieval house hangs a picture on: a painted cloth on a beam, or a board between two posts."""

from streets import billboard, lanterns, pieces

CLOTH = ("white_wool", "picture")
WALL = ("cyan_concrete", "wall color")
BEAM = ("stripped_spruce_log[axis=x]", "board beam")
POST = ("spruce_log[axis=y]", "board post")
BAR = ("spruce_log[axis=x]", "board post")
SHELF = ("spruce_slab[type=top]", "board shelf")
LAMP = ("lantern[hanging=true]", "board lamp")
KEY = {"P": CLOTH, "w": WALL, "B": BEAM, "f": POST, "b": BAR, "s": SHELF, "l": LAMP}


def hung_cloth():
    """The beam sticks out over the cloth, with a lantern on each end."""
    return billboard(
        KEY,
        ["bbbbb", "wwwww", "wwwww", "wwwww", " www "],
        ["BBBBB", " PPP ", " PPP ", " PPP ", " sss "],
        ["B   B", "l   l", "     ", "     ", "     "],
    )


def painted_board():
    r = billboard(
        KEY,
        ["bbbbb", "fwwwf", "fwwwf", "fwwwf", "bbbbb"],
        ["BBBBB", "fPPPf", "fPPPf", "fPPPf", "sssss"],
    )
    return r


PIECES = pieces(hung_cloth, painted_board)
WOOD = {"new": ["spruce_log"], "worn": ["dark_oak_log"]}
ROWS = {
    "picture": {"patch": 1, "new": ["white_wool"], "worn": ["light_gray_wool"]},
    "board beam": {"new": ["stripped_spruce_log"], "worn": [("spruce_log", 45), ("dark_oak_log", 55)]},
    "board post": WOOD,
    "board shelf": {"new": ["spruce_planks"], "worn": ["dark_oak_planks"]},
    "board lamp": lanterns(),
}
