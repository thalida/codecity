"""What an Art deco building hangs a picture on: a poster in a stepped gold frame, lit from above."""

from streets import billboard, bulbs, pieces

POSTER = ("white_concrete", "picture")
WALL = ("cyan_concrete", "wall color")
GOLD = ("gold_block", "gold")
STONE = ("smooth_quartz", "board stone")
STEP = ("smooth_quartz_slab[type=bottom]", "board stone")
FOOT = ("smooth_quartz_slab[type=top]", "board stone")
GLOW = ("ochre_froglight", "board light")
KEY = {"P": POSTER, "w": WALL, "g": GOLD, "q": STONE, "s": STEP, "t": FOOT, "L": GLOW}


def poster():
    return billboard(
        KEY,
        ["  qqq  ", " qqqqq ", "ggggggg", "gPPPPPg", "gPPPPPg", "gPPPPPg", "ggggggg", " qqqqq "],
        ["  sss  ", " qLqLq ", "ggggggg", "g     g", "g     g", "g     g", "ggggggg", " ttttt "],
    )


PIECES = pieces(poster)
ROWS = {
    "picture": {"patch": 1, "new": ["white_concrete"], "worn": [("light_gray_concrete", 64), ("gray_concrete", 36)]},
    "board stone": {"new": ["smooth_quartz"], "worn": [("polished_diorite", 49), ("diorite", 51)]},
    "board light": bulbs("ochre_froglight"),
}
