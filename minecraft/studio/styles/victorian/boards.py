"""What a Victorian building hangs a picture on: an advert painted on boards, in a dark wood frame."""

from streets import billboard, lanterns, pieces

PAINT = ("white_terracotta", "picture")
WALL = ("cyan_concrete", "wall color")
WOOD = ("dark_oak_planks", "board frame")
EAVE = ("dark_oak_stairs[facing=north,half=top]", "board frame")
SILL = ("dark_oak_slab[type=top]", "board frame")
LAMP = ("lantern[hanging=true]", "board lamp")
KEY = {"P": PAINT, "w": WALL, "f": WOOD, "e": EAVE, "s": SILL, "l": LAMP}


def painted_advert():
    """Gas lamps hang from its cornice, one at each side."""
    return billboard(
        KEY,
        ["fffffff", "fwwwwwf", "fwwwwwf", "fwwwwwf", "fffffff"],
        ["fffffff", "fPPPPPf", "fPPPPPf", "fPPPPPf", "fffffff"],
        ["eeeeeee", "l     l", "       ", "       ", "sssssss"],
    )


PIECES = pieces(painted_advert)
ROWS = {
    "picture": {"patch": 1, 0: ["white_terracotta"], 50: [("white_terracotta", 80), ("light_gray_terracotta", 20)], 100: [("white_terracotta", 45), ("light_gray_terracotta", 55)]},
    "board frame": {0: ["dark_oak_planks"], 50: [("dark_oak_planks", 80), ("spruce_planks", 20)], 100: [("dark_oak_planks", 50), ("spruce_planks", 38), ("air", 12)]},
    "board lamp": lanterns(),
}
