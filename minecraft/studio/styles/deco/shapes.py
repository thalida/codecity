"""Every Art deco building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from corner import corner
from court import court
from slab import slab
from stepped import stepped
from tower import tower

BY_FOUR = [[4 * i for i in range(n)] for n in range(14)]
SRC = {
    "corner_house": (corner(3), [(7, 10), (12, 14)], [(4, 6), (7, 10)], [(5, 8)], BY_FOUR[3], 4),
    "stepped_house": (stepped(4), [(2, 5), (20, 23)], [(8, 11)], [(5, 8), (9, 12)], BY_FOUR[4], 7),
    "court": (court(5), [(5, 8), (24, 27)], [(8, 11)], [(5, 8), (9, 12)], BY_FOUR[5], 12),
    "office": (slab(4, 7), [(2, 3), (10, 11), (23, 24)], [(8, 9)], [(5, 8), (9, 12), (17, 20), (21, 24)], BY_FOUR[7], None),
    "tower": (tower((4, 10, 11, 12)), [(11, 13), (15, 17)], [(11, 13), (15, 17)], [(5, 8), (9, 12), (17, 20), (21, 24), (29, 32), (33, 36)], BY_FOUR[12], None),
}

if __name__ == "__main__":
    from dkit import save

    os_path = __import__("os").path
    __import__("os").chdir(os_path.join(os_path.dirname(os_path.abspath(__file__)), "../../build/pk"))
    for name, shape in {"da": corner(1), "db": corner(3), "dc": stepped(2), "dd": stepped(4), "de": court(5), "df": slab(4, 7), "dg": tower((4, 10, 11, 12))}.items():
        save(shape, name)
