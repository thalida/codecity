"""Makes a drawing's back plain and its sides a little plainer, so its front is easy to tell. A style's
PLAIN says how: leave out `off`, turn `flat` into plain wall, `posts` too but for level lines and corners, and
`lines` but for corners and level lines along most of the wall, make windows `small` and close what is left with
one of `fill`. A `front` only loses its `off`, from row `above` up, so the way in keeps all it has."""

from collections import Counter

PARTIAL = ("stairs", "slab", "fence", "_wall", "pane", "bars", "door", "chain", "lantern", "button", "carpet", "rod", "leaves", "banner", "sign", "torch", "light[", "azalea", "lever", "pot")
SIDES = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
WALL = "wall color"
CELL = 4  # the most of one sheet of glass that is a window of its own
CORNER = 4  # how far round the corner the front's own look goes on


def moved(k, d, n=1):
    return tuple(a + b * n for a, b in zip(k, d))


def air(blocks, k):
    return blocks.get(k, "minecraft:air") == "minecraft:air"


def full(blocks, k):
    return not air(blocks, k) and not any(p in blocks[k] for p in PARTIAL)


def glass(blocks, marks, k):
    """Windows only: a hologram has a label of its own, and is no window to make smaller."""
    return marks.get(k) == "window" or k not in marks and "glass" in blocks.get(k, "")


def seen(blocks, out):
    """What you can see looking straight at one side."""
    axis = 0 if out[0] else 2
    first = {}
    for k in blocks:
        if air(blocks, k):
            continue
        line = (k[1], k[2 - axis])
        if line not in first or (k[axis] - first[line][axis]) * out[axis] > 0:
            first[line] = k
    return set(first.values())


