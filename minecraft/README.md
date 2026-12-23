# CodeCity for Minecraft

A Fabric mod that turns a repo into a city you can walk around. The design is in
[docs/superpowers/specs](../docs/superpowers/specs/2026-12-23-minecraft-mod-design.md).

- `core/` is plain Java with no Minecraft in it: it reads a scan, lays the city
  out and decides which block goes where.
- `mod/` connects that to the game.

## Working on it

You need JDK 25 (`brew install openjdk@25`). Then:

```sh
just test-mc                # every test, including those inside a real server
just mc-client              # play it
just mc-look owner/repo     # tour a city in the real game and save pictures
just mc-server              # run a server; Minecraft asks you to accept its EULA first
just mc-export              # refresh what the tests compare against
just mc-export-check        # fail if that is out of date
```

The mod asks codecity.io for scans. To use a CodeCity on your own computer, add
`-Dcodecity.server=http://localhost:<port>` to the game's Java arguments.

In the game, operators can use:

| Command                           | Does                                           |
| --------------------------------- | ---------------------------------------------- |
| `/codecity visit <repo> [branch]` | Builds the repo's city if needed and enters it |
| `/codecity home`                  | Back to where you came from (anyone can)       |
| `/codecity list`                  | Names the cities in this save (anyone can)     |

## Staying the same as the web app

The layout here is a port of `app/src/city/layout/`. `just mc-export` runs the
original on a set of sample repos and saves the results, and the tests require
the port to give the same ones. So when you change the layout, the settings or
the sample repos in the web app:

1. Run `just mc-export`.
2. Run `just test-mc` and port whatever now differs.
3. Give any new setting a line in `settings-coverage.json`: `same`, `adapted` or
   `left-out`.

## Why it is the way it is

**Every city is its own world.** Nothing is next door, so a city can grow as much
as it needs. Minecraft has no public way to add a world to a running server, so
`MinecraftServerAccessor` reaches in for the list of worlds and `CityWorlds`
builds one the way `MinecraftServer.createLevels` does. Check both first when
updating Minecraft. All saved cities open as the server starts, because a player
whose world isn't open yet is sent to the overworld.

**Nothing is added to a registry that is sent to players,** so people without the
mod can join a server that has it. That rules out new blocks, items and entities.
The sky and biome are data, which Minecraft sends to everyone.

**Finished cities are saved, not worked out again.** Otherwise a mod update that
changed the layout would leave a half-explored city mismatched.

**ICU4J is bundled.** Folders and files are placed in name order, and JavaScript's
`localeCompare` follows ICU's rules; Java's own `Collator` doesn't. The game
includes ICU4J but dedicated servers don't.

**`StrictMath` is used in the layout,** because `Math` may give slightly different
answers on different computers, and one rounding can move a street.

## Playing it in the Modrinth app

`just mc-pack` makes `mod/build/modpack/codecity-<version>.mrpack`. Open that file
with the Modrinth app and it sets up an instance with Minecraft, Fabric, Fabric
API and the mod. When you update Fabric API, update `fabric_api_modrinth_id` in
`gradle.properties` too.

**Before removing the mod**, everyone should run `/codecity home`. Minecraft puts
a player whose world is missing in the overworld at the same coordinates, which
can be inside stone. If the mod is still there and only the city is gone, it
sends them home by itself.
