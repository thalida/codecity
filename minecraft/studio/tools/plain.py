"""plain.py NAME ... : copies grown plots as NAME-plain, all in one material, to compare shapes without color."""

import re
import sys

from common import PLOTS

SMALL = r"trapdoor|_door|button|lever|torch|lantern|carpet|flower|fern|grass$|bush|_rod|sign|banner|chain"


def plain(block):
    name, _, state = block.removeprefix("minecraft:").partition("[")
    state = state and "[" + state
    if name.endswith("_stairs"):
        return "smooth_quartz_stairs" + state
    if name.endswith("_slab"):
        return "smooth_quartz_slab" + state
    if re.search(r"_wall$|fence|bars|pane", name):
        return "diorite_wall"
    return name + state if re.search(SMALL, name) or name in ("light", "water") else "smooth_quartz"


for name in sys.argv[1:]:
    head, *rows = (PLOTS / f"{name}.txt").read_text().splitlines()
    split = [row.split(" ", 3) for row in rows]
    out = [f"{x} {y} {z} minecraft:{plain(b)}" if int(y) > 0 else f"{x} {y} {z} {b}" for x, y, z, b in split]
    (PLOTS / f"{name}-plain.txt").write_text("\n".join([head, *out]) + "\n")
