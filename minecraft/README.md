# CodeCity for Minecraft

A Fabric mod that turns a repo into a city you can walk around.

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
just test-mc-core           # only the tests that need no game
just test-mc-only "*gate*"  # only the tests in the game with this in their name
just mc-apart NAME test-mc  # any of these on a copy, so you can keep changing files, or run several at once
just mc-client              # play it
just mc-editor              # change the building packs in the game
just mc-look owner/repo     # tour a city in the real game and save pictures
just mc-look owner/repo map # only its map, before and after a walk
just mc-look owner/repo streets # only from the plaza, the streets and above
just mc-look owner/repo roads # only a new and an old street of every width
just mc-look owner/repo small # every small building of every era side by side
just mc-look owner/repo houses # the same for bigger ones
just mc-look owner/repo text # only the card, a door's name and the name on the road, on a real screen's size
just mc-look owner/repo gates-0 # only the first era's gates by day, four of each width, new, worn and old
just mc-look owner/repo life # only the air of a street in every style, and fog on worn ones
just mc-look owner/repo speed # only how long a picture takes; speed-parts also without each part
just mc-look owner/repo drag # only how long a picture takes while the big map is dragged
just mc-look owner/repo gem # only the gem at the start, from near and far
just mc-look owner/repo arch-sizes # arches of each width with few and many buildings, in every era
just mc-look owner/repo plaza # only the landing area and main gate in every era; plaza-sizes the narrower gates
just mc-look owner/repo names # only the name of a street of each width, from three sides
just mc-look owner/repo grown # only the oldest streets there can be, in every era
just mc-look owner/repo trees # only two rows of trees: one growing old, and one for each month
just mc-look owner/repo forest # only the repo's real commits as trees around its city, colored by season
just mc-look owner/repo land # only the country around the city
just mc-look owner/repo mist # only where a waterfall ends, from close by to as far as anything shows
just mc-look owner/repo pictures # only a few buildings with a picture on their walls
just mc-look owner/repo empty # only empty files' plots in every era, and a building that failed
just mc-look owner/repo card # only the card about one file, from three sides
just mc-look owner/repo bar # compares the locator bar with what is really ahead, all over the city
just mc-look owner/repo point # only what cards, outlines, names and allays do as you look at things
just mc-look owner/repo sky # only the sky
just mc-look owner/repo day # a whole day, then rain
just mc-look owner/repo wear # only buildings of every era and size as they age; wear-early from new, wear-streets for streets
just mc-look owner/repo blend # only streets and buildings on their way to the next style, new and worn
just mc-look owner/repo chimneys # only chimneys from close by, and whether a fire shows in any size of any building
just mc-look owner/repo day "" PROFILE/shaderpacks/PACK.zip # the same under a shader pack, from a game with Iris
just mc-look owner/repo ends # only closed street ends and small buildings, in every era
just mc-look owner/repo lobby # a new CodeCity world, from the lobby into the repo and back
just mc-look owner/repo atlas # the atlas with few and many cities, then the repo picked over another
just mc-places AFTER [BEFORE] # list every block of a few whole cities, and what moved since an earlier list
just mc-editor-look "Settings,Icon size"  # click those in the editor and save pictures
just mc-editor-look "Settings,Soft edge,NEAREST FADES=0.5,Fading"  # type into a field, by its name in settings.json; it counts at the next click
just mc-update              # put the mod in the Modrinth app on this Mac
just mc-ship COMMIT         # test that commit and put exactly it in the Modrinth app, once the game is closed
just mc-server              # run a server; Minecraft asks you to accept its EULA first
just mc-export              # refresh what the tests compare against
just mc-export-check        # fail if that is out of date
```

The mod asks codecity.io for scans. To use a CodeCity on your own computer, add
`-Dcodecity.server=http://localhost:<port>` to the game's Java arguments.

## In the game

CodeCity is a world type: pick it under World Type when you create a world, or set
`level-type=codecity:codecity` in a new server's `server.properties`. You start
in a lobby, an observatory on a piece of land floating in space. Minecraft calls any world type that
brings a place of its own experimental; the mod hides that warning for CodeCity worlds only. The
normal Overworld, Nether and End are there too, but nothing leads to them. In the lobby:

- Right-click the atlas, the table in the middle. It shows the map of every city, the one you
  were in last first: click one to go there.
- Type a repo at the top to go there. If it has no city yet, that adds it. As you type, GitHub suggests public
  repos: click one, or pick it with the arrow keys and Enter.
