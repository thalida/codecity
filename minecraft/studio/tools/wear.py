"""Compares two lists of what every block of every pack wears into, made by `just mc-wear`.

Prints each row whose blocks changed by more than a share, the most changed first.
"""
import collections
import re
import sys


def read(path):
    rows = {}
    for line in open(path):
        *key, blocks = line.rstrip('\n').split(' | ')
        rows[tuple(key)] = {b: int(n) for b, n in re.findall(r'([\w:/\[\]=,.#-]+?)=(\d+)(?=[,}])', blocks)}
    return rows


def changed(was, now):
    spots = max(sum(was.values()), sum(now.values()), 1)
    return sum(abs(was.get(b, 0) - now.get(b, 0)) for b in was.keys() | now.keys()) / 2 / spots


def main(before, after, least='1'):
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


main(*sys.argv[1:])