def shrink(blocks, marks, sheet, along, fill):
    """Leaves a small window in every cell of a sheet of glass and closes the rest."""
    left, low = min(k[along] for k in sheet), min(k[1] for k in sheet)
    cells = {}
    for k in sheet:
        cells.setdefault(((k[along] - left) // CELL, (k[1] - low) // CELL), []).append(k)
    for cell in cells.values():
        us, ys = sorted({k[along] for k in cell}), sorted({k[1] for k in cell})
        us = us[1:3] if len(us) == 4 else us[1:2] if len(us) == 3 else us[:1]
        ys = ys[1:3] if len(ys) > 2 else ys
        for k in cell:
            if k[along] not in us or k[1] not in ys:
                blocks[k], marks[k] = fill
                if not marks[k]:
                    del marks[k]


def sheets(spots, along):
    """Glass that touches in one plane, as separate groups."""
    left = set(spots)
    while left:
        group = [left.pop()]
        for k in group:
            for d in SIDES:
                if (d[along] or d[1]) and (n := moved(k, d)) in left:
                    left.discard(n)
                    group.append(n)
        yield group


def clear(blocks, marks, spots, off, behind):
    """Takes away small things that something holds, unless something else stands on them."""
    for k in sorted(spots):
        if marks.get(k) in off and not full(blocks, k) and (not air(blocks, moved(k, behind)) or not air(blocks, moved(k, (0, -1, 0)))):
            above = moved(k, (0, 1, 0))
            if air(blocks, above) or above in spots and marks.get(above) in off:
                del blocks[k], marks[k]


def juts(blocks, k):
    return full(blocks, k) and air(blocks, moved(k, (0, -1, 0))) and not full(blocks, moved(k, (0, 1, 0)))


def ledge(blocks, k, behind):
    """The blocks of a floor hung on the wall, from its edge in, or nothing if it is part of the wall."""
    out = []
    while juts(blocks, k):
        out.append(k)
        k = moved(k, behind)
    return out if full(blocks, k) else []


def unhang(blocks, marks, spots, flat, behind, top, along):
    """Takes balconies away whole, with what stands on them: made plain they'd be ledges for nobody."""
    for k in spots:
        if marks.get(k) in flat and k[1] <= top.get(k[along], -1):
            for gone in ledge(blocks, k, behind):
                for n in (gone, moved(gone, (0, 1, 0))):
                    blocks.pop(n, None)
                    marks.pop(n, None)


def long(spots, marks, labels, along):
    """Whatever is part of a level line of one label along most of the wall."""
    rows, out = {}, set()
    for k in spots:
        rows.setdefault(k[1], {})[k[along]] = k
    for row in rows.values():
        run = []
        for u in range(min(row), max(row) + 2):
            if u in row and marks.get(row[u]) in labels and (not run or marks[run[0]] == marks[row[u]]):
                run.append(row[u])
                continue
            if 3 * len(run) > 2 * len(row):
                out.update(run)
            run = [row[u]] if u in row and marks.get(row[u]) in labels else []
    return out


def plain(blocks, marks, rules):
    wall = Counter(blocks[k] for k, m in marks.items() if m == WALL and full(blocks, k)).most_common(1)
    if not wall:
        return 0, "plainer"
    front, before = seen(blocks, (0, 0, 1)), dict(blocks)
    last = max(k[2] for k in blocks)
    if rule := rules.get("front"):
        spots = {k for k in blocks if k[1] >= rule["above"] and not air(blocks, moved(k, (0, 0, -1)))}
        clear(blocks, marks, spots, rule["off"], (0, 0, -1))
    for out, rule in (((0, 0, -1), rules["back"]), ((-1, 0, 0), rules["side"]), ((1, 0, 0), rules["side"])):
        along, behind = 0 if out[2] else 2, moved((0, 0, 0), out, -1)
        spots = {k for k in seen(blocks, out) - front if along == 0 or k[2] <= last - CORNER}
        clear(blocks, marks, spots, rule.get("off", ()), behind)
        spots = {k for k in seen(blocks, out) - front if along == 0 or k[2] <= last - CORNER}
        windows = [k for k in spots if glass(blocks, marks, k)]
        # Eaves and whatever else is over the highest window stay as drawn.
        top = {}
        for k in windows:
            for u in range(k[along] - 3, k[along] + 4):
                top[u] = max(top.get(u, 0), k[1])
        unhang(blocks, marks, sorted(spots), rule.get("flat", ()) + rule.get("lines", ()), behind, top, along)
        spots = {k for k in seen(blocks, out) - front if along == 0 or k[2] <= last - CORNER}
        windows = [k for k in spots if glass(blocks, marks, k)]
        line = lambda k: sum(marks.get(moved(k, d)) == marks[k] for d in SIDES if d[along]) == 2  # noqa: E731
        posts = [k for k in spots if marks.get(k) in rule.get("posts", ()) and full(blocks, k) and not line(k)]
        edge = {}
        for k in spots:
            low, high = edge.get(k[1], (k[along], k[along]))
            edge[k[1]] = min(low, k[along]), max(high, k[along])
        for k in posts:
            if k[1] <= top.get(k[along], -1) and k[along] not in edge[k[1]]:
                blocks[k], marks[k] = wall[0][0], WALL
        lines = long(spots, marks, rule.get("lines", ()), along)
        for k in spots:
            if marks.get(k) in rule.get("lines", ()) and k not in lines and k[along] not in edge[k[1]] and full(blocks, k) and not juts(blocks, k) and k[1] <= top.get(k[along], -1):
                blocks[k], marks[k] = wall[0][0], WALL
        for k in spots:
            # What still juts out belongs to the wall round the corner.
            if marks.get(k) in rule.get("flat", ()) and full(blocks, k) and not juts(blocks, k) and k[1] <= top.get(k[along], -1):
                blocks[k], marks[k] = wall[0][0], WALL
        if not rule.get("small"):
            continue
        fills = rule.get("fill", (WALL,))
        planes = {}
        for k in windows:
            planes.setdefault(k[2 - along], []).append(k)
        for plane in planes.values():
            for sheet in sheets(plane, along):
                beside = [n for k in sheet for d in SIDES if (n := moved(k, d)) not in sheet and not d[2 - along]]
                if any("_door[" in blocks.get(n, "") for n in beside):
                    continue
                near = Counter((blocks[n], marks[n]) for n in beside if marks.get(n) in fills and full(blocks, n))
                shrink(blocks, marks, sheet, along, near.most_common(1)[0][0] if near else (wall[0][0], WALL))
    # What was only held by something that is gone goes too.
    while loose := [k for k in blocks if any(moved(k, d) in before and moved(k, d) not in blocks for d in SIDES) and all(air(blocks, moved(k, d)) for d in SIDES)]:
        for k in loose:
            del blocks[k]
            marks.pop(k, None)
    return sum(blocks.get(k) != v for k, v in before.items()), "plainer"
