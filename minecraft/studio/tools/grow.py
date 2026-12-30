"""grow.py STYLE every                                      checks every size a file can have
grow.py STYLE new                                        the same for new buildings only, which is quicker
grow.py STYLE NAME=building,floors,plot,age,color,palette ...  grows these plots into build/plots
A seventh value is a file number from the check: that exact plot, with the palette the pack picks for it."""

import os
import re
import sys

from common import BUILD, MINECRAFT, PLOTS, SHIPPED, java_home, run

if len(sys.argv) < 3:
    sys.exit(__doc__)
style, *asked = sys.argv[1:]
os.nice(19)  # A check of every size keeps several cores busy for minutes, maybe while someone plays.
BUILD.mkdir(exist_ok=True)
PLOTS.mkdir(exist_ok=True)
if asked in (["every"], ["new"]):
    jobs = asked[0]
else:
    jobs = BUILD / f"grow-{style}.jobs"
    plots = (a.split("=") for a in asked)
    jobs.write_text("".join(f"{PLOTS}/{n}.txt|{w.replace(',', '|')}\n" for n, w in plots))
args = ["-Pstudio", ":studio:grow:runGameTest", f"-Ppacks={SHIPPED}", f"-Ppack={style}"]
said = run(["./gradlew", *args, f"-Pjobs={jobs}"], MINECRAFT, JAVA_HOME=java_home())
lines = re.findall(r"STUDIO (.*)", said)
print("\n".join(lines))
sys.exit(not any(line.startswith("done, 0 bad") for line in lines))
