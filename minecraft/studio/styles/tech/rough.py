"""rough.py : the High-tech outlines in plain blocks, small and large, to compare before any detail.
White is the frame, glass and grey are what stands behind it, yellow is what the file colors."""

import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../build/plots")
FRAME, SKIN, WALL, COLOR = "white_concrete", "light_blue_stained_glass", "light_gray_concrete", "yellow_concrete"


class Rough(dict):
    def box(s, x0, x1, y0, y1, z0, z1, v):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    s[x, y, z] = v

    def floors(s, x0, x1, z0, z1, a, n):
        """Glass with a grey edge at every floor."""
        for q in range(a, n + 1):
            s.box(x0, x1, 4 * q, 4 * q, z0, z1, WALL)
        for y in range(4 * a, 4 * n):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if x in (x0, x1) or z in (z0, z1):
                        s.setdefault((x, y, z), SKIN)

    def cross(s, u0, u1, y0, y1, at):
        """A big X from corner to corner; at(u, y) gives the spot."""
        for y in range(y0, y1 + 1):
            t = (y - y0) / max(1, y1 - y0) * (u1 - u0)
            for u in (u0 + t, u1 - t):
                s[at(round(u), y)] = FRAME

    def save(s, name):
        w, h, d = (max(k[i] for k in s) - min(k[i] for k in s) + 5 for i in range(3))
        mx, mz = ((max(k[i] for k in s) + min(k[i] for k in s)) // 2 for i in (0, 2))
        rows = [f"{x - mx} {y + 1} {z - mz} minecraft:{v}" for (x, y, z), v in s.items()]
        with open(f"{OUT}/{name}.txt", "w") as f:
            f.write("\n".join([f"{w} {h} {d}", *rows]) + "\n")


def on_posts(n, w=25, d=19):
    """A glass box lifted off the ground inside a thick colored edge, on a row of posts."""
    b = Rough()
    b.floors(2, w - 3, 3, d - 3, 0 if n == 1 else 1, n)
    for y in (0, 4) if n > 1 else (0,):
        b.box(0, w - 1, y, y, 0, d - 1, WALL)
    b.box(0, w - 1, 4 * n, 4 * n + 1, 0, d - 1, COLOR)
    for x in range(0, w, 6):
        for z in (0, d - 1):
            b.box(x, x, 0, 4 * n + 2, z, z, FRAME)
    return b


def hung(n, w=27, d=19):
    """A hall whose roof hangs from tall masts by thin rods."""
    b = Rough()
    b.floors(3, w - 4, 2, d - 3, 0, n)
    b.box(1, w - 2, 4 * n, 4 * n, 0, d - 1, COLOR)
    for x in (5, 13, 21):
        for z in (-1, d):
            b.box(x, x, 0, 4 * n + 8, z, z, FRAME)
            for i in range(1, 7):
                for k in (x - i // 1 if x < 13 else x + i, x):
                    zz = z + (i if z < 0 else -i) if k == x else z
                    b[k, 4 * n + 8 - i, zz] = "iron_bars"
        b.box(x, x, 4 * n + 1, 4 * n + 1, -1, d, FRAME)
    return b


def served(n, w=25, d=19):
    """A plain block with its stair, lift and pipes down one side."""
    b = Rough()
    b.floors(0, w - 8, 1, d - 1, 0, n)
    for x in range(0, w - 7, 6):
        b.box(x, x, 0, 4 * n + 1, d, d, FRAME)
    for q in range(1, n + 1):
        b.box(0, w - 8, 4 * q, 4 * q, d, d, FRAME)
    b.box(w - 6, w - 2, 0, 4 * n + 6, d - 8, d - 3, COLOR)
    b.box(w - 7, w - 7, 0, 4 * n, d - 7, d - 4, WALL)
    b.box(w - 6, w - 4, 0, 4 * n + 3, 2, 4, WALL)
    for z in (6, 8):
        b.box(w - 6, w - 6, 0, 4 * n + 2, z, z, FRAME)
    b.box(3, 9, 4 * n + 1, 4 * n + 3, 5, 10, COLOR)
    return b


def crossed(n, w=25, d=25, rise=4):
    """Glass behind a frame with one big X every few floors."""
    b = Rough()
    b.floors(2, w - 3, 2, d - 3, 0, n)
    top = 4 * n
    for x in range(0, w, 12):
        for z in range(0, d, 12):
            if x in (0, w - 1) or z in (0, d - 1):
                b.box(x, x, 0, top + 2, z, z, FRAME)
    for y0 in range(0, top, 4 * rise):
        y1 = min(top, y0 + 4 * rise)
        for z in (0, d - 1):
            b.box(0, w - 1, y1, y1, z, z, FRAME)
            for u in (0, 12):
                b.cross(u, u + 12, y0, y1, lambda u, y, z=z: (u, y, z))
        for x in (0, w - 1):
            b.box(x, x, y1, y1, 0, d - 1, FRAME)
            for u in (0, 12):
                b.cross(u, u + 12, y0, y1, lambda u, y, x=x: (x, y, u))
    b.box(6, w - 7, top + 1, top + 4, 6, d - 7, COLOR)
    return b


def round_stairs(n, w=27, d=27):
    """A block with a round stair tower at each corner, boxes stacked up the middle and cranes on top."""
    b = Rough()
    b.floors(3, w - 4, 3, d - 4, 0, n)
    for k, (cx, cz) in enumerate(((3, 3), (w - 4, 3), (3, d - 4), (w - 4, d - 4))):
        up = 4 * n + (8 if k in (1, 2) else 4)
        for x in range(-3, 4):
            for z in range(-3, 4):
                if 5 < x * x + z * z <= 11:
                    b.box(cx + x, cx + x, 0, up, cz + z, cz + z, FRAME)
                    for y in range(1, up, 4):
                        b[cx + x, y, cz + z] = SKIN
    for q in range(1, n):
        for z in (d - 3,):
            b.box(10, 16, 4 * q + 1, 4 * q + 3, z, z + 1, COLOR)
    b.box(9, 9, 0, 4 * n + 1, d - 2, d - 2, FRAME), b.box(17, 17, 0, 4 * n + 1, d - 2, d - 2, FRAME)
    b.box(8, 18, 4 * n + 1, 4 * n + 4, 8, 18, COLOR)
    b.box(13, 13, 4 * n + 5, 4 * n + 9, 13, 13, FRAME), b.box(13, 13, 4 * n + 9, 4 * n + 9, 13, d, FRAME)
    return b


def arched(n, w=25, d=21):
    """A hall under a round roof, its ribs outside."""
    b = Rough()
    r = (w - 1) / 2
    for z in range(d):
        rib = z % 5 == 0
        for x in range(w):
            h = 4 * n + round((r * r - (x - r) ** 2) ** 0.5 * 0.55)
            b.box(x, x, h, h, z, z, COLOR)
            if rib:
                b[x, h + 1, z] = FRAME
            if z in (0, d - 1):
                b.box(x, x, 0, h - 1, z, z, SKIN)
        for x in (0, w - 1):
            b.box(x, x, 0, 4 * n, z, z, FRAME if rib else SKIN)
    return b


if __name__ == "__main__":
    on_posts(1).save("t1"), on_posts(2, 25, 19).save("t2"), hung(1).save("t3"), hung(4).save("t4")
    served(3).save("t5"), served(8).save("t6"), crossed(8).save("t7"), crossed(20, rise=5).save("t8")
    round_stairs(5).save("t9"), round_stairs(16).save("t10"), arched(1).save("t11"), arched(3).save("t12")
