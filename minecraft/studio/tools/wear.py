"""Checks what every block of every pack wears into, from a list made by `just mc-wear`.

With one list it compares the styles with each other: how much of each part is gone, or under moss, when fully worn.
With two it prints each row whose blocks changed by more than a share, the most changed first.
"""
import collections
import re
import sys

GREEN = ('moss', 'leaf_litter')
SAME = 5  # how many percent apart two styles may be, as patches don't come out even


def read(path):
    rows = {}
    for line in open(path):
        *key, blocks = line.rstrip('\n').split(' | ')
        rows[tuple(key)] = {b: int(n) for b, n in re.findall(r'([\w:/\[\]=,.#-]+?)=(\d+)(?=[,}])', blocks)}
    return rows


def changed(was, now):
    spots = max(sum(was.values()), sum(now.values()), 1)
    return sum(abs(was.get(b, 0) - now.get(b, 0)) for b in was.keys() | now.keys()) / 2 / spots


def differences(before, after, least):
    old, new = read(before), read(after)
    worst = collections.defaultdict(lambda: (0, ''))
    same = 0
    for key in old.keys() & new.keys():
        share = 100 * changed(old[key], new[key])
        same += share == 0
        pack, palette, label, age = key
        worst[pack, label] = max(worst[pack, label], (share, f'{palette}, {age}%: {old[key]} -> {new[key]}'))
    print(f'{same} of {len(old.keys() & new.keys())} the same, {len(old.keys() ^ new.keys())} only in one')
    for (pack, label), (share, where) in sorted(worst.items(), key=lambda w: -w[1][0]):
        if share >= float(least) and share > 0:
            print(f'{share:5.1f}%  {pack} | {label} | {where}')


def styles(path):
    """What is gone and what is green on a ruin, for every part that more than one style has."""
    parts = collections.defaultdict(lambda: collections.defaultdict(list))
    for (pack, _, label, age), blocks in read(path).items():
        if age == '100 dry':
            spots = sum(blocks.values())
            green = sum(n for b, n in blocks.items() if any(g in b for g in GREEN))
            parts[label][pack].append((100 * blocks.get('air', 0) / spots, 100 * green / spots))
    apart = 0
    for label, packs in sorted(parts.items()):
        for i, what in enumerate(('gone', 'green')):
            shares = {p: sum(r[i] for r in rows) / len(rows) for p, rows in packs.items()}
            if len(shares) > 1 and max(shares.values()) - min(shares.values()) > SAME:
                apart += 1
                print(f'{label:18} {what:5}', ', '.join(f'{p} {n:.0f}%' for p, n in shares.items()))
    print(f'{apart} parts wear differently in different styles')


if len(sys.argv) == 2:
    styles(sys.argv[1])
else:
    differences(*sys.argv[1:3], sys.argv[3] if len(sys.argv) > 3 else 1)
