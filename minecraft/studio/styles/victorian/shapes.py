"""Every Victorian building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from block import block
from flats import flats
from house import house
from middle import cottage, works
from slim import bay_tower, galleries
from terrace import terrace
from tiny import glasshouse, kiosk, shop
from villa import villa

BY_FOUR = [[4 * i for i in range(n)] for n in range(10)]
SRC = {
    "terrace": (terrace(("gable", "half", "gable"), 4, 20), [(10, 14), (15, 24)], [(7, 11)], [(6, 9), (10, 13)], BY_FOUR[4], 8),
    "porch_house": (villa(23, 4, 23), [(6, 10), (11, 15)], [(6, 10), (11, 15)], [(7, 10), (11, 14)], BY_FOUR[4], 6),
    "corner_block": (block(5, 5, 7), [(1, 6), (11, 16)], [(6, 11), (12, 17)], [(8, 11), (12, 15), (16, 19), (20, 23)], BY_FOUR[7], None),
    "bay_house": (house(4), [(8, 11), (17, 20)], [(7, 11)], [(6, 9), (10, 13)], BY_FOUR[4], 6),
    "bay_house_low": (house(1), [(8, 11), (17, 20)], [(7, 11)], [], BY_FOUR[1], 1),
    "flats": (flats(5, 5, 7), [(6, 11), (18, 23)], [(6, 11), (12, 17)], [(8, 11), (12, 15), (16, 19)], BY_FOUR[7], None),
    "kiosk": (kiosk(2), [], [], [(3, 6)], BY_FOUR[2], 2),
    "shop": (shop(2, 0), [], [(4, 6)], [(5, 8)], [0, 5], 3),
    "corner_shop": (shop(2, 2), [(9, 11)], [(4, 6)], [(5, 8)], [0, 5], 3),
    "glasshouse": (glasshouse(2, 0), [], [(1, 3), (4, 6)], [(4, 7)], BY_FOUR[2], 2),
    "glasshouse_wide": (glasshouse(2, 2), [(-3, -1), (9, 11)], [(1, 3), (4, 6)], [(4, 7)], BY_FOUR[2], 2),
    "bay_tower": (bay_tower(4, 1), [(1, 3), (11, 13)], [(1, 3)], [(7, 10), (11, 14)], BY_FOUR[4], None),
    "galleries": (galleries(4, 2), [(4, 7)], [(4, 6)], [(7, 10), (11, 14)], BY_FOUR[4], None),
    "cottage": (cottage(3, 1), [(7, 10)], [(4, 6)], [(6, 9)], BY_FOUR[3], 5),
    "cottage_low": (cottage(1, 1), [(7, 10)], [(4, 6)], [], BY_FOUR[1], 1),
    "works": (works(3, 3), [(5, 9)], [(2, 5)], [(3, 6), (7, 10)], BY_FOUR[3], 12),
}
