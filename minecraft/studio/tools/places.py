"""places.py BEFORE AFTER
Says which parts of the test cities changed between two lists from `just mc-places`, and which blocks there are more
or fewer of. Fails if anything did."""

import ast
import re
import sys
from collections import Counter

SHOWN = 12


def read(path):
    """Each chunk's number and blocks, by city and chunk."""
    out = {}
    for line in open(path):
        city, where, *rest = line.rstrip("\n").split(" | ")
        kinds = ast.literal_eval(re.sub(r"([\w.]+)=", r"'\1':", rest[1])) if len(rest) > 1 else {}
        out[city, where] = rest[0], Counter(kinds)
    return out


def main():
    before, after = (read(p) for p in sys.argv[1:3])
    moved = [k for k in before.keys() | after.keys() if before.get(k, ("",))[0] != after.get(k, ("",))[0]]
    for city in sorted({c for c, _ in before.keys() | after.keys()}):
        here = [k for k in moved if k[0] == city]
        print(f"{city}: {len(here)} of {sum(k[0] == city for k in after)} parts changed")
        more = Counter()
        for k in here:
            more.update(after.get(k, ("", Counter()))[1])
            more.subtract(before.get(k, ("", Counter()))[1])
        for block, n in sorted(more.items(), key=lambda e: -abs(e[1]))[:SHOWN]:
            if n:
                print(f"  {n:+} {block}")
    sys.exit(bool(moved))


if len(sys.argv) != 3:
    sys.exit(__doc__)
main()