- Pick another one while a city is loading and you go there instead. Close the atlas and you go nowhere.
- Sit on a cushion, or look at the shelves. What stands on them stays there.
- To come back, walk through the portal where you arrived, with "Lobby" over it.
- Press M in a city for a map as big as the screen, also while you fly. It opens around you. Scroll to zoom,
  drag to move, and it always opens around you. Click a building, tree, street or the portal
  to go there. It marks the oldest, longest, biggest and most edited file, the newest edit, the biggest, freshest
  and stalest folder, the oldest, newest and biggest commit and the portal. M or Esc closes it, and the key is under Controls.
- The map you get in a city goes in your other hand, and shows what is around you.

Every city has benches with cushions wherever there is a good view: water, the open sky, or the
city from a hill.

Every city is an island of its own, which ends a little past the last tree. An invisible wall farther
out keeps you near it, and whoever falls off is back in the lobby, unhurt.

Playing there is normal Minecraft, with these rules of our own:

- Nobody gets hungry, and nothing hurts anyone: not a fall, a crash or lava. `/kill` still works.
- Whoever comes into the lobby gets wings and a rocket that never runs out, if they don't have
  them.
- Whoever is in a city without its map is lent one until they leave.
- Only bats live in a city, more and more of them around a building as it wears, and two black cats in the lobby.
- It's all for looking around: who plays in Survival is in Adventure mode everywhere. Play in
  Creative to change the lobby, which keeps what is built there.
- A city is built again when someone comes to it and nobody else is there. Anything left in it is
  gone.

The rest are Minecraft's own game rules, which `WorldRules` sets once when the world is new, so
`/gamerule` can change any of them.

## The building packs

They are in `mod/src/main/resources/data/codecity`: a pack's labels and palettes
in `codecity/pack/<pack>.json`, its buildings in `structure/<pack>/`. Change them
with `just mc-editor`, which opens a world where every building stands as real
blocks. Save writes the changed ones back; anything unsaved is kept for next
time. [studio/README.md](studio/README.md) says how a pack works,
[CITY.md](CITY.md) what the city shows, and
[MINECRAFT-FEATURES.md](MINECRAFT-FEATURES.md) what the game offers that the mod could still use.
[SYSTEM.md](SYSTEM.md) says how it is all one system.
[audit/](audit/) lists what the code still decides outside that system.

The packs were drawn by the scripts in [studio/](studio/README.md),
which also check every size and take pictures in the real game.

A building is an ordinary Minecraft structure of ordinary blocks. Marker entities
in it say the rest: one tells what repeats and where floors start, and one in a
block's spot gives that block its label.

`mod/src/main/java/io/codecity/mod/pack/` turns a pack and a file into blocks, for
the editor's Preview and for real cities alike.

**Which pack a file gets** goes by how many weeks it was worked on, so a city is upgraded as
people work on it: medieval, then Victorian at 2 weeks, art deco at 3, Modern
at 6 and Aetherpunk at 12. However many days of a week someone worked on it, it counts once, and the week a file was added in is the first. A week starts with the first day of work after the last one is over. A file nobody knows the weeks of has the style of its folder. Each pack only says its era's place among the others (**Era**), and `Eras.spaced`
spreads them out up to **Weeks to the last era**, each taking longer than the one before. So a new one
joins in by having a place, and one without isn't used. A file only ever gets more of them, so a
building never goes back a style. CodeCity counts them, and keeps the count when a file
is moved.

**How worn a building is** goes by how long nobody touched its file, as much every year, until it is a full ruin after **Years to a
full ruin** (`Aging`). Everything that wears reads that one number. Each block goes from new to worn to gone. Nothing falls before something
counts as **Worn**, and **How ruined a full ruin is** says how much does by the end. Roofs and damp places are first (`Exposed`, `Turns`), which never makes it more. **Moss and cobwebs at a ruin** says how much gathers.
An edit takes off a share of the wear there is, so that **Edits to fix a ruin** in a row make even a ruin **Fresh**. The edit that takes a file
to a new era builds it anew, and it wears from that day on. `Wear` works it out from the last day of work in each of those weeks.

**Everything known about a repo** is in one place, `Facts` (`core/facts`). It is worked out once from a scan, saved with the city and
sent to players as it is. What stands in a city only says which file, folder or commit it is of. Nothing else counts, compares, averages,
ranks or reads a date. What nobody knows is null there, and a size in the middle when it is drawn. `AnswersTest` has every answer for a
few repos written down, so a change shows what it does to all of them.

