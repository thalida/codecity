"""Draws the shapes of allays' sparkles, side by side in one picture. Each author has one of them.

Add a shape here and run `just mc-sparkles`: the mod uses as many as the picture has.
"""

import os
import struct
import zlib

OUT = os.path.join(
    os.path.dirname(__file__), "../../mod/src/main/resources/assets/codecity/textures/sparkles.png"
)
# '#' is solid and '+' half see-through, for a soft glow.
SHAPES = {
    "star": """
...+....
...#....
..+#+...
+#####+.
..+#+...
...#....
...+....
........""",
    "diamond": """
...#....
..###...
.#####..
#######.
.#####..
..###...
...#....
........""",
    "ring": """
..###...
.#+.+#..
#+...+#.
#.....#.
#+...+#.
.#+.+#..
..###...
........""",
    "crescent": """
..###...
.##+....
##+.....
##......
##+.....
.##+..#.
..####..
........""",
    "heart": """
.##.##..
#######.
#######.
#######.
.#####..
..###...
...#....
........""",
    "cross": """
#+...+#.
+#+.+#+.
.+#+#+..
...#....
.+#+#+..
+#+.+#+.
#+...+#.
........""",
    "petal": """
.....##.
...####.
..#####.
.#####+.
.####+..
####+...
##+.....
........""",
    "gem": """
.#####..
#+...+#.
#######.
.#####..
..###...
...#....
........
........""",
    "snowflake": """
...#....
.#.#.#..
..###...
#######.
..###...
.#.#.#..
...#....
........""",
    "drop": """
...#....
...#....
..###...
.#####..
.#####..
.#####..
..###...
........""",
    "blossom": """
.##.##..
#######.
##+++##.
.#+++#..
##+++##.
#######.
.##.##..
........""",
    "hollow diamond": """
...#....
..#+#...
.#+.+#..
#+...+#.
.#+.+#..
..#+#...
...#....
........""",
}
SIDE = 8
LIGHT = {".": 0, "+": 110, "#": 255}


def main():
    rows = [s.strip("\n").split("\n") for s in SHAPES.values()]
    for name, r in zip(SHAPES, rows):
        assert len(r) == SIDE and all(len(line) == SIDE for line in r), name
    lines = [
        b"\0" + b"".join(bytes((255, 255, 255, LIGHT[c])) for r in rows for c in r[y]) for y in range(SIDE)
    ]

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    head = struct.pack(">IIBBBBB", SIDE * len(rows), SIDE, 8, 6, 0, 0, 0)
    body = chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(b"".join(lines), 9)) + chunk(b"IEND", b"")
    with open(OUT, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + body)
    print(len(rows), "shapes")


if __name__ == "__main__":
    main()
