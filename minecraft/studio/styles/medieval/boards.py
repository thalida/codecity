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
WOOD = {0: ["spruce_log"], 50: [("spruce_log", 65), ("dark_oak_log", 35)], 100: [("spruce_log", 25), ("dark_oak_log", 75)]}
ROWS = {
    "picture": {"patch": 1, 0: ["white_wool"], 50: [("white_wool", 75), ("light_gray_wool", 25)], 100: [("white_wool", 45), ("light_gray_wool", 55)]},
    "board beam": {0: ["stripped_spruce_log"], 50: [("stripped_spruce_log", 55), ("spruce_log", 45)], 100: [("spruce_log", 45), ("dark_oak_log", 55)]},
    "board post": WOOD,
    "board shelf": {0: ["spruce_planks"], 50: [("spruce_planks", 60), ("dark_oak_planks", 40)], 100: [("spruce_planks", 15), ("dark_oak_planks", 65), ("air", 20)]},
    "board lamp": lanterns(),
}
