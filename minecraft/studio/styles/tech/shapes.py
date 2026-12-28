"""Every High-tech building with its repeats, counted as drawn: across, back, up, where floors start, most floors."""

from little import capsule, lift_house, stair_house, workshop
from middle import gallery, rounded
from small import glass_house, mast_hall, vaults
from tall import crossed, drums, served

BY_FOUR = [[4 * i for i in range(n)] for n in range(14)]


def low(b, x, z, y, n, most):
    """The little ones have their floor in the ground, one row lower than they are drawn."""
    b.d = {(i, j - 1, k): v for (i, j, k), v in b.d.items()}
    return b, x, z, [(p - 1, q - 1) for p, q in y], [f - 1 for f in BY_FOUR[n]], most


LITTLE = {
    "capsule": low(capsule(), [], [(2, 4)], [], 1, 1),
    "workshop": low(workshop(2), [(7, 12)], [(2, 4)], [(4, 7)], 2, 3),
    "lift_house": low(lift_house(4), [], [], [(4, 7), (8, 11)], 4, None),
    "stair_house": low(stair_house(4), [(8, 11)], [(1, 3)], [(4, 7), (8, 11)], 4, None),
    "gallery": low(gallery(3), [(1, 3), (16, 18)], [(3, 5)], [(4, 7), (8, 11)], 3, 12),
    "rounded": low(rounded(3), [(5, 7), (12, 14)], [(5, 8)], [(4, 7), (8, 11)], 3, None),
}
SRC = {  # one bay of the frame repeats, so posts and crosses always meet
    "glass_house_low": (glass_house(1), [(7, 12)], [(7, 12)], [], BY_FOUR[1], 1),
    "glass_house": (glass_house(3), [(7, 12)], [(7, 12)], [(6, 9)], BY_FOUR[3], 5),
    "vaults_low": (vaults(1), [(9, 16)], [(7, 12)], [], BY_FOUR[1], 1),
    "vaults": (vaults(3), [(9, 16)], [(7, 12)], [(6, 9)], BY_FOUR[3], 4),
    "mast_hall": (mast_hall(3), [(8, 15)], [(9, 11)], [(6, 9)], BY_FOUR[3], 6),
    "served": (served(5), [(7, 12)], [(9, 14)], [(8, 11), (12, 15)], BY_FOUR[5], 16),
    "drums": (drums(5), [(13, 15)], [(12, 14)], [(8, 11), (12, 15)], BY_FOUR[5], 24),
    "crossed": (crossed(), [(7, 18)], [(7, 18)], [(4, 15), (16, 19)], BY_FOUR[8], None),
    **LITTLE,
}

if __name__ == "__main__":
    import os

    os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/pk"))
    from tkit import save

    for i, (b, *_) in enumerate(SRC.values()):
        save(b, f"ta{i}")