**Styles blend into the next.** One palette of a pack can say what parts turn into on the way to
the next style, here called `Next`. No building is made of it. The farther a file is, the more of
its rows take the place of the usual ones, from the top, always a whole part at a time. What a building doesn't have is skipped. Streets and
gates do the same. Put first what only shows from close by, and last what the style is known by.
How far a file is goes by the day: 0 when it just got to its style, and 1 would be the next one.

A file no pack can build for stands as a plain box, and the log says how many do.
After a pack changes, pick the city in the atlas again: it is built with the new one, unless someone else is in it.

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

Every setting of the mod is in `core/src/main/resources/codecity/settings.json`: what each
one is under `values`, and what there is to choose under `editor`. What isn't there is as
in the web app. The **Settings** screen in `just mc-editor` draws itself from that file and
saves to it. [SYSTEM.md](SYSTEM.md) says when something deserves a place there.

**File icons** are the web app's own. `just mc-export` copies its table of which
file gets which icon, and draws every icon onto one sheet in shades of gray,
`mod/src/main/resources/assets/codecity/textures/file-icons.png`. The server
sends each player where the icons of their city go (`CityIcons`), and
`IconRenderer` draws each in its building's color, the `icon` one in
`colour-families.json`. The file's icon and name show again, smaller, where the
way to its door meets the street, and a street's name hangs over its entrance
beside a folder. It moves to whichever side of the arch you are on, in your own game
only. The main street has none, as the city's name is right over it. None of
these are blocks or entities, so nothing about them is saved.

**The main street's gate** is its own drawing (`city_gate_<width>`, use `main`), made to hold the gem
over its middle and set with the gem's eight colors. **The landing area** (`plaza`, use `plaza`) is
the gem seen from above, in each era's own stone. Both are drawn in `studio/styles/<era>/street.py`
with the shared parts in `shared/streets.py`; `just mc-look owner/repo plaza` shows all five eras,
and `plaza-sizes` the narrower gates.

**The gem** from the web app hangs over that gate, with a light going up from inside it that
shows from anywhere in the city (`GemRenderer`). It is a tesseract (`Tesseract`): two gems joined
through a fourth direction, turning inside out, with the outer one half see-through. `START_GEM`'s form makes it one of two cubes, or the
web app's plain gem. CodeCity's own `GEM` settings say how it looks and moves; `START_GEM` has its
height and its light.

**The city's name** floats over the gem (`CityName`), and goes up and down the light to stay where
you look. It also shows across the screen of whoever arrives (`CityTitle`), as one of the game's own
titles, while a little of the gem's light washes over it (`ArrivalShimmer`). Nothing else comes up until it
is gone: no card, no name on the locator bar, and nothing from the game about the map you get. The `CITY_NAME`, `CITY_TITLE` and `ARRIVAL_GLOW` settings change them.

**The map** is drawn on the game's own map page, with its buildings standing up from it (`MapPage`).
Each file's icon is on its roof. It shows the city around you, and
flying higher shows more, with larger street names and icons. The faces of others in the city are on
it too: the server tells each game where they are (`FriendsSent`). It is dark, on the game's own map paper, with big flat patches for the
world's hills (`Relief`), every commit's tree, and streets in the color of their era, duller the more worn. Water, gates,
the portal and benches are on it too (`CityMap.Thing`), benches only from up close. The `CITY_MAP` settings change how it looks.

**Landmarks** use Minecraft's own locator bar: the main street and the nearest streets have a marker over the
hotbar, big ones from farther away (`Landmarks`). The middle belongs to one street: the first you would
come to by walking straight on (`Ahead`), with its name and how far that is. Every other marker points to the nearest part of its street. The main street
and the ground you arrive on are one place, the repo (`CityIcons.Street.grounds`), for the bar, the map, the cards and the
name on the ground. Once you're at the repo, the bar has the way to the lobby's portal instead. On any other street a small
gate points to its entrance. The `LANDMARKS` settings turn
them off or change how many there are. `studio/tools/markers.py` draws the markers, and the cursor that drags the big map.

