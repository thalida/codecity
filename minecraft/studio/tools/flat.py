"""flat.py OUT.png STYLE/NAME ... : draws shipped drawings flat, without starting the game. A building
shows its front, right, back and left; a street shows its entrance and the ground from above."""

import gzip
import json
import struct
import sys
import zlib

from common import SHIPPED, game

CELL = 6
GAP = 4
NIGHT = (28, 26, 44)
SHAPES = "_stairs _slab _wall _fence _trapdoor _pane _door _button _sign _carpet".split()


def nbt(data):
    at = 0

    def take(fmt):
        nonlocal at
        out = struct.unpack_from(">" + fmt, data, at)
        at += struct.calcsize(">" + fmt)
        return out[0]

    def text():
        nonlocal at
        n = take("H")
        at += n
        return data[at - n : at].decode()

    def value(kind):
        if kind in (1, 2, 3, 4, 5, 6):
            return take("bhiqfd"[kind - 1])
        if kind == 8:
            return text()
        if kind == 9:
            inner, n = take("b"), take("i")
            return [value(inner) for _ in range(n)]
        if kind == 10:
            out = {}
            while inner := take("b"):
                name = text()
                out[name] = value(inner)
            return out
        return [take({7: "b", 11: "i", 12: "q"}[kind]) for _ in range(take("i"))]

    kind = take("b")
    text()
    return value(kind)


