"""Every Victorian building as blocks, labels and repeats for the pack writer."""

from shapes import SRC
from victorian import BY
from packing import write  # noqa: I001

for name, (b, x, z, y, floors, _) in SRC.items():
    write(name, b.d, BY, x, z, y, floors)