**The card** at the top of the screen is about the file, folder or commit whose building, street or tree
you look at. `Looking` finds it from the block in the middle of the screen, for the card, the outline, the
allays that come and the bar alike, and `FileCard` decides what it says,
`Says` words what is known, and `Card` draws all three kinds the same way: pictures on the left, words
from one edge on. A second card comes down from under it and says why the thing looks as it does, and is
always as wide. Buildings and streets word it the same way, and a street says "avg" where a number is an average. Each has two bars: how far it got through the eras (`Timeline`, whose
names, icons and colors come from the packs) and how worn it is. A tree has one for how grown it is, and
a row for each author with an allay in their color and how many commits set its size (`ColoredAllay`). The
gem and the main street both stand for the repo, so they share one card, one icon and one marker on the
locator bar. The `FILE_CARD`
and `WEAR_ICONS` settings turn each part off, move it, or change how far it reaches and how long you have
to look first. What it's about gets a white outline (`Hover`).

**Names** by doors and over streets fade with distance (`NameFade`), streets much later than buildings.
The `DOOR_LABELS` and `STREET_NAMES` settings change both.

**One bad part never ends the game.** Minecraft closes on any error in what it calls, so a city's
buildings, streets and chunks are made through `Safely`: what fails is left out and logged. What
runs every frame turns itself off instead. Tests look for these failures, since players won't see
them.

**Pictures** hang on the front of picture files' buildings, and CodeCity's pattern of the
bytes on other binary files'. Each player's game asks codecity.io for the ones nearby
(`PictureRenderer`), sending only the repo's address and branch and the file's path.
Each hangs in a frame from the building's own pack, made of blocks (`Billboards`). A frame takes the
largest free spot on the front, clear of the door, and a front without room gets none. The
game keeps where they are with each chunk (`CityPictures`). They are painted in large pixels, like the
game's own paintings. What Java can't read, such as an svg or a webp, is
drawn by codecity.io (`/api/picture`). A video shows its bytes, and so does a picture nobody can draw. The `PICTURES` settings, and CodeCity's own `MEDIA_` and `DATA_` ones, change how they look.

**The air** of a street comes from its style's pack: which of the game's particles drift through it
(`air`) and which of the game's music plays there (`music`). Crystals chime and sparkle as someone walks by (`touch`, by `CityTouch` in that player's own game only),
and going in under an arch plays a few notes of its era (`arrival`, by `ArchSounds`). **Fog** lies on worn streets,
thicker the more worn they are. Streets hum, more quietly the more worn they are, while more and more creaks and drips come (`StreetSounds`, with the sounds in
`sounds.json`). `CityAir` hands the particles, music, fog and light to the game, which has a place
for each of them in every world. The `STREET_LIFE` settings set how much of each there is, the same in every style.
Lamps glow in the color a pack gives them (`light`). How bright each one is its block says, by the wear of its own street.

**The sky changes** slowly by the world's own clock (`SkyChange`), so everyone in a city sees the same
one: the river of stars brightens while the other stars fade, and back. The `SKY_CHANGE` settings say how much and how
fast.

**Day and night** come and go as in Minecraft, with its own sun, moon and moon phases, on a clock of CodeCity's own
(`world_clock/city.json`), so no other world's time changes. It stays one sky: the night's river of stars and every star keep their
place, and the sun's light is laid over them (`SkyDay`, by how high the sun is). The `TWILIGHT_SKY`, `SUNRISE_SKY`,
`DAY_SKY` and `SUNSET_SKY` settings are what it looks like then, and `DAY` how long a day takes, or that it's always night.
The times `/time set` knows by name are in `timeline/city.json`.

**Commands win over CodeCity's own rules.** `WorldRules.once` sets each rule one time, and again only when its setting changes, so what someone
changed with `/gamerule`, `/time` or `/worldborder` stays, also after the world was closed. People in Survival are switched to Adventure the first
time they come, and never again. Nobody gets hurt, except by `/damage`, by an effect they were given, or by falling, fire, water or cold once that
rule of the game is turned on. `CommandsGameTest` runs the game's commands in a normal world, the lobby and a city. What works in the first has to work in the others.

**The weather** is Minecraft's, with rain and storms, and `RAIN_SKY` says how often and how gray the sky turns (`RainSky`). A server
has one weather for all its worlds, and each of them would move it on, so only the lobby does (`ServerLevelMixin`).
Lightning in a city is only to look at: it starts no fire, hurts nobody and brings no riders. It never snows, as snow would
cover the streets.

**On the way to a city** a bar like the ones of bosses shows how far it is, from picking a repo in the atlas until arriving (`Journey`).
Closing the atlas calls the trip off (`CityTravel.stay`), and the city only goes on loading if someone else waits for it. A light on it always moves, so a slow step never looks stuck.

