# CodeCity for Minecraft

A Fabric mod that turns a repo into a city you can walk around. The design is in
[docs/superpowers/specs](../docs/superpowers/specs/2026-12-23-minecraft-mod-design.md).

- `core/` is plain Java with no Minecraft in it: it reads a scan, lays the city
  out and decides which block goes where.
- `mod/` connects that to the game.
- `editor/` changes the building packs from inside the game. It only runs from this
  project and never ships: it builds no jar, and `neverShipped` fails if any of it
  turns up in the mod or the mod pack.

## Working on it

You need JDK 25 (`brew install openjdk@25`). Then:

```sh
just test-mc                # every test, including those inside a real server
just mc-client              # play it
just mc-editor              # change the building packs in the game
just mc-look owner/repo     # tour a city in the real game and save pictures
just mc-editor-look "Settings,Icon size"  # click those in the editor and save pictures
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
| `/codecity sample`                | Opens a street showing every building style    |
| `/codecity home`                  | Back to where you came from (anyone can)       |
| `/codecity list`                  | Names the cities in this save (anyone can)     |

## The building packs

They are in `mod/src/main/resources/data/codecity`: a pack's labels and palettes
in `codecity/pack/<pack>.json`, its buildings in `structure/<pack>/`. Change them
with `just mc-editor`, which opens a world where every building stands as real
blocks. Save writes the changed ones back; anything unsaved is kept for next
time. [BUILD-SYSTEM.md](BUILD-SYSTEM.md) says how a pack works.

The two packs so far were drawn by the scripts in [studio/](studio/README.md),
which also check every size and take pictures in the real game.

A building is an ordinary Minecraft structure of ordinary blocks. Marker entities
in it say the rest: one tells what repeats and where floors start, and one in a
block's spot gives that block its label.

`mod/src/main/java/io/codecity/mod/pack/` turns a pack and a file into blocks.
Cities don't use it yet: only the editor's Preview does.

## The kit of parts

A building is stacked from one-floor parts drawn as text, one file per style in
`core/src/main/resources/codecity/kit/`. Change a file, run `just test-mc`, and
look at the result with `/codecity sample`. That street is rebuilt each time the
server starts, and the game names each building so it's easy to say which one
needs work. Real cities keep plain boxes until its look is approved.

- **`sections`**: a floor of one window's width, 4 across and 4 tall, top row
  first. `wall` is the wall itself and `outside` is what sticks out from it by one
  block; a space there means nothing. Narrower windows leave out columns, and the
  right half of a wall is mirrored. A `CORNER` is 1 across.
- **`keys`**: which role each letter stands for. `wall`, `vivid` and `pane` come
  from the file: its type's colour, that colour at its brightest, and its windows.
- **`trims`**: sets of blocks for the roles. Each building uses one set, picked by
  its path. **`blocks`** holds the roles that are the same for every set.
- A role is one block name, or four: pristine, lived-in, worn and abandoned.
  Blocks separated by `|` are mixed. `{out}`, `{in}`, `{left}` and `{right}` become
  compass directions for whichever side the part is on.
- **`roofs`**: which shapes from `Roofs.java` the style picks from. Name one twice
  to make it more common.

Copper must be a `waxed_` block, or it would keep changing colour, and leaves must
be `persistent=true`, or they would decay.

## Staying the same as the web app

The layout here is a port of `app/src/city/layout/`. `just mc-export` runs the
original on a set of sample repos and saves the results, and the tests require
the port to give the same ones. So when you change the layout, the settings or
the sample repos in the web app:

1. Run `just mc-export`.
2. Run `just test-mc` and port whatever now differs.
3. Give any new setting a line in `settings-coverage.json`: `same`, `adapted`,
   `built-in` or `left-out`. A `built-in` one has a fixed value in the mod, because
   the building designs depend on it, and must never appear in the menu.

What Minecraft does differently from the web app is in
`core/src/main/resources/codecity/settings-minecraft.json`. The **Settings** screen
in `just mc-editor` changes it. A new setting shows up there once it's in
`WorldSettings.FIELDS`, so add it when the mod starts using it.

Settings only Minecraft has, such as how big the file icons are, are described in
`settings-own.json` beside it, in the same form as the web app's.

**File icons** are the web app's own. `just mc-export` copies its table of which
file gets which icon, and draws every icon onto one sheet,
`mod/src/main/resources/assets/codecity/textures/file-icons.png`. The server sends
each player where the icons of their city go (`CityIcons`), and `IconRenderer`
draws them. They aren't blocks or entities, so nothing about them is saved.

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