def decode(png):
    """A texture's rows of pixels, each a color and how solid it is."""
    at, idat, palette, clear = 8, b"", None, b""
    while at < len(png):
        n, kind = struct.unpack_from(">I4s", png, at)
        body = png[at + 8 : at + 8 + n]
        if kind == b"IHDR":
            w, h, depth, mode = struct.unpack_from(">IIBB", body)
        elif kind == b"PLTE":
            palette = body
        elif kind == b"tRNS":
            clear = body
        elif kind == b"IDAT":
            idat += body
        at += 12 + n
    raw, many = zlib.decompress(idat), {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[mode]
    row, step = (w * many * depth + 7) // 8, max(1, many * depth // 8)
    last, out = bytearray(row), []
    for y in range(h):
        kind, line = raw[y * (row + 1)], bytearray(raw[y * (row + 1) + 1 : (y + 1) * (row + 1)])
        for i in range(row):
            a, b = line[i - step] if i >= step else 0, last[i]
            c = last[i - step] if i >= step else 0
            p = a + b - c
            near = min((abs(p - a), 0, a), (abs(p - b), 1, b), (abs(p - c), 2, c))[2]
            line[i] = (line[i] + (0, a, b, (a + b) // 2, near)[kind]) & 255
        last = line
        out.append([])
        for x in range(w):
            if depth < 8:
                v = line[x * depth // 8] >> (8 - depth - x * depth % 8) & ((1 << depth) - 1)
            else:
                v = line[x * step]
            if mode == 3:
                rgb, a = palette[v * 3 : v * 3 + 3], clear[v] if v < len(clear) else 255
            elif mode in (0, 4):
                v = v * 255 // ((1 << depth) - 1) if depth < 8 else v
                rgb, a = (v, v, v), line[x * step + step // 2] if mode == 4 else 255
            else:
                rgb, a = line[x * step : x * step + 3], line[x * step + 3] if mode == 6 else 255
            out[-1].append((tuple(rgb), a))
    return out


def pixels(png):
    """The average color of a texture's solid pixels."""
    solid = [rgb for line in decode(png) for rgb, a in line if a > 100]
    return tuple(sum(c) // len(solid) for c in zip(*solid)) if solid else (0, 0, 0)


class Colors:
    def __init__(self):
        self.jar, self.known = game(), {}
        self.names = set(self.jar.namelist())

    def of(self, block):
        name = block.split(":")[-1].removeprefix("waxed_")
        if name not in self.known:
            self.known[name] = self.find(name)
        return self.known[name]

    def find(self, name):
        if "leaves" in name or name in ("grass_block", "fern", "short_grass"):
            return (74, 104, 48)
        return next((pixels(self.jar.read(f)) for f in self.files(name)), (200, 0, 200))

    def files(self, name):
        """The textures a block's top may have, likeliest first."""
        base = next((name[: -len(s)] for s in SHAPES if name.endswith(s)), name)
        tries = [name, base, base + "s", base + "_planks", base + "_block", base.replace("stained_glass", "concrete")]
        tries += [base.removeprefix("smooth_") + "_top", base.removeprefix("smooth_") + "_block_bottom", base + "_side"]
        for t in tries:
            for end in ("", "_top", "_front"):
                f = f"assets/minecraft/textures/block/{t}{end}.png"
                if f in self.names:
                    yield f


def seen(blocks, size, way):
    """The nearest block along each line of sight, and how deep it sits."""
    w, h, d = size
    out = {}
    for (x, y, z), v in blocks.items():
        u, r, deep = {
            "front": (x, h - 1 - y, d - 1 - z),
            "back": (w - 1 - x, h - 1 - y, z),
            "right": (d - 1 - z, h - 1 - y, w - 1 - x),
            "left": (z, h - 1 - y, x),
            "top": (x, z, h - 1 - y),
        }[way]
        if (u, r) not in out or deep < out[u, r][0]:
            out[u, r] = deep, v
    return out


HIDDEN = ("air", "cobweb", "light", "moss_carpet")


def load(name):
    """A drawing as new, in its style's first palette."""
    style, piece = name.split("/")
    d = nbt(gzip.decompress((SHIPPED / f"structure/{style}/{piece}.nbt").read_bytes()))
    pack = json.loads((SHIPPED / f"codecity/pack/{style}.json").read_text())
    rows = next(iter(pack["palettes"].values()))["blocks"]
    names = [p["id"].split(":")[1] for p in d["palette"]]
    blocks = {tuple(b["pos"]): names[b["state"]] for b in d["blocks"]}
    for e in d["entities"]:
        label = e["nbt"]["data"]["codecity"].get("label")
        new = rows.get(label, {}).get("new")
        if new:
            most = max(new, key=lambda c: c["percent"])["block"].split("[")[0]
            blocks[tuple(e["blockPos"])] = "air" if most.endswith("_sign") else most.replace("wall color", "cyan_concrete")
    return d["size"], {k: v for k, v in blocks.items() if v not in HIDDEN}


def main(out, names):
    colors, views, x = Colors(), [], GAP
    for name in names:
        size, blocks = load(name)
        street = any(name.endswith(s) for s in ("lane", "street", "avenue", "crossing", "doorway", "plot", "plaza"))
        for way in ("front", "top") if street else ("front", "right", "back", "left"):
            wide = size[2] if way in ("right", "left") else size[0]
            views.append((x, seen(blocks, size, way), size[2] if way == "top" else size[1]))
            x += wide + GAP
    high = max(h for _, _, h in views) + 2 * GAP
    rows = [bytearray(bytes(NIGHT) * x * CELL) for _ in range(high * CELL)]
    for left, view, tall in views:
        for (u, r), (deep, v) in view.items():
            near = view.get((u - 1, r), (99, 0))[0], view.get((u, r - 1), (99, 0))[0]
            shade = max(0.55, 1 - deep * 0.03)
            for j in range(CELL):
                for i in range(CELL):
                    # an edge where something stands out, so depth reads without real light
                    s = shade * (0.6 if (i == 0 and near[0] != deep) or (j == 0 and near[1] != deep) else 1)
                    px, py = (left + u) * CELL + i, (high - GAP - tall + r) * CELL + j
                    if 0 <= px < x * CELL and 0 <= py < len(rows):
                        rows[py][px * 3 : px * 3 + 3] = bytes(int(c * s) for c in colors.of(v))
    save(out, x * CELL, rows)


def save(out, wide, rows):
    chunk = lambda k, b: struct.pack(">I", len(b)) + k + b + struct.pack(">I", zlib.crc32(k + b))  # noqa: E731
    head = struct.pack(">IIBBBBB", wide, len(rows), 8, 2, 0, 0, 0)
    body = zlib.compress(b"".join(b"\0" + bytes(r) for r in rows))
    with open(out, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", body) + chunk(b"IEND", b""))


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2:])