**Places** such as the oldest file or the biggest commit are pins on the map that M opens, with a
color for each type of place: files, commits, folders and the portal. Cards name them in the same color.
They are named after what is in the code, never after what stands for it. The longest file has the most lines, so its building is the
tallest, and the biggest takes up the most space, which can be a picture. The most edited one was worked on in the most weeks. The
biggest folder has the most files right in it. The freshest is the one whose own files were worked on in the most weeks of the
last month before the scan, and the stalest had no edits anywhere in it for the longest time. What nothing is, has no pin,
and something that is more than one of them has one pin and lists them all (`Picks`).

**An allay is one person.** `Allays` draws one for everyone with commits near you, in each player's own
game only. It starts at their tree by the gem, or at the one closest to a road if none is in sight of it, spirals up it (`Spiral`) and flies on to the
closest it hasn't been to (`Flight` and `Trip`), but only among the few of its trees in front of you, so it keeps up as you walk. When you look at a tree, everyone who worked on
its commit comes there at once, spirals up it and flies on, and the sparkles behind them show where they
flew. One that isn't on your screen is at once at its person's closest tree in front of you, also when it flew up past the top. One you can see always flies. Every tree has a few sparkles in the colors of its authors, and many more while their
allays are there. The `ALLAYS` settings change all of it.

**Bats** fly around worn buildings: the more worn one is, the more it has, up to `BATS.MOST` at a ruin (`CityBats`). The server adds them
near a player and takes them away again, so none are ever saved. They keep a block off walls.

**The forest** (`Forest`) has a tree for every commit, beside the street of the folder it was mostly about,
newest closest. Commits about no folder line the main street. Those about folders that are gone are the old
forest (`OldForest`): groves all the way around the city, with a stretch for each old main folder that is as long as it has
commits. A tree's month picks its leaves, its season one of three woods, its age how tall and its files how wide it is.
Its commit makes it differ a little from all others (`TreeForm.varied`): how bent, how thick, where its branches sit.

**Snow** on winter trees never melts beside a lamp (`SnowMixin`), as no new snow ever falls.

**The wild land** around a city is a biome of its own (`worldgen/biome/city.json`). Its plants grow in
drifts, fewer beside the city (`WildPlants`), and each names the eras it grows beside: `from` 0 is the
oldest style, `to` 1 the newest. Its grass goes slowly between two colors (`GrassColor`). Water shapes the land (`Cover`):
it's lush and teal by lakes and in dips, a few of which are little marshes, turns to meadow farther away, and is violet on the
hills, some with crystals. By the forest it's mossy, with mushrooms on dark soil here and there. Two kinds of ground only mix
where they meet, in clumps that get smaller farther in, and their plants grow across that line. The `WILD` settings change all of it.

**The lobby** is an old observatory full of books (`MapRoom`), and for everything else a city with nothing but a plaza, so the gem
works there as it does in a city. It has no locator bar. The room and the moon gate with Minecraft's own portal that
leads back from each city are Minecraft structures (`data/codecity/structure/lobby`): draw them in `studio/tools/lobby.py` and run
`just mc-lobby`. They are only put up in new land, so an old
world's lobby stays as it was built. `PlaceName` floats the names over the portal and the atlas.

**The atlas** is the way in. It's Minecraft's enchanting table with the name "Atlas" (`Atlas`), and right-clicking it in the
lobby opens `AtlasScreen` instead of the game's own screen. The server sends the list of cities (`CityStore`) at once and each
city's map when its page is open. The map is kept when someone comes to the city, or made when the atlas first asks for it, and
`CityPicture` draws it with the code of the map in your hand. Each player is on one `Trip` (`CityTravel`): a new pick ends
the last, and `CityLoader` stops a load nobody waits for. Suggestions come from GitHub's public search (`RepoSearch`), asked by
each player's own game with what they typed and nothing else, and never for a link. GitHub answers 10 times a minute, so
nothing is asked twice, and there are none for a while after that. The `LOBBY` settings can turn them off.

**A city's map** is lent to whoever is in it. M opens one as big as the screen around you (`MapScreen`), drawn like in the atlas and only anew
when it's zoomed or moved, with everyone's place on top. It works like popular map mods: the left button drags, the wheel
zooms to the mouse, and a press that hardly moves is a click, if the mouse also stays there for a moment after it. While it's dragged, the mouse is read again right before
it's drawn, and the cursor is drawn with the map, so neither can get ahead of the other (`LiveMouse`). Pins always point to the real spot, so close ones cover each other.
File icons only show on roofs as wide as `CITY_MAP.ICON_FROM`, so each is on what a click on it picks. A click sends the block it is on, and the server (`MapTravel`)
picks a free spot in front of what stands there. The map stays up until the game has drawn what is `CITY_MAP.READY` blocks
around that spot, so nobody sees it appear bit by bit. A repo
keeps one number for good, and its map's id is counted from that.

