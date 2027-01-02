"""changes.py [COMMIT]
Lists which shipped drawings differ from a commit, the last one unless told, and which blocks became which."""

import gzip
import io
import struct
import subprocess
import sys
from collections import Counter

from common import MINECRAFT, SHIPPED

REPO = MINECRAFT.parent
NUMBERS = {1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}
LISTS = {7: "b", 11: "i", 12: "q"}


def read(data):
    """A file in Minecraft's own format, as plain dicts and lists."""
    f = io.BytesIO(gzip.decompress(data))

    def number(kind):
        return struct.unpack(f">{kind}", f.read(struct.calcsize(f">{kind}")))[0]

    def text():
        return f.read(number("H")).decode("utf-8", "replace")

    def value(kind):
        if kind in NUMBERS:
            return number(NUMBERS[kind])
        if kind in LISTS:
            return [number(LISTS[kind]) for _ in range(number("i"))]
        if kind == 8:
            return text()
        if kind == 9:
            inner = number("b")
            return [value(inner) for _ in range(number("i"))]
        out = {}
        while inner := number("b"):
            name = text()
            out[name] = value(inner)
        return out

    kind = number("b")
    text()
    return value(kind)


def blocks(data):
    """What stands at each spot of a drawing, and how it is turned."""
    d = read(data)
    kinds = [(p["id"].split(":")[-1], str(p.get("properties", ""))) for p in d["palette"]]
    return {tuple(b["pos"]): kinds[b["state"]] for b in d["blocks"]}


def then(path, commit):
    done = subprocess.run(["git", "show", f"{commit}:{path}"], cwd=REPO, capture_output=True)
    return blocks(done.stdout) if done.returncode == 0 else {}


def main():
    commit = (sys.argv[1:] or ["HEAD"])[0]
    folder = (SHIPPED / "structure").relative_to(REPO)
    asked = ["git", "diff", "--name-only", commit, "--", str(folder)]
    paths = subprocess.run(asked, cwd=REPO, check=True, capture_output=True, text=True).stdout.split()
    for path in paths:
        now = blocks((REPO / path).read_bytes()) if (REPO / path).exists() else {}
        was = then(path, commit)
        spots = [s for s in was.keys() | now.keys() if was.get(s) != now.get(s)]
        nothing = ("nothing", "")
        turned = Counter((was.get(s, nothing)[0], now.get(s, nothing)[0]) for s in spots)
        most = ", ".join(f"{n} {a} -> {b}" for (a, b), n in turned.most_common(5))
        print(f"{path.removeprefix(str(folder) + '/')}: {len(spots)} blocks: {most}")
    print(f"{len(paths)} drawings differ from {commit}")


main()
