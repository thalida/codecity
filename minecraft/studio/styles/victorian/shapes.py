"""Every Victorian building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from block import block
from flats import flats
from house import house
from terrace import terrace
from villa import villa

BY_FOUR = [[4 * i for i in range(n)] for n in range(10)]
SRC = {
    "terrace": (terrace(("gable", "half", "dormer"), 4, 20), [(10, 14), (15, 24)], [(10, 13)], [(6, 9), (10, 13)], BY_FOUR[4], 8),
    "porch_house": (villa(23, 4, 25), [(6, 10), (11, 15)], [(7, 11), (12, 16)], [(6, 9), (10, 13)], BY_FOUR[4], 6),
    "corner_block": (block(5, 5, 7), [(6, 11), (12, 17)], [(6, 11), (12, 17)], [(8, 11), (12, 15), (16, 19), (20, 23)], BY_FOUR[7], None),
    "bay_house": (house(4), [(8, 11), (17, 20)], [(10, 13)], [(6, 9), (10, 13)], BY_FOUR[4], 6),
    "bay_house_low": (house(1), [(8, 11), (17, 20)], [(10, 13)], [], BY_FOUR[1], 1),
    "flats": (flats(5, 5, 8), [(6, 11), (18, 23)], [(6, 11), (12, 17)], [(9, 12), (13, 16), (17, 20)], BY_FOUR[8], None),
}
