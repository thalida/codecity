"""Every Victorian building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from block import block
from clock import clock
from glass import glass
from station import DEEP, WING, station
from terrace import terrace
from villa import villa

BY_FOUR = [[4 * i for i in range(n)] for n in range(10)]
SHED = -DEEP - 1
SRC = {
    "terrace": (terrace(("gable", "half", "dormer"), 4, 20), [(10, 14), (15, 24)], [(10, 13)], [(6, 9), (10, 13)], BY_FOUR[4], 8),
    "porch_house": (villa(23, 4, 25), [(6, 10), (11, 15)], [(7, 11), (12, 16)], [(6, 9), (10, 13)], BY_FOUR[4], 6),
    "station": (station(4, 5, 3), [(WING, WING + 3), (WING + 15, WING + 18)], [(SHED - 9, SHED - 5), (SHED - 4, SHED)], [(7, 10)], BY_FOUR[5], 8),
    "clock_tower": (clock(8, 13), [(-11, -8), (8, 11)], [(-11, -8), (8, 11)], [(16, 19), (20, 23), (24, 27)], BY_FOUR[8], None),
    "corner_block": (block(5, 5, 7), [(6, 11), (12, 17)], [(6, 11), (12, 17)], [(8, 11), (12, 15), (16, 19), (20, 23)], BY_FOUR[7], None),
    "glass_house": (glass(8, 4), [(1, 4), (5, 8), (24, 27), (28, 31)], [], [(8, 11), (12, 15)], BY_FOUR[4], 4),
    "glass_house_low": (glass(8, 1), [(1, 4), (5, 8), (24, 27), (28, 31)], [], [], BY_FOUR[1], 1),
}
