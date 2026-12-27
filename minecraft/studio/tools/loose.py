"""loose.py NAME ... : lists the parts of grown plots that rest on nothing, such as a full block over a
low slab. It only points at them: a lamp on a chain is a mistake, a floating house may be the idea."""

import sys

from common import load_plot

SIDES = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]


def halves(block):
    """The lower and upper half of a block's space, and whether it fills each."""
    if "_slab" not in block or "type=double" in block:
        return True, True
    return ("type=top" not in block, "type=top" in block)


def touch(blocks, a, b):
    (low, high), (low2, high2) = halves(blocks[a]), halves(blocks[b])
    if a[1] == b[1]:
        return low and low2 or high and high2
    return high and low2 if b[1] > a[1] else low and high2


def spread(blocks, start):
    seen, queue = set(start), list(start)
    while queue:
        x, y, z = here = queue.pop()
        for i, j, k in SIDES:
            there = (x + i, y + j, z + k)
            if there in blocks and there not in seen and touch(blocks, here, there):
                seen.add(there)
                queue.append(there)
    return seen


if __name__ == "__main__":
    if not sys.argv[1:]:
        sys.exit(__doc__)
    for name in sys.argv[1:]:
        _, blocks = load_plot(name)
        blocks = {at: b for at, b in blocks.items() if not b.startswith("minecraft:light[")}
        rest = set(blocks) - spread(blocks, [at for at in blocks if at[1] <= 0])
        found = []
        while rest:
            part = spread(blocks, [next(iter(rest))])
            rest -= part
            kinds = sorted({blocks[at].removeprefix("minecraft:").split("[")[0] for at in part})
            found.append((len(part), min(part, key=lambda at: at[1]), kinds))
        print(f"{name}: {len(found)} loose")
        for count, at, kinds in sorted(found, reverse=True):
            print(f"   {count} blocks from {at}: {', '.join(kinds)}")
