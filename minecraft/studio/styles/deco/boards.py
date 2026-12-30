"""What an Art deco building hangs a picture on: a poster in a stepped gold frame, lit from above."""

from streets import billboard, board_lights, pieces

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
    "picture": {"patch": 1, 0: ["white_concrete"], 50: [("white_concrete", 75), ("light_gray_concrete", 25)], 100: [("white_concrete", 30), ("light_gray_concrete", 45), ("gray_concrete", 25)]},
    "board stone": {0: ["smooth_quartz"], 50: [("smooth_quartz", 68), ("polished_diorite", 32)], 100: [("smooth_quartz", 22), ("polished_diorite", 38), ("diorite", 40)]},
    "board light": board_lights("ochre_froglight"),
}
