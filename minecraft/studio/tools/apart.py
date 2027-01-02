"""apart.py NAME [--at COMMIT] RECIPE [ARGUMENT ...]
Runs one of the justfile's commands on a copy, so the project's files can change while it runs, and several can run
side by side, each under a name of its own. The copy has what is in the folder right now, or what was in a commit.
All it says goes to build/apart/NAME.log, and how it went is printed."""

import os
import re
import subprocess
import sys
import tarfile

from common import BUILD, MINECRAFT

REPO = MINECRAFT.parent
NEEDED = ("justfile", "LICENSE", "minecraft")
# What a build leaves behind stays in the copy, so the next one under that name is quick.
LEFT = ("build", ".gradle", "__pycache__")
TELLS = re.compile(r"error:|FAILED|tests completed|required tests| failed at -?\d|^done, |^bad |^GAME RUNNING| now has ")


def fill(to, commit):
    to.mkdir(parents=True, exist_ok=True)
    if commit:
        fresh = to.with_name(f"{to.name}.fresh")
        subprocess.run(["rm", "-rf", fresh], check=True)
        fresh.mkdir()
        files = subprocess.Popen(["git", "archive", commit, *NEEDED], cwd=REPO, stdout=subprocess.PIPE)
        with tarfile.open(fileobj=files.stdout, mode="r|") as tar:
            tar.extractall(fresh, filter="data")
        if files.wait():
            sys.exit(f"no commit called {commit}")
    source = fresh if commit else REPO
    skip = [f"--exclude={name}" for name in LEFT]
    subprocess.run(["rsync", "-a", "--delete", *skip, *(source / n for n in NEEDED), to], check=True)
    if commit:
        subprocess.run(["rm", "-rf", fresh], check=True)


def main():
    name, *rest = sys.argv[1:]
    commit = None
    if rest[:1] == ["--at"]:
        _, commit, *rest = rest
    if not rest:
        sys.exit(__doc__)
    copy = BUILD / "apart" / name
    fill(copy, commit)
    log = copy.with_name(f"{name}.log")
    os.nice(10)  # Someone may be playing meanwhile.
    with log.open("w") as out:
        done = subprocess.run(["just", *rest], cwd=copy, stdout=out, stderr=subprocess.STDOUT)
    for line in log.read_text(errors="replace").splitlines():
        if TELLS.search(line):
            print(f"{name}: {line[:400]}")
    print(f"{name}: {'went well' if not done.returncode else 'FAILED'}, all of it is in {log}")
    sys.exit(done.returncode)


if len(sys.argv) < 3:
    sys.exit(__doc__)
main()
