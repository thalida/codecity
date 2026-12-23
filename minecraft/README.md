# CodeCity for Minecraft

A Fabric mod that turns a repo into a city you can walk around. The design is in
[docs/superpowers/specs](../docs/superpowers/specs/2026-12-23-minecraft-mod-design.md).

- `core/` is plain Java with no Minecraft in it: it reads a scan, lays the city
  out and decides which block goes where.
- `mod/` connects that to the game.

## Working on it

You need JDK 25 (`brew install openjdk@25`). Then:

```sh
just test-mc          # run the mod's tests
just mc-export        # refresh what the tests compare against
just mc-export-check  # fail if that is out of date
```

## Staying the same as the web app

The layout here is a port of `app/src/city/layout/`. `just mc-export` runs the
original on a set of sample repos and saves the results, and the tests require
the port to give the same ones. So when you change the layout, the settings or
the sample repos in the web app:

1. Run `just mc-export`.
2. Run `just test-mc` and port whatever now differs.
3. Give any new setting a line in `settings-coverage.json`: `same`, `adapted` or
   `left-out`.
