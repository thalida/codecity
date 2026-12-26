"""Where everything is, and what every tool needs."""

import json
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

STUDIO = Path(__file__).resolve().parent.parent
MINECRAFT = STUDIO.parent
BUILD = STUDIO / "build"
PLOTS = BUILD / "plots"
SHIPPED = MINECRAFT / "mod/src/main/resources/data/codecity"
STYLES = {
    # The scripts that draw a style, in order. Each writes into build/STYLE/.
    "medieval": [
        *([f"{h}.py"] for h in "oghktuvwl"),
        ["skin.py", *"oghktuvwl"],
        ["yard.py"],
        ["pack.py", *"oghktuvwl"],
    ],
    "neon": [["pack.py"], ["yard.py"]],
    "victorian": [["pack.py"], ["yard.py"]],
}


def java_home():
    if home := os.environ.get("JAVA_HOME"):
        return home
    brew = subprocess.run(["brew", "--prefix", "openjdk@25"], capture_output=True, text=True)
    return f"{brew.stdout.strip()}/libexec/openjdk.jdk/Contents/Home"


def run(args, cwd, **env):
    env = {**os.environ, "PYTHONDONTWRITEBYTECODE": "1", **env}
    done = subprocess.run(args, cwd=cwd, env=env, capture_output=True, text=True)
    if done.returncode:
        sys.exit(f"{args}\n{done.stdout[-800:]}{done.stderr[-1500:]}")
    return done.stdout


def properties():
    lines = (MINECRAFT / "gradle.properties").read_text().splitlines()
    return dict(line.split("=", 1) for line in lines if "=" in line and line[0] != "#")


def real_blocks():
    """Every block name the game has, from its own files."""
    home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    jar = home / f"caches/fabric-loom/{properties()['minecraft_version']}/minecraft-client.jar"
    names = zipfile.ZipFile(jar).namelist()
    return {n.split("/")[-1][:-5] for n in names if n.startswith("assets/minecraft/blockstates/")} | {"air"}


def made_up_blocks(pack_dir, style):
    """Names in a pack's drawings and palettes that the game doesn't have. It would leave gaps there."""
    real, bad = real_blocks(), {}
    for f in (BUILD / style / "pk").glob("*.run"):
        used = set(re.findall(r" (?:minecraft:)?([a-z_]+)(?:\[[^\]]*\])?\s*$", f.read_text(), re.M))
        if used - real:
            bad[f.name] = used - real
    pack = json.loads((pack_dir / f"codecity/pack/{style}.json").read_text())
    used = set(re.findall(r'"block": "([a-z_]+)"', json.dumps(pack)))
    if used - real:
        bad["palettes"] = used - real
    return bad


def load_plot(name):
    """A saved plot: its size, and what stands at each spot."""
    head, *rows = (PLOTS / f"{name}.txt").read_text().splitlines()
    split = (row.split(" ", 3) for row in rows)
    return [int(n) for n in head.split()], {tuple(map(int, r[:3])): r[3] for r in split}
