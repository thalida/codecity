"""Hand placing for the studio: a grid of blocks written as game commands. Front is +z, x runs left to right as seen from the front."""
import re
LATE = re.compile(r'(lantern|torch|door|chain|button|ladder|banner|carpet|pot|sign|rail|candle|grate|trapdoor)')
FLIP = {'east': 'west', 'west': 'east', 'left': 'right', 'right': 'left'}
TURN = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
def flip(b):  # mirrored left to right
    b = re.sub(r'(facing|hinge)=(\w+)', lambda m: m[1] + '=' + FLIP.get(m[2], m[2]), b)
    return re.sub(r'type=(left|right)', lambda m: 'type=' + FLIP[m[1]], b)
def st(b, facing, half='bottom'): return f'{b}_stairs[facing={facing},half={half}]'
def sl(b, t='bottom'): return f'{b}_slab[type={t}]'
def td(b, facing, half='bottom', open_='true'): return f'{b}_trapdoor[facing={facing},half={half},open={open_}]'
def log(b, axis='y'): return f'{b}[axis={axis}]'
class B:
    def __init__(s): s.d = {}
    def p(s, x, y, z, b):
        if b in (None, 'air'): s.d.pop((x, y, z), None)
        else: s.d[x, y, z] = b
    def box(s, x0, y0, z0, x1, y1, z1, b):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): s.p(x, y, z, b(x, y, z) if callable(b) else b)
    def mirror(s, w, only=lambda x, y, z: True):  # copies the left half onto the right half of a w-wide building
        for (x, y, z), b in list(s.d.items()):
            if x < w / 2 and only(x, y, z): s.d[w - 1 - x, y, z] = flip(b)
    def write(s, path):
        mx = min(x for x, _, _ in s.d); my = min(y for _, y, _ in s.d); mz = min(z for _, _, z in s.d)
        o = sorted(s.d.items(), key=lambda e: (bool(LATE.search(e[1])), e[0][1], e[0][2], e[0][0]))
        with open(path, 'w') as f:
            for (x, y, z), b in o: f.write(f'{x - mx} {y - my} {z - mz} {b}\n')
        n = lambda i: max(k[i] for k in s.d) - min(k[i] for k in s.d) + 1
        print(path, n(0), 'wide', n(1), 'high', n(2), 'deep', len(s.d), 'blocks')
