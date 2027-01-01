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
    "picture": {"patch": 1, "new": ["white_terracotta"], "worn": ["light_gray_terracotta"]},
    "board frame": {"new": ["dark_oak_planks"], "worn": ["spruce_planks"]},
    "board lamp": lanterns(),
}