**Islands** (`Island`): the land ends past everything that is built or grows, by CodeCity's own ground buffer
and in the shape its island settings give. It is a piece of ground torn out of
the world, so from below you see what was in it: soil that goes with what's on top, layers of earth and then rock with thin
seams in them, gems, gardens hanging near the edge and crystals at its lowest, as `UNDERSIDE` says. The lobby's is as big as `LOBBY` says. Minecraft's world border, which isn't drawn here, is
the wall around it: a square, `PLAINS.WALL` blocks past the island. It has no top. Below the world's lowest block `CityTravel` takes people back.

**The land** is Minecraft's own plains (`CityLand`): the game's noise put together the way the game
does it, with no animals, and no trees but the commits. `Plains` brings it level with what
is built. From there it rises or falls by at most `PLAINS.SLOPE` blocks for each block farther away, and evens out
until it is at its own height. `PLAINS.HILLS` is how strongly it does so on its own. The game's own way of fitting land to villages
(`Beardifier`) reaches only 12 blocks out, so it can't do this for a city.
Its top (`Cover`) goes by where it is: teal in low places and by water, violet on hills (high and low by this island's own land, on the one formula), moss by the forest, grass on the rest.

**Benches** (`Benches`) stand on level open land wherever there is a good view: of water, over the island's edge, or from a hill back at the city.
Lakes get theirs first. They fill all such places, `BENCHES.APART` blocks from each other. How close the city still fills the view goes by its tallest building. What one looks like is a structure too, drawn in `studio/tools/lobby.py`.

**Water** (`Waters`): lakes, only outside the outline of everything that stands there. They are added until `WATER.SHARE` percent of that land is water (`LOBBY.WATER` in the lobby),
from as wide as the city's usual street to as wide as there is room for. Their banks and their ground go down as fast as `PLAINS.SLOPE` lets land do anywhere.
One that reaches the island's edge has a narrow shore there with gaps in it, and falls off through those. Each lies at one height with ground on every side, so the game never moves it. What falls ends at unseen blocks
(`structure_void`), which hold it back, and players' games draw mist around those (`Mist`). The `WATER` settings change all of it.
Their bed is in patches: pale and muddy in the shallows, dark at the deepest, with wet ground around them. The `POND` settings
hold every block of that. Reeds, ferns, tall grass and firefly bushes grow around them and dripleaves in them: those plants
say how far from a pond they may be (`pond` in `WildPlants`).

**Streets** follow the same rules as buildings, with a folder in place of a file: how much is inside sets the width, the era most of its files are in the style, and
how worn its buildings are on average the wear. The least and the most worn quarter don't count (**Outliers in street wear**). They have no file color. `StreetPlan` says
where each road starts and what leaves it, and `CityStreets` lays the packs'
drawings there. A style with no street drawings uses those of the nearest style
that has some. The drawings bring their own curbs, and `CityStreets` leaves those open at doors
and where streets meet. It also puts a style's `thing` pieces, like carts or parcel lockers,
beside its roads, clear of doors and with room to walk.

## Why it is the way it is

**Every city is its own world.** Nothing is next door, so a city can grow as much
as it needs. Minecraft has no public way to add a world to a running server, so
`MinecraftServerAccessor` reaches in for the list of worlds and `CityWorlds`
builds one the way `MinecraftServer.createLevels` does. Check both first when
updating Minecraft. All saved cities open as the server starts, because a player
whose world isn't open yet is sent to the lobby.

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

**The sky is painted again under shader packs.** Iris leaves out what a mod draws with its
own shaders, so `ShaderSky` paints onto the picture a pack starts from, and `CityAir` and
`LevelMixin` tell the pack where the sun is and what time it is. Packs are never changed, and
their clouds stay a choice in their own settings. It shows with Complementary Reimagined, BSL
and MakeUp. Solas and Bliss make their whole sky at a later step, which covers ours.

## Playing it in the Modrinth app

`just mc-pack` makes `mod/build/modpack/codecity-<version>.mrpack`. Open that file
with the Modrinth app and it sets up an instance with Minecraft, Fabric, Fabric
API and the mod. When you update Fabric API, update `fabric_api_modrinth_id` in
`gradle.properties` too.

A CodeCity world needs the mod: without it, Minecraft can't open the world.
