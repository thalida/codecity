"""street.py OUT NAME ... : stands grown plots side by side as one plot, to see how a building looks repeated."""

import sys

from common import PLOTS, load_plot

out, *names = sys.argv[1:]
if not names:
    sys.exit(__doc__)
plots = [load_plot(n) for n in names]
wide = sum(size[0] for size, _ in plots)
rows, left = [], -(wide // 2)
for (w, _, d), blocks in plots:
    low, front = min(x for x, _, _ in blocks), max(z for _, _, z in blocks)
    rows += [f"{x - low + left} {y} {z - front} {b}" for (x, y, z), b in blocks.items()]
    left += w
size = [wide, max(s[1] for s, _ in plots), max(s[2] for s, _ in plots)]
(PLOTS / f"{out}.txt").write_text("\n".join([" ".join(map(str, size)), *rows]) + "\n")
