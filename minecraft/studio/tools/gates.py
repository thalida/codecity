"""gates.py STYLE : stands a style's five street gates in build/plots as gate-1 to gate-5, as new, for games.py
to show by day. It draws them from the style's own street.py, so nothing has to be packed first."""

import sys

from common import PLOTS, STUDIO

style = sys.argv[1]
LONG = 24  # rows from the entrance, to see some of the road behind it
sys.path[:0] = [str(STUDIO / "styles/shared"), str(STUDIO / "styles" / style)]
import street  # noqa: E402

PLOTS.mkdir(parents=True, exist_ok=True)
for number, draw in enumerate((street.lane, street.street, street.main_street, street.high_street, street.avenue), 1):
    r = draw()
    rows = [f"{x - r.wide // 2} {y} {z - r.deep + 1} {b}" for (x, y, z), b in r.blocks.items() if z >= r.deep - LONG]
    high = max(y for _, y, _ in r.blocks) + 1
    (PLOTS / f"gate-{number}.txt").write_text("\n".join([f"{r.wide} {high} {LONG}", *rows]) + "\n")
    print(f"gate-{number}", r.wide, "wide,", high, "high")
