"""roads.py OUT.png STYLE[:PALETTE] ... : every road of a style from above with the game's own textures: new, half
worn and very worn. Prints how busy each is: how much neighboring blocks differ in lightness, from 0 to 100."""

import gzip
import json
import sys

from common import SHIPPED
from flat import Colors, decode, nbt, save

ROADS = ("lane", "street", "main_street", "high_street", "avenue", "crossing", "plaza")
AGES = ("0", "50", "100")
DOTS = 8  # across a block, of the 16 its texture has
GAP = 2
SHOWN = 36  # rows of a road at most
NIGHT = (28, 26, 44)
LITTER = (150, 110, 60)


def dice(*at):
    """The same number from 0 to 100 every time for a spot."""
    h = 2166136261
    for n in at:
        for b in str(n).encode():
            h = (h ^ b) * 16777619 & 0xFFFFFFFF
    h ^= h >> 13
    return (h * 1540483477 & 0xFFFFFFFF) / 0xFFFFFFFF * 100


def pick(row, age, x, z):
    """What a label's row says is here, clumped about as the game does."""
    patch = row.get("patch", 1)
    ages = sorted((a for a in row if a != "patch"), key=int)
    now = max((a for a in ages if int(a) <= int(age)), key=int, default=ages[0])
    if patch > 1:
        # The nearest of some scattered points.
        cells = [(i, j) for i in range(x // patch - 1, x // patch + 2) for j in range(z // patch - 1, z // patch + 2)]
        spot = lambda c: ((c[0] + dice("x", *c) / 100) * patch, (c[1] + dice("z", *c) / 100) * patch)
        x, z = min(cells, key=lambda c: (spot(c)[0] - x) ** 2 + (spot(c)[1] - z) ** 2)
    left = dice(x, z, patch)
    for c in row[now]:
        left -= c["percent"]
        if left <= 0:
            break
    return c["block"].split("[")[0].split(":")[-1]


def ground(style, piece, rows, age):
    """What lies on each spot of a road, and what lies on that. Its lamps and gate are left out."""
    d = nbt(gzip.decompress((SHIPPED / f"structure/{style}/{piece}.nbt").read_bytes()))
    names = [p["id"].split(":")[1] for p in d["palette"]]
    blocks = {tuple(b["pos"]): names[b["state"]] for b in d["blocks"]}
    labels = {tuple(e["blockPos"]): e["nbt"]["data"]["codecity"].get("label") for e in d["entities"]}
    wide, _, deep = d["size"]
    out = {}
    for z in range(min(deep, SHOWN)):
        for x in range(wide):
            for y in (0, 1):
                at = x, y, z
                label = labels.get(at)
                ages = any(a != "patch" for a in rows.get(label, ()))
                now = pick(rows[label], age, x, z) if ages else blocks.get(at, "air")
                lies = now == "moss_carpet" or "litter" in now or now.endswith(("_petals", "_slab"))
                if now not in ("air", "light") and (y == 0 or lies):
                    out.setdefault((x, z), []).append(now)
    return wide, min(deep, SHOWN), out


class Tops(Colors):
    """Blocks from above, in dots."""

    def __init__(self):
        super().__init__()
        self.tops = {}

    def top(self, name):
        if name not in self.tops:
            self.tops[name] = self.draw(name)
        return self.tops[name]

    def draw(self, name):
        plain = [[(self.of(name), 255)] * DOTS for _ in range(DOTS)]
        if "grass_block" in name or "leaves" in name:
            return plain
        known = name if name != "moss_carpet" else "moss_block"
        found = sorted(self.files(known.removeprefix("waxed_")), key=lambda f: not f.endswith("_top.png"))
        if not found:
            return plain
        full = decode(self.jar.read(found[0]))
        step = len(full[0]) // DOTS
        tint = LITTER if "litter" in name else None
        dot = lambda x, y: full[y * step][x * step]
        return [[(tint or dot(x, y)[0], dot(x, y)[1]) for x in range(DOTS)] for y in range(DOTS)]


def light(rgb):
    return (rgb[0] * 0.3 + rgb[1] * 0.59 + rgb[2] * 0.11) / 2.55


def busy(wide, deep, spots, tops):
    """Without the edges, which are there to stand out."""
    of = {at: light(tops.of(blocks[-1])) for at, blocks in spots.items() if 0 < at[0] < wide - 1 and 0 < at[1]}
    steps = [abs(v - of[n]) for (x, z), v in of.items() for n in ((x + 1, z), (x, z + 1)) if n in of]
    return sum(steps) / max(1, len(steps))


def main(out, styles):
    tops, roads = Tops(), []
    for asked in styles:
        style, _, wanted = asked.partition(":")
        palettes = json.loads((SHIPPED / f"codecity/pack/{style}.json").read_text())["palettes"]
        rows = palettes[wanted or next(iter(palettes))]["blocks"]
        for piece in ROADS:
            seen = [ground(style, piece, rows, age) for age in AGES]
            print(f"{asked + '/' + piece:32}", *(f"{busy(*s, tops):6.1f}" for s in seen))
            roads.append((asked, seen))
    left, top, spots, last = GAP, GAP, [], None
    for style, seen in roads:
        if last not in (None, style):
            left, top = GAP, top + SHOWN + 2 * GAP
        last = style
        for wide, deep, on in seen:
            spots += [(left + x, top + z, blocks) for (x, z), blocks in on.items()]
            left += wide + 1
        left += GAP
    wide = max(x for x, _, _ in spots) + GAP
    rows = [bytearray(bytes(NIGHT) * wide * DOTS) for _ in range((top + SHOWN + GAP) * DOTS)]
    for x, z, blocks in spots:
        for block in blocks:
            for j, line in enumerate(tops.top(block)):
                for i, (rgb, solid) in enumerate(line):
                    if solid > 100:
                        at = (x * DOTS + i) * 3
                        rows[z * DOTS + j][at : at + 3] = bytes(rgb)
    save(out, wide * DOTS, rows)


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2:])
