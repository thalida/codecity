"""Every Art deco building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from corner import corner
from court import court
from dkit import tidy
from slab import slab
from stepped import stepped
from tower import tower

BY_FOUR = [[4 * i for i in range(n)] for n in range(14)]
SRC = {  # nothing that repeats upward may hold a canopy, a roof edge or a part's top
    "corner_house": (corner(3), [(7, 10), (12, 14)], [(4, 6), (7, 10)], [(6, 9)], BY_FOUR[3], 4),
    "corner_house_low": (corner(1), [(7, 10), (12, 14)], [(4, 6), (7, 10)], [], BY_FOUR[1], 1),
    "stepped_house": (stepped(4), [(2, 5), (20, 23)], [(8, 11)], [(6, 9), (10, 13)], BY_FOUR[4], 7),
    "court": (court(5), [(5, 8), (24, 27)], [(8, 11)], [(6, 9), (10, 13)], BY_FOUR[5], 12),
    "office": (slab(4, 8), [(2, 3), (10, 11), (19, 20), (27, 28)], [(8, 9)], [(9, 12), (19, 22), (23, 26)], BY_FOUR[8], None),
    "tower": (tower((4, 10, 11, 12)), [(8, 10), (18, 20)], [(8, 10), (18, 20)], [(19, 22), (23, 26), (29, 32), (33, 36)], BY_FOUR[12], None),
}

for drawn, *_ in SRC.values():
    tidy(drawn)

if __name__ == "__main__":
    from dkit import save

    os_path = __import__("os").path
    __import__("os").chdir(os_path.join(os_path.dirname(os_path.abspath(__file__)), "../../build/pk"))
    for name, shape in {"da": corner(1), "db": corner(3), "dc": stepped(2), "dd": stepped(4), "de": court(5), "df": slab(4, 7), "dg": tower((4, 10, 11, 12))}.items():
        save(tidy(shape), name)
