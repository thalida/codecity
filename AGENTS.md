# Agent guide

Guidance for AI agents (and humans) working in this repo.

## Where the backlog lives

Open work is tracked in **GitHub Issues**, not in this repo. Don't keep a `TODO.md`.

```sh
gh issue list                          # everything open
gh issue list --label cat:bug          # just bugs
gh issue list --label P1               # highest priority
gh issue view <n>                      # full context for one item
```

Most labels are namespaced. **Category:** `cat:bug`, `cat:enhancement`,
`cat:documentation`. **Priority:** `P1`–`P4` (P1 highest). **Status:**
`status:in-progress`, `status:duplicate`, `status:wontfix`, `status:abandoned`.
Plus `question` and `idea`, and the un-namespaced `security` + `dependencies`
that the weekly Trivy scan puts on the issues it files.

If you discover new work, file an issue rather than leaving an inline `TODO`.

## Working an issue

Start each issue in its own git worktree on a branch that GitHub links back to the
issue. Pick the branch prefix from the issue's `cat:` (category) label:

| Category label      | Prefix   |
| ------------------- | -------- |
| `cat:bug`           | `fix/`   |
| `cat:enhancement`   | `feat/`  |
| `cat:documentation` | `docs/`  |
| anything else       | `chore/` |

(Priority is a separate axis: `P1`–`P4` are priority tags, not types — pick the prefix from the `cat:` label.)

```sh
N=62                      # issue number
PREFIX=fix                # from the table above
SLUG=initial-frame        # 2-4 word kebab summary
BRANCH=$PREFIX/issue-$N-$SLUG

gh issue edit $N --add-assignee @me                 # assign it to yourself
gh issue develop $N --base main --name $BRANCH       # create the branch ON GitHub, linked in the issue's Development panel
git fetch origin
just worktree-setup $BRANCH                          # worktree at .claude/worktrees/${PREFIX}+issue-$N-$SLUG
cd .claude/worktrees/${PREFIX}+issue-$N-$SLUG && just setup
```

`gh issue develop` is what creates the real issue↔branch link (and a base for
`gh pr create`); plain `git worktree add -b` skips that link. Open the PR with
`Closes #N` so merging auto-closes the issue.

`just worktree-setup` carries over `.env.local` and `.claude/settings.json`: both
are gitignored, so a plain `git worktree add` leaves the new tree unconfigured.

**Never commit to `main`.** All work for an issue is committed on its worktree
branch — do every edit and `git commit` from inside the worktree, never in the
main checkout. Before each commit, confirm you're on the feature branch:

```sh
git branch --show-current    # must be your feat/fix/... branch, NOT main
```

A commit made in the main checkout is stranded off the branch: it never reaches
the PR, and it lingers on local `main` after the real work is squash-merged.

**Before opening a PR, check `main` is clean of stray commits:**

```sh
git fetch origin
git log --oneline origin/main..main    # must be EMPTY — nothing local-only on main
```

If that lists anything, a commit landed on `main` by mistake — move it to the
right branch (`git cherry-pick` onto the feature branch, then `git reset --hard
origin/main` on main) before continuing.

## Tearing down a merged issue

Once the PR is merged, clean up that issue's workspace: worktree, branch, and the
docker stack `just dev` spun up for it, volumes included. Skipping the volumes is
how you end up with dozens of `*_codecity-cache` and `*_codecity-test-*-cache`
orphans from branches that no longer exist.

```sh
just worktree-teardown fix/issue-61-image-tooltips   # from the main clone
```

That does the whole sequence: it refuses unless `gh pr list --state merged --head
$BRANCH` finds a merged PR, then removes the containers, the network, every volume
either project name owns, the worktree, and the branch (`-D`: a squash-merge looks
"unmerged" to `-d`), and prunes the remote head.

The two volume families use DIFFERENT project names: the dev cache keys off the
branch (`codecity-<branch-with-dashes>_`), the test caches off the worktree dir
basename with non-alphanumerics stripped (`fix+issue-61-foo` -> `fixissue-61-foo_`).
The recipe sweeps both by prefix rather than naming each volume, so a cache family
added later can't be left behind.

