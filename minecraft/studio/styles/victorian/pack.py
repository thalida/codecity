"""Every Victorian building as blocks, labels and repeats for the pack writer."""

import os

from shapes import SRC
from victorian import marks
from vkit import late


def write(name, blocks, x=(), z=(), y=(), floors=(), pieces=None):
    lo = [min(k[i] for k in blocks) for i in range(3)]
    at = {tuple(k[i] - lo[i] for i in range(3)): v for k, v in blocks.items()}
    rows = sorted(at.items(), key=lambda e: (late(e[1]), e[0][1]))
    os.makedirs("pk", exist_ok=True)
    with open(f"pk/{name}.run", "w") as f:
        f.writelines("%d %d %d minecraft:%s\n" % (*k, v) for k, v in rows)
    with open(f"pk/{name}.marks", "w") as f:
        f.writelines("%d %d %d %s\n" % (*k, v) for k, v in marks(at).items())
    if pieces is not None:
        with open(f"pk/{name}.pieces", "w") as f:
            f.writelines("%d %d %d %d\n" % (*(k[i] - lo[i] for i in range(3)), n) for k, n in pieces.items())
    moved = lambda parts, i: [(a - lo[i], c - lo[i]) for a, c in parts]  # noqa: E731
    grow = {"x": moved(x, 0), "z": moved(z, 2), "y": moved(y, 1), "floors": [f - lo[1] for f in floors], "below": -lo[1]}
    with open(f"pk/{name}.grow", "w") as f:
        f.write(repr(grow) + "\n")
    print(name, len(at))


if __name__ == "__main__":
    for name, (b, x, z, y, floors, _) in SRC.items():
        write(name, b.d, x, z, y, floors)
