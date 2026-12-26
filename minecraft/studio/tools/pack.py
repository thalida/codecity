"""pack.py STYLE [OUT] : draws a style and writes its pack, into the mod unless OUT says where."""

import sys
from pathlib import Path

from common import BUILD, PLOTS, SHIPPED, STUDIO, made_up_blocks, run, save_format, scripts


def draw(style):
    out = BUILD / style
    (out / "pk").mkdir(parents=True, exist_ok=True)
    PLOTS.mkdir(parents=True, exist_ok=True)
    for script, *args in scripts(style):
        run([sys.executable, STUDIO / "styles" / style / script, *args], out)


def write(style, out):
    look = str(STUDIO / "styles" / style)
    env = {"PACK": style, "STYLE": look, "DATA_VERSION": str(save_format())}
    print(run([sys.executable, STUDIO / "tools/write.py", str(out)], BUILD / style, **env), end="")
    if bad := made_up_blocks(out, style):
        sys.exit(f"not real blocks: {bad}")


if __name__ == "__main__":
    style = sys.argv[1]
    out = Path(sys.argv[2]).resolve() if len(sys.argv) > 2 else SHIPPED
    draw(style)
    write(style, out)
    print("wrote", style, "to", out)
