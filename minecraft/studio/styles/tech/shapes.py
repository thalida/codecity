"""Every High-tech building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from small import glass_house, mast_hall, vaults
from tall import crossed, drums, served

BY_FOUR = [[4 * i for i in range(n)] for n in range(14)]
SRC = {  # one bay of the frame repeats, so posts and crosses always meet
    "glass_house_low": (glass_house(1), [(7, 12)], [(7, 12)], [], BY_FOUR[1], 1),
    "glass_house": (glass_house(3), [(7, 12)], [(7, 12)], [(6, 9)], BY_FOUR[3], 5),
    "vaults_low": (vaults(1), [(9, 16)], [(7, 12)], [], BY_FOUR[1], 1),
    "vaults": (vaults(3), [(9, 16)], [(7, 12)], [(6, 9)], BY_FOUR[3], 4),
    "mast_hall": (mast_hall(3), [(8, 15)], [(9, 11)], [(6, 9)], BY_FOUR[3], 6),
    "served": (served(5), [(7, 12)], [(9, 14)], [(8, 11), (12, 15)], BY_FOUR[5], 16),
    "drums": (drums(5), [(13, 15)], [(12, 14)], [(8, 11), (12, 15)], BY_FOUR[5], 24),
    "crossed": (crossed(), [(10, 18)], [(10, 18)], [(4, 11), (12, 15)], BY_FOUR[6], None),
}

if __name__ == "__main__":
    import os

    os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/pk"))
    from tkit import save

    for i, (b, *_) in enumerate(SRC.values()):
        save(b, f"ta{i}")