The merged-PR query is the authoritative "is it safe to delete" check — don't rely
on `git cherry origin/main $BRANCH`: a multi-commit branch squash-merges to a single
commit, so cherry reports every commit as `+` (not upstream) even though it's merged.

Name the network and volumes explicitly; do not reach for `docker network prune -f`
or `docker volume prune`. The global prune reaches beyond the torn-down issue: it
once deleted `codecity-main_default` while the main dev stack was mid-restart,
leaving those containers pointing at a gone network (`just dev` then fails with
"network ... not found"; recover with
`docker compose -p codecity-main -f docker-compose.dev.yml down`, then re-run).

## Layout

- `app/` — Preact + TypeScript frontend. Two routes, one view each: `/` is the
  landing (pick a project) and `/city?src=…` is a world. The URL is the source of
  truth for both — `router/` owns it, and `?src`, `?mode`, `?commit` and `?sel`
  all survive Back and Forward.
  - `src/city/` — the 3D city, a signals-driven mini-app. Layout runs in a
    worker under `src/city/layout/` (snapshot-tested — keep output identical).
  - `src/state/` — seven stores under `stores/`, each named for the question it
    answers. `settings/` is its own subsystem: schema, drafts, reactions and
    indicators over the fields they operate on.
  - `src/components/` — grouped by what a component is, not where it appears. A
    component used by exactly one thing lives beside that thing instead.
- `api/` — FastAPI backend that walks the repo and serves the manifest. Layered,
  and imports only ever point down: `routers/` → `scan/` → `git/` and `cache/` →
  `models/`, `core/`, `utils/`.
  - `routers/` — the whole HTTP surface, one module per route family. `sse.py`
    is the streaming plumbing the two SSE routes share, not a route.
  - `git/`, `scan/` and `cache/` each curate a barrel in `__init__`.
    `api/tests/test_package_boundaries.py` fails if anything reaches past one.
  - `models/` — Pydantic, and the only definition of each shape. The scanner
    builds these directly, so there is no second copy to drift from.
  - `core/` is codecity-specific (config, security, progress); `utils/` is the
    part that would drop into another project unchanged.
  - `git/`, `scan/`, `routers/` and `models/` carry a README each. Read it
    before working in one.
- `minecraft/` — a Fabric mod that builds the same cities in Minecraft. `core/` is
  plain Java and ports `app/src/city/layout/`; `mod/` is the Minecraft side. Its
  tests hold the port to the web app's own output, so a layout or settings change
  there needs `just mc-export` and a matching change here. Read its README first.
  - A building pack is whole buildings with marks for what may repeat, plus labels
    and palettes (`minecraft/studio/README.md`). The code only picks one that fits,
    repeats marked parts and swaps labeled blocks. It never names a style or a
    style's blocks. Numbers count too: a size, chance or cutoff that shapes how a
    building looks is read from the pack, never written in code.
- `.github/` — readme assets + CI workflows.

## Commands (run via `just`, not raw npm)

`just --list` is the source. The ones you'll want most: `just dev`, `just test`,
`just lint`, `just gen-types`. `just release` ships to production.
`just test-mc`, `just mc-client` and `just mc-look` test, play and photograph the
Minecraft mod. Never run its Gradle by hand or from a script of your own: if no
recipe does what you need, add one. `just mc-apart NAME RECIPE` runs any of them
on a copy, so files can change meanwhile. `just mc-pack-check-all` tries every
size of every building, `just mc-pack-changes` lists which blocks changed, and
`just mc-ship COMMIT` tests a commit and puts it in the Modrinth app.
`just hero-image` recaptures the landing's fallback wallpaper from the showcase
pose, so the still and the live backdrop stay the same city.

## Conventions

- Comments explain non-obvious **why** only — no migration/historical narration.
  Capped at 2 lines (4 for a file header) in both languages, enforced at push.
  Longer guidance goes in the package's README, not a comment block.
- Single signal source-of-truth; explicit reactions, no implicit ordering deps.
- Commit incrementally at each green stop point; reference the issue you're closing.
