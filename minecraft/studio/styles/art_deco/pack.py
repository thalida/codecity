"""Every Art deco building as blocks, labels and repeats for the pack writer."""

from art_deco import BY
from shapes import SRC
from packing import write  # noqa: I001

for name, (b, x, z, y, floors, _) in SRC.items():
    write(name, b.d, BY, x, z, y, floors)
