# Audit part: everything outside the Java sources, the settings files and the studio tools

Paths are inside `minecraft/`, or the repo for the justfile. Nothing was changed and nothing was built or run. This comes from reading the files and from scripts, not from looking at the game.

Each line is: where · what the value is · what it does · verdict.

- **SETTING**: fixed here, a player or the editor should be able to change it.
- **PACK**: belongs to a style. If it is already in a pack file it can already differ per style. It is still listed, because someone chose it.
- **STAY**: I would leave it. Still listed, so you can overrule it.
- **UNSURE**: could go either way.

In a pack, "age 0 / 50 / 100" is how a block looks new, half worn and at its most worn. What is in between is mixed by the code.

**Count: 2696 lines with a verdict.** SETTING 720, PACK 991, STAY 835, UNSURE 150. Of these, 494 are written by hand (sections 1 to 11: SETTING 171, PACK 81, STAY 211, UNSURE 31); the rest are long tables made by script (sections 12 to 23), one line per entry. Some things are in both, first as a finding and then as its rows. In the tables the verdict was given by kind of value, not one by one.

# 1. Build files

## build.gradle

- `build.gradle:6` · all text is UTF-8 · **STAY** technical
- `build.gradle:7` · Java 25 · needed by this Minecraft · **STAY** technical
- `build.gradle:8` · any warning stops the build · **STAY** developer rule
- `build.gradle:11-12` · the same source always makes the same file · **STAY** technical

## settings.gradle

- `settings.gradle:3-8` · where build tools are downloaded from · **STAY** technical
- `settings.gradle:12-15` · three parts: core, mod, editor · **STAY** structure
- `settings.gradle:18-19` · the studio parts are only built with `-Pstudio` · **STAY** keeps tools out of normal builds

## gradle.properties

- `gradle.properties:1` · 2 GB for the build · **STAY** tooling
- `gradle.properties:2` · parts are built at the same time · **STAY** tooling
- `gradle.properties:4` · mod version 0.1.0 · typed by hand · **STAY** release number
- `gradle.properties:5` · Minecraft 26.4.1 · only this version is built for · **STAY** each version needs its own work
- `gradle.properties:6` · Fabric loader 0.20.1 · **STAY** dependency
- `gradle.properties:7` · Loom 1.20.2 · **STAY** dependency
- `gradle.properties:8` · Fabric API 0.170.1+26.4.1 · **STAY** dependency
- `gradle.properties:10` · Fabric API's Modrinth id, typed by hand · must be changed together with line 8, nothing checks it · **UNSURE** could be looked up
- `gradle.properties:12` · Iris 1.12.5's Modrinth id · the one shader mod version the code is written against · **STAY** dependency
- `gradle.properties:15-16` · gson 2.15.0 and icu4j 78.3 · must match what the game has · **STAY** dependency
- `gradle.properties:17` · JUnit 6.1.3 · **STAY** dependency

## gradle/wrapper/gradle-wrapper.properties

- `gradle-wrapper.properties:3-7` · Gradle 9.9.4 with its checksum, 10 second timeout, 2 retries, half a second between · **STAY** tooling

## core/build.gradle

- `core/build.gradle:20` · 2 GB for tests · **STAY** tooling
- `core/build.gradle:22` · tests always run again · **STAY** tooling
- `core/build.gradle:24-26` · big comparison cities are read from `../.local/minecraft-parity` · that folder is not in the repo, so those checks only run on this computer · **UNSURE** the checks are silently smaller elsewhere
- `core/build.gradle:28` · what is logged · **STAY** tooling

## mod/build.gradle

- `mod/build.gradle:10` · file name "codecity" · **STAY** name
- `mod/build.gradle:14` · downloads from Modrinth's repository · **STAY** tooling
- `mod/build.gradle:38` · Iris is only needed to compile, not to play · **STAY** shader packs stay optional
- `mod/build.gradle:40` · the ICU text library is packed inside the mod · **STAY** needed for right-to-left names
- `mod/build.gradle:46-47` · shader mods are only added for picture runs · **STAY** tooling
- `mod/build.gradle:55-60` · test worlds are cleared each time · **STAY** tooling
- `mod/build.gradle:73-74` · version is written into the mod · **STAY** technical
- `mod/build.gradle:79` · the license goes into the file · **STAY** legal
- `mod/build.gradle:84` · the test world is deleted first · **STAY** tooling
- `mod/build.gradle:86` · `-Ptest` runs one test · **STAY** tooling
- `mod/build.gradle:95` · Iris and Sodium are copied in for shader pictures · **STAY** tooling
- `mod/build.gradle:100` · writes which shader pack is on · **STAY** tooling
- `mod/build.gradle:102` · pictures show `thalida/codecity` unless told otherwise · **STAY** tooling default
- `mod/build.gradle:103-108` · choices for picture runs · **STAY** tooling
- `mod/build.gradle:124-136` · the modpack is named "CodeCity", says "Walk through any repo as a city." · **STAY** store text
- `mod/build.gradle:124-136` · the modpack has only Fabric API and the mod: no Sodium, no Iris, no shader pack · a player who wants them adds them · **UNSURE** a choice about what players get
- `mod/build.gradle:124-136` · both the player's game and the server need Fabric API · **STAY** the mod needs it
- `mod/build.gradle:143-144` · modpack file name · **STAY** name

## editor/build.gradle

- `editor/build.gradle:28` · the editor never becomes a mod file · you can't share it with players · **STAY** you asked for a local editor; listed so you can overrule it
- `editor/build.gradle:36-39` · which folders Save writes to · **STAY** the repo's own folders
- `editor/build.gradle:46` · button tests use a copy of the real packs · **STAY** tooling
- `editor/build.gradle:57-58` · test settings · **STAY** tooling
- `editor/build.gradle:66-67` · the editor test clears its world and settings · **STAY** tooling
- `editor/build.gradle:73-77` · film, frames and click choices · **STAY** tooling
- `editor/build.gradle:82-88` · the check that the editor isn't shipped only looks for the word "editor" in file names · **UNSURE** a part with another name would get through

## studio build files

- `studio/grow/build.gradle:19-21` · a game client for growing plots · **STAY** tooling
- `studio/grow/build.gradle:26` · a folder per style, "any" if none is named · **STAY** tooling
- `studio/grow/build.gradle:34-37` · plots and ages come from the command · **STAY** tooling
- `studio/day/build.gradle:5`, `studio/day2/build.gradle:5`, `studio/night/build.gradle:5` · all three use `photo.gradle` · **STAY** tooling
- `studio/photo/photo.gradle:11-14` · the shared photo setup · **STAY** tooling (the photo code itself is another part of the audit)
- `studio/photo/photo.gradle:26` · the photo game's run folder · **STAY** tooling
- `studio/day/src/main/resources/fabric.mod.json`, `studio/day2/…`, `studio/grow/src/gametest/resources/fabric.mod.json`, `studio/photo/src/gametest/resources/fabric.mod.json` · id, name and version 1.0.0 of the picture tools · **STAY** tooling

# 2. update-modrinth.sh and the just recipes

- `update-modrinth.sh:7` · only looks where the Modrinth app keeps profiles on a Mac · **UNSURE** fine for you, not for a contributor on Windows or Linux
- `update-modrinth.sh:8` · there must be exactly one built modpack · **STAY** safety
- `update-modrinth.sh:13-15` · refuses while the game is open · **STAY** safety
- `update-modrinth.sh:20` · makes the copied database readable only by you · **STAY** safety
- `update-modrinth.sh:21` · deletes older `codecity-*.jar` from the profile · **STAY** two versions would clash
- `update-modrinth.sh` (whole file) · only the mod is swapped, Fabric API is not · a newer Fabric API has to be updated by hand · **UNSURE**

The recipes are in `justfile`.

- `justfile:163-164` · mc-export copies settings, colors and icons from the web app, always with the large cities · **STAY** tooling
- `justfile:168` · test-mc: which tests run · **STAY** tooling
- `justfile:171` · mc-client opens the game · **STAY** tooling
- `justfile:174` · mc-pack builds the modpack · **STAY** tooling
- `justfile:177` · mc-update's profile is "CodeCity" unless named · **STAY** tooling default
- `justfile:181` · mc-editor-look presses "Settings" unless told otherwise · **STAY** tooling default
- `justfile:184` · mc-look visits `thalida/codecity` unless told otherwise · **STAY** tooling default
- `justfile:187` · mc-editor opens the editor · **STAY** tooling
- `justfile:190` · mc-pack-draw draws one style · **STAY** tooling
- `justfile:194` · mc-pack-check looks at every age unless told otherwise · **STAY** tooling default
- `justfile:198` · mc-pack-grow grows plots · **STAY** tooling
- `justfile:202` · mc-sparkles · **STAY** tooling
- `justfile:206` · mc-symbols · **STAY** tooling
- `justfile:210` · mc-lobby · **STAY** tooling
- `justfile:214` · mc-pack-flat · **STAY** tooling
- `justfile:218` · mc-pack-roads · **STAY** tooling
- `justfile:222` · mc-pack-corner · **STAY** tooling
- `justfile:226` · mc-photo-open · **STAY** tooling
- `justfile:230` · mc-photo-look · **STAY** tooling
- `justfile:235` · mc-photo-sheet · **STAY** tooling
- `justfile:239` · mc-photo-street · **STAY** tooling
- `justfile:243` · mc-pack-loose · **STAY** tooling
- `justfile:247` · mc-photo-plain · **STAY** tooling
- `justfile:251` · mc-photo-close · **STAY** tooling
- `justfile:255` · mc-server · **STAY** tooling
- `justfile:258-259` · Java 25 from Homebrew · Mac only · **UNSURE** a contributor elsewhere must set it
- `justfile:263` · mc-export-check fails if the copied files are out of date · **STAY** tooling

# 3. The mod's own description files

- `mod/src/main/resources/fabric.mod.json:5-12` · name, description, author, links, AGPL license · **STAY** store text
- `mod/src/main/resources/fabric.mod.json:13` · runs on players' games and on servers · **STAY** needed by both
- `mod/src/main/resources/fabric.mod.json:21-24` · needs loader 0.20.1 or newer, Minecraft 26.4.1 (and its small updates), Java 25, any Fabric API · **STAY** technical
- `mod/src/main/resources/codecity.mixins.json` · 7 changes to the game for everyone and 16 for players · what each one does is in the Java part of the audit · **STAY** list of names
- `mod/src/main/resources/codecity.mixins.json:33` · if one of those changes no longer fits, the game won't start · **STAY** better than a half-working city
- `mod/src/main/resources/codecity.accesswidener:3` and `:5` · opens two closed parts of the game · **STAY** technical
- `editor/src/main/resources/fabric.mod.json`, `editor/src/main/resources/codecity-editor.mixins.json` · the editor's name and hooks · **STAY** local tool
- `editor/src/main/resources/assets/codecity-editor/blockstates/ground.json:4`, `models/block/ground.json:2-4` · the editor's floor is one block with one picture on all sides, always the same color · **SETTING** small: can't be changed to see a building on grass or stone
- `mod/src/gametest/resources/fabric.mod.json`, `mod/src/gametest/resources/codecity-test.mixins.json`, `editor/src/gametest/resources/fabric.mod.json` · names of the tests · **STAY** tests
- `core/src/test/resources/junit-platform.properties` · how tests run side by side · **STAY** tests

# 4. Small looks, texts and sounds

## Map font, names and texts

- `assets/codecity/font/map.json:4-8` · the player's arrow on the map is 8 high, starts 7 up · **STAY** how the game draws letters
- `assets/codecity/lang/en_us.json:2` · "CodeCity" · group in the key settings · **STAY** name
- `assets/codecity/lang/en_us.json:3` · "Open the City Map" · the key's name · **STAY** text
- `assets/codecity/lang/en_us.json:4` · "Street hums" · caption for the newest streets' sound · **STAY** text
- `assets/codecity/lang/en_us.json:5` · "Old street creaks" · **STAY** text
- `assets/codecity/lang/en_us.json:6` · "CodeCity" · world type's name · **STAY** name
- `assets/codecity/lang/` · English is the only language · **UNSURE**

## Sounds

- `assets/codecity/sounds.json:6` · every new street hums like a beacon · the same in a medieval and a neon street · **PACK** a style should have its own hum
- `assets/codecity/sounds.json:8-9` · hum volume 1, pitch 1 · **PACK**
- `assets/codecity/sounds.json:18` · every old street drips like dripstone · the same in all styles · **PACK**
- `assets/codecity/sounds.json:20-21` · drip volume 1, pitch 1 · **PACK**
- `assets/codecity/sounds.json:22` · drips are twice as common as creaks (4 to 2) · **PACK**
- `assets/codecity/sounds.json:25` · old streets creak like a hanging sign, also in the metal styles · **PACK**
- `assets/codecity/sounds.json:27-28` · creak volume 0.8, pitch 0.6 · **PACK**
- `assets/codecity/sounds.json:29` · creak share 2 · **PACK**

## Marks on the bar at the top

- `assets/codecity/waypoint_style/folder.json:2` · a folder's mark is biggest within 48 blocks · **SETTING** distance
- `assets/codecity/waypoint_style/folder.json:3` · and smallest from 320 blocks · **SETTING** distance
- `assets/codecity/waypoint_style/folder.json:4` · three sizes of picture · **STAY** pictures
- `assets/codecity/waypoint_style/gate.json`, `gem.json`, `portal.json` · one picture each, so these marks never get smaller with distance, unlike folders · **UNSURE**

## File icons picture

- `assets/codecity/textures/file-icons.png.mcmeta:1` · icons are smoothed and stop at their edge · **STAY** technical

# 5. The sky's drawing code

Numbers in the drawing code that no setting reaches. Everything that starts with `u` in those files does come from a setting and isn't listed. Lines marked STAY are math.

## city_river.fsh: the river of stars

- `city_river.fsh:20-24` · each layer of cloud is half as strong and 2.03 times finer than the last · **STAY** math
- `city_river.fsh:28` · how sharp the bright threads are (2.6 and 3), each layer 0.55 as strong · **SETTING** look
- `city_river.fsh:32` · the river's bright middle has a peach color, always · **SETTING** color; the other three river colors are settings
- `city_river.fsh:33` · and a pale violet, always · **SETTING** color
- `city_river.fsh:37` · the river's tilt across the sky · **SETTING** direction
- `city_river.fsh:38` · size of its bends 1.4 · **SETTING** look
- `city_river.fsh:39` · how far it bends 0.16 · **SETTING** look
- `city_river.fsh:40` · size of its clouds 2.6, pulled along by 0.9 · **SETTING** look
- `city_river.fsh:41` · its width 0.06 · **SETTING** look
- `city_river.fsh:42` · width of its bright middle 0.012 · **SETTING** look
- `city_river.fsh:43` · where clouds begin and are full (-0.18 to 0.42), size 1.7, 6 layers · **SETTING** look
- `city_river.fsh:44` · dark dust: 0 to 0.26, size 2.4, only within 0.012 of the middle · **SETTING** look; only its strength is a setting
- `city_river.fsh:45` · threads: size 1.3, 5 layers · **SETTING** look
- `city_river.fsh:46` · how fast the colors change along it (1.9 and 1.6) · **SETTING** look
- `city_river.fsh:47` · edge color turns to middle color between 0.15 and 0.45 · **SETTING** look
- `city_river.fsh:48` · middle to heart color between 0.50 and 0.85 · **SETTING** look
- `city_river.fsh:49` · at least 0.32 of its light where there are no clouds · **SETTING** look
- `city_river.fsh:50` · 35% peach in the pale, 60% pale in the middle, at least 0.35 light · **SETTING** look
- `city_river.fsh:51` · threads half pale, 0.9 strong · **SETTING** look
- `city_river.fsh:68` · the glow at the horizon is 0.10 high · **SETTING** look; only its strength is a setting
- `city_river.fsh:69` · that glow drifts between two river colors · **SETTING** look

## city_sky.fsh: stars, day and sun

- `city_sky.fsh:23` · stars twinkle at speed 0.5 · **SETTING** speed
- `city_sky.fsh:25` · the twinkle starts over every 20 minutes · a tiny jump then · **STAY** the game's own clock
- `city_sky.fsh:34` · stars are 60% to 100% of their size · **SETTING** look
- `city_sky.fsh:35` · a star stays in the middle half of its square · **STAY** or it would be cut off
- `city_sky.fsh:37` · a star's inner 40% is full bright · **SETTING** look
- `city_sky.fsh:38` · each star has its own twinkle speed, half to one and a half times · **SETTING** look
- `city_sky.fsh:39` · 60% white, 20% blue, 12% orange, 8% violet stars · **SETTING** colors and shares
- `city_sky.fsh:40` · brightness 12% to 100%, twinkle up to 60% · **SETTING** look
- `city_sky.fsh:45` · the big stars: at most 7 by 7 on each side of the sky · **SETTING** how many
- `city_sky.fsh:47` · 62% of those places stay empty · **SETTING** how many; the setting only changes their brightness
- `city_sky.fsh:49` · how far apart and how big, 0.29 · **SETTING** look
- `city_sky.fsh:51` · big stars pulse between 50% and 100%, speed 0.7 · **SETTING** look
- `city_sky.fsh:52` · their glow ends at 0.085 · **SETTING** look
- `city_sky.fsh:53` · size of their core · **SETTING** look
- `city_sky.fsh:54` · strength of their glow 0.35 · **SETTING** look
- `city_sky.fsh:55-56` · four points, half as bright as the core · **SETTING** look
- `city_sky.fsh:57` · big stars are between light blue and pink · **SETTING** colors
- `city_sky.fsh:58` · brightness 35% to 100% · **SETTING** look
- `city_sky.fsh:75` · big layer of small stars: 160 squares a side, size 0.16, brightness 0.75, 30% of the extra crowding in the river · **SETTING** look
- `city_sky.fsh:76` · fine layer: 260 squares, size 0.20, brightness 0.25 · **SETTING** look
- `city_sky.fsh:82-87` · how bright colors are squeezed to fit a screen, with 0.6 · **STAY** same as the web app
- `city_sky.fsh:92` · haze at the horizon is a quarter of the fog setting high · **SETTING** look
- `city_sky.fsh:97` · by day the river is 1.8 times as strong before it turns to clouds · **SETTING** look
- `city_sky.fsh:99` · day clouds: half the low sky's color, 60% the river's · **SETTING** look
- `city_sky.fsh:100` · clouds begin at 0.03 and are full at 0.8 · **SETTING** look
- `city_sky.fsh:107` · how fast the day sky goes from its low to its high color, 0.55 · **SETTING** look
- `city_sky.fsh:108` · under the island the day sky is 55% of the top color, from 0.7 down · **SETTING** look
- `city_sky.fsh:111` · the sun's wide glow: 28% strong, and its narrow one: 35% · **SETTING** look; only the color is a setting
- `city_sky.fsh:117` · a very small noise against stripes · **STAY** technical
- `city_sky.vsh:12-15` · the sky doesn't sway when you walk · **STAY** far away things don't

## sky.glsl

- `sky.glsl:36` · the river is painted on 3 by 2 pictures, one per side of the sky · **STAY** technical
- `sky.glsl:37` · 4 extra dots around each · **STAY** technical

# 6. The city's world

## dimension_type/city.json

- `dimension_type/city.json:2` · the darkest place still has half light · nothing is ever fully dark · **SETTING** how dark night and insides are
- `dimension_type/city.json:4-7` · you can't sleep in a bed or wake up there · **STAY** a city has one place to arrive
- `dimension_type/city.json:8` · respawn anchors don't work · **STAY** same reason
- `dimension_type/city.json:9-12` · straw beds neither · **STAY** same reason
- `dimension_type/city.json:13` · the color of the light in the dark, `#b0aca8` · **SETTING** color
- `dimension_type/city.json:14` · moon at angle 0 · the code moves it opposite the sun (`CityAir.java:48`) · **STAY** no effect
- `dimension_type/city.json:15` · sky `#010005` · the code replaces it (`CityAir.java:40`) · **STAY** no effect
- `dimension_type/city.json:16` · light from the night sky is blue, `#7a7aff` · **SETTING** color; it colors every street at night
- `dimension_type/city.json:17` · night light 24% · **UNSURE** the "Night brightness" setting multiplies it, so 24% is the real "1"
- `dimension_type/city.json:18` · the game's own stars half bright · **UNSURE** the mod draws its own sky, so probably never seen
- `dimension_type/city.json:19` · the sun at 180 degrees, so night · the code moves it (`CityAir.java:47`) · **STAY** no effect
- `dimension_type/city.json:21` · one block here is one block elsewhere · **STAY** technical
- `dimension_type/city.json:22` · a city has its own clock · **STAY** keeps other worlds' time alone
- `dimension_type/city.json:23-25` · no ceiling, no dragon fight, light from the sky · **STAY** technical
- `dimension_type/city.json:26,28` · 1,280 blocks high · the limit for the tallest building · **STAY** has to match the code
- `dimension_type/city.json:27` · what burns forever · **STAY** the game's own
- `dimension_type/city.json:29` · lowest place -384 · the limit for how deep an island hangs · **STAY** has to match the code
- `dimension_type/city.json:30-31` · monsters need total darkness, which never happens · **STAY** nothing scary
- `dimension_type/city.json:32` · the game's normal sky under ours · **STAY** technical

## world_clock/city.json

- `world_clock/city.json:1` · an empty clock · its speed comes from the settings · **STAY** technical

## worldgen/biome/city.json

- `biome/city.json:5-17` · no animal, fish, bat or monster ever appears by itself · **SETTING** birds, fish or cats could be wanted; the eight kinds are all empty
- `biome/city.json:19` · the night flowers are always open, also by day · **SETTING** they could follow the day
- `biome/city.json:21` · no caves · **STAY** the island is made by the code
- `biome/city.json:22` · dampness 0.4 · changes grass color only, and that is replaced · **STAY** no effect
- `biome/city.json:24` · water is the game's blue `#3f76e4` · the same in every city · **SETTING** color
- `biome/city.json:25` · grass `#4fa08c` · **UNSURE** the grass color settings replace it in the game; maps of other mods may use it
- `biome/city.json:26` · leaves `#4f8f86` · **UNSURE** same
- `biome/city.json:39-64` · plants are placed in this order, first ones win the spot · boulders, logs, crystals, mushrooms, marsh, glades, grass, flowers, fireflies, ponds · **UNSURE** changing it changes the mix a little
- `biome/city.json:67` · it can rain · **STAY** rain itself is a setting
- `biome/city.json:68` · warmth 2.0, so it never snows, also in January when the trees have snow on them · **SETTING** the season could bring snow

## World type

- `world_preset/codecity.json` · a CodeCity world has the normal worlds plus the lobby · **STAY** technical
- `tags/worldgen/world_preset/normal.json` · puts "CodeCity" in the list when you make a world · **STAY** needed to find it

# 7. Lobby and benches (drawings)

The room's tools were another part of the audit; this is what is in the saved drawings.

- `structure/lobby/room.nbt` · 27 by 27, 23 high, 78 kinds of block, always the same room · **SETTING** only if you want more than one lobby
- `structure/lobby/room.nbt` · 14 cushions, no more places to sit · **STAY** part of the drawing
- `structure/lobby/room.nbt` · two black cats with purple collars, always asleep, silent, can't be hurt · **UNSURE** number, color and that they never wake up are fixed
- `structure/lobby/room.nbt` · 68 bookshelves with books, one enchanting table, 8 shelves, 76 hidden lights · **STAY** part of the drawing
- `structure/lobby/garden.nbt` · 161 by 161, 69 high: the lobby's island, its plants and 6 cushions on two benches · the plants there are drawn by hand, so the wild land settings don't change them · **UNSURE**
- `structure/lobby/way_back.nbt` · 15 by 7, 10 high: the way back, a purple portal in gilded blackstone with amethyst · the same in every city and style · **UNSURE**
- `structure/lobby/bench/cherry.nbt` · 5 by 2, three pink cushions, a lantern · **SETTING** wood and color are tied together
- `structure/lobby/bench/crimson.nbt` · magenta cushions · **SETTING** same
- `structure/lobby/bench/dark_oak.nbt` · purple cushions · **SETTING** same
- `structure/lobby/bench/jungle.nbt` · red cushions · **SETTING** same
- `structure/lobby/bench/mangrove.nbt` · yellow cushions · **SETTING** same
- `structure/lobby/bench/oak.nbt` · green cushions · **SETTING** same
- `structure/lobby/bench/pale_oak.nbt` · light blue cushions · **SETTING** same
- `structure/lobby/bench/spruce.nbt` · orange cushions · **SETTING** same
- `structure/lobby/bench/warped.nbt` · blue cushions · **SETTING** same
- `structure/lobby/bench/*.nbt` · all nine have the same shape, mossy stone foot and lit lantern, in every style, and never age · **PACK** a neon city has the same wooden benches as a medieval one

# 8. Rules in the style files that are really shared rules

These are the findings I would look at first. The style files could all differ, but a script wrote the same numbers into all five.

- `medieval.json:4030`, `victorian.json:2927`, `deco.json:2396`, `tech.json:2306`, `neon.json:2830` and the ten colors after each · walls: at half wear 45% new, 49% worn block, 6% holes; at the end 10%, 78%, 12% · every style crumbles exactly alike · **PACK**
- same lines · the worn block: red, orange, yellow, green, lime, pink turn to terracotta · **PACK**
- same lines · cyan turns to prismarine, in every style · **PACK**
- same lines · light blue turns to packed ice, in every style · **PACK**
- same lines · blue turns to lapis blocks, in every style · **PACK**
- same lines · purple turns to amethyst blocks, in every style · **PACK**
- same lines · magenta turns to purpur blocks, in every style · **PACK**
- `medieval.json:4362` and the same in the other four · 14% of window glass is gone at the end, no style more or less · **PACK**
- `medieval.json:3340` and the same in the other four · the light behind windows is gray and black at half wear, all black at the end · **PACK**
- `medieval.json:3369` and the same in the other four · cobwebs: 40% of their places at half wear, all at the end · **PACK**
- same lines, `sure: 15` · from age 15 at least one cobweb is certain · a hidden start, like the 10% you found · **PACK** or a setting
- `medieval.json:3395,3452` and the same in the other four · the creeping bush: 45% there at half wear, its tips only after that · **PACK**
- `medieval.json:3988` and the same in the other four · mossy wall: 30% moss at half wear, 60% at the end · **PACK**
- `medieval.json:1421` and the same in the other four · the bare plot: 10% dirt and 10% moss at half wear, 20% and 40% at the end · **PACK**
- `medieval.json:2187` and the same in the other four · ground of a failed building's site · **PACK**
- `medieval.json:1595-1798` and the same in the other four · the gem's 8 glass colors all turn gray: 45% colored at half wear, 10% at the end · **SETTING** the gem's other colors are settings
- `medieval.json:2059` and the same in the other four · the light over the gem goes 15, 11, 4 · **SETTING**
- `medieval.json:2079` and the same in the other four · the lamp in the gem · **SETTING**
- `medieval.json:2632,2654` and the same in the other four · crystals turn to tuff · **PACK**
- `medieval.json:4562` on and the same in the other four · lit blocks per file color: orange and yellow get the yellow froglight; lime, green and cyan the green one; the other six (red, light blue, blue, purple, magenta, pink) all get the same pearl one · a red file and a blue file have the same light · **PACK**
- all five · "45% new at half wear" is used in 691 of the 1,119 rows that have all three ages, "10% new at the end" in 785 · **PACK** one number decides most of the look
- all five · every street size is the same: 5, 7, 9, 11, 15 wide · **PACK** could differ; the code takes the sizes from the settings
- all five · the plaza is 25 by 28 and never smaller than 23 by 26 · **PACK**
- all five · an empty file's lot is drawn 13 by 13 and repeats · **PACK**
- all five · a crossing 9 by 9, a doorway 5 by 3, street ends 2 deep · **PACK**
- all five · floors are 4 high · only these first floors are 5: medieval hall and manor, victorian shops, deco sun shop and zigzag · **SETTING** the floor height setting (16 units) has to match the drawings, so changing one breaks the other
- all five · walking through the style's gate plays notes on the same five amethyst blocks · **PACK** they differ only in their tune
- all five · a building must have a smallest and a tallest size in its drawing, and "most floors" stops it being used above that · 49 drawings have one, all listed in section 12 · **PACK**
- all but medieval · doors never age · a 10 year old victorian, deco, modern or neon house has a brand new door · **PACK** only medieval's doors have a label
- all five · the black inside a building, and wooden floors inside, never age · **STAY** you can't see in

# 9. Styles that differ from the others

- `victorian.json:11634` · in the Late palette the roof tips stay 100% new forever · the other three palettes wear them to 44% · looks like a mistake · **PACK**
- `deco.json:488` · in two palettes the mast stays 100% new forever, in the other two it wears · looks like a mistake · **PACK**
- victorian, deco, tech, neon · the lamp posts never wear; medieval has none of its own · **PACK**
- `medieval.json:862` · shutters stay 71% and 42% new, others 45% and 10% · **PACK**
- `deco.json:200`, `tech.json:296`, `victorian.json:216` · railings stay about 69% and 56% new · **PACK**
- `tech.json:324` · grilles 67% and 49% · **PACK**
- `neon.json:4242` · vents 68% and 36% · **PACK**
- `tech.json:1807`, `neon.json:2295` · pictures are 55% new at half wear, in the other three styles 45% · **PACK**
- `medieval.json:2349`, `victorian.json:1743` · street lamps 30% lit at half wear; deco, tech and neon 25% · **PACK**
- `neon.json:5808,7371,3852,7347` · neon's own lights are 50% at half wear, brighter than any other style's · **PACK**
- neon and tech · neon loses the least: half of its breaking parts lose 8.5% or less at half wear and 24% or less at the end. Medieval 25% and 65%, victorian and deco 25% and 44%, tech 15% and 44% · **PACK**
- `medieval.json:14686`, `victorian.json:11325`, `deco.json:9590` · plants: 56 to 58% gone at half wear · **PACK**
- medieval palettes run from 10 to 100% of a city's life, the other styles' main ones from 10 to 90, neon's from 0 to 90 · **PACK**
- neon has no "Late" palette; the other four do · **PACK**
- `medieval.json:9583` · Timber patches are 2 blocks, all other palettes of medieval 4, all other styles 3 · **PACK**
- medieval only · chimney hay, loose shutters, hanging flowers, climbing leaves (patches of 5) · **PACK**
- medieval · two gates have a turned version, no other style has · **PACK**
- medieval and tech · no low street or low lane drawing, the other three have one · **PACK**
- victorian · its big houses are used 6 times as often, small ones 2, the kiosk 1; deco and neon 3 for big ones; medieval and tech don't say · **PACK**
- neon only · night is always on for this style · **PACK**

# 10. Tests that hold a look or a behavior in place

If a setting or style changes, these tests fail even though nothing is broken. SETTING or PACK means: the value is free, so the test should follow it instead of holding a number. STAY means the test checks that something works, or that the city matches the web app. Line numbers are in the file named in the heading.

## core/src/test/java/io/codecity/core/settings/

- `SettingsLoaderTest.java:16-31` · the web app's defaults: 8 and 32 gaps, 64 floors, gem 0.5 and 8, street sizes 32, 48, 80, 96, 128 from 0, 4, 8, 16, 32 files, half-life 90 days · **STAY** checks the copy from the web
- `SettingsLoaderTest.java:36-40` · the mod's own: plots 36 to 160 units, 1 to 32 floors, floor 16 · **SETTING** change one and the test fails
- `SettingsLoaderTest.java:52-55` · every street is narrower than the web's, at the same file counts · **SETTING**
- `WorldSettingsTest.java:80` and `:119` · at most 40 icons at once · **SETTING**
- `WorldSettingsTest.java:130` · the order of the gem's colors · **STAY** copy of the web
- `WorldSettingsTest.java:137,141` · a gem may have 20 sides but not 7 · **STAY** only some shapes exist
- `WorldSettingsTest.java:148` · the gem's top is more than two of its sizes up · **SETTING**
- `WorldSettingsTest.java:174-176` · arches grow with the street · **SETTING**
- `WorldSettingsTest.java:188,192` · dark ground is off; its names go from 32 to 8 · **SETTING**
- `WorldSettingsTest.java:226` · smallest is not above biggest · **STAY** sense
- `WorldSettingsTest.java:233-255` · street sizes must go up · **STAY** sense
- `NameFadeTest.java:21-24` · street names always fade later than door names · **SETTING**
- `AgeFadeTest.java:17-23` · the map must get darker with age and keep its color · **SETTING** fails if map ageing is set to none
- `AgingTest.java:18-58` · half worn at the half-life, a ruin at the end; slower every year; each edit repairs less than the one before · that edits repair less and less is fixed · **SETTING**
- `AllayLookTest.java:12-18`, `WildLookTest.java:12-26` · shipped looks of people and wild land · **SETTING** fail if switched off
- `GroundNameTest.java:13-42` · sizes of names on the ground · **SETTING**
- `SkyDayTest.java:12-16` · at midnight the sun adds nothing · **SETTING**
- `SkyDayTest.java:28-35` · the sky never changes by more than a small step · **STAY** no jumps
- `SkyDayTest.java:40-46` · rain makes the sky darker and grayer · **SETTING**
- `SkyChangeTest.java` · the night sky changes and comes back · **SETTING** fails at 0

## core/src/test/java/io/codecity/core/city/

- `WearTest.java:49-53` · any wear at all shows; first words are "A little worn 1%" · **SETTING**
- `WearTest.java:69-72` · 50 at the half-life, 100 at the ruin age · **STAY** what those settings mean
- `WearTest.java:97` · a file moved to a newer style is rebuilt as new · **SETTING** a rule you may want otherwise
- `WearTest.java:113` · no known date means 50% worn · **SETTING**
- `FileFactsTest.java:25-85` · every sentence on a file's card · **STAY** text
- `BuildingColorsTest.java:38-51` · where one of the 11 colors ends and the next begins · **SETTING**
- `BuildingColorsTest.java:68` · `.py` is yellow · **SETTING**
- `BuildingColorsTest.java:76-79` · no file is ever white, gray, brown or black · **SETTING**
- `BuildingColorsTest.java:96-99` · wall paint changes at the words Worn and Old · **SETTING**
- `BuildingColorsTest.java:104-112` · walls are only concrete, wool or terracotta, in exactly 11 colors · **PACK** stops a style from having brick or wood walls in file colors
- `FileIconsTest.java:30-67` · which icon a file gets · **STAY** copy of the web
- `AuthorShapesTest.java` · 5 shapes for people · **SETTING**
- `StreetPlanTest.java:57-67` · a street is as worn as most of what is on it · **SETTING**
- `StreetPlanTest.java:88-91` · its wording · **STAY** text
- `StreetStartTest.java:46-49` · free room behind a gate · **SETTING**
- `CityFactoryTest.java:61-66` · the main street always runs north from the plaza · **UNSURE**
- `CityFactoryTest.java:104,116-117,164` · sizes of its example city; nothing under 4 wide · **SETTING**
- `CityFactoryTest.java:173` · the plaza reaches 24 to both sides and is 56 long in web units · **SETTING**
- `CityFactoryTest.java:201` · all plots are square · **STAY** you chose only square plots; listed so you can overrule it
- `CityFactoryTest.java:218` · every door faces its street · **STAY** same
- `CityFactoryTest.java:226-227` · an empty file is a lot, not a building · **UNSURE**
- `CityLoaderTest.java:94-113,207,233-234` · loading messages such as "3 ahead of you" · **STAY** text
- `CityLoaderTest.java:118-121` · 40,000 files must work · **STAY** no limit is good
- `CityLoaderTest.java:125-130` · a city can't go past the edge of Minecraft's world · **STAY** the game's limit

## core/src/test/java/io/codecity/core/pack/

- `WearTest.java:41-59` · nothing may be missing before the word "Worn", something must be by "Old", in every style · **PACK**
- `WearTest.java:65-80` · every color in every style must be 45% new at half wear, give or take 12 · this holds the shared rule of section 8 in place: give one style its own wear and the test fails · **PACK**
- `WearTest.java:76` · only blocks named concrete or wool count as new · a new style with other walls fails · **PACK**
- `WearTest.java:85-93` · words come in order, nothing broken at Worn, all broken at 100 · **SETTING**
- `WearTest.java:104` · at age 5 less than 3% may show, even where damp · a hidden "start late" rule · **PACK**
- `WearTest.java:105` · dry walls show less than 3% until just before "Worn" · the same kind of hidden rule · **PACK**
- `WearTest.java:106` · damp walls must show over 20% by then · **PACK**
- `WearTest.java:107-108` · 20 to 50% worn just before "Old" · **PACK**
- `WearTest.java:109` · over 85% worn at 100 · **PACK**
- `WearTest.java:114-133` · wear never goes back and holes never fill · **STAY** you asked for steady wear
- `WearTest.java:145` · the new red wall must be red concrete · **PACK**
- `PaletteTest.java:54-61,126-127,166-170` · how wear moves between ages, on its own small style · **STAY** checks the mechanism
- `PaletteTest.java:96-109` · a new wall is always a block named after its color · **PACK**
- `PaletteTest.java:146-154` · `sure` keeps its promise · **STAY** mechanism
- `PaletteTest.java:213-222` · what holds something up never gets a hole · **STAY** or things would float
- `PackDraftTest.java:80-91` · a style needs all 11 colors · **STAY** every file needs a wall
- `PackDraftTest.java:95-100` · only ages 0, 50 and 100 can be drawn · **UNSURE** a fourth step (25 or 75) isn't possible
- `PackDraftTest.java:114-130` · style numbers can't be below zero · **STAY** sense
- `PackDraftTest.java:141` · at most 100 particles · **SETTING**
- `PackDraftTest.java:148-152` · particles change evenly with age · **SETTING**
- `PackDraftTest.java:165-171,199-201` · how palettes share a city's life · **STAY** mechanism
- `PackDraftTest.java:219-231` · shares add up to 100, patches are at least 1 · **STAY** sense
- `ErasTest.java:51` · a part with no known style gets the middle one · **SETTING**
- `ErasTest.java:55-63` · with five styles over 12 weeks they begin at 1, 2, 3, 6 and 12 weeks of edits · only the 12 is a setting, the spacing is fixed · **SETTING**
- `ErasTest.java:10,34-35` · its own example · **STAY** mechanism
- `ChooseTest.java`, `GrowTest.java:44-46,152` · buildings that fit are found, both sides match · **STAY** mechanism
- `GrowTest.java:104-108` · the same floor drawing never twice in a row · **PACK** a style might want rows of the same floor
- `GrowTest.java:113-115` · all floor drawings are used equally · **PACK**
- `ShapeTest.java:39-43,53-57` · turning and mirroring · **STAY** math
- `StreetErasTest.java:39-62` · a street gets the style most of its buildings have; an empty one its parent's · **SETTING** a rule you may want otherwise
- `TimelineTest.java:38-46` · wording such as "edited across 8+ weeks" · **STAY** text

## core/src/test/java/io/codecity/core/render/

- `CityRendererTest.java:31-54` · its own looks · **STAY** not the shipped ones
- `CityRendererTest.java:69-70` · a file with no style gets orange terracotta walls · **UNSURE** only seen when a style is missing
- `CityRendererTest.java:163` · then the road is gray concrete · **UNSURE** same
- `CityRendererTest.java:174-175` · black and yellow concrete around a building that failed · **SETTING**
- `CityRendererTest.java:183` · black around an icon · **SETTING**
- `CityRendererTest.java:191-196` · lots are coarse dirt, the plaza smooth stone; ground is grass, 3 dirt, stone, bedrock · **UNSURE**
- `CityRendererTest.java:100` · nothing higher than 895 · **STAY** the world's height
- `CityRendererTest.java:227-230` · flat land next to the city, then at most one step at a time · **SETTING**
- `CityRendererTest.java:389-391` · water at least 4 blocks from streets and buildings · **SETTING**
- `CityRendererTest.java:434` · muddy shores at most 3 wide · **SETTING**
- `CityRendererTest.java:487` · benches at least 10 apart · **SETTING** its own value
- `CityRendererTest.java:497-501` · teal ground lies lower than violet · **SETTING**
- `CityRendererTest.java:526-535` · trees never over streets · **STAY** you asked for it
- `WallSpaceTest.java:22-64` · a picture hangs in the middle and low, and shrinks under a roof · **UNSURE** a fixed rule for where pictures go
- `MapViewTest.java:42` · a building on the map has its icon's color · **SETTING**
- `MapViewTest.java:57-63` · north is up · **STAY** like the game's maps
- `MapViewTest.java:93-103` · names on the map never touch, so some are left out · **SETTING** hides names
- `MapViewTest.java:129-134` · a street's name comes back once per map width · **SETTING**
- `MapViewTest.java:146-151` · the wider street's name wins · **SETTING**
- `MapViewTest.java:155-170` · names get smaller to fit, or are left out · **SETTING** hides names
- `MapViewTest.java:171-185` · icons never touch, so some are left out · **SETTING** hides icons
- `MapViewTest.java:189-195` · an icon stays on its roof · **SETTING**
- `ReliefTest.java:50` · the map's hills are at most 256 by 256 dots · **STAY** technical
- `ShortenedTest.java` · long names are cut in the middle, "and 3 more" · **STAY** text
- `BlockGridTest.java` · 4 web units are one block · **UNSURE** the whole city's scale
- `BlockRectTest.java`, `SkinTest.java`, `GroundsTest.java`, `CityMapTest.java:13-32`, `AheadTest.java`, `HeadingTest.java` · math · **STAY** mechanism

## core/src/test/java/io/codecity/core/tree/

- `ForestTest.java:79` · every commit has one tree, always · **STAY** what a tree means
- `ForestTest.java:84,164` · leaves keep their distance from buildings · **SETTING** reads the setting
- `ForestTest.java:89-91` · some trees stand together, some apart · **SETTING** reads the setting
- `ForestTest.java:121-128` · the newest commit is nearest its folder · **SETTING**
- `ForestTest.java:131-145` · commits without a folder stand along the main street, newest first · **SETTING**
- `ForestTest.java:169-176` · a deleted folder's trees go to its parent · **STAY** they need a place
- `ForestTest.java:182-194` · trees on all sides · **SETTING**
- `ForestTest.java:203` · the oldest tree is over 1.5 times the newest · **SETTING** fails if sizes are made alike
- `ForestTest.java:209` · a bigger commit has a wider tree · **SETTING**
- `ForestTest.java:213-215` · leaves follow the month · **SETTING**
- `ForestTest.java:221-227` · snow in January, a bit in early February, none in May · **SETTING** fails if months are changed
- `ForestTest.java:232-240` · 100,000 commits in under a minute · **STAY** speed
- `MoonlightTest.java:18-22` · every season's tree has lights · **SETTING** fails if switched off
- `TreeTest.java:57` · a tree is 70 to 100% of its height · **SETTING**
- `TreeTest.java:103` · the trunk reaches over 60% up · **SETTING**
- `TreeTest.java:112` · more than 50 blocks of snow in winter · **SETTING**
- `FlightTest.java:12,45` · an allay flies at most 3 times its speed · **SETTING**
- `FlightTest.java:32-34` · it visits every tree before any twice · **SETTING**
- `SpiralTest.java:32` · half a block of room around a trunk · **SETTING**
- `SpiralTest.java:49` · begins at least 1 block up · **SETTING**

## core/src/test/java/io/codecity/core/layout/

- `DimensionsTest.java:46-54,79,92-102` · sizes as on the web · **STAY** copy of the web
- `DimensionsTest.java:58-63` · 127 bytes and 6 lines is the smallest building; 3,000 bytes and 90 lines is bigger · **SETTING**
- `DimensionsTest.java:67-72` · a file has the same size in every city · **SETTING** a rule, not a technical need
- `DimensionsTest.java:85-86` · an empty lot is 0.8 high in units · **SETTING**
- `DimensionsTest.java:107-115` · a street's width follows its biggest buildings · **SETTING**
- `DimensionsTest.java:119-133` · a side street is never wider than its parent · **SETTING** a cap
- `LayoutParityTest.java` · same city as the web to 0.0001 · **STAY** copy of the web
- `OccupancyTest.java`, `StemSolverTest.java`, `StreetEndTest.java:36-37` · **STAY** copy of the web
- `StreetMarginTest.java:27` · the edge between street and plots must be above 0 · **SETTING** fails at 0

## core/src/test/java/io/codecity/core/scan, client, store

- `ManifestParserTest.java:62-79` · edits count once per 7 day week · 50 edits in one week are one · this decides which style a file gets · **SETTING**
- `ManifestParserTest.java:101-110,132` · empty files and ranges · **STAY** sense
- `CodeCityClientTest.java:114-141` · addresses it asks, and its name "codecity-minecraft" · **STAY** technical
- `CodeCityClientTest.java:221` · an error message is cut at 200 letters · **STAY** safety
- `CodeCityClientTest.java:301` · its text · **STAY** text
- `RepoAddressTest.java:24-26` · "a/b" means GitHub · **SETTING**
- `RepoAddressTest.java:66-90` · refuses http, addresses with a login, and very long ones · **STAY** safety
- `RepoSearchTest.java:63-66` · only GitHub can be searched · **UNSURE**
- `RepoSearchTest.java:70-73` · from 2 letters · **SETTING**
- `RepoSearchTest.java:84` · the same text is asked only once · **STAY** saves calls
- `CityStoreTest.java:73-78,225-233` · a rebuilt city loses its old map; newest first · **STAY** mechanism

## mod/src/gametest/java/io/codecity/mod/CityWorldsGameTest.java

- `CityWorldsGameTest.java:100-101` · the world's height · **STAY** has to match
- `CityWorldsGameTest.java:196` · a city has over 10,000 blocks · **STAY** not empty
- `CityWorldsGameTest.java:197-205` · there are benches, made of a slab and a trapdoor · **SETTING** fails if benches are 0
- `CityWorldsGameTest.java:239-241` · a door is in the front half of its plot · **PACK**
- `CityWorldsGameTest.java:358` · over 30 names · **STAY** not empty
- `CityWorldsGameTest.java:366-384` · in creative you can build · **STAY** mechanism
- `CityWorldsGameTest.java:391-396` · no animals or monsters · **SETTING**
- `CityWorldsGameTest.java:413-431` · an icon floats at most 3 blocks over the roof's tip · **SETTING**
- `CityWorldsGameTest.java:448-478` · the first 8 blocks of each street are clear, 3 wide and 2 high; 1.5 blocks clear at doors · **SETTING**
- `CityWorldsGameTest.java:483-505` · plants stand on soil, over 10 kinds of street plants · **PACK**
- `CityWorldsGameTest.java:510-540` · nothing floats · **STAY** sense
- `CityWorldsGameTest.java:593-594` · the map has over 4 colors and no gaps · **STAY** not empty
- `CityWorldsGameTest.java:654` · the sign at a door is within 2 blocks of it · **SETTING**
- `CityWorldsGameTest.java:667-669` · wild land has mossy cobblestone, spruce logs and shelf mushrooms · **SETTING** fails if they are switched off

## mod/src/gametest/java/io/codecity/mod/CityBuildingsGameTest.java

- `CityBuildingsGameTest.java:47-50` · checks up to 48 wide, 32 floors, 6 deep ends · **SETTING** doesn't follow the settings
- `CityBuildingsGameTest.java:60-80` · every style has a building for every size · **STAY** no empty plots
- `CityBuildingsGameTest.java:87-105` · a street's edge isn't grass where it starts · **PACK**
- `CityBuildingsGameTest.java:114-136` · a street with more files never has a lower arch; 3 blocks to walk through · **PACK**
- `CityBuildingsGameTest.java:145-170` · nothing stands in front of a picture; pictures 60% of the time here · **PACK**
- `CityBuildingsGameTest.java:179-212` · an old gate keeps over 60% of its blocks, gets at most 2 lower, and loses at least 2% · in every style · **PACK**
- `CityBuildingsGameTest.java:219-239` · old roads have over 100 holes · **PACK**
- `CityBuildingsGameTest.java:245-268` · every width has a main gate with room for the gem · **STAY** the gem goes there
- `CityBuildingsGameTest.java:303-318` · some style has particles · **PACK**
- `CityBuildingsGameTest.java:324-350` · `sure` holds on plots of 9, 13, 20 and 40 · **STAY** mechanism
- `CityBuildingsGameTest.java:370-403` · the way in is clear · **STAY** sense

## mod/src/gametest/java/io/codecity/mod/TravelGameTest.java

- `TravelGameTest.java:93-96` · you arrive in one exact spot, looking up the main street · **SETTING**
- `TravelGameTest.java:116-128` · a click on the map puts you within 6 to 8 blocks of the door · **SETTING**
- `TravelGameTest.java:188-219` · coming back rebuilds the city and deletes the old one · **STAY** you chose this; listed so you can overrule it
- `TravelGameTest.java:262-276` · a friend joins the city as it is · **STAY** mechanism
- `TravelGameTest.java:305-335` · the oldest buildings have bats · **SETTING** fails if bats are off
- `TravelGameTest.java:524-542` · in a new CodeCity world weather is on, there are no phantoms, and you keep your things when you die · **SETTING** no setting for the last two
- `TravelGameTest.java:561-570` · the length of a day · **STAY** reads the setting
- `TravelGameTest.java:613,623` · you get a map on arrival and it is taken back in the lobby · **SETTING**
- `TravelGameTest.java:644-672` · in a city you can't be hurt by falls, walls or lava; falling off puts you in the lobby with full health · **SETTING**
- `TravelGameTest.java:679-715` · everyone gets wings and one rocket in the lobby, map in the left hand · **SETTING**
- `TravelGameTest.java:758-783` · the rocket never runs out, hunger is always full · **SETTING**
- `TravelGameTest.java:790-815` · dying brings you to the lobby with your things · **SETTING**
- `TravelGameTest.java:822-850` · survival players become adventure players: no building or breaking, doors still work · **SETTING**

## Other game tests

- `mod/src/gametest/java/io/codecity/mod/pack/BuilderGameTest.java:27-50,55-61,84-123` · blocks keep their form, light 0 to 15, supports never wear away · **STAY** mechanism
- `TestCities.java:54-74` · made-up city: 24 commits over 10 years · **STAY** test data
- `FakeCodeCity.java`, `TestPlayer.java`, `mixin/GameTestServerMixin.java` · **STAY** test tools
- `LookAround.java` · takes pictures for people, mostly not a check · its distances, angles, hours and waiting times · **STAY** tool
- `LookAround.java:125-151` · nothing of a city may show in a normal world · **STAY** you asked for it
- `LookAround.java:372-373` · one icon per building · **SETTING**
- `LookAround.java:765,794` · five street sizes of 5, 7, 9, 11, 15 by name · **SETTING** breaks if a size is changed
- `LookAround.java:917-918` · seasons are shown from December · **STAY** tool
- `LookAround.java:1454-1462` · the bar on top never marks the street you are on, and only the nearest entrance on a side street · **SETTING** hides marks
- `LookAround.java:1465` · marks up to 1,500 blocks away · **SETTING**
- `LookAround.java:2180-2182` · seven kinds of ground · **SETTING**
- `LookAround.java:2816-2822` · leaving the game in a city brings you back to it · **STAY** like the game
- `LookAround.java:3043-3049` · closing the atlas stops the trip · **SETTING**
- `LookAround.java:3062` · one title at a time · **STAY** readable
- `LookAround.java:3117-3159` · a drag or a slow press on the map isn't a click · **STAY** sense
- `editor/src/gametest/java/io/codecity/editor/WorkshopGameTest.java:332-533` · hanging things fall, doors move as one, digging works · on its own small style · **STAY** mechanism
- `WorkshopGameTest.java:360-368` · buildings stand right at the street · **STAY** you asked for it
- `UseTheEditor.java:77-80` · window 1708 by 960 · **STAY** tool
- `UseTheEditor.java:213` · plot 30 then 29 wide · **STAY** tool
- `UseTheEditor.java` (button names throughout) · about 40 exact labels such as "Max height", "Badge darkness", "January leaves" · renaming a setting breaks the test · **STAY** tool

# 11. Rules in the guides

Rules that are written down and followed when styles are drawn. They decide the look as much as code does.

- `BUILD-SYSTEM.md` · plots 9 to 40 wide, most 9 to 26 · **SETTING** follows the width settings
- `BUILD-SYSTEM.md` · floors 1 to 32 · **SETTING** same
- `BUILD-SYSTEM.md` · 2 KB or 40 lines is a small building, 512 KB or 5,000 lines the biggest · **SETTING** they are settings; the text repeats the numbers
- `BUILD-SYSTEM.md` · file colors are 11 hues, never white, gray, brown or black · **SETTING**
- `BUILD-SYSTEM.md` · three ages are drawn, 0, 50 and 100 · **UNSURE**
- `BUILD-SYSTEM.md` · buildings right at the street, no yards · **STAY** your rule
- `BUILD-SYSTEM.md` · no trees in a style, they mean commits · **STAY** your rule
- `BUILD-SYSTEM.md` · no people or statues of people · **STAY** your rule
- `BUILD-SYSTEM.md` · pictures only on the front · **PACK**
- `BUILD-SYSTEM.md` · things on the street are one block wide and at most two high · **PACK**
- `BUILD-SYSTEM.md` · every street has a curb · **PACK**
- `BUILD-SYSTEM.md` · every gate looks different · **PACK**
- `BUILD-SYSTEM.md` · no symbols or letters in drawings · **STAY** the icon says the file type
- `BUILD-SYSTEM.md` · nothing glows at age 100 · **PACK** a style might keep one light
- `MINECRAFT-FEATURES.md` · the list of game features with a "No" · **STAY** decisions written down; each is in that file
- `README.md` · says wear's half-life is 2 years and when something "looks new" · **UNSURE** out of date: tests now say any wear shows at once
- `README.md` · a list of weeks where each style begins · repeats the spacing in `ErasTest.java:55-63` · **SETTING**
- `studio/README.md` · how the tools are used · **STAY** tooling
- `studio/judge/medieval-ageing.txt:16` · "Lanterns stay lit on purpose" · **UNSURE** the opposite of BUILD-SYSTEM's "Lights go out"; one is out of date
- `studio/judge/medieval.txt:7` · windows without glass are on purpose · **UNSURE** looks out of date, all windows have glass labels
- `studio/judge/deco.txt`, `medieval.txt`, `medieval-ageing.txt`, `neon.txt`, `neon-ageing.txt`, `tech.txt`, `victorian.txt` · what reviewers look at, which three real houses they compare with, and what they may never count against a style (file color, height, width, plot shape) · **STAY** tooling
- `studio/symbols/*.svg` · 18 drawn symbols for cards and map pins; no other can be picked without drawing it · **SETTING** small

# 12. Every drawing: sizes, limits and repeats

All 195 drawings of the five styles, from a script that opened each. Files are in `mod/src/main/resources/data/codecity/structure/`. "Smallest" is how small it can be made by leaving out parts that repeat. "Most floors" is the limit after which a building isn't used. "Frequency" is how often it is picked next to others. No frequency means 1, no "most floors" means no limit. `floors` are the heights where each floor begins.

medieval

- `structure/medieval/avenue.nbt` · 15 wide, 22 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/avenue_end.nbt` · 15 wide, 9 tall, 2 deep; smallest 14x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/medieval/avenue_turned.nbt` · 15 wide, 22 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/bale.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing · **PACK**
- `structure/medieval/barrel.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 3 · **PACK**
- `structure/medieval/bothy.nbt` · 9 wide, 20 tall, 9 deep; smallest 9x9; repeats across 0, back 0, up 1; floors [0, 4]; most floors 3; 22 blocks that never age {'oak_planks': 21, 'barrel': 1} · **PACK**
- `structure/medieval/city_gate_11.nbt` · 11 wide, 17 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 0; use main; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/city_gate_15.nbt` · 15 wide, 20 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use main; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/city_gate_5.nbt` · 5 wide, 8 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use main; 2 blocks that never age {'grass_block': 2} · **PACK**
- `structure/medieval/city_gate_7.nbt` · 7 wide, 14 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 0; use main; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/city_gate_9.nbt` · 9 wide, 16 tall, 25 deep; smallest 8x8; repeats across 1, back 2, up 0; use main; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/cottage.nbt` · 22 wide, 23 tall, 17 deep; smallest 22x17; repeats across 0, back 0, up 0; floors [0, 4]; 75 blocks that never age {'oak_planks': 70, 'barrel': 4, 'hay_block': 1} · **PACK**
- `structure/medieval/crossing.nbt` · 9 wide, 2 tall, 9 deep; smallest 8x8; repeats across 1, back 1, up 0; use crossing · **PACK**
- `structure/medieval/doorway.nbt` · 5 wide, 3 tall, 3 deep; smallest 5x2; repeats across 0, back 1, up 0; use doorway · **PACK**
- `structure/medieval/empty.nbt` · 13 wide, 4 tall, 13 deep; smallest 9x9; repeats across 4, back 4, up 0; use empty · **PACK**
- `structure/medieval/great_tower.nbt` · 23 wide, 82 tall, 24 deep; smallest 23x24; repeats across 0, back 0, up 7; floors [0, 4, 8, 12, 16, 20, 24, 28, 32, 36, 40, 44, 48, 52, 56]; 423 blocks that never age {'oak_planks': 422, 'barrel': 1} · **PACK**
- `structure/medieval/hall.nbt` · 40 wide, 40 tall, 19 deep; smallest 27x19; repeats across 2, back 0, up 4; floors [0, 5, 9, 13, 17, 21, 25]; most floors 5; 389 blocks that never age {'oak_planks': 305, 'dark_oak_fence': 66, 'barrel': 9, 'spruce_log': 6} · **PACK**
- `structure/medieval/high_street.nbt` · 11 wide, 17 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 1; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/high_street_end.nbt` · 11 wide, 9 tall, 2 deep; smallest 10x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/medieval/high_street_turned.nbt` · 11 wide, 17 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 1; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/hung_cloth.nbt` · 5 wide, 5 tall, 3 deep; smallest 4x3; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/medieval/hut.nbt` · 35 wide, 26 tall, 13 deep; smallest 18x13; repeats across 3, back 0, up 2; floors [0, 4, 8]; most floors 3; 155 blocks that never age {'oak_planks': 146, 'spruce_log': 7, 'barrel': 2} · **PACK**
- `structure/medieval/inn.nbt` · 23 wide, 31 tall, 12 deep; smallest 16x12; repeats across 2, back 0, up 3; floors [0, 4, 8, 12]; most floors 12; 134 blocks that never age {'oak_planks': 110, 'spruce_fence': 24} · **PACK**
- `structure/medieval/lane.nbt` · 5 wide, 9 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 1; use street; 2 blocks that never age {'grass_block': 2} · **PACK**
- `structure/medieval/lane_end.nbt` · 5 wide, 5 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/medieval/loft.nbt` · 16 wide, 19 tall, 9 deep; smallest 9x9; repeats across 2, back 0, up 1; floors [0, 4]; most floors 3; 37 blocks that never age {'oak_planks': 37} · **PACK**
- `structure/medieval/low_lane.nbt` · 5 wide, 6 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use street; 2 blocks that never age {'grass_block': 2} · **PACK**
- `structure/medieval/low_street.nbt` · 7 wide, 8 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 0; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/main_street.nbt` · 9 wide, 15 tall, 25 deep; smallest 8x8; repeats across 1, back 2, up 1; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/main_street_end.nbt` · 9 wide, 8 tall, 2 deep; smallest 8x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/medieval/manor.nbt` · 40 wide, 42 tall, 40 deep; smallest 24x24; repeats across 3, back 3, up 3; floors [1, 6, 10, 14, 18, 22]; most floors 7; 441 blocks that never age {'oak_planks': 381, 'spruce_log': 41, 'barrel': 15, 'spruce_fence': 4} · **PACK**
- `structure/medieval/painted_board.nbt` · 5 wide, 5 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/medieval/plaza.nbt` · 25 wide, 3 tall, 28 deep; smallest 23x26; repeats across 2, back 2, up 0; use plaza; 48 blocks that never age {'grass_block': 48} · **PACK**
- `structure/medieval/plot.nbt` · 9 wide, 2 tall, 9 deep; smallest 1x1; repeats across 2, back 2, up 0; use plot · **PACK**
- `structure/medieval/pot.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 2 · **PACK**
- `structure/medieval/slim_house.nbt` · 9 wide, 33 tall, 12 deep; smallest 9x9; repeats across 0, back 1, up 3; floors [0, 4, 8, 12, 16]; 2 blocks that never age {'black_wool': 2} · **PACK**
- `structure/medieval/street.nbt` · 7 wide, 12 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 1; use street; 6 blocks that never age {'grass_block': 6} · **PACK**
- `structure/medieval/street_end.nbt` · 7 wide, 7 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/medieval/tall_tower.nbt` · 15 wide, 48 tall, 15 deep; smallest 15x15; repeats across 0, back 0, up 3; floors [0, 4, 8, 12, 16, 20, 24, 28]; most floors 14; 50 blocks that never age {'oak_planks': 48, 'barrel': 2} · **PACK**
- `structure/medieval/tower.nbt` · 35 wide, 36 tall, 15 deep; smallest 20x15; repeats across 3, back 0, up 0; floors [0, 4, 8, 12, 16]; 158 blocks that never age {'oak_planks': 148, 'spruce_log': 7, 'barrel': 3} · **PACK**
- `structure/medieval/townhouse.nbt` · 36 wide, 35 tall, 18 deep; smallest 19x18; repeats across 3, back 0, up 2; floors [1, 5, 9, 13, 17]; most floors 6; 242 blocks that never age {'oak_planks': 235, 'barrel': 6, 'hay_block': 1} · **PACK**
- `structure/medieval/turret_house.nbt` · 16 wide, 30 tall, 9 deep; smallest 9x9; repeats across 2, back 0, up 3; floors [0, 4, 8, 12, 16] · **PACK**
- medieval: blocks with no label, so they never age or change color: [('black_concrete', 47441), ('oak_planks', 1923), ('grass_block', 120), ('dark_oak_fence', 66), ('spruce_log', 61), ('barrel', 43), ('spruce_fence', 28), ('hay_block', 3), ('composter', 2), ('black_wool', 2)] · **PACK**

victorian

- `structure/victorian/avenue.nbt` · 15 wide, 24 tall, 30 deep; smallest 14x13; repeats across 1, back 2, up 2; use street · **PACK**
- `structure/victorian/avenue_end.nbt` · 15 wide, 9 tall, 2 deep; smallest 14x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/victorian/bay_house.nbt` · 31 wide, 30 tall, 24 deep; smallest 23x19; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; most floors 6; frequency 6; 14 blocks that never age {'dark_oak_planks': 12, 'dark_oak_door': 2} · **PACK**
- `structure/victorian/bay_house_low.nbt` · 31 wide, 16 tall, 24 deep; smallest 23x19; repeats across 2, back 1, up 0; floors [1]; most floors 1; frequency 6; 14 blocks that never age {'dark_oak_planks': 12, 'dark_oak_door': 2} · **PACK**
- `structure/victorian/bay_tower.nbt` · 15 wide, 31 tall, 11 deep; smallest 9x8; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/city_gate_11.nbt` · 11 wide, 19 tall, 30 deep; smallest 10x13; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/victorian/city_gate_15.nbt` · 15 wide, 23 tall, 30 deep; smallest 14x13; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/victorian/city_gate_5.nbt` · 5 wide, 8 tall, 23 deep; smallest 4x6; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/victorian/city_gate_7.nbt` · 7 wide, 14 tall, 25 deep; smallest 6x8; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/victorian/city_gate_9.nbt` · 9 wide, 17 tall, 28 deep; smallest 8x11; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/victorian/corner_block.nbt` · 36 wide, 49 tall, 37 deep; smallest 24x25; repeats across 2, back 2, up 4; floors [1, 5, 9, 13, 17, 21, 25]; frequency 6; 10 blocks that never age {'dark_oak_planks': 6, 'dark_oak_door': 4} · **PACK**
- `structure/victorian/corner_shop.nbt` · 15 wide, 18 tall, 12 deep; smallest 12x9; repeats across 1, back 1, up 1; floors [1, 6]; most floors 3; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/cottage.nbt` · 16 wide, 26 tall, 15 deep; smallest 12x12; repeats across 1, back 1, up 1; floors [1, 5, 9]; most floors 5; frequency 2; 44 blocks that never age {'dark_oak_planks': 42, 'dark_oak_door': 2} · **PACK**
- `structure/victorian/cottage_low.nbt` · 16 wide, 18 tall, 15 deep; smallest 12x12; repeats across 1, back 1, up 0; floors [1]; most floors 1; frequency 2; 48 blocks that never age {'dark_oak_planks': 46, 'dark_oak_door': 2} · **PACK**
- `structure/victorian/crossing.nbt` · 9 wide, 2 tall, 9 deep; smallest 8x8; repeats across 1, back 1, up 0; use crossing · **PACK**
- `structure/victorian/doorway.nbt` · 5 wide, 3 tall, 3 deep; smallest 5x2; repeats across 0, back 1, up 0; use doorway · **PACK**
- `structure/victorian/empty.nbt` · 13 wide, 4 tall, 13 deep; smallest 9x9; repeats across 4, back 4, up 0; use empty · **PACK**
- `structure/victorian/flats.nbt` · 35 wide, 47 tall, 36 deep; smallest 23x24; repeats across 2, back 2, up 3; floors [1, 5, 9, 13, 17, 21, 25]; frequency 6; 14 blocks that never age {'dark_oak_planks': 12, 'dark_oak_door': 2} · **PACK**
- `structure/victorian/flower_tub.nbt` · 1 wide, 3 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 2 · **PACK**
- `structure/victorian/galleries.nbt` · 9 wide, 27 tall, 12 deep; smallest 5x9; repeats across 1, back 1, up 2; floors [1, 5, 9, 13]; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/glasshouse.nbt` · 9 wide, 17 tall, 15 deep; smallest 9x9; repeats across 0, back 2, up 1; floors [1, 5]; most floors 2; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/glasshouse_wide.nbt` · 21 wide, 17 tall, 15 deep; smallest 15x9; repeats across 2, back 2, up 1; floors [1, 5]; most floors 2; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/high_street.nbt` · 11 wide, 21 tall, 30 deep; smallest 10x13; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/victorian/high_street_end.nbt` · 11 wide, 9 tall, 2 deep; smallest 10x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/victorian/kiosk.nbt` · 9 wide, 19 tall, 9 deep; smallest 9x9; repeats across 0, back 0, up 1; floors [1, 5]; most floors 2; frequency 1; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/lane.nbt` · 5 wide, 9 tall, 23 deep; smallest 4x6; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/victorian/lane_end.nbt` · 5 wide, 6 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/victorian/low_lane.nbt` · 5 wide, 6 tall, 23 deep; smallest 4x6; repeats across 1, back 2, up 0; use street · **PACK**
- `structure/victorian/low_street.nbt` · 7 wide, 8 tall, 25 deep; smallest 6x8; repeats across 1, back 2, up 0; use street · **PACK**
- `structure/victorian/main_street.nbt` · 9 wide, 16 tall, 28 deep; smallest 8x11; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/victorian/main_street_end.nbt` · 9 wide, 8 tall, 2 deep; smallest 8x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/victorian/painted_advert.nbt` · 7 wide, 5 tall, 3 deep; smallest 6x3; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/victorian/plaza.nbt` · 25 wide, 5 tall, 28 deep; smallest 23x26; repeats across 2, back 2, up 0; use plaza; 60 blocks that never age {'grass_block': 60} · **PACK**
- `structure/victorian/plot.nbt` · 9 wide, 2 tall, 9 deep; smallest 1x1; repeats across 2, back 2, up 0; use plot · **PACK**
- `structure/victorian/porch_house.nbt` · 32 wide, 36 tall, 32 deep; smallest 22x22; repeats across 2, back 2, up 2; floors [1, 5, 9, 13]; most floors 6; frequency 6; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/pot.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing · **PACK**
- `structure/victorian/shop.nbt` · 9 wide, 18 tall, 12 deep; smallest 9x9; repeats across 0, back 1, up 1; floors [1, 6]; most floors 3; frequency 2; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/victorian/street.nbt` · 7 wide, 14 tall, 25 deep; smallest 6x8; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/victorian/street_end.nbt` · 7 wide, 7 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/victorian/terrace.nbt` · 32 wide, 30 tall, 27 deep; smallest 17x22; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; most floors 8; frequency 6; 142 blocks that never age {'dark_oak_planks': 12, 'dark_oak_door': 4} · **PACK**
- `structure/victorian/works.nbt` · 16 wide, 26 tall, 15 deep; smallest 11x11; repeats across 1, back 1, up 2; floors [1, 5, 9]; most floors 12; frequency 2; 4 blocks that never age {'dark_oak_door': 4} · **PACK**
- victorian: blocks with no label, so they never age or change color: [('black_concrete', 105849), ('dark_oak_planks', 142), ('air', 126), ('grass_block', 60), ('dark_oak_door', 38)] · **PACK**

deco

- `structure/deco/avenue.nbt` · 15 wide, 21 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 2; use street · **PACK**
- `structure/deco/avenue_end.nbt` · 15 wide, 8 tall, 2 deep; smallest 14x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/deco/balcony_house.nbt` · 12 wide, 29 tall, 9 deep; smallest 9x7; repeats across 1, back 1, up 2; floors [1, 5, 9, 13]; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/deco/bow_house.nbt` · 13 wide, 24 tall, 9 deep; smallest 9x7; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/deco/city_gate_11.nbt` · 11 wide, 18 tall, 25 deep; smallest 10x8; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/deco/city_gate_15.nbt` · 15 wide, 21 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/deco/city_gate_5.nbt` · 5 wide, 8 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/deco/city_gate_7.nbt` · 7 wide, 14 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/deco/city_gate_9.nbt` · 9 wide, 17 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/deco/corner_house.nbt` · 29 wide, 22 tall, 25 deep; smallest 22x20; repeats across 1, back 1, up 1; floors [1, 5, 9]; most floors 4; frequency 3; 4 blocks that never age {'dark_oak_door': 4} · **PACK**
- `structure/deco/corner_house_low.nbt` · 29 wide, 14 tall, 25 deep; smallest 22x20; repeats across 1, back 1, up 0; floors [1]; most floors 1; frequency 3; 4 blocks that never age {'dark_oak_door': 4} · **PACK**
- `structure/deco/court.nbt` · 35 wide, 30 tall, 27 deep; smallest 27x23; repeats across 2, back 1, up 2; floors [1, 5, 9, 13, 17]; most floors 12; frequency 3; 6 blocks that never age {'dark_oak_door': 6} · **PACK**
- `structure/deco/crossing.nbt` · 9 wide, 2 tall, 9 deep; smallest 8x8; repeats across 1, back 1, up 0; use crossing · **PACK**
- `structure/deco/doorway.nbt` · 5 wide, 3 tall, 3 deep; smallest 5x2; repeats across 0, back 1, up 0; use doorway · **PACK**
- `structure/deco/empty.nbt` · 13 wide, 4 tall, 13 deep; smallest 9x9; repeats across 4, back 4, up 0; use empty · **PACK**
- `structure/deco/high_street.nbt` · 11 wide, 18 tall, 25 deep; smallest 10x8; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/deco/high_street_end.nbt` · 11 wide, 7 tall, 2 deep; smallest 10x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/deco/jar.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing · **PACK**
- `structure/deco/lane.nbt` · 5 wide, 10 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use street · **PACK**
- `structure/deco/lane_end.nbt` · 5 wide, 4 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/deco/low_lane.nbt` · 5 wide, 6 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use street · **PACK**
- `structure/deco/low_street.nbt` · 7 wide, 8 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 0; use street · **PACK**
- `structure/deco/main_street.nbt` · 9 wide, 15 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/deco/main_street_end.nbt` · 9 wide, 6 tall, 2 deep; smallest 8x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/deco/office.nbt` · 33 wide, 45 tall, 24 deep; smallest 25x22; repeats across 4, back 1, up 3; floors [1, 5, 9, 13, 17, 21, 25, 29]; frequency 3; 6 blocks that never age {'dark_oak_door': 6} · **PACK**
- `structure/deco/pavilion.nbt` · 9 wide, 12 tall, 9 deep; smallest 9x9; repeats across 0, back 0, up 0; floors [1]; most floors 1; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/deco/plaza.nbt` · 25 wide, 4 tall, 28 deep; smallest 23x26; repeats across 2, back 2, up 0; use plaza; 48 blocks that never age {'grass_block': 48} · **PACK**
- `structure/deco/plot.nbt` · 9 wide, 2 tall, 9 deep; smallest 1x1; repeats across 2, back 2, up 0; use plot · **PACK**
- `structure/deco/poster.nbt` · 7 wide, 8 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/deco/stepped_house.nbt` · 31 wide, 26 tall, 25 deep; smallest 23x21; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; most floors 7; frequency 3; 6 blocks that never age {'dark_oak_door': 6} · **PACK**
- `structure/deco/street.nbt` · 7 wide, 14 tall, 24 deep; smallest 6x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/deco/street_end.nbt` · 7 wide, 6 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/deco/sun_shop.nbt` · 13 wide, 16 tall, 9 deep; smallest 9x7; repeats across 2, back 1, up 1; floors [1, 6]; most floors 3; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/deco/terrace_house.nbt` · 17 wide, 33 tall, 13 deep; smallest 13x11; repeats across 2, back 1, up 2; floors [1, 5, 9, 13, 17, 21]; most floors 8; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- `structure/deco/tower.nbt` · 31 wide, 68 tall, 32 deep; smallest 25x26; repeats across 2, back 2, up 4; floors [1, 5, 9, 13, 17, 21, 25, 29, 33, 37, 41, 45]; frequency 3; 6 blocks that never age {'dark_oak_door': 6} · **PACK**
- `structure/deco/urn.nbt` · 1 wide, 3 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 2 · **PACK**
- `structure/deco/zigzag_house.nbt` · 23 wide, 18 tall, 11 deep; smallest 15x7; repeats across 2, back 1, up 2; floors [1, 6, 10]; most floors 6; 2 blocks that never age {'dark_oak_door': 2} · **PACK**
- deco: blocks with no label, so they never age or change color: [('black_concrete', 79432), ('grass_block', 48), ('dark_oak_door', 44)] · **PACK**

tech

- `structure/tech/avenue.nbt` · 15 wide, 17 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 1; use street; 10 blocks that never age {'grass_block': 10} · **PACK**
- `structure/tech/avenue_end.nbt` · 15 wide, 8 tall, 2 deep; smallest 14x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/tech/capsule.nbt` · 9 wide, 13 tall, 9 deep; smallest 9x6; repeats across 0, back 1, up 0; floors [0]; most floors 1; 4 blocks that never age {'iron_door': 2, 'stone_button': 2} · **PACK**
- `structure/tech/city_gate_11.nbt` · 11 wide, 17 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/tech/city_gate_15.nbt` · 15 wide, 20 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use main; 10 blocks that never age {'grass_block': 10} · **PACK**
- `structure/tech/city_gate_5.nbt` · 5 wide, 8 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/tech/city_gate_7.nbt` · 7 wide, 13 tall, 22 deep; smallest 6x5; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/tech/city_gate_9.nbt` · 9 wide, 15 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/tech/crossed.nbt` · 25 wide, 53 tall, 27 deep; smallest 13x15; repeats across 1, back 1, up 2; floors [1, 5, 9, 13, 17, 21, 25, 29]; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/crossing.nbt` · 9 wide, 2 tall, 9 deep; smallest 8x8; repeats across 1, back 1, up 0; use crossing · **PACK**
- `structure/tech/doorway.nbt` · 5 wide, 3 tall, 3 deep; smallest 5x2; repeats across 0, back 1, up 0; use doorway · **PACK**
- `structure/tech/drums.nbt` · 27 wide, 33 tall, 29 deep; smallest 24x26; repeats across 1, back 1, up 2; floors [1, 5, 9, 13, 17]; most floors 24; 14 blocks that never age {'iron_chain': 6, 'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/empty.nbt` · 13 wide, 4 tall, 13 deep; smallest 9x9; repeats across 4, back 4, up 0; use empty · **PACK**
- `structure/tech/gallery.nbt` · 20 wide, 20 tall, 13 deep; smallest 14x10; repeats across 2, back 1, up 2; floors [0, 4, 8]; most floors 12; 6 blocks that never age {'iron_door': 4, 'stone_button': 2} · **PACK**
- `structure/tech/glass_house.nbt` · 25 wide, 25 tall, 21 deep; smallest 19x15; repeats across 1, back 1, up 1; floors [1, 5, 9]; most floors 5; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/glass_house_low.nbt` · 25 wide, 17 tall, 21 deep; smallest 19x15; repeats across 1, back 1, up 0; floors [1]; most floors 1; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/high_street.nbt` · 11 wide, 18 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/tech/high_street_end.nbt` · 11 wide, 8 tall, 2 deep; smallest 10x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/tech/lane.nbt` · 5 wide, 10 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/tech/lane_end.nbt` · 5 wide, 5 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/tech/lift_house.nbt` · 9 wide, 28 tall, 9 deep; smallest 9x9; repeats across 0, back 0, up 2; floors [0, 4, 8, 12]; 6 blocks that never age {'iron_door': 4, 'stone_button': 2} · **PACK**
- `structure/tech/light.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing · **PACK**
- `structure/tech/main_street.nbt` · 9 wide, 14 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/tech/main_street_end.nbt` · 9 wide, 7 tall, 2 deep; smallest 8x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/tech/mast_hall.nbt` · 25 wide, 22 tall, 23 deep; smallest 17x20; repeats across 1, back 1, up 1; floors [1, 5, 9]; most floors 6; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/planter.nbt` · 1 wide, 3 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 2 · **PACK**
- `structure/tech/plaza.nbt` · 25 wide, 3 tall, 28 deep; smallest 23x26; repeats across 2, back 2, up 0; use plaza; 32 blocks that never age {'grass_block': 32} · **PACK**
- `structure/tech/plot.nbt` · 9 wide, 2 tall, 9 deep; smallest 1x1; repeats across 2, back 2, up 0; use plot · **PACK**
- `structure/tech/rounded.nbt` · 20 wide, 24 tall, 13 deep; smallest 14x9; repeats across 2, back 1, up 2; floors [0, 4, 8]; 6 blocks that never age {'iron_door': 4, 'stone_button': 2} · **PACK**
- `structure/tech/served.nbt` · 28 wide, 33 tall, 27 deep; smallest 22x21; repeats across 1, back 1, up 2; floors [1, 5, 9, 13, 17]; most floors 16; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/stair_house.nbt` · 13 wide, 22 tall, 9 deep; smallest 9x6; repeats across 1, back 1, up 2; floors [0, 4, 8, 12]; 10 blocks that never age {'iron_door': 8, 'stone_button': 2} · **PACK**
- `structure/tech/street.nbt` · 7 wide, 12 tall, 22 deep; smallest 6x5; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/tech/street_end.nbt` · 7 wide, 6 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/tech/vaults.nbt` · 27 wide, 20 tall, 27 deep; smallest 19x21; repeats across 1, back 1, up 1; floors [1, 5, 9]; most floors 4; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/vaults_low.nbt` · 27 wide, 12 tall, 27 deep; smallest 19x21; repeats across 1, back 1, up 0; floors [1]; most floors 1; 8 blocks that never age {'iron_door': 4, 'stone_button': 4} · **PACK**
- `structure/tech/wall_screen.nbt` · 5 wide, 6 tall, 1 deep; smallest 4x1; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/tech/workshop.nbt` · 15 wide, 12 tall, 9 deep; smallest 9x6; repeats across 1, back 1, up 1; floors [0, 4]; most floors 3; 6 blocks that never age {'iron_door': 4, 'stone_button': 2} · **PACK**
- tech: blocks with no label, so they never age or change color: [('black_concrete', 43473), ('iron_door', 58), ('grass_block', 52), ('stone_button', 44), ('iron_chain', 6)] · **PACK**

neon

- `structure/neon/avenue.nbt` · 15 wide, 18 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/neon/avenue_end.nbt` · 15 wide, 8 tall, 2 deep; smallest 14x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/neon/big_screen.nbt` · 7 wide, 7 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 1; use billboard · **PACK**
- `structure/neon/blade.nbt` · 12 wide, 33 tall, 13 deep; smallest 6x5; repeats across 2, back 2, up 3; floors [1, 5, 9, 13, 17]; 2 blocks that never age {'warped_door': 2} · **PACK**
- `structure/neon/city_gate_11.nbt` · 11 wide, 18 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/neon/city_gate_15.nbt` · 15 wide, 21 tall, 26 deep; smallest 14x9; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/neon/city_gate_5.nbt` · 5 wide, 8 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/neon/city_gate_7.nbt` · 7 wide, 13 tall, 22 deep; smallest 6x5; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/neon/city_gate_9.nbt` · 9 wide, 16 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 0; use main · **PACK**
- `structure/neon/crossing.nbt` · 9 wide, 2 tall, 9 deep; smallest 8x8; repeats across 1, back 1, up 0; use crossing · **PACK**
- `structure/neon/crystal.nbt` · 1 wide, 3 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing; frequency 2 · **PACK**
- `structure/neon/crystal_works.nbt` · 32 wide, 33 tall, 32 deep; smallest 20x20; repeats across 2, back 2, up 2; floors [1, 5, 9, 13, 17]; most floors 8; frequency 3; 83 blocks that never age {'waxed_exposed_copper_grate': 75, 'iron_door': 4, 'lodestone': 2, 'observer': 2} · **PACK**
- `structure/neon/crystal_works_tall.nbt` · 38 wide, 49 tall, 32 deep; smallest 26x20; repeats across 2, back 2, up 2; floors [1, 5, 9, 13, 17, 21, 25, 29, 33]; most floors 14; frequency 3; 140 blocks that never age {'waxed_exposed_copper_grate': 128, 'lodestone': 5, 'iron_door': 4, 'observer': 3} · **PACK**
- `structure/neon/doorway.nbt` · 5 wide, 3 tall, 3 deep; smallest 5x2; repeats across 0, back 1, up 0; use doorway · **PACK**
- `structure/neon/empty.nbt` · 13 wide, 3 tall, 13 deep; smallest 9x9; repeats across 4, back 4, up 0; use empty · **PACK**
- `structure/neon/fin_hall.nbt` · 23 wide, 17 tall, 13 deep; smallest 13x5; repeats across 2, back 2, up 1; floors [1, 5]; most floors 4; 16 blocks that never age {'waxed_exposed_copper_grate': 12, 'warped_door': 4} · **PACK**
- `structure/neon/glass_slope.nbt` · 13 wide, 21 tall, 10 deep; smallest 5x10; repeats across 2, back 0, up 1; floors [1, 5]; most floors 3; 2 blocks that never age {'warped_door': 2} · **PACK**
- `structure/neon/glow_garden.nbt` · 30 wide, 22 tall, 25 deep; smallest 22x21; repeats across 2, back 1, up 1; floors [0, 4]; most floors 2; frequency 3; 8 blocks that never age {'daylight_detector': 4, 'waxed_exposed_copper_door': 2, 'iron_door': 2} · **PACK**
- `structure/neon/hanging_garden.nbt` · 17 wide, 25 tall, 13 deep; smallest 9x9; repeats across 2, back 1, up 2; floors [1, 5, 9, 13]; most floors 12; 6 blocks that never age {'waxed_exposed_copper_grate': 4, 'warped_door': 2} · **PACK**
- `structure/neon/high_street.nbt` · 11 wide, 16 tall, 24 deep; smallest 10x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/neon/high_street_end.nbt` · 11 wide, 8 tall, 2 deep; smallest 10x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/neon/lane.nbt` · 5 wide, 8 tall, 22 deep; smallest 4x5; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/neon/lane_end.nbt` · 5 wide, 5 tall, 2 deep; smallest 4x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/neon/main_street.nbt` · 9 wide, 15 tall, 24 deep; smallest 8x7; repeats across 1, back 2, up 1; use street · **PACK**
- `structure/neon/main_street_end.nbt` · 9 wide, 7 tall, 2 deep; smallest 8x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/neon/plant.nbt` · 1 wide, 2 tall, 1 deep; smallest 1x1; repeats across 0, back 0, up 0; use thing · **PACK**
- `structure/neon/plaza.nbt` · 25 wide, 3 tall, 28 deep; smallest 23x26; repeats across 2, back 2, up 0; use plaza; 84 blocks that never age {'grass_block': 84} · **PACK**
- `structure/neon/plot.nbt` · 9 wide, 2 tall, 9 deep; smallest 1x1; repeats across 2, back 2, up 0; use plot · **PACK**
- `structure/neon/pod.nbt` · 9 wide, 18 tall, 9 deep; smallest 9x9; repeats across 0, back 0, up 1; floors [1, 5]; most floors 3; 2 blocks that never age {'warped_door': 2} · **PACK**
- `structure/neon/round_top.nbt` · 17 wide, 29 tall, 13 deep; smallest 9x5; repeats across 2, back 2, up 3; floors [1, 5, 9, 13, 17]; 2 blocks that never age {'warped_door': 2} · **PACK**
- `structure/neon/sky_bridges.nbt` · 34 wide, 45 tall, 26 deep; smallest 32x26; repeats across 1, back 0, up 2; floors [1, 5, 9, 13, 17, 21, 25]; most floors 14; frequency 3; 56 blocks that never age {'waxed_exposed_copper_grate': 34, 'warped_fence': 14, 'iron_door': 6, 'lodestone': 1} · **PACK**
- `structure/neon/stacks.nbt` · 28 wide, 46 tall, 21 deep; smallest 28x21; repeats across 0, back 0, up 2; floors [1, 5, 9, 13, 17, 21, 25]; most floors 9; frequency 3; 99 blocks that never age {'bamboo_trapdoor': 52, 'daylight_detector': 16, 'iron_door': 12, 'lodestone': 6} · **PACK**
- `structure/neon/stacks_even.nbt` · 28 wide, 42 tall, 21 deep; smallest 28x21; repeats across 0, back 0, up 2; floors [1, 5, 9, 13, 17, 21]; most floors 8; frequency 3; 72 blocks that never age {'bamboo_trapdoor': 45, 'iron_door': 10, 'lodestone': 5, 'observer': 5} · **PACK**
- `structure/neon/street.nbt` · 7 wide, 12 tall, 22 deep; smallest 6x5; repeats across 1, back 2, up 2; use street · **PACK**
- `structure/neon/street_end.nbt` · 7 wide, 6 tall, 2 deep; smallest 6x2; repeats across 1, back 0, up 0; use end · **PACK**
- `structure/neon/towers.nbt` · 32 wide, 107 tall, 24 deep; smallest 32x24; repeats across 0, back 0, up 8; floors [1, 5, 9, 13, 17, 21, 25, 29, 33, 37, 41, 45, 49, 53, 57, 61, 65, 69, 73, 77, 81, 85]; frequency 3; 4 blocks that never age {'iron_door': 4} · **PACK**
- `structure/neon/towers_slim.nbt` · 24 wide, 83 tall, 22 deep; smallest 24x22; repeats across 0, back 0, up 8; floors [1, 5, 9, 13, 17, 21, 25, 29, 33, 37, 41, 45, 49, 53, 57, 61]; frequency 3; 4 blocks that never age {'iron_door': 4} · **PACK**
- `structure/neon/vine_wall.nbt` · 32 wide, 52 tall, 28 deep; smallest 30x28; repeats across 1, back 0, up 4; floors [1, 5, 9, 13, 17, 21, 25, 29, 33, 37]; most floors 20; frequency 3; 148 blocks that never age {'waxed_exposed_copper_grate': 84, 'warped_fence': 42, 'iron_door': 16, 'lodestone': 3} · **PACK**
- neon: blocks with no label, so they never age or change color: [('black_concrete', 108275), ('waxed_exposed_copper_grate', 337), ('bamboo_trapdoor', 97), ('grass_block', 84), ('iron_door', 62), ('warped_fence', 56), ('lodestone', 22), ('daylight_detector', 20), ('observer', 18), ('warped_door', 14), ('waxed_copper_door', 8), ('iron_chain', 6), ('waxed_exposed_copper_door', 2), ('waxed_oxidized_copper_door', 2)] · **PACK**

# 13. The top of each style file

Colors, music, particles, sounds of the gate, and which part of a city each palette is for. Files are in `mod/src/main/resources/data/codecity/codecity/pack/`.

medieval.json

- `medieval.json:2` · name = "Medieval" · **PACK**
- `medieval.json:3` · icon = "minecraft:iron_sword" · **PACK**
- `medieval.json:4` · color = "#d98a3a" · **PACK**
- `medieval.json:5` · beside = 4 · **PACK**
- `medieval.json:8` · air.0.particle = "spore_blossom_air" · **PACK**
- `medieval.json:9` · air.0.new = 0.15 · **PACK**
- `medieval.json:10` · air.0.old = 0 · **PACK**
- `medieval.json:13` · air.1.particle = "crimson_spore" · **PACK**
- `medieval.json:14` · air.1.new = 0 · **PACK**
- `medieval.json:15` · air.1.old = 0.6 · **PACK**
- `medieval.json:18` · air.2.particle = "{\"type\":\"dust\",\"color\":[0.36,0.24,0.13],\"scale\":0.9}" · **PACK**
- `medieval.json:19` · air.2.new = 0 · **PACK**
- `medieval.json:20` · air.2.old = 0.5 · **PACK**
- `medieval.json:23` · light = "#ffab52" · **PACK**
- `medieval.json:24` · music = "music.overworld.old_growth_taiga" · **PACK**
- `medieval.json:27` · touch.0.blocks = "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster" · **PACK**
- `medieval.json:28` · touch.0.sound = "block.amethyst_block.chime" · **PACK**
- `medieval.json:29` · touch.0.particle = "happy_villager" · **PACK**
- `medieval.json:32` · touch.1.blocks = "cave_vines, cave_vines_plant, glow_lichen" · **PACK**
- `medieval.json:33` · touch.1.sound = "block.note_block.harp" · **PACK**
- `medieval.json:34` · touch.1.loud = 0.4 · **PACK**
- `medieval.json:35` · touch.1.particle = "glow" · **PACK**
- `medieval.json:39` · arrival.sound = "block.note_block.harp" · **PACK**
- `medieval.json:40` · arrival.notes = [-5, 0, 4, 7] · **PACK**
- `medieval.json:46` · arrival.apart = 0.22 · **PACK**
- `medieval.json:47` · arrival.fades = 0.85 · **PACK**
- `medieval.json:48` · arrival.loud = 0.3 · **PACK**
- `medieval.json:171` · era = 1 · **PACK**
- `medieval.json:173` · palette Slate: often 1, patch 4, used from 10 to 100 · **PACK**
- `medieval.json:4872` · palette Brick: often 1, patch 4, used from 10 to 100 · **PACK**
- `medieval.json:9583` · palette Timber: often 1, patch 2, used from 10 to 100 · **PACK**
- `medieval.json:14126` · palette Late: often 1, patch 4, used from 0 to 25 · **PACK**

victorian.json

- `victorian.json:2` · name = "Victorian" · **PACK**
- `victorian.json:3` · icon = "minecraft:bricks" · **PACK**
- `victorian.json:4` · color = "#d9534a" · **PACK**
- `victorian.json:5` · beside = 5 · **PACK**
- `victorian.json:8` · air.0.particle = "white_ash" · **PACK**
- `victorian.json:9` · air.0.new = 0.4 · **PACK**
- `victorian.json:10` · air.0.old = 0 · **PACK**
- `victorian.json:13` · air.1.particle = "ash" · **PACK**
- `victorian.json:14` · air.1.new = 0 · **PACK**
- `victorian.json:15` · air.1.old = 1 · **PACK**
- `victorian.json:18` · air.2.particle = "{\"type\":\"dust\",\"color\":[0.3,0.2,0.14],\"scale\":1}" · **PACK**
- `victorian.json:19` · air.2.new = 0 · **PACK**
- `victorian.json:20` · air.2.old = 0.5 · **PACK**
- `victorian.json:23` · light = "#ffc978" · **PACK**
- `victorian.json:24` · music = "music.overworld.cherry_grove" · **PACK**
- `victorian.json:27` · touch.0.blocks = "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster" · **PACK**
- `victorian.json:28` · touch.0.sound = "block.amethyst_block.chime" · **PACK**
- `victorian.json:29` · touch.0.particle = "wax_off" · **PACK**
- `victorian.json:32` · touch.1.blocks = "#minecraft:lanterns" · **PACK**
- `victorian.json:33` · touch.1.particle = "small_flame" · **PACK**
- `victorian.json:37` · arrival.sound = "block.note_block.bell" · **PACK**
- `victorian.json:38` · arrival.notes = [-12, -8, -5, 0, -5] · **PACK**
- `victorian.json:45` · arrival.apart = 0.2 · **PACK**
- `victorian.json:46` · arrival.fades = 0.85 · **PACK**
- `victorian.json:47` · arrival.loud = 0.15 · **PACK**
- `victorian.json:136` · era = 2 · **PACK**
- `victorian.json:138` · palette Marble: often 1, patch 3, used from 10 to 90 · **PACK**
- `victorian.json:3769` · palette Sandstone: often 1, patch 3, used from 10 to 90 · **PACK**
- `victorian.json:7400` · palette Early: often 1, patch 3, used from 75 to 100 · **PACK**
- `victorian.json:11016` · palette Late: often 1, patch 3, used from 0 to 25 · **PACK**

deco.json

- `deco.json:2` · name = "Art deco" · **PACK**
- `deco.json:3` · icon = "minecraft:clock" · **PACK**
- `deco.json:4` · color = "#f5d04e" · **PACK**
- `deco.json:5` · beside = 3 · **PACK**
- `deco.json:8` · air.0.particle = "{\"type\":\"dust\",\"color\":[1,0.8,0.3],\"scale\":0.6}" · **PACK**
- `deco.json:9` · air.0.new = 0.2 · **PACK**
- `deco.json:10` · air.0.old = 0 · **PACK**
- `deco.json:13` · air.1.particle = "{\"type\":\"dust\",\"color\":[0.42,0.26,0.1],\"scale\":0.9}" · **PACK**
- `deco.json:14` · air.1.new = 0 · **PACK**
- `deco.json:15` · air.1.old = 0.6 · **PACK**
- `deco.json:18` · air.2.particle = "{\"type\":\"dust\",\"color\":[0.45,0.12,0.08],\"scale\":0.8}" · **PACK**
- `deco.json:19` · air.2.new = 0 · **PACK**
- `deco.json:20` · air.2.old = 0.4 · **PACK**
- `deco.json:23` · light = "#ffe3a6" · **PACK**
- `deco.json:24` · music = "music.overworld.desert" · **PACK**
- `deco.json:27` · touch.0.blocks = "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster" · **PACK**
- `deco.json:28` · touch.0.sound = "block.amethyst_block.chime" · **PACK**
- `deco.json:29` · touch.0.loud = 0.7 · **PACK**
- `deco.json:30` · touch.0.particle = "wax_on" · **PACK**
- `deco.json:34` · arrival.sound = "block.note_block.iron_xylophone" · **PACK**
- `deco.json:35` · arrival.notes = [-5, -1, 2, 6] · **PACK**
- `deco.json:41` · arrival.apart = 0.1 · **PACK**
- `deco.json:42` · arrival.fades = 1 · **PACK**
- `deco.json:43` · arrival.loud = 0.3 · **PACK**
- `deco.json:118` · era = 3 · **PACK**
- `deco.json:120` · palette Seaside: often 1, patch 3, used from 10 to 90 · **PACK**
- `deco.json:3238` · palette Onyx: often 1, patch 3, used from 10 to 90 · **PACK**
- `deco.json:6384` · palette Early: often 1, patch 3, used from 75 to 100 · **PACK**
- `deco.json:9490` · palette Late: often 1, patch 3, used from 0 to 25 · **PACK**

tech.json

- `tech.json:2` · name = "Modern" · **PACK**
- `tech.json:3` · icon = "minecraft:sea_lantern" · **PACK**
- `tech.json:4` · color = "#58cbe8" · **PACK**
- `tech.json:5` · beside = 5 · **PACK**
- `tech.json:8` · air.0.particle = "end_rod" · **PACK**
- `tech.json:9` · air.0.new = 0.08 · **PACK**
- `tech.json:10` · air.0.old = 0 · **PACK**
- `tech.json:13` · air.1.particle = "ash" · **PACK**
- `tech.json:14` · air.1.new = 0 · **PACK**
- `tech.json:15` · air.1.old = 0.6 · **PACK**
- `tech.json:18` · air.2.particle = "{\"type\":\"dust\",\"color\":[0.55,0.27,0.1],\"scale\":0.8}" · **PACK**
- `tech.json:19` · air.2.new = 0 · **PACK**
- `tech.json:20` · air.2.old = 0.6 · **PACK**
- `tech.json:23` · light = "#c4e4ff" · **PACK**
- `tech.json:24` · music = "music.end" · **PACK**
- `tech.json:27` · touch.0.blocks = "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster" · **PACK**
- `tech.json:28` · touch.0.sound = "block.amethyst_block.resonate" · **PACK**
- `tech.json:29` · touch.0.loud = 0.35 · **PACK**
- `tech.json:30` · touch.0.particle = "end_rod" · **PACK**
- `tech.json:34` · arrival.sound = "block.note_block.pling" · **PACK**
- `tech.json:35` · arrival.notes = [0, 7] · **PACK**
- `tech.json:39` · arrival.apart = 0.2 · **PACK**
- `tech.json:40` · arrival.fades = 0.8 · **PACK**
- `tech.json:41` · arrival.loud = 0.18 · **PACK**
- `tech.json:114` · era = 4 · **PACK**
- `tech.json:116` · palette Steel: often 1, patch 3, used from 10 to 90 · **PACK**
- `tech.json:3148` · palette Zinc: often 1, patch 3, used from 10 to 90 · **PACK**
- `tech.json:6180` · palette Early: often 1, patch 3, used from 75 to 100 · **PACK**
- `tech.json:9218` · palette Late: often 1, patch 3, used from 0 to 25 · **PACK**

neon.json

- `neon.json:2` · name = "Aetherpunk" · **PACK**
- `neon.json:3` · icon = "minecraft:amethyst_shard" · **PACK**
- `neon.json:4` · color = "#b57bff" · **PACK**
- `neon.json:5` · night = true · **PACK**
- `neon.json:6` · beside = 4 · **PACK**
- `neon.json:9` · air.0.particle = "warped_spore" · **PACK**
- `neon.json:10` · air.0.new = 0.3 · **PACK**
- `neon.json:11` · air.0.old = 0 · **PACK**
- `neon.json:14` · air.1.particle = "glow" · **PACK**
- `neon.json:15` · air.1.new = 0.06 · **PACK**
- `neon.json:16` · air.1.old = 0 · **PACK**
- `neon.json:19` · air.2.particle = "crimson_spore" · **PACK**
- `neon.json:20` · air.2.new = 0 · **PACK**
- `neon.json:21` · air.2.old = 0.8 · **PACK**
- `neon.json:24` · air.3.particle = "{\"type\":\"dust\",\"color\":[0.4,0.08,0.08],\"scale\":0.9}" · **PACK**
- `neon.json:25` · air.3.new = 0 · **PACK**
- `neon.json:26` · air.3.old = 0.4 · **PACK**
- `neon.json:29` · light = "#b495ff" · **PACK**
- `neon.json:30` · music = "music.overworld.lush_caves" · **PACK**
- `neon.json:33` · touch.0.blocks = "amethyst_block, small_amethyst_bud, medium_amethyst_bud, large_amethyst_bud, amethyst_cluster" · **PACK**
- `neon.json:34` · touch.0.sound = "block.amethyst_block.resonate" · **PACK**
- `neon.json:35` · touch.0.loud = 0.35 · **PACK**
- `neon.json:36` · touch.0.particle = "glow" · **PACK**
- `neon.json:40` · arrival.sound = "block.note_block.chime" · **PACK**
- `neon.json:41` · arrival.notes = [4, 11, 4, 11, 4, 11] · **PACK**
- `neon.json:49` · arrival.apart = 0.25 · **PACK**
- `neon.json:50` · arrival.fades = 0.65 · **PACK**
- `neon.json:51` · arrival.loud = 0.25 · **PACK**
- `neon.json:147` · era = 5 · **PACK**
- `neon.json:149` · palette Chrome: often 1, patch 3, used from 0 to 90 · **PACK**
- `neon.json:3672` · palette Glacier: often 1, patch 3, used from 0 to 90 · **PACK**
- `neon.json:7209` · palette Early: often 1, patch 3, used from 75 to 100 · **PACK**

# 14. Every row that is the same in all five styles

The line numbers are those of each style's first palette. 52 of the 74 rows all five styles have are the same everywhere.

- medieval:1421 victorian:2306 deco:1846 tech:1725 neon:2201 · blocks "plot ground" · age 0: 100% air; age 50: 80% air + 10% coarse_dirt + 10% moss_block; age 100: 40% air + 20% coarse_dirt + 40% moss_block; patch 3 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1595 victorian:796 deco:508 tech:428 neon:996 · blocks "gem pink" · age 0: 100% pink_stained_glass; age 50: 45% pink_stained_glass + 55% gray_stained_glass; age 100: 10% pink_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1624 victorian:825 deco:537 tech:457 neon:1025 · blocks "gem orange" · age 0: 100% orange_stained_glass; age 50: 45% orange_stained_glass + 55% gray_stained_glass; age 100: 10% orange_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1653 victorian:854 deco:566 tech:486 neon:1054 · blocks "gem yellow" · age 0: 100% yellow_stained_glass; age 50: 45% yellow_stained_glass + 55% gray_stained_glass; age 100: 10% yellow_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1682 victorian:883 deco:595 tech:515 neon:1083 · blocks "gem lime" · age 0: 100% lime_stained_glass; age 50: 45% lime_stained_glass + 55% gray_stained_glass; age 100: 10% lime_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1711 victorian:912 deco:624 tech:544 neon:1112 · blocks "gem cyan" · age 0: 100% cyan_stained_glass; age 50: 45% cyan_stained_glass + 55% gray_stained_glass; age 100: 10% cyan_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1740 victorian:941 deco:653 tech:573 neon:1141 · blocks "gem light blue" · age 0: 100% light_blue_stained_glass; age 50: 45% light_blue_stained_glass + 55% gray_stained_glass; age 100: 10% light_blue_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1769 victorian:970 deco:682 tech:602 neon:1170 · blocks "gem blue" · age 0: 100% blue_stained_glass; age 50: 45% blue_stained_glass + 55% gray_stained_glass; age 100: 10% blue_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:1798 victorian:999 deco:711 tech:631 neon:1199 · blocks "gem magenta" · age 0: 100% magenta_stained_glass; age 50: 45% magenta_stained_glass + 55% gray_stained_glass; age 100: 10% magenta_stained_glass + 90% gray_stained_glass; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:2059 victorian:1260 deco:972 tech:892 neon:1460 · blocks "light over the gem" · age 0: 100% light[level=15]; age 50: 100% light[level=11]; age 100: 100% light[level=4] · the same in all 19 palettes of all five packs · **PACK**
- medieval:2079 victorian:1280 deco:992 tech:912 neon:1480 · blocks "light in the gem" · age 0: 100% sea_lantern; age 50: 25% sea_lantern + 30% waxed_weathered_copper_bulb[lit=true] + 20% waxed_oxidized_copper_bulb[lit=true] + 25% waxed_oxidized_copper_bulb[lit=false]; age 100: 100% waxed_oxidized_copper_bulb[lit=false]; patch 1 · the same in all 19 palettes of all five packs · **PACK**
- medieval:2187 victorian:1344 deco:1054 tech:945 neon:1565 · blocks "site ground" · age 0: 100% coarse_dirt; age 50: 45% coarse_dirt + 31% grass_block + 24% moss_block; age 100: 10% coarse_dirt + 34% grass_block + 56% moss_block; patch 3 · the same in all 19 palettes of all five packs · **PACK**
- medieval:2632 victorian:492 deco:332 tech:352 neon:188 · blocks "crystal" · age 50: 45% amethyst_block + 55% tuff; age 100: 10% amethyst_block + 90% tuff · the same in all 19 palettes of all five packs · **PACK**
- medieval:2654 victorian:514 deco:354 tech:1426 neon:210 · blocks "crystal tip" · age 50: 45% amethyst_cluster + 18% large_amethyst_bud + 37% medium_amethyst_bud; age 100: 10% amethyst_cluster + 90% medium_amethyst_bud · the same in all 19 palettes of all five packs · **PACK**
- medieval:3340 victorian:2482 deco:2067 tech:1897 neon:2377 · blocks "window light" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete; patch 3 · the same in all 19 palettes of all five packs · **PACK**
- medieval:3369 victorian:2511 deco:2096 tech:1926 neon:2406 · blocks "cobweb" · age 0: 100% air; age 50: 40% cobweb + 60% air; age 100: 100% cobweb; patch 3; sure 15 · the same in all 19 palettes of all five packs · **PACK**
- medieval:3395 victorian:2537 deco:2122 tech:1952 neon:2432 · blocks "creeping bush" · age 0: 100% air; age 50: 45% azalea_leaves + 55% air; age 100: 80% azalea_leaves + 20% spruce_leaves · the same in all 19 palettes of all five packs · **PACK**
- medieval:3452 victorian:2565 deco:2150 tech:1980 neon:2460 · blocks "bush tips" · age 0: 100% air; age 50: 100% air; age 100: 70% azalea_leaves + 15% spruce_leaves + 15% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:3988 victorian:2885 deco:2354 tech:2264 neon:2788 · blocks "mossy wall" · age 0: 100% wall color; age 50: 70% wall color + 18% mossy_stone_bricks + 12% moss_block; age 100: 40% wall color + 16% mossy_cobblestone + 19% mossy_stone_bricks + 25% moss_block · the same in all 19 palettes of all five packs · **PACK**
- medieval:4030 victorian:2927 deco:2396 tech:2306 neon:2830 · walls "red" · age 50: 45% red_concrete + 49% red_terracotta + 6% air; age 100: 10% red_concrete + 78% red_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4060 victorian:2957 deco:2426 tech:2336 neon:2860 · walls "orange" · age 50: 45% orange_concrete + 49% orange_terracotta + 6% air; age 100: 10% orange_concrete + 78% orange_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4090 victorian:2987 deco:2456 tech:2366 neon:2890 · walls "yellow" · age 50: 45% yellow_concrete + 49% yellow_terracotta + 6% air; age 100: 10% yellow_concrete + 78% yellow_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4120 victorian:3017 deco:2486 tech:2396 neon:2920 · walls "green" · age 50: 45% green_concrete + 49% green_terracotta + 6% air; age 100: 10% green_concrete + 78% green_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4150 victorian:3047 deco:2516 tech:2426 neon:2950 · walls "lime" · age 50: 45% lime_concrete + 49% lime_terracotta + 6% air; age 100: 10% lime_concrete + 78% lime_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4180 victorian:3077 deco:2546 tech:2456 neon:2980 · walls "cyan" · age 50: 45% cyan_concrete + 49% prismarine + 6% air; age 100: 10% cyan_concrete + 78% prismarine + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4210 victorian:3107 deco:2576 tech:2486 neon:3010 · walls "light_blue" · age 50: 45% light_blue_concrete + 49% packed_ice + 6% air; age 100: 10% light_blue_concrete + 78% packed_ice + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4240 victorian:3137 deco:2606 tech:2516 neon:3040 · walls "blue" · age 50: 45% blue_concrete + 49% lapis_block + 6% air; age 100: 10% blue_concrete + 78% lapis_block + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4270 victorian:3167 deco:2636 tech:2546 neon:3070 · walls "purple" · age 50: 45% purple_concrete + 49% amethyst_block + 6% air; age 100: 10% purple_concrete + 78% amethyst_block + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4300 victorian:3197 deco:2666 tech:2576 neon:3100 · walls "magenta" · age 50: 45% magenta_concrete + 49% purpur_block + 6% air; age 100: 10% magenta_concrete + 78% purpur_block + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4330 victorian:3227 deco:2696 tech:2606 neon:3130 · walls "pink" · age 50: 45% pink_concrete + 49% pink_terracotta + 6% air; age 100: 10% pink_concrete + 78% pink_terracotta + 12% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4362 victorian:3259 deco:2728 tech:2638 neon:3162 · windows "red" · age 0: 100% red_stained_glass; age 100: 86% red_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4380 victorian:3277 deco:2746 tech:2656 neon:3180 · windows "orange" · age 0: 100% orange_stained_glass; age 100: 86% orange_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4398 victorian:3295 deco:2764 tech:2674 neon:3198 · windows "yellow" · age 0: 100% yellow_stained_glass; age 100: 86% yellow_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4416 victorian:3313 deco:2782 tech:2692 neon:3216 · windows "green" · age 0: 100% green_stained_glass; age 100: 86% green_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4434 victorian:3331 deco:2800 tech:2710 neon:3234 · windows "lime" · age 0: 100% lime_stained_glass; age 100: 86% lime_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4452 victorian:3349 deco:2818 tech:2728 neon:3252 · windows "cyan" · age 0: 100% cyan_stained_glass; age 100: 86% cyan_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4470 victorian:3367 deco:2836 tech:2746 neon:3270 · windows "light_blue" · age 0: 100% light_blue_stained_glass; age 100: 86% light_blue_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4488 victorian:3385 deco:2854 tech:2764 neon:3288 · windows "blue" · age 0: 100% blue_stained_glass; age 100: 86% blue_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4506 victorian:3403 deco:2872 tech:2782 neon:3306 · windows "purple" · age 0: 100% purple_stained_glass; age 100: 86% purple_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4524 victorian:3421 deco:2890 tech:2800 neon:3324 · windows "magenta" · age 0: 100% magenta_stained_glass; age 100: 86% magenta_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4542 victorian:3439 deco:2908 tech:2818 neon:3342 · windows "pink" · age 0: 100% pink_stained_glass; age 100: 86% pink_stained_glass + 14% air · the same in all 19 palettes of all five packs · **PACK**
- medieval:4562 victorian:3459 deco:2928 tech:2838 neon:3362 · lights "orange" · age 0: 100% ochre_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4590 victorian:3487 deco:2956 tech:2866 neon:3390 · lights "yellow" · age 0: 100% ochre_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4618 victorian:3515 deco:2984 tech:2894 neon:3418 · lights "lime" · age 0: 100% verdant_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4646 victorian:3543 deco:3012 tech:2922 neon:3446 · lights "green" · age 0: 100% verdant_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4674 victorian:3571 deco:3040 tech:2950 neon:3474 · lights "cyan" · age 0: 100% verdant_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4702 victorian:3599 deco:3068 tech:2978 neon:3502 · lights "red" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4730 victorian:3627 deco:3096 tech:3006 neon:3530 · lights "light_blue" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4758 victorian:3655 deco:3124 tech:3034 neon:3558 · lights "blue" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4786 victorian:3683 deco:3152 tech:3062 neon:3586 · lights "purple" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4814 victorian:3711 deco:3180 tech:3090 neon:3614 · lights "magenta" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**
- medieval:4842 victorian:3739 deco:3208 tech:3118 neon:3642 · lights "pink" · age 0: 100% pearlescent_froglight; age 50: 20% light_gray_concrete + 40% gray_concrete + 40% black_concrete; age 100: 100% black_concrete · the same in all 19 palettes of all five packs · **PACK**

# 15. The other rows all five styles have

These differ, most only in the blocks or by a few percent. The numbers in brackets are the shares in the order of the file.

- medieval:1066 victorian:1509 deco:1236 tech:1131 neon:1718 · blocks "road" · 5 versions, 5 sets of percents: {"0": [100], "50": [40, 37, 5, 3, 15], "100": [6, 29, 14, 11, 40]} / {"0": [100], "50": [41, 30, 9, 5, 3, 12], "100": [6, 20, 13, 16, 12, 33]} / {"0": [100], "50": [41, 40, 5, 3, 11], "100": [6, 34, 17, 13, 30]} / {"0": [100], "50": [41, 42, 5, 3, 9], "100": [6, 39, 18, 14, 23]} / {"0": [73, 27], "50": [30, 11, 11, 27, 5, 3, 13], "100": [4, 2, 7, 24, 15, 12, 36]} · **PACK**
- medieval:1139 victorian:1614 deco:1349 tech:1236 neon:1771 · blocks "road edge" · 9 versions, 5 sets of percents: {"0": [100], "50": [40, 31, 19, 6, 4], "100": [6, 23, 29, 24, 18]} / {"0": [100], "50": [40, 50, 6, 4], "100": [6, 52, 24, 18]} / {"0": [100], "50": [41, 33, 16, 6, 4], "100": [6, 28, 24, 24, 18]} / {"0": [45, 55], "50": [18, 22, 22, 28, 6, 4], "100": [2, 3, 20, 33, 24, 18]} / {"0": [60, 40], "50": [24, 16, 50, 6, 4], "100": [3, 2, 53, 24, 18]} · **PACK**
- medieval:1281 victorian:2166 deco:1706 tech:1585 neon:2061 · blocks "road moss" · 4 versions, 4 sets of percents: {"0": [100], "50": [86, 14], "100": [50, 50]} / {"0": [100], "50": [89, 11], "100": [60, 40]} / {"0": [100], "50": [90, 10], "100": [65, 35]} / {"0": [100], "50": [92, 8], "100": [70, 30]} · **PACK**
- medieval:1310 victorian:2195 deco:1735 tech:1614 neon:2090 · blocks "edge moss" · 4 versions, 4 sets of percents: {"0": [100], "50": [76, 24], "100": [30, 70]} / {"0": [100], "50": [80, 20], "100": [44, 56]} / {"0": [100], "50": [83, 17], "100": [51, 49]} / {"0": [100], "50": [85, 15], "100": [58, 42]} · **PACK**
- medieval:1339 victorian:2224 deco:1764 tech:1643 neon:2119 · blocks "road leaves" · 4 versions, 4 sets of percents: {"0": [100], "50": [70, 10, 10, 10], "100": [25, 25, 50]} / {"0": [100], "50": [76, 8, 8, 8], "100": [40, 20, 40]} / {"0": [100], "50": [79, 7, 7, 7], "100": [47, 18, 35]} / {"0": [100], "50": [82, 6, 6, 6], "100": [55, 15, 30]} · **PACK**
- medieval:1380 victorian:2265 deco:1805 tech:1684 neon:2160 · blocks "edge leaves" · 4 versions, 4 sets of percents: {"0": [100], "50": [46, 18, 18, 18], "100": [8, 30, 62]} / {"0": [100], "50": [58, 14, 14, 14], "100": [26, 24, 50]} / {"0": [100], "50": [61, 13, 13, 13], "100": [36, 21, 43]} / {"0": [100], "50": [70, 10, 10, 10], "100": [45, 18, 37]} · **PACK**
- medieval:1514 victorian:2067 deco:1480 tech:1482 neon:1966 · blocks "door path" · 5 versions, 5 sets of percents: {"0": [60, 40], "50": [27, 18, 22, 33], "100": [6, 4, 30, 60]} / {"50": [45, 34, 21], "100": [10, 39, 51]} / {"50": [45, 36, 19], "100": [10, 45, 45]} / {"50": [45, 41, 14], "100": [10, 54, 36]} / {"50": [48, 40, 12], "100": [10, 48, 42]} · **PACK**
- medieval:1827 victorian:1028 deco:740 tech:660 neon:1228 · blocks "gem pink floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:1856 victorian:1057 deco:769 tech:689 neon:1257 · blocks "gem orange floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:1885 victorian:1086 deco:798 tech:718 neon:1286 · blocks "gem yellow floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:1914 victorian:1115 deco:827 tech:747 neon:1315 · blocks "gem lime floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:1943 victorian:1144 deco:856 tech:776 neon:1344 · blocks "gem cyan floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:1972 victorian:1173 deco:885 tech:805 neon:1373 · blocks "gem light blue floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:2001 victorian:1202 deco:914 tech:834 neon:1402 · blocks "gem blue floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:2030 victorian:1231 deco:943 tech:863 neon:1431 · blocks "gem magenta floor" · 2 versions, 1 sets of percents: {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:2224 victorian:1381 deco:1091 tech:982 neon:1602 · blocks "site stones" · 5 versions, 5 sets of percents: {"0": [100], "50": [44, 18, 38], "100": [10, 90]} / {"0": [100], "50": [45, 32, 23], "100": [10, 36, 54]} / {"0": [100], "50": [45, 41, 14], "100": [10, 57, 33]} / {"0": [100], "50": [45, 55], "100": [10, 90]} / {"0": [100], "50": [45, 55], "100": [40, 60]} · **PACK**
- medieval:2253 victorian:1418 deco:1128 tech:1015 neon:1631 · blocks "site step" · 5 versions, 2 sets of percents: {"0": [100], "50": [45, 33, 22], "100": [10, 36, 54]} / {"0": [100], "50": [45, 55], "100": [10, 90]} · **PACK**
- medieval:2282 victorian:1455 deco:1157 tech:1044 neon:1660 · blocks "site post" · 5 versions, 4 sets of percents: {"0": [100], "50": [44, 18, 38], "100": [10, 90]} / {"0": [100], "50": [45, 18, 22, 15], "100": [10, 54, 36]} / {"0": [100], "50": [45, 55], "100": [10, 90]} / {"0": [100]} · **PACK**
- medieval:2349 victorian:1743 deco:1417 tech:1324 neon:1903 · blocks "street lamp" · 3 versions, 2 sets of percents: {"0": [100], "50": [25, 30, 20, 25], "100": [100]} / {"0": [100], "50": [30, 45, 25], "100": [100]} · **PACK**
- medieval:2378 victorian:2098 deco:1511 tech:1513 neon:1997 · blocks "door lamp" · 3 versions, 2 sets of percents: {"0": [100], "50": [25, 30, 20, 25], "100": [100]} / {"0": [100], "50": [30, 45, 25], "100": [100]} · **PACK**
- medieval:2407 victorian:2127 deco:1544 tech:1546 neon:2030 · blocks "curb" · 9 versions, 7 sets of percents: {"0": [100], "50": [38, 27, 20, 15], "100": [6, 19, 31, 44]} / {"0": [100], "50": [38, 47, 15], "100": [6, 49, 45]} / {"0": [65, 35], "50": [25, 14, 46, 15], "100": [3, 2, 30, 65]} / {"50": [38, 25, 22, 15], "100": [6, 14, 35, 45]} / {"50": [38, 27, 20, 15], "100": [6, 19, 31, 44]} / {"50": [38, 47, 15], "100": [6, 49, 45]} / {"50": [39, 26, 20, 15], "100": [6, 20, 30, 44]} · **PACK**
- medieval:3182 victorian:2388 deco:1965 tech:1807 neon:2295 · blocks "picture" · 5 versions, 3 sets of percents: {"0": [100], "50": [45, 41, 14], "100": [10, 58, 32]} / {"0": [100], "50": [45, 55], "100": [10, 90]} / {"0": [100], "50": [55, 45], "100": [100]} · **PACK**

# 16. Rows with a missing age

No block listed for an age is not always a mistake: with no age 0 it looks as drawn until it wears, with no 50 it goes straight from new to old, and with no 50 and 100 it never wears.

- `deco.json:332,3450,6588,9694` · crystal · no entry for age 0 · **PACK**
- `deco.json:354,3472,6610,9716` · crystal tip · no entry for age 0 · **PACK**
- `deco.json:1544,4682,7808` · curb · no entry for age 0 · **PACK**
- `deco.json:1480,4618,7744,10854` · door path · no entry for age 0 · **PACK**
- `deco.json:2396,5542,8648,11756 and 40 more rows` · every color of walls · no entry for age 0 · **PACK**
- `deco.json:2728,5874,8980,12088 and 40 more rows` · every color of windows · no entry for age 50 · **PACK**
- `deco.json:1450,4588,7714,10824` · flower bed · no entry for age 0 · **PACK**
- `deco.json:293,3411,6549,9655` · gold · no entry for age 0 · **PACK**
- `deco.json:1683,4821,7935,11051` · jar · no entry for age 0 · **PACK**
- `deco.json:1394,4532,7658,10768` · lamp foot · no entry for age 0 · **PACK**
- `deco.json:1416,4554,7680,10790` · lamp post · no entry for age 0, 50, 100 · **PACK**
- `deco.json:1632,4770,7884,11000` · lantern glass · no entry for age 0 · **PACK**
- `deco.json:1198,4336,7462,10572` · site rope · no entry for age 50, 100 · **PACK**
- `deco.json:1705,4843,7957,11073` · wood · no entry for age 0, 50, 100 · **PACK**
- `medieval.json:3128,7839,12422,17069` · barrel · no entry for age 0 · **PACK**
- `medieval.json:826,5537,10120,14791` · bars · no entry for age 0 · **PACK**
- `medieval.json:217,9619,14170` · beams · no entry for age 50, 100 · **PACK**
- `medieval.json:2601,7312,11895,16542` · bracket · no entry for age 0 · **PACK**
- `medieval.json:401,5120,9759` · carved stone · no entry for age 50, 100 · **PACK**
- `medieval.json:3127,7838,12421,17068` · chain · no entry for age 0, 50, 100 · **PACK**
- `medieval.json:904,5615,10198,14869` · chimney fire · no entry for age 100 · **PACK**
- `medieval.json:918,5629,10212,14883` · chimney hay · no entry for age 100 · **PACK**
- `medieval.json:786,5497,10080,14751` · climbing weeds · no entry for age 50 · **PACK**
- `medieval.json:2632,7343,11926,16573` · crystal · no entry for age 0 · **PACK**
- `medieval.json:2654,7365,11948,16595` · crystal tip · no entry for age 0 · **PACK**
- `medieval.json:1563,6274,10857,15528` · door · no entry for age 0 · **PACK**
- `medieval.json:4030,8741,13284,17987 and 40 more rows` · every color of walls · no entry for age 0 · **PACK**
- `medieval.json:4362,9073,13616,18319 and 40 more rows` · every color of windows · no entry for age 50 · **PACK**
- `medieval.json:808,5519,10102,14773` · fallen stones · no entry for age 50 · **PACK**
- `medieval.json:3061,7772,12355,17002` · flower soil · no entry for age 0, 50, 100 · **PACK**
- `medieval.json:2582,7293,11876,16523` · gate window · no entry for age 0 · **PACK**
- `medieval.json:2694,7405,11988,16635` · hanging flower · no entry for age 0, 50 · **PACK**
- `medieval.json:3151,7862,12445,17092` · hay · no entry for age 0 · **PACK**
- `medieval.json:932,5643,10226,14897` · loose hay · no entry for age 0 · **PACK**
- `medieval.json:890,5601,10184,14855` · loose shutter · no entry for age 100 · **PACK**
- `medieval.json:369,5088,9727,14322` · loose trim · no entry for age 0, 50 · **PACK**
- `medieval.json:848,5559,10142,14813` · moss · no entry for age 100 · **PACK**
- `medieval.json:2768,7479,12062,16709` · mushrooms · no entry for age 50, 100 · **PACK**
- `medieval.json:950,5661,10244,14915` · pond · no entry for age 0 · **PACK**
- `medieval.json:2156,6867,11450,16121` · pot · no entry for age 0 · **PACK**
- `medieval.json:9627` · roof edge · no entry for age 50, 100 · **PACK**
- `medieval.json:1577,6288,10871,15542` · second door · no entry for age 0 · **PACK**
- `medieval.json:2311,7022,11605,16276` · site rope · no entry for age 50, 100 · **PACK**
- `medieval.json:2680,7391,11974,16621` · small crystals · no entry for age 0 · **PACK**
- `medieval.json:2993,7704,12287,16934` · wild small crystals · no entry for age 50 · **PACK**
- `neon.json:687,4220,7763` · bars · no entry for age 0 · **PACK**
- `neon.json:769,4300,7843` · beacon · no entry for age 0, 50 · **PACK**
- `neon.json:936,4467,8010` · cloth · no entry for age 0, 50 · **PACK**
- `neon.json:643,4176,7719` · copper grate · no entry for age 0 · **PACK**
- `neon.json:617,4150,7693` · copper lamp · no entry for age 0 · **PACK**
- `neon.json:863,4394,7937` · crate · no entry for age 0 · **PACK**
- `neon.json:188,3717,7254` · crystal · no entry for age 0 · **PACK**
- `neon.json:210,3739,7276` · crystal tip · no entry for age 0 · **PACK**
- `neon.json:2030,5561` · curb · no entry for age 0 · **PACK**
- `neon.json:391,3932,7475` · dark panel · no entry for age 0 · **PACK**
- `neon.json:1966,5497,9040` · door path · no entry for age 0 · **PACK**
- `neon.json:2830,6367,9924,2860 and 29 more rows` · every color of walls · no entry for age 0 · **PACK**
- `neon.json:3162,6699,10256,3180 and 29 more rows` · every color of windows · no entry for age 50 · **PACK**
- `neon.json:1936,5467,9010` · flower bed · no entry for age 0 · **PACK**
- `neon.json:353,3894,7437` · frame · no entry for age 0 · **PACK**
- `neon.json:2238,5769,9326` · gate · no entry for age 0 · **PACK**
- `neon.json:2277` · gate light · no entry for age 0 · **PACK**
- `neon.json:236,3765,7302` · glow vines · no entry for age 0 · **PACK**
- `neon.json:944,4475,8018` · green copper · no entry for age 0 · **PACK**
- `neon.json:299,3834` · green light · no entry for age 0 · **PACK**
- `neon.json:665,4198,7741` · grille · no entry for age 0 · **PACK**
- `neon.json:157` · hologram · no entry for age 0 · **PACK**
- `neon.json:1902,5433,8976` · lamp arm · no entry for age 0, 50, 100 · **PACK**
- `neon.json:1901,5432,8975` · lamp post · no entry for age 0, 50, 100 · **PACK**
- `neon.json:477,4018,7561` · ledge · no entry for age 0 · **PACK**
- `neon.json:922,4453,7996` · machine · no entry for age 0 · **PACK**
- `neon.json:317` · pink light · no entry for age 0 · **PACK**
- `neon.json:587,4120,7663` · pipe · no entry for age 0 · **PACK**
- `neon.json:1513,5044,8587` · pot · no entry for age 0 · **PACK**
- `neon.json:805,4336,7879` · pot plants · no entry for age 0 · **PACK**
- `neon.json:739,4270,7813` · shade · no entry for age 0 · **PACK**
- `neon.json:335,3876,7419` · shine · no entry for age 0 · **PACK**
- `neon.json:761,4292,7835` · smoke · no entry for age 0, 100 · **PACK**
- `neon.json:709` · vent · no entry for age 0 · **PACK**
- `neon.json:281` · warm light · no entry for age 0 · **PACK**
- `neon.json:263,3792,7329` · white light · no entry for age 0 · **PACK**
- `neon.json:974,4505,8048` · white paint · no entry for age 0 · **PACK**
- `tech.json:1396,4428,7466,10496` · core glass · no entry for age 0 · **PACK**
- `tech.json:352,3384,6416,9446` · crystal · no entry for age 0 · **PACK**
- `tech.json:1426,4458,7496,10526` · crystal tip · no entry for age 0 · **PACK**
- `tech.json:1546,4578,7616` · curb · no entry for age 0 · **PACK**
- `tech.json:1482,4514,7552,10582` · door path · no entry for age 0 · **PACK**
- `tech.json:2306,5338,8376,11396 and 40 more rows` · every color of walls · no entry for age 0 · **PACK**
- `tech.json:2638,5670,8708,11728 and 40 more rows` · every color of windows · no entry for age 50 · **PACK**
- `tech.json:1452,4484,7522,10552` · flower bed · no entry for age 0, 50, 100 · **PACK**
- `tech.json:374,3406` · garden light · no entry for age 0 · **PACK**
- `tech.json:1357,4389,7427,10457` · gate rib · no entry for age 0 · **PACK**
- `tech.json:1323,4355,7393,10423` · lamp arm · no entry for age 0, 50, 100 · **PACK**
- `tech.json:1322,4354,7392,10422` · lamp post · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:1914,5537,9187,12762` · bed · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:1803,5426,9078,12653` · chain · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:202,3833,7464,11080` · chimney fire · no entry for age 100 · **PACK**
- `victorian.json:492,4123,7738,11370` · crystal · no entry for age 0 · **PACK**
- `victorian.json:514,4145,7760,11392` · crystal tip · no entry for age 0 · **PACK**
- `victorian.json:2127,5750,12975` · curb · no entry for age 0 · **PACK**
- `victorian.json:2067,5690,9340,12915` · door path · no entry for age 0 · **PACK**
- `victorian.json:2927,6558,10174,13783 and 40 more rows` · every color of walls · no entry for age 0 · **PACK**
- `victorian.json:3259,6890,10506,14115 and 40 more rows` · every color of windows · no entry for age 50 · **PACK**
- `victorian.json:2045,5668,9318,12893` · flower bed · no entry for age 0 · **PACK**
- `victorian.json:1772,5395,9047,12622` · gate · no entry for age 0 · **PACK**
- `victorian.json:1843,5466` · gate copper · no entry for age 0 · **PACK**
- `victorian.json:1883,5506,9156,12731` · gate glass · no entry for age 0 · **PACK**
- `victorian.json:1882,5505,9155,12730` · gate iron · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:1804,5427,9079,12654` · gate roof · no entry for age 0 · **PACK**
- `victorian.json:1741,5364,9016,12591` · lamp foot · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:1742,5365,9017,12592` · lamp post · no entry for age 0, 50, 100 · **PACK**
- `victorian.json:1313,4936,8584,12171` · pot · no entry for age 0 · **PACK**
- `victorian.json:1455,5078,8726,12313` · site post · no entry for age 50, 100 · **PACK**

# 17. Rows that wear more or less than the rest

Every row that is not at the common 45% or 10%. The line is that of the first palette.

Age 50, share still new, in blocks (1119 rows). Most common, as (share, rows): [(45, 691), (44, 70), (0, 49), (25, 48), (30, 43), (40, 41), (41, 32), (46, 31)]

- `deco.json:2038` · board light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:10918` · curb · 38% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `deco.json:1511` · door lamp · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:264` · door light · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:452` · foot · 46% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:1883` · gate · 43% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1654` · gate lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1928` · gate trim · 43% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `deco.json:5066` · gate trim · 44% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `deco.json:1583` · gem glass · 46% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:228` · hedge · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:992` · light in the gem · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:972` · light over the gem · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:3614` · mast · 44% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:488` · mast · 100% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:3534` · metal · 44% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `deco.json:5456` · mossy foot · 44% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:2178` · mossy panel · 44% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `deco.json:2222` · mossy roof · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:2266` · mossy trim · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:2354` · mossy wall · 70% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:200` · rail · 69% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1236` · road · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1349` · road edge · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1297` · road line · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:1417` · street lamp · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `deco.json:2067` · window light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:3311` · board lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:16372` · curb · 38% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `medieval.json:2407` · curb · 39% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `medieval.json:561` · damp rubble · 46% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:641` · damp rubble steps · 46% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `medieval.json:2378` · door lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:3062` · flowers · 62% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:16486` · gate foot · 43% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `medieval.json:2533` · gate foot · 44% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `medieval.json:2456` · gate stone · 43% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:2112` · gem middle · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:2079` · light in the gem · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:2059` · light over the gem · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:377` · loose beam · 50% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:17669` · mossy carved stone · 44% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `medieval.json:3588` · mossy roof · 46% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `medieval.json:3988` · mossy wall · 70% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:3423` · old lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:964` · path · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:1017` · path edge · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:721` · plants · 42% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:1066` · road · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:1139` · road edge · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:2785` · road inlay · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:1204` · road middle · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:601` · rubble · 46% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:681` · rubble steps · 46% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `medieval.json:862` · shutters · 71% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:525` · stone · 46% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `medieval.json:2349` · street lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `medieval.json:3340` · window light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `neon.json:2348` · board light · 0% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:551` · copper trim · 46% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `neon.json:9104` · curb · 38% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `neon.json:1997` · door lamp · 25% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:5808` · gate light · 50% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `neon.json:7371` · green light · 50% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `neon.json:893` · lamp · 30% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1480` · light in the gem · 25% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1460` · light over the gem · 0% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:2656` · mossy ledge · 44% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:2788` · mossy wall · 70% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:2295` · picture · 55% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:3852` · pink light · 50% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `neon.json:1718` · road · 41% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1771` · road edge · 40% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1815` · road light · 25% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1848` · road paint · 41% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:1903` · street lamp · 25% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `neon.json:4242` · vent · 68% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `neon.json:3810` · warm light · 48% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `neon.json:7347` · warm light · 50% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `neon.json:2377` · window light · 0% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `tech.json:1832` · board frame · 46% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1868` · board light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:10646` · curb · 38% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `tech.json:1513` · door lamp · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:9468` · garden light · 50% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `tech.json:6438` · garden light · 60% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `tech.json:1762` · gate · 43% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:324` · grille · 67% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1289` · ground light · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:912` · light in the gem · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:892` · light over the gem · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:2008` · mossy beam · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:2132` · mossy foot · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:5252` · mossy frame · 44% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `tech.json:8122` · mossy panel · 44% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `tech.json:2176` · mossy stair · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:2264` · mossy wall · 70% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1807` · picture · 55% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:296` · rail · 68% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1131` · road · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1236` · road edge · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1184` · road line · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1044` · site post · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:982` · site stones · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1324` · street lamp · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `tech.json:1897` · window light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1960` · bed plants · 51% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:2417` · board frame · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:2453` · board lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:174` · chimney pot · 54% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:9400` · curb · 38% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `victorian.json:2098` · door lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:764` · finial · 44% still new at age 50, where most have 45% · in 3 palettes · **PACK**
- `victorian.json:11634` · finial · 100% still new at age 50, where most have 45% · in 1 palette · **PACK**
- `victorian.json:9118` · gate copper · 43% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `victorian.json:2343` · gate trim · 43% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:394` · glowing pot · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:316` · lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1464` · lane · 46% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1280` · light in the gem · 25% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1260` · light over the gem · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:6420` · mossy base · 44% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `victorian.json:2833` · mossy roof · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:2717` · mossy trim · 44% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:2885` · mossy wall · 70% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:447` · planting · 42% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:216` · rail · 69% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1509` · road · 40% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:8885` · road edge · 40% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `victorian.json:1614` · road edge · 41% still new at age 50, where most have 45% · in 2 palettes · **PACK**
- `victorian.json:1562` · road middle · 41% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:1743` · street lamp · 30% still new at age 50, where most have 45% · in 4 palettes · **PACK**
- `victorian.json:2482` · window light · 0% still new at age 50, where most have 45% · in 4 palettes · **PACK**

Age 100, share still new, in blocks (1119 rows). Most common, as (share, rows): [(10, 785), (0, 167), (6, 73), (8, 23), (40, 19), (9, 15), (5, 12), (56, 12)]

- `deco.json:2038` · board light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:10918` · curb · 6% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `deco.json:1511` · door lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:264` · door light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1883` · gate · 8% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1654` · gate lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1928` · gate trim · 8% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:992` · light in the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:972` · light over the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:488` · mast · 100% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `deco.json:2354` · mossy wall · 40% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:200` · rail · 56% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1236` · road · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1349` · road edge · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1297` · road line · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:1417` · street lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `deco.json:2067` · window light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:3311` · board lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2407` · curb · 5% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `medieval.json:16372` · curb · 6% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `medieval.json:2378` · door lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:3062` · flowers · 9% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:16486` · gate foot · 8% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `medieval.json:2533` · gate foot · 9% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `medieval.json:2456` · gate stone · 8% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2112` · gem middle · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2079` · light in the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2059` · light over the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:377` · loose beam · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:3988` · mossy wall · 40% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:3423` · old lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:964` · path · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:1017` · path edge · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:1066` · road · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:1139` · road edge · 5% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2785` · road inlay · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:1204` · road middle · 5% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:862` · shutters · 42% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:2349` · street lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `medieval.json:3340` · window light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `neon.json:2348` · board light · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:9104` · curb · 6% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `neon.json:1997` · door lamp · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:5808` · gate light · 0% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `neon.json:7371` · green light · 0% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `neon.json:893` · lamp · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1480` · light in the gem · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1460` · light over the gem · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:2788` · mossy wall · 40% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:2295` · picture · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:3852` · pink light · 0% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `neon.json:1718` · road · 6% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1771` · road edge · 6% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1815` · road light · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1848` · road paint · 6% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1602` · site stones · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:1903` · street lamp · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `neon.json:4242` · vent · 36% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `neon.json:3810` · warm light · 0% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `neon.json:2377` · window light · 0% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `tech.json:1868` · board light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:10646` · curb · 6% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `tech.json:1513` · door lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:6438` · garden light · 0% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `tech.json:1762` · gate · 8% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:324` · grille · 49% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1289` · ground light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:912` · light in the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:892` · light over the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:2264` · mossy wall · 40% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1807` · picture · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:296` · rail · 56% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1131` · road · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1236` · road edge · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1184` · road line · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1077` · site rope · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1324` · street lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `tech.json:1897` · window light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1960` · bed plants · 9% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:2453` · board lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:174` · chimney pot · 9% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:9400` · curb · 6% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `victorian.json:2098` · door lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:11634` · finial · 100% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `victorian.json:9118` · gate copper · 8% still new at age 100, where most have 10% · in 2 palettes · **PACK**
- `victorian.json:2343` · gate trim · 8% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:316` · lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1464` · lane · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1280` · light in the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1260` · light over the gem · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:2885` · mossy wall · 40% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:216` · rail · 56% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1509` · road · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:8885` · road edge · 5% still new at age 100, where most have 10% · in 1 palette · **PACK**
- `victorian.json:1614` · road edge · 6% still new at age 100, where most have 10% · in 3 palettes · **PACK**
- `victorian.json:1562` · road middle · 6% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:1743` · street lamp · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**
- `victorian.json:2482` · window light · 0% still new at age 100, where most have 10% · in 4 palettes · **PACK**

Age 50, share still new, in lights (209 rows). Most common, as (share, rows): [(0, 209)]

Age 100, share still new, in lights (209 rows). Most common, as (share, rows): [(0, 209)]

Share that is gone at age 50, blocks:

- medieval: middle value 25.0%, most (share, style, line, palette, row) (58, 'medieval', 14686, 'Late', 'plants') · **PACK**
- victorian: middle value 25%, most (share, style, line, palette, row) (58, 'victorian', 11325, 'Late', 'planting') · **PACK**
- deco: middle value 25%, most (share, style, line, palette, row) (56, 'deco', 9590, 'Late', 'hedge') · **PACK**
- tech: middle value 15%, most (share, style, line, palette, row) (33, 'tech', 9418, 'Late', 'grille') · **PACK**
- neon: middle value 8.5%, most (share, style, line, palette, row) (32, 'neon', 7785, 'Early', 'vent') · **PACK**

Share that is gone at age 100, blocks:

- medieval: middle value 65.0%, most (share, style, line, palette, row) (100, 'medieval', 17364, 'Late', 'old lamp') · **PACK**
- victorian: middle value 44%, most (share, style, line, palette, row) (100, 'victorian', 13301, 'Late', 'board lamp') · **PACK**
- deco: middle value 44%, most (share, style, line, palette, row) (100, 'deco', 11022, 'Late', 'gate lamp') · **PACK**
- tech: middle value 44%, most (share, style, line, palette, row) (51, 'tech', 9418, 'Late', 'grille') · **PACK**
- neon: middle value 24.0%, most (share, style, line, palette, row) (100, 'neon', 7967, 'Early', 'lamp') · **PACK**

Share that is gone at age 50, lights:

- medieval: middle value 0%, most (share, style, line, palette, row) (0, 'medieval', 18799, 'Late', 'pink') · **PACK**
- victorian: middle value 0%, most (share, style, line, palette, row) (0, 'victorian', 14595, 'Late', 'pink') · **PACK**
- deco: middle value 0%, most (share, style, line, palette, row) (0, 'deco', 12568, 'Late', 'pink') · **PACK**
- tech: middle value 0%, most (share, style, line, palette, row) (0, 'tech', 12208, 'Late', 'pink') · **PACK**
- neon: middle value 0%, most (share, style, line, palette, row) (0, 'neon', 10736, 'Early', 'pink') · **PACK**

Share that is gone at age 100, lights:

- medieval: middle value 0%, most (share, style, line, palette, row) (0, 'medieval', 18799, 'Late', 'pink') · **PACK**
- victorian: middle value 0%, most (share, style, line, palette, row) (0, 'victorian', 14595, 'Late', 'pink') · **PACK**
- deco: middle value 0%, most (share, style, line, palette, row) (0, 'deco', 12568, 'Late', 'pink') · **PACK**
- tech: middle value 0%, most (share, style, line, palette, row) (0, 'tech', 12208, 'Late', 'pink') · **PACK**
- neon: middle value 0%, most (share, style, line, palette, row) (0, 'neon', 10736, 'Early', 'pink') · **PACK**

# 18. Patch sizes

How many blocks wide a patch of the same worn block is. A row that isn't here uses its palette's own (section 13).

- barrel {'medieval': [1]} · **PACK**
- base {'victorian': [2]} · **PACK**
- bed plants {'victorian': [1]} · **PACK**
- board lamp {'medieval': [1], 'victorian': [1]} · **PACK**
- board light {'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- bracket {'medieval': [2]} · **PACK**
- climbing leaves {'medieval': [5]} · **PACK**
- cobweb {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- curb {'medieval': [2], 'victorian': [2], 'deco': [2], 'tech': [2], 'neon': [2]} · **PACK**
- dark tiles {'victorian': [3]} · **PACK**
- door lamp {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- door light {'deco': [1]} · **PACK**
- door path {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- edge leaves {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- edge moss {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- flowers {'medieval': [1]} · **PACK**
- gate {'victorian': [2], 'deco': [2], 'tech': [2], 'neon': [2]} · **PACK**
- gate copper {'victorian': [2]} · **PACK**
- gate foot {'medieval': [2]} · **PACK**
- gate glass {'victorian': [2]} · **PACK**
- gate lamp {'deco': [1]} · **PACK**
- gate rib {'tech': [2]} · **PACK**
- gate roof {'victorian': [2]} · **PACK**
- gate stone {'medieval': [1]} · **PACK**
- gate trim {'victorian': [2], 'deco': [2]} · **PACK**
- gate window {'medieval': [1]} · **PACK**
- gem blue {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem blue floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem cyan {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem cyan floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem glass {'deco': [2]} · **PACK**
- gem light blue {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem light blue floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem lime {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem lime floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem magenta {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem magenta floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem orange {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem orange floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem pink {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem pink floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- gem yellow {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- gem yellow floor {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- glow lichen {'medieval': [2]} · **PACK**
- glow vines {'medieval': [3], 'neon': [1]} · **PACK**
- glowing pot {'victorian': [1]} · **PACK**
- gold {'deco': [2]} · **PACK**
- ground light {'tech': [1]} · **PACK**
- hay {'medieval': [2]} · **PACK**
- hologram {'neon': [2]} · **PACK**
- lamp {'victorian': [1], 'neon': [1]} · **PACK**
- lane {'victorian': [3]} · **PACK**
- light in the gem {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- mushrooms {'medieval': [1]} · **PACK**
- old lamp {'medieval': [1]} · **PACK**
- pale tiles {'victorian': [3]} · **PACK**
- path {'medieval': [3]} · **PACK**
- path edge {'medieval': [2]} · **PACK**
- picture {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- planting {'victorian': [3]} · **PACK**
- plants {'medieval': [3]} · **PACK**
- plot ground {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- pot {'medieval': [1], 'victorian': [1], 'neon': [1]} · **PACK**
- potted {'victorian': [1]} · **PACK**
- road {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- road edge {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3]} · **PACK**
- road inlay {'medieval': [3]} · **PACK**
- road leaves {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- road light {'neon': [1]} · **PACK**
- road middle {'medieval': [1]} · **PACK**
- road moss {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- road paint {'neon': [3]} · **PACK**
- site cap {'deco': [1], 'neon': [1]} · **PACK**
- site goods {'medieval': [2], 'deco': [2], 'tech': [2], 'neon': [2]} · **PACK**
- site ground {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**
- site post {'medieval': [2], 'victorian': [2], 'deco': [1], 'tech': [2], 'neon': [2]} · **PACK**
- site rope {'medieval': [2], 'deco': [2], 'tech': [1]} · **PACK**
- site step {'medieval': [2], 'victorian': [2], 'deco': [2], 'tech': [2], 'neon': [2]} · **PACK**
- site stones {'medieval': [2], 'victorian': [2], 'deco': [2], 'tech': [2], 'neon': [1]} · **PACK**
- street lamp {'medieval': [1], 'victorian': [1], 'deco': [1], 'tech': [1], 'neon': [1]} · **PACK**
- tame vines {'victorian': [2]} · **PACK**
- wall green {'tech': [2]} · **PACK**
- wayside plants {'medieval': [1]} · **PACK**
- wild crystal {'medieval': [3]} · **PACK**
- wild crystal tip {'medieval': [3]} · **PACK**
- wild small crystals {'medieval': [3]} · **PACK**
- window light {'medieval': [3], 'victorian': [3], 'deco': [3], 'tech': [3], 'neon': [3]} · **PACK**

# 19. File types and their color

`core/src/main/resources/codecity/file-colors.json`. Every type not listed gets a color worked out from its letters, always the same one. I found no editor control for this table.

- `file-colors.json:2` · .js = "yellow" · **SETTING**
- `file-colors.json:3` · .mjs = "yellow" · **SETTING**
- `file-colors.json:4` · .cjs = "yellow" · **SETTING**
- `file-colors.json:5` · .jsx = "cyan" · **SETTING**
- `file-colors.json:6` · .ts = "light_blue" · **SETTING**
- `file-colors.json:7` · .tsx = "light_blue" · **SETTING**
- `file-colors.json:8` · .mts = "light_blue" · **SETTING**
- `file-colors.json:9` · .cts = "light_blue" · **SETTING**
- `file-colors.json:10` · .py = "yellow" · **SETTING**
- `file-colors.json:11` · .pyx = "yellow" · **SETTING**
- `file-colors.json:12` · .pyi = "yellow" · **SETTING**
- `file-colors.json:13` · .html = "orange" · **SETTING**
- `file-colors.json:14` · .htm = "orange" · **SETTING**
- `file-colors.json:15` · .xml = "lime" · **SETTING**
- `file-colors.json:16` · .css = "purple" · **SETTING**
- `file-colors.json:17` · .scss = "pink" · **SETTING**
- `file-colors.json:18` · .sass = "pink" · **SETTING**
- `file-colors.json:19` · .less = "light_blue" · **SETTING**
- `file-colors.json:20` · .vue = "lime" · **SETTING**
- `file-colors.json:21` · .svelte = "orange" · **SETTING**
- `file-colors.json:22` · .json = "yellow" · **SETTING**
- `file-colors.json:23` · .yaml = "red" · **SETTING**
- `file-colors.json:24` · .yml = "red" · **SETTING**
- `file-colors.json:25` · .toml = "orange" · **SETTING**
- `file-colors.json:26` · .ini = "orange" · **SETTING**
- `file-colors.json:27` · .env = "yellow" · **SETTING**
- `file-colors.json:28` · .md = "lime" · **SETTING**
- `file-colors.json:29` · .markdown = "lime" · **SETTING**
- `file-colors.json:30` · .mdx = "yellow" · **SETTING**
- `file-colors.json:31` · .txt = "green" · **SETTING**
- `file-colors.json:32` · .rst = "green" · **SETTING**
- `file-colors.json:33` · .rb = "red" · **SETTING**
- `file-colors.json:34` · .go = "cyan" · **SETTING**
- `file-colors.json:35` · .rs = "orange" · **SETTING**
- `file-colors.json:36` · .java = "red" · **SETTING**
- `file-colors.json:37` · .kt = "purple" · **SETTING**
- `file-colors.json:38` · .kts = "purple" · **SETTING**
- `file-colors.json:39` · .swift = "red" · **SETTING**
- `file-colors.json:40` · .c = "light_blue" · **SETTING**
- `file-colors.json:41` · .h = "light_blue" · **SETTING**
- `file-colors.json:42` · .cpp = "light_blue" · **SETTING**
- `file-colors.json:43` · .cc = "light_blue" · **SETTING**
- `file-colors.json:44` · .hpp = "light_blue" · **SETTING**
- `file-colors.json:45` · .cs = "magenta" · **SETTING**
- `file-colors.json:46` · .php = "blue" · **SETTING**
- `file-colors.json:47` · .lua = "light_blue" · **SETTING**
- `file-colors.json:48` · .dart = "red" · **SETTING**
- `file-colors.json:49` · .scala = "magenta" · **SETTING**
- `file-colors.json:50` · .pl = "orange" · **SETTING**
- `file-colors.json:51` · .r = "blue" · **SETTING**
- `file-colors.json:52` · .ex = "red" · **SETTING**
- `file-colors.json:53` · .exs = "red" · **SETTING**
- `file-colors.json:54` · .erl = "lime" · **SETTING**
- `file-colors.json:55` · .clj = "red" · **SETTING**
- `file-colors.json:56` · .hs = "yellow" · **SETTING**
- `file-colors.json:57` · .zig = "yellow" · **SETTING**
- `file-colors.json:58` · .nim = "yellow" · **SETTING**
- `file-colors.json:59` · .sh = "orange" · **SETTING**
- `file-colors.json:60` · .bash = "orange" · **SETTING**
- `file-colors.json:61` · .zsh = "orange" · **SETTING**
- `file-colors.json:62` · .fish = "orange" · **SETTING**
- `file-colors.json:63` · .ps1 = "light_blue" · **SETTING**
- `file-colors.json:64` · .sql = "yellow" · **SETTING**
- `file-colors.json:65` · .graphql = "pink" · **SETTING**
- `file-colors.json:66` · .gql = "pink" · **SETTING**
- `file-colors.json:67` · .svg = "yellow" · **SETTING**
- `file-colors.json:68` · .png = "cyan" · **SETTING**
- `file-colors.json:69` · .jpg = "cyan" · **SETTING**
- `file-colors.json:70` · .jpeg = "cyan" · **SETTING**
- `file-colors.json:71` · .gif = "cyan" · **SETTING**
- `file-colors.json:72` · .webp = "cyan" · **SETTING**
- `file-colors.json:73` · .bmp = "cyan" · **SETTING**
- `file-colors.json:74` · .ico = "cyan" · **SETTING**
- `file-colors.json:75` · .avif = "cyan" · **SETTING**
- `file-colors.json:76` · .mp4 = "yellow" · **SETTING**
- `file-colors.json:77` · .webm = "yellow" · **SETTING**
- `file-colors.json:78` · .mov = "yellow" · **SETTING**
- `file-colors.json:79` · .m4v = "yellow" · **SETTING**
- `file-colors.json:80` · .ogv = "yellow" · **SETTING**
- `file-colors.json:81` · .mkv = "yellow" · **SETTING**
- `file-colors.json:82` · .mp3 = "red" · **SETTING**
- `file-colors.json:83` · .wav = "red" · **SETTING**
- `file-colors.json:84` · .flac = "red" · **SETTING**
- `file-colors.json:85` · .aac = "red" · **SETTING**
- `file-colors.json:86` · .m4a = "red" · **SETTING**
- `file-colors.json:87` · .ogg = "red" · **SETTING**
- `file-colors.json:88` · .pdf = "red" · **SETTING**
- `file-colors.json:89` · .zip = "green" · **SETTING**
- `file-colors.json:90` · .tar = "green" · **SETTING**
- `file-colors.json:91` · .gz = "green" · **SETTING**
- `file-colors.json:92` · .7z = "green" · **SETTING**
- `file-colors.json:93` · .rar = "green" · **SETTING**
- `file-colors.json:94` · .diff = "lime" · **SETTING**
- `file-colors.json:95` · .patch = "lime" · **SETTING**
- `file-colors.json:96` · .log = "green" · **SETTING**
- `file-colors.json:97` · .lock = "yellow" · **SETTING**

# 20. The 11 file colors

`core/src/main/resources/codecity/colour-families.json`. "hue" or "from" is where the color begins on the color wheel; vivid, muted and faded are the wall blocks; the last is the icon's color.

- `colour-families.json:3` · 0.name = "red" · **SETTING**
- `colour-families.json:4` · 0.from_hue = 345 · **SETTING**
- `colour-families.json:5` · 0.vivid = "minecraft:red_concrete" · **PACK**
- `colour-families.json:6` · 0.muted = "minecraft:red_wool" · **PACK**
- `colour-families.json:7` · 0.faded = "minecraft:red_terracotta" · **PACK**
- `colour-families.json:8` · 0.icon = "#F04438" · **SETTING**
- `colour-families.json:11` · 1.name = "orange" · **SETTING**
- `colour-families.json:12` · 1.from_hue = 14 · **SETTING**
- `colour-families.json:13` · 1.vivid = "minecraft:orange_concrete" · **PACK**
- `colour-families.json:14` · 1.muted = "minecraft:orange_wool" · **PACK**
- `colour-families.json:15` · 1.faded = "minecraft:orange_terracotta" · **PACK**
- `colour-families.json:16` · 1.icon = "#F9801D" · **SETTING**
- `colour-families.json:19` · 2.name = "yellow" · **SETTING**
- `colour-families.json:20` · 2.from_hue = 32 · **SETTING**
- `colour-families.json:21` · 2.vivid = "minecraft:yellow_concrete" · **PACK**
- `colour-families.json:22` · 2.muted = "minecraft:yellow_wool" · **PACK**
- `colour-families.json:23` · 2.faded = "minecraft:yellow_terracotta" · **PACK**
- `colour-families.json:24` · 2.icon = "#FED83D" · **SETTING**
- `colour-families.json:27` · 3.name = "green" · **SETTING**
- `colour-families.json:28` · 3.from_hue = 55 · **SETTING**
- `colour-families.json:29` · 3.vivid = "minecraft:green_concrete" · **PACK**
- `colour-families.json:30` · 3.muted = "minecraft:green_wool" · **PACK**
- `colour-families.json:31` · 3.faded = "minecraft:green_terracotta" · **PACK**
- `colour-families.json:32` · 3.icon = "#739E24" · **SETTING**
- `colour-families.json:35` · 4.name = "lime" · **SETTING**
- `colour-families.json:36` · 4.from_hue = 84 · **SETTING**
- `colour-families.json:37` · 4.vivid = "minecraft:lime_concrete" · **PACK**
- `colour-families.json:38` · 4.muted = "minecraft:lime_wool" · **PACK**
- `colour-families.json:39` · 4.faded = "minecraft:lime_terracotta" · **PACK**
- `colour-families.json:40` · 4.icon = "#80D41F" · **SETTING**
- `colour-families.json:43` · 5.name = "cyan" · **SETTING**
- `colour-families.json:44` · 5.from_hue = 168 · **SETTING**
- `colour-families.json:45` · 5.vivid = "minecraft:cyan_concrete" · **PACK**
- `colour-families.json:46` · 5.muted = "minecraft:cyan_wool" · **PACK**
- `colour-families.json:47` · 5.faded = "minecraft:cyan_terracotta" · **PACK**
- `colour-families.json:48` · 5.icon = "#1FB5B5" · **SETTING**
- `colour-families.json:51` · 6.name = "light_blue" · **SETTING**
- `colour-families.json:52` · 6.from_hue = 196 · **SETTING**
- `colour-families.json:53` · 6.vivid = "minecraft:light_blue_concrete" · **PACK**
- `colour-families.json:54` · 6.muted = "minecraft:light_blue_wool" · **PACK**
- `colour-families.json:55` · 6.faded = "minecraft:light_blue_terracotta" · **PACK**
- `colour-families.json:56` · 6.icon = "#3AB3DA" · **SETTING**
- `colour-families.json:59` · 7.name = "blue" · **SETTING**
- `colour-families.json:60` · 7.from_hue = 216 · **SETTING**
- `colour-families.json:61` · 7.vivid = "minecraft:blue_concrete" · **PACK**
- `colour-families.json:62` · 7.muted = "minecraft:blue_wool" · **PACK**
- `colour-families.json:63` · 7.faded = "minecraft:blue_terracotta" · **PACK**
- `colour-families.json:64` · 7.icon = "#5B66F0" · **SETTING**
- `colour-families.json:67` · 8.name = "purple" · **SETTING**
- `colour-families.json:68` · 8.from_hue = 260 · **SETTING**
- `colour-families.json:69` · 8.vivid = "minecraft:purple_concrete" · **PACK**
- `colour-families.json:70` · 8.muted = "minecraft:purple_wool" · **PACK**
- `colour-families.json:71` · 8.faded = "minecraft:purple_terracotta" · **PACK**
- `colour-families.json:72` · 8.icon = "#A052DE" · **SETTING**
- `colour-families.json:75` · 9.name = "magenta" · **SETTING**
- `colour-families.json:76` · 9.from_hue = 288 · **SETTING**
- `colour-families.json:77` · 9.vivid = "minecraft:magenta_concrete" · **PACK**
- `colour-families.json:78` · 9.muted = "minecraft:magenta_wool" · **PACK**
- `colour-families.json:79` · 9.faded = "minecraft:magenta_terracotta" · **PACK**
- `colour-families.json:80` · 9.icon = "#DB58D0" · **SETTING**
- `colour-families.json:83` · 10.name = "pink" · **SETTING**
- `colour-families.json:84` · 10.from_hue = 320 · **SETTING**
- `colour-families.json:85` · 10.vivid = "minecraft:pink_concrete" · **PACK**
- `colour-families.json:86` · 10.muted = "minecraft:pink_wool" · **PACK**
- `colour-families.json:87` · 10.faded = "minecraft:pink_terracotta" · **PACK**
- `colour-families.json:88` · 10.icon = "#F793B4" · **SETTING**

# 21. File names and types and their icon

`core/src/main/resources/codecity/file-icons.json`. Copied from the web app, which is why all say STAY.

- `file-icons.json:2` · across = 16 · **STAY**
- `file-icons.json:3` · down = 6 · **STAY**
- `file-icons.json:4` · sheet = ["assembly", "audio", "babel", "bun", "c", "certificate", "changelog", "clojure", "codecity-gem", "conduct", "console", "contributing", "cpp", "csharp", "css", "dart", "database", "diff", "docker", "document", "editorconfig", "elixir", "erlang", "eslint", "exe", "folder", "font", "fsharp", "git", "go", "go-mod", "graphql", "h", "haskell", "hex", "hpp", "html", "image", "jar", "java", "javascript", "jest", "json", "kotlin", "less", "lib", "lock", "log", "lua", "makefile", "markdown", "mdx", "nim", "nodejs", "npm", "pdf", "perl", "php", "pnpm", "postcss", "powershell", "prettier", "python", "python-misc", "r", "react", "react_ts", "readme", "rollup", "ruby", "rust", "sass", "scala", "settings", "stylus", "svelte", "svg", "swift", "tailwindcss", "tsconfig", "tune", "typescript", "video", "vite", "vitest", "vue", "webpack", "xml", "yaml", "yarn", "zig", "zip"] · **STAY**
- `file-icons.json:99` · names.package.json = "nodejs" · **STAY**
- `file-icons.json:100` · names.package-lock.json = "nodejs" · **STAY**
- `file-icons.json:101` · names.yarn.lock = "yarn" · **STAY**
- `file-icons.json:102` · names.pnpm-lock.yaml = "pnpm" · **STAY**
- `file-icons.json:103` · names.bun.lockb = "bun" · **STAY**
- `file-icons.json:104` · names.tsconfig.json = "tsconfig" · **STAY**
- `file-icons.json:105` · names.tsconfig.node.json = "tsconfig" · **STAY**
- `file-icons.json:106` · names.tsconfig.app.json = "tsconfig" · **STAY**
- `file-icons.json:107` · names.tsconfig.build.json = "tsconfig" · **STAY**
- `file-icons.json:108` · names.dockerfile = "docker" · **STAY**
- `file-icons.json:109` · names.docker-compose.yml = "docker" · **STAY**
- `file-icons.json:110` · names.docker-compose.yaml = "docker" · **STAY**
- `file-icons.json:111` · names..dockerignore = "docker" · **STAY**
- `file-icons.json:112` · names.makefile = "makefile" · **STAY**
- `file-icons.json:113` · names.gnumakefile = "makefile" · **STAY**
- `file-icons.json:114` · names..gitignore = "git" · **STAY**
- `file-icons.json:115` · names..gitattributes = "git" · **STAY**
- `file-icons.json:116` · names..gitmodules = "git" · **STAY**
- `file-icons.json:117` · names..gitkeep = "git" · **STAY**
- `file-icons.json:118` · names..npmignore = "npm" · **STAY**
- `file-icons.json:119` · names..npmrc = "npm" · **STAY**
- `file-icons.json:120` · names..editorconfig = "editorconfig" · **STAY**
- `file-icons.json:121` · names..eslintrc = "eslint" · **STAY**
- `file-icons.json:122` · names..eslintrc.js = "eslint" · **STAY**
- `file-icons.json:123` · names..eslintrc.cjs = "eslint" · **STAY**
- `file-icons.json:124` · names..eslintrc.json = "eslint" · **STAY**
- `file-icons.json:125` · names..eslintrc.yaml = "eslint" · **STAY**
- `file-icons.json:126` · names..eslintrc.yml = "eslint" · **STAY**
- `file-icons.json:127` · names.eslint.config.js = "eslint" · **STAY**
- `file-icons.json:128` · names.eslint.config.mjs = "eslint" · **STAY**
- `file-icons.json:129` · names.eslint.config.cjs = "eslint" · **STAY**
- `file-icons.json:130` · names.eslint.config.ts = "eslint" · **STAY**
- `file-icons.json:131` · names..eslintignore = "eslint" · **STAY**
- `file-icons.json:132` · names..prettierrc = "prettier" · **STAY**
- `file-icons.json:133` · names..prettierrc.json = "prettier" · **STAY**
- `file-icons.json:134` · names..prettierrc.js = "prettier" · **STAY**
- `file-icons.json:135` · names..prettierrc.cjs = "prettier" · **STAY**
- `file-icons.json:136` · names..prettierrc.yaml = "prettier" · **STAY**
- `file-icons.json:137` · names..prettierrc.yml = "prettier" · **STAY**
- `file-icons.json:138` · names.prettier.config.js = "prettier" · **STAY**
- `file-icons.json:139` · names.prettier.config.cjs = "prettier" · **STAY**
- `file-icons.json:140` · names..prettierignore = "prettier" · **STAY**
- `file-icons.json:141` · names.vite.config.js = "vite" · **STAY**
- `file-icons.json:142` · names.vite.config.ts = "vite" · **STAY**
- `file-icons.json:143` · names.vite.config.mjs = "vite" · **STAY**
- `file-icons.json:144` · names.vitest.config.js = "vitest" · **STAY**
- `file-icons.json:145` · names.vitest.config.ts = "vitest" · **STAY**
- `file-icons.json:146` · names.vitest.config.mjs = "vitest" · **STAY**
- `file-icons.json:147` · names.webpack.config.js = "webpack" · **STAY**
- `file-icons.json:148` · names.rollup.config.js = "rollup" · **STAY**
- `file-icons.json:149` · names.rollup.config.mjs = "rollup" · **STAY**
- `file-icons.json:150` · names.rollup.config.ts = "rollup" · **STAY**
- `file-icons.json:151` · names.tailwind.config.js = "tailwindcss" · **STAY**
- `file-icons.json:152` · names.tailwind.config.ts = "tailwindcss" · **STAY**
- `file-icons.json:153` · names.postcss.config.js = "postcss" · **STAY**
- `file-icons.json:154` · names.jest.config.js = "jest" · **STAY**
- `file-icons.json:155` · names.jest.config.ts = "jest" · **STAY**
- `file-icons.json:156` · names.babel.config.js = "babel" · **STAY**
- `file-icons.json:157` · names..babelrc = "babel" · **STAY**
- `file-icons.json:158` · names..babelrc.json = "babel" · **STAY**
- `file-icons.json:159` · names.license = "certificate" · **STAY**
- `file-icons.json:160` · names.license.txt = "certificate" · **STAY**
- `file-icons.json:161` · names.license.md = "certificate" · **STAY**
- `file-icons.json:162` · names.copying = "certificate" · **STAY**
- `file-icons.json:163` · names.readme = "readme" · **STAY**
- `file-icons.json:164` · names.readme.md = "readme" · **STAY**
- `file-icons.json:165` · names.readme.txt = "readme" · **STAY**
- `file-icons.json:166` · names.changelog = "changelog" · **STAY**
- `file-icons.json:167` · names.changelog.md = "changelog" · **STAY**
- `file-icons.json:168` · names.contributing = "contributing" · **STAY**
- `file-icons.json:169` · names.contributing.md = "contributing" · **STAY**
- `file-icons.json:170` · names.code_of_conduct.md = "conduct" · **STAY**
- `file-icons.json:171` · names.pyproject.toml = "python-misc" · **STAY**
- `file-icons.json:172` · names.requirements.txt = "python-misc" · **STAY**
- `file-icons.json:173` · names.requirements-dev.txt = "python-misc" · **STAY**
- `file-icons.json:174` · names.setup.py = "python-misc" · **STAY**
- `file-icons.json:175` · names.setup.cfg = "python-misc" · **STAY**
- `file-icons.json:176` · names.pipfile = "python-misc" · **STAY**
- `file-icons.json:177` · names.pipfile.lock = "python-misc" · **STAY**
- `file-icons.json:178` · names.cargo.toml = "rust" · **STAY**
- `file-icons.json:179` · names.cargo.lock = "rust" · **STAY**
- `file-icons.json:180` · names.go.mod = "go-mod" · **STAY**
- `file-icons.json:181` · names.go.sum = "go-mod" · **STAY**
- `file-icons.json:182` · names.gemfile = "ruby" · **STAY**
- `file-icons.json:183` · names.gemfile.lock = "ruby" · **STAY**
- `file-icons.json:184` · names.rakefile = "ruby" · **STAY**
- `file-icons.json:185` · names..env.local = "tune" · **STAY**
- `file-icons.json:186` · names..env.example = "tune" · **STAY**
- `file-icons.json:187` · names..env.development = "tune" · **STAY**
- `file-icons.json:188` · names..env.production = "tune" · **STAY**
- `file-icons.json:189` · names..env.test = "tune" · **STAY**
- `file-icons.json:192` · extensions..ts = "typescript" · **STAY**
- `file-icons.json:193` · extensions..tsx = "react_ts" · **STAY**
- `file-icons.json:194` · extensions..mts = "typescript" · **STAY**
- `file-icons.json:195` · extensions..cts = "typescript" · **STAY**
- `file-icons.json:196` · extensions..js = "javascript" · **STAY**
- `file-icons.json:197` · extensions..jsx = "react" · **STAY**
- `file-icons.json:198` · extensions..mjs = "javascript" · **STAY**
- `file-icons.json:199` · extensions..cjs = "javascript" · **STAY**
- `file-icons.json:200` · extensions..html = "html" · **STAY**
- `file-icons.json:201` · extensions..htm = "html" · **STAY**
- `file-icons.json:202` · extensions..xml = "xml" · **STAY**
- `file-icons.json:203` · extensions..css = "css" · **STAY**
- `file-icons.json:204` · extensions..scss = "sass" · **STAY**
- `file-icons.json:205` · extensions..sass = "sass" · **STAY**
- `file-icons.json:206` · extensions..less = "less" · **STAY**
- `file-icons.json:207` · extensions..styl = "stylus" · **STAY**
- `file-icons.json:208` · extensions..vue = "vue" · **STAY**
- `file-icons.json:209` · extensions..svelte = "svelte" · **STAY**
- `file-icons.json:210` · extensions..json = "json" · **STAY**
- `file-icons.json:211` · extensions..json5 = "json" · **STAY**
- `file-icons.json:212` · extensions..jsonc = "json" · **STAY**
- `file-icons.json:213` · extensions..yaml = "yaml" · **STAY**
- `file-icons.json:214` · extensions..yml = "yaml" · **STAY**
- `file-icons.json:215` · extensions..toml = "settings" · **STAY**
- `file-icons.json:216` · extensions..ini = "settings" · **STAY**
- `file-icons.json:217` · extensions..conf = "settings" · **STAY**
- `file-icons.json:218` · extensions..env = "tune" · **STAY**
- `file-icons.json:219` · extensions..md = "markdown" · **STAY**
- `file-icons.json:220` · extensions..markdown = "markdown" · **STAY**
- `file-icons.json:221` · extensions..mdx = "mdx" · **STAY**
- `file-icons.json:222` · extensions..txt = "document" · **STAY**
- `file-icons.json:223` · extensions..rst = "document" · **STAY**
- `file-icons.json:224` · extensions..pdf = "pdf" · **STAY**
- `file-icons.json:225` · extensions..py = "python" · **STAY**
- `file-icons.json:226` · extensions..pyi = "python" · **STAY**
- `file-icons.json:227` · extensions..pyx = "python" · **STAY**
- `file-icons.json:228` · extensions..rb = "ruby" · **STAY**
- `file-icons.json:229` · extensions..go = "go" · **STAY**
- `file-icons.json:230` · extensions..rs = "rust" · **STAY**
- `file-icons.json:231` · extensions..java = "java" · **STAY**
- `file-icons.json:232` · extensions..kt = "kotlin" · **STAY**
- `file-icons.json:233` · extensions..kts = "kotlin" · **STAY**
- `file-icons.json:234` · extensions..swift = "swift" · **STAY**
- `file-icons.json:235` · extensions..c = "c" · **STAY**
- `file-icons.json:236` · extensions..h = "h" · **STAY**
- `file-icons.json:237` · extensions..cpp = "cpp" · **STAY**
- `file-icons.json:238` · extensions..cc = "cpp" · **STAY**
- `file-icons.json:239` · extensions..hpp = "hpp" · **STAY**
- `file-icons.json:240` · extensions..cs = "csharp" · **STAY**
- `file-icons.json:241` · extensions..fs = "fsharp" · **STAY**
- `file-icons.json:242` · extensions..php = "php" · **STAY**
- `file-icons.json:243` · extensions..lua = "lua" · **STAY**
- `file-icons.json:244` · extensions..r = "r" · **STAY**
- `file-icons.json:245` · extensions..pl = "perl" · **STAY**
- `file-icons.json:246` · extensions..scala = "scala" · **STAY**
- `file-icons.json:247` · extensions..dart = "dart" · **STAY**
- `file-icons.json:248` · extensions..ex = "elixir" · **STAY**
- `file-icons.json:249` · extensions..exs = "elixir" · **STAY**
- `file-icons.json:250` · extensions..erl = "erlang" · **STAY**
- `file-icons.json:251` · extensions..clj = "clojure" · **STAY**
- `file-icons.json:252` · extensions..hs = "haskell" · **STAY**
- `file-icons.json:253` · extensions..zig = "zig" · **STAY**
- `file-icons.json:254` · extensions..nim = "nim" · **STAY**
- `file-icons.json:255` · extensions..sh = "console" · **STAY**
- `file-icons.json:256` · extensions..bash = "console" · **STAY**
- `file-icons.json:257` · extensions..zsh = "console" · **STAY**
- `file-icons.json:258` · extensions..fish = "console" · **STAY**
- `file-icons.json:259` · extensions..ps1 = "powershell" · **STAY**
- `file-icons.json:260` · extensions..bat = "console" · **STAY**
- `file-icons.json:261` · extensions..cmd = "console" · **STAY**
- `file-icons.json:262` · extensions..makefile = "makefile" · **STAY**
- `file-icons.json:263` · extensions..mk = "makefile" · **STAY**
- `file-icons.json:264` · extensions..sql = "database" · **STAY**
- `file-icons.json:265` · extensions..graphql = "graphql" · **STAY**
- `file-icons.json:266` · extensions..gql = "graphql" · **STAY**
- `file-icons.json:267` · extensions..svg = "svg" · **STAY**
- `file-icons.json:268` · extensions..png = "image" · **STAY**
- `file-icons.json:269` · extensions..jpg = "image" · **STAY**
- `file-icons.json:270` · extensions..jpeg = "image" · **STAY**
- `file-icons.json:271` · extensions..gif = "image" · **STAY**
- `file-icons.json:272` · extensions..webp = "image" · **STAY**
- `file-icons.json:273` · extensions..bmp = "image" · **STAY**
- `file-icons.json:274` · extensions..ico = "image" · **STAY**
- `file-icons.json:275` · extensions..avif = "image" · **STAY**
- `file-icons.json:276` · extensions..tiff = "image" · **STAY**
- `file-icons.json:277` · extensions..psd = "image" · **STAY**
- `file-icons.json:278` · extensions..mp4 = "video" · **STAY**
- `file-icons.json:279` · extensions..webm = "video" · **STAY**
- `file-icons.json:280` · extensions..mov = "video" · **STAY**
- `file-icons.json:281` · extensions..m4v = "video" · **STAY**
- `file-icons.json:282` · extensions..ogv = "video" · **STAY**
- `file-icons.json:283` · extensions..mkv = "video" · **STAY**
- `file-icons.json:284` · extensions..mp3 = "audio" · **STAY**
- `file-icons.json:285` · extensions..wav = "audio" · **STAY**
- `file-icons.json:286` · extensions..flac = "audio" · **STAY**
- `file-icons.json:287` · extensions..aac = "audio" · **STAY**
- `file-icons.json:288` · extensions..m4a = "audio" · **STAY**
- `file-icons.json:289` · extensions..ogg = "audio" · **STAY**
- `file-icons.json:290` · extensions..ttf = "font" · **STAY**
- `file-icons.json:291` · extensions..otf = "font" · **STAY**
- `file-icons.json:292` · extensions..woff = "font" · **STAY**
- `file-icons.json:293` · extensions..woff2 = "font" · **STAY**
- `file-icons.json:294` · extensions..eot = "font" · **STAY**
- `file-icons.json:295` · extensions..zip = "zip" · **STAY**
- `file-icons.json:296` · extensions..tar = "zip" · **STAY**
- `file-icons.json:297` · extensions..gz = "zip" · **STAY**
- `file-icons.json:298` · extensions..tgz = "zip" · **STAY**
- `file-icons.json:299` · extensions..7z = "zip" · **STAY**
- `file-icons.json:300` · extensions..rar = "zip" · **STAY**
- `file-icons.json:301` · extensions..bz2 = "zip" · **STAY**
- `file-icons.json:302` · extensions..db = "database" · **STAY**
- `file-icons.json:303` · extensions..sqlite = "database" · **STAY**
- `file-icons.json:304` · extensions..sqlite3 = "database" · **STAY**
- `file-icons.json:305` · extensions..wasm = "assembly" · **STAY**
- `file-icons.json:306` · extensions..so = "lib" · **STAY**
- `file-icons.json:307` · extensions..dylib = "lib" · **STAY**
- `file-icons.json:308` · extensions..a = "lib" · **STAY**
- `file-icons.json:309` · extensions..dll = "exe" · **STAY**
- `file-icons.json:310` · extensions..exe = "exe" · **STAY**
- `file-icons.json:311` · extensions..jar = "jar" · **STAY**
- `file-icons.json:312` · extensions..node = "nodejs" · **STAY**
- `file-icons.json:313` · extensions..lock = "lock" · **STAY**
- `file-icons.json:314` · extensions..log = "log" · **STAY**
- `file-icons.json:315` · extensions..diff = "diff" · **STAY**
- `file-icons.json:316` · extensions..patch = "diff" · **STAY**
- `file-icons.json:318` · file = "document" · **STAY**
- `file-icons.json:319` · data = "hex" · **STAY**
- `file-icons.json:320` · folder = "folder" · **STAY**
- `file-icons.json:321` · repo = "codecity-gem" · **STAY**

# 22. Wild plants: every number

Files are in `mod/src/main/resources/data/codecity/worldgen/`. `feature` says which plants and how often each, `placed_feature` says how many and where. For a placed plant: `count` is how many per 16 by 16 blocks, `drift` how big its patches are, `share` how much of the land has them, `edge` how far from built things, `from` and `to` between which styles (0 oldest, 1 newest), `pond` how far from water. The wild land settings only make a whole group more or less; the mix inside is fixed here.

feature/blue_flowers.json

- `blue_flowers.json:2` · type = "minecraft:simple_block" · **STAY**
- `blue_flowers.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `blue_flowers.json:7` · to_place.entries.0.data = "minecraft:allium" · **SETTING**
- `blue_flowers.json:8` · to_place.entries.0.weight = 4 · **SETTING**
- `blue_flowers.json:11` · to_place.entries.1.data = "minecraft:blue_orchid" · **SETTING**
- `blue_flowers.json:12` · to_place.entries.1.weight = 4 · **SETTING**
- `blue_flowers.json:15` · to_place.entries.2.data = "minecraft:cornflower" · **SETTING**
- `blue_flowers.json:16` · to_place.entries.2.weight = 3 · **SETTING**
- `blue_flowers.json:19` · to_place.entries.3.data = "minecraft:azure_bluet" · **SETTING**
- `blue_flowers.json:20` · to_place.entries.3.weight = 2 · **SETTING**

feature/crystals.json

- `crystals.json:2` · type = "minecraft:simple_block" · **STAY**
- `crystals.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `crystals.json:8` · to_place.entries.0.data.id = "minecraft:small_amethyst_bud" · **SETTING**
- `crystals.json:10` · to_place.entries.0.data.properties.facing = "up" · **SETTING**
- `crystals.json:11` · to_place.entries.0.data.properties.waterlogged = "false" · **SETTING**
- `crystals.json:14` · to_place.entries.0.weight = 3 · **SETTING**
- `crystals.json:18` · to_place.entries.1.data.id = "minecraft:medium_amethyst_bud" · **SETTING**
- `crystals.json:20` · to_place.entries.1.data.properties.facing = "up" · **SETTING**
- `crystals.json:21` · to_place.entries.1.data.properties.waterlogged = "false" · **SETTING**
- `crystals.json:24` · to_place.entries.1.weight = 1 · **SETTING**

feature/eyeblossoms.json

- `eyeblossoms.json:2` · type = "minecraft:simple_block" · **STAY**
- `eyeblossoms.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `eyeblossoms.json:7` · to_place.entries.0.data = "minecraft:open_eyeblossom" · **SETTING**
- `eyeblossoms.json:8` · to_place.entries.0.weight = 1 · **SETTING**

feature/fallen_logs.json

- `fallen_logs.json:2` · type = "minecraft:fallen_tree" · **STAY**
- `fallen_logs.json:5` · log_decorators.0.type = "minecraft:attached_to_logs" · **STAY**
- `fallen_logs.json:7` · log_decorators.0.block_provider.type = "minecraft:weighted" · **STAY**
- `fallen_logs.json:10` · log_decorators.0.block_provider.entries.0.data = "minecraft:brown_mushroom" · **SETTING**
- `fallen_logs.json:11` · log_decorators.0.block_provider.entries.0.weight = 2 · **SETTING**
- `fallen_logs.json:14` · log_decorators.0.block_provider.entries.1.data = "minecraft:red_mushroom" · **SETTING**
- `fallen_logs.json:15` · log_decorators.0.block_provider.entries.1.weight = 1 · **SETTING**
- `fallen_logs.json:18` · log_decorators.0.block_provider.entries.2.data = "minecraft:moss_carpet" · **SETTING**
- `fallen_logs.json:19` · log_decorators.0.block_provider.entries.2.weight = 4 · **SETTING**
- `fallen_logs.json:23` · log_decorators.0.directions = ["up"] · **SETTING**
- `fallen_logs.json:24` · log_decorators.0.probability = 0.4 · **SETTING**
- `fallen_logs.json:27` · log_decorators.1.type = "minecraft:shelf_mushroom" · **STAY**
- `fallen_logs.json:28` · log_decorators.1.probability = 0.8 · **SETTING**
- `fallen_logs.json:32` · log_length.type = "minecraft:uniform" · **STAY**
- `fallen_logs.json:33` · log_length.min_inclusive = 3 · **SETTING**
- `fallen_logs.json:34` · log_length.max_inclusive = 5 · **SETTING**
- `fallen_logs.json:36` · stump_decorators = [] · **SETTING**
- `fallen_logs.json:38` · trunk_provider.id = "minecraft:spruce_log" · **SETTING**
- `fallen_logs.json:40` · trunk_provider.properties.axis = "y" · **SETTING**

feature/fireflies.json

- `fireflies.json:2` · type = "minecraft:simple_block" · **STAY**
- `fireflies.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `fireflies.json:7` · to_place.entries.0.data = "minecraft:firefly_bush" · **SETTING**
- `fireflies.json:8` · to_place.entries.0.weight = 1 · **SETTING**

feature/glowing_ground.json

- `glowing_ground.json:2` · type = "minecraft:simple_block" · **STAY**
- `glowing_ground.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `glowing_ground.json:8` · to_place.entries.0.data.id = "minecraft:glow_lichen" · **SETTING**
- `glowing_ground.json:10` · to_place.entries.0.data.properties.down = "true" · **SETTING**
- `glowing_ground.json:13` · to_place.entries.0.weight = 1 · **SETTING**

feature/hill_crystals.json

- `hill_crystals.json:2` · type = "minecraft:simple_block" · **STAY**
- `hill_crystals.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `hill_crystals.json:8` · to_place.entries.0.data.id = "minecraft:medium_amethyst_bud" · **SETTING**
- `hill_crystals.json:10` · to_place.entries.0.data.properties.facing = "up" · **SETTING**
- `hill_crystals.json:11` · to_place.entries.0.data.properties.waterlogged = "false" · **SETTING**
- `hill_crystals.json:14` · to_place.entries.0.weight = 2 · **SETTING**
- `hill_crystals.json:18` · to_place.entries.1.data.id = "minecraft:large_amethyst_bud" · **SETTING**
- `hill_crystals.json:20` · to_place.entries.1.data.properties.facing = "up" · **SETTING**
- `hill_crystals.json:21` · to_place.entries.1.data.properties.waterlogged = "false" · **SETTING**
- `hill_crystals.json:24` · to_place.entries.1.weight = 3 · **SETTING**
- `hill_crystals.json:28` · to_place.entries.2.data.id = "minecraft:amethyst_cluster" · **SETTING**
- `hill_crystals.json:30` · to_place.entries.2.data.properties.facing = "up" · **SETTING**
- `hill_crystals.json:31` · to_place.entries.2.data.properties.waterlogged = "false" · **SETTING**
- `hill_crystals.json:34` · to_place.entries.2.weight = 3 · **SETTING**

feature/lily_pads.json

- `lily_pads.json:2` · type = "minecraft:simple_block" · **STAY**
- `lily_pads.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `lily_pads.json:7` · to_place.entries.0.data = "minecraft:lily_pad" · **SETTING**
- `lily_pads.json:8` · to_place.entries.0.weight = 1 · **SETTING**

feature/marsh_plants.json

- `marsh_plants.json:2` · type = "minecraft:simple_block" · **STAY**
- `marsh_plants.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `marsh_plants.json:7` · to_place.entries.0.data = "minecraft:blue_orchid" · **SETTING**
- `marsh_plants.json:8` · to_place.entries.0.weight = 3 · **SETTING**
- `marsh_plants.json:11` · to_place.entries.1.data = "minecraft:firefly_bush" · **SETTING**
- `marsh_plants.json:12` · to_place.entries.1.weight = 1 · **SETTING**

feature/moss_glade_plants.json

- `moss_glade_plants.json:2` · type = "minecraft:simple_block" · **STAY**
- `moss_glade_plants.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `moss_glade_plants.json:7` · to_place.entries.0.data = "minecraft:moss_carpet" · **SETTING**
- `moss_glade_plants.json:8` · to_place.entries.0.weight = 10 · **SETTING**
- `moss_glade_plants.json:11` · to_place.entries.1.data = "minecraft:fern" · **SETTING**
- `moss_glade_plants.json:12` · to_place.entries.1.weight = 8 · **SETTING**
- `moss_glade_plants.json:15` · to_place.entries.2.data = "minecraft:short_grass" · **SETTING**
- `moss_glade_plants.json:16` · to_place.entries.2.weight = 8 · **SETTING**
- `moss_glade_plants.json:19` · to_place.entries.3.data = "minecraft:azalea" · **SETTING**
- `moss_glade_plants.json:20` · to_place.entries.3.weight = 3 · **SETTING**
- `moss_glade_plants.json:23` · to_place.entries.4.data = "minecraft:flowering_azalea" · **SETTING**
- `moss_glade_plants.json:24` · to_place.entries.4.weight = 4 · **SETTING**
- `moss_glade_plants.json:27` · to_place.entries.5.data = "minecraft:bush" · **SETTING**
- `moss_glade_plants.json:28` · to_place.entries.5.weight = 3 · **SETTING**

feature/mushroom_patch.json

- `mushroom_patch.json:2` · type = "minecraft:simple_block" · **STAY**
- `mushroom_patch.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `mushroom_patch.json:7` · to_place.entries.0.data = "minecraft:brown_mushroom" · **SETTING**
- `mushroom_patch.json:8` · to_place.entries.0.weight = 3 · **SETTING**
- `mushroom_patch.json:11` · to_place.entries.1.data = "minecraft:red_mushroom" · **SETTING**
- `mushroom_patch.json:12` · to_place.entries.1.weight = 3 · **SETTING**

feature/petals.json

- `petals.json:2` · type = "minecraft:simple_block" · **STAY**
- `petals.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `petals.json:8` · to_place.entries.0.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:10` · to_place.entries.0.data.properties.facing = "north" · **SETTING**
- `petals.json:11` · to_place.entries.0.data.properties.flower_amount = "2" · **SETTING**
- `petals.json:14` · to_place.entries.0.weight = 1 · **SETTING**
- `petals.json:18` · to_place.entries.1.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:20` · to_place.entries.1.data.properties.facing = "north" · **SETTING**
- `petals.json:21` · to_place.entries.1.data.properties.flower_amount = "3" · **SETTING**
- `petals.json:24` · to_place.entries.1.weight = 1 · **SETTING**
- `petals.json:28` · to_place.entries.2.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:30` · to_place.entries.2.data.properties.facing = "north" · **SETTING**
- `petals.json:31` · to_place.entries.2.data.properties.flower_amount = "4" · **SETTING**
- `petals.json:34` · to_place.entries.2.weight = 1 · **SETTING**
- `petals.json:38` · to_place.entries.3.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:40` · to_place.entries.3.data.properties.facing = "east" · **SETTING**
- `petals.json:41` · to_place.entries.3.data.properties.flower_amount = "2" · **SETTING**
- `petals.json:44` · to_place.entries.3.weight = 1 · **SETTING**
- `petals.json:48` · to_place.entries.4.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:50` · to_place.entries.4.data.properties.facing = "east" · **SETTING**
- `petals.json:51` · to_place.entries.4.data.properties.flower_amount = "3" · **SETTING**
- `petals.json:54` · to_place.entries.4.weight = 1 · **SETTING**
- `petals.json:58` · to_place.entries.5.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:60` · to_place.entries.5.data.properties.facing = "east" · **SETTING**
- `petals.json:61` · to_place.entries.5.data.properties.flower_amount = "4" · **SETTING**
- `petals.json:64` · to_place.entries.5.weight = 1 · **SETTING**
- `petals.json:68` · to_place.entries.6.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:70` · to_place.entries.6.data.properties.facing = "south" · **SETTING**
- `petals.json:71` · to_place.entries.6.data.properties.flower_amount = "2" · **SETTING**
- `petals.json:74` · to_place.entries.6.weight = 1 · **SETTING**
- `petals.json:78` · to_place.entries.7.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:80` · to_place.entries.7.data.properties.facing = "south" · **SETTING**
- `petals.json:81` · to_place.entries.7.data.properties.flower_amount = "3" · **SETTING**
- `petals.json:84` · to_place.entries.7.weight = 1 · **SETTING**
- `petals.json:88` · to_place.entries.8.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:90` · to_place.entries.8.data.properties.facing = "south" · **SETTING**
- `petals.json:91` · to_place.entries.8.data.properties.flower_amount = "4" · **SETTING**
- `petals.json:94` · to_place.entries.8.weight = 1 · **SETTING**
- `petals.json:98` · to_place.entries.9.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:100` · to_place.entries.9.data.properties.facing = "west" · **SETTING**
- `petals.json:101` · to_place.entries.9.data.properties.flower_amount = "2" · **SETTING**
- `petals.json:104` · to_place.entries.9.weight = 1 · **SETTING**
- `petals.json:108` · to_place.entries.10.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:110` · to_place.entries.10.data.properties.facing = "west" · **SETTING**
- `petals.json:111` · to_place.entries.10.data.properties.flower_amount = "3" · **SETTING**
- `petals.json:114` · to_place.entries.10.weight = 1 · **SETTING**
- `petals.json:118` · to_place.entries.11.data.id = "minecraft:pink_petals" · **SETTING**
- `petals.json:120` · to_place.entries.11.data.properties.facing = "west" · **SETTING**
- `petals.json:121` · to_place.entries.11.data.properties.flower_amount = "4" · **SETTING**
- `petals.json:124` · to_place.entries.11.weight = 1 · **SETTING**

feature/pond_dripleaves.json

- `pond_dripleaves.json:2` · type = "minecraft:simple_random_selector" · **STAY**
- `pond_dripleaves.json:6` · features.0.feature.type = "minecraft:block_column" · **STAY**
- `pond_dripleaves.json:8` · features.0.feature.allowed_placement.type = "minecraft:any_of" · **STAY**
- `pond_dripleaves.json:11` · features.0.feature.allowed_placement.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_dripleaves.json:12` · features.0.feature.allowed_placement.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_dripleaves.json:15` · features.0.feature.allowed_placement.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `pond_dripleaves.json:16` · features.0.feature.allowed_placement.predicates.1.blocks = "minecraft:water" · **STAY**
- `pond_dripleaves.json:20` · features.0.feature.direction = "up" · **SETTING**
- `pond_dripleaves.json:21` · features.0.feature.prioritize_tip = false · **SETTING**
- `pond_dripleaves.json:24` · features.0.feature.layers.0.height = 1 · **SETTING**
- `pond_dripleaves.json:26` · features.0.feature.layers.0.provider.id = "minecraft:big_dripleaf_stem" · **SETTING**
- `pond_dripleaves.json:28` · features.0.feature.layers.0.provider.properties.facing = "east" · **SETTING**
- `pond_dripleaves.json:29` · features.0.feature.layers.0.provider.properties.waterlogged = "true" · **SETTING**
- `pond_dripleaves.json:34` · features.0.feature.layers.1.height = 1 · **SETTING**
- `pond_dripleaves.json:36` · features.0.feature.layers.1.provider.id = "minecraft:big_dripleaf" · **SETTING**
- `pond_dripleaves.json:38` · features.0.feature.layers.1.provider.properties.facing = "east" · **SETTING**
- `pond_dripleaves.json:39` · features.0.feature.layers.1.provider.properties.tilt = "none" · **SETTING**
- `pond_dripleaves.json:40` · features.0.feature.layers.1.provider.properties.waterlogged = "false" · **SETTING**
- `pond_dripleaves.json:46` · features.0.placement = [] · **SETTING**
- `pond_dripleaves.json:50` · features.1.feature.type = "minecraft:block_column" · **STAY**
- `pond_dripleaves.json:52` · features.1.feature.allowed_placement.type = "minecraft:any_of" · **STAY**
- `pond_dripleaves.json:55` · features.1.feature.allowed_placement.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_dripleaves.json:56` · features.1.feature.allowed_placement.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_dripleaves.json:59` · features.1.feature.allowed_placement.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `pond_dripleaves.json:60` · features.1.feature.allowed_placement.predicates.1.blocks = "minecraft:water" · **STAY**
- `pond_dripleaves.json:64` · features.1.feature.direction = "up" · **SETTING**
- `pond_dripleaves.json:65` · features.1.feature.prioritize_tip = false · **SETTING**
- `pond_dripleaves.json:68` · features.1.feature.layers.0.height = 1 · **SETTING**
- `pond_dripleaves.json:70` · features.1.feature.layers.0.provider.id = "minecraft:big_dripleaf_stem" · **SETTING**
- `pond_dripleaves.json:72` · features.1.feature.layers.0.provider.properties.facing = "west" · **SETTING**
- `pond_dripleaves.json:73` · features.1.feature.layers.0.provider.properties.waterlogged = "true" · **SETTING**
- `pond_dripleaves.json:78` · features.1.feature.layers.1.height = 1 · **SETTING**
- `pond_dripleaves.json:80` · features.1.feature.layers.1.provider.id = "minecraft:big_dripleaf" · **SETTING**
- `pond_dripleaves.json:82` · features.1.feature.layers.1.provider.properties.facing = "west" · **SETTING**
- `pond_dripleaves.json:83` · features.1.feature.layers.1.provider.properties.tilt = "none" · **SETTING**
- `pond_dripleaves.json:84` · features.1.feature.layers.1.provider.properties.waterlogged = "false" · **SETTING**
- `pond_dripleaves.json:90` · features.1.placement = [] · **SETTING**
- `pond_dripleaves.json:94` · features.2.feature.type = "minecraft:block_column" · **STAY**
- `pond_dripleaves.json:96` · features.2.feature.allowed_placement.type = "minecraft:any_of" · **STAY**
- `pond_dripleaves.json:99` · features.2.feature.allowed_placement.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_dripleaves.json:100` · features.2.feature.allowed_placement.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_dripleaves.json:103` · features.2.feature.allowed_placement.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `pond_dripleaves.json:104` · features.2.feature.allowed_placement.predicates.1.blocks = "minecraft:water" · **STAY**
- `pond_dripleaves.json:108` · features.2.feature.direction = "up" · **SETTING**
- `pond_dripleaves.json:109` · features.2.feature.prioritize_tip = false · **SETTING**
- `pond_dripleaves.json:112` · features.2.feature.layers.0.height = 1 · **SETTING**
- `pond_dripleaves.json:114` · features.2.feature.layers.0.provider.id = "minecraft:big_dripleaf_stem" · **SETTING**
- `pond_dripleaves.json:116` · features.2.feature.layers.0.provider.properties.facing = "north" · **SETTING**
- `pond_dripleaves.json:117` · features.2.feature.layers.0.provider.properties.waterlogged = "true" · **SETTING**
- `pond_dripleaves.json:122` · features.2.feature.layers.1.height = 1 · **SETTING**
- `pond_dripleaves.json:124` · features.2.feature.layers.1.provider.id = "minecraft:big_dripleaf" · **SETTING**
- `pond_dripleaves.json:126` · features.2.feature.layers.1.provider.properties.facing = "north" · **SETTING**
- `pond_dripleaves.json:127` · features.2.feature.layers.1.provider.properties.tilt = "none" · **SETTING**
- `pond_dripleaves.json:128` · features.2.feature.layers.1.provider.properties.waterlogged = "false" · **SETTING**
- `pond_dripleaves.json:134` · features.2.placement = [] · **SETTING**
- `pond_dripleaves.json:138` · features.3.feature.type = "minecraft:block_column" · **STAY**
- `pond_dripleaves.json:140` · features.3.feature.allowed_placement.type = "minecraft:any_of" · **STAY**
- `pond_dripleaves.json:143` · features.3.feature.allowed_placement.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_dripleaves.json:144` · features.3.feature.allowed_placement.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_dripleaves.json:147` · features.3.feature.allowed_placement.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `pond_dripleaves.json:148` · features.3.feature.allowed_placement.predicates.1.blocks = "minecraft:water" · **STAY**
- `pond_dripleaves.json:152` · features.3.feature.direction = "up" · **SETTING**
- `pond_dripleaves.json:153` · features.3.feature.prioritize_tip = false · **SETTING**
- `pond_dripleaves.json:156` · features.3.feature.layers.0.height = 1 · **SETTING**
- `pond_dripleaves.json:158` · features.3.feature.layers.0.provider.id = "minecraft:big_dripleaf_stem" · **SETTING**
- `pond_dripleaves.json:160` · features.3.feature.layers.0.provider.properties.facing = "south" · **SETTING**
- `pond_dripleaves.json:161` · features.3.feature.layers.0.provider.properties.waterlogged = "true" · **SETTING**
- `pond_dripleaves.json:166` · features.3.feature.layers.1.height = 1 · **SETTING**
- `pond_dripleaves.json:168` · features.3.feature.layers.1.provider.id = "minecraft:big_dripleaf" · **SETTING**
- `pond_dripleaves.json:170` · features.3.feature.layers.1.provider.properties.facing = "south" · **SETTING**
- `pond_dripleaves.json:171` · features.3.feature.layers.1.provider.properties.tilt = "none" · **SETTING**
- `pond_dripleaves.json:172` · features.3.feature.layers.1.provider.properties.waterlogged = "false" · **SETTING**
- `pond_dripleaves.json:178` · features.3.placement = [] · **SETTING**

feature/pond_reeds.json

- `pond_reeds.json:2` · type = "minecraft:block_column" · **STAY**
- `pond_reeds.json:4` · allowed_placement.type = "minecraft:matching_block_tag" · **STAY**
- `pond_reeds.json:5` · allowed_placement.tag = "minecraft:air" · **SETTING**
- `pond_reeds.json:7` · direction = "up" · **SETTING**
- `pond_reeds.json:11` · layers.0.height.type = "minecraft:biased_to_bottom" · **STAY**
- `pond_reeds.json:12` · layers.0.height.min_inclusive = 1 · **SETTING**
- `pond_reeds.json:13` · layers.0.height.max_inclusive = 4 · **SETTING**
- `pond_reeds.json:16` · layers.0.provider.id = "minecraft:sugar_cane" · **SETTING**
- `pond_reeds.json:18` · layers.0.provider.properties.age = "0" · **SETTING**
- `pond_reeds.json:23` · prioritize_tip = false · **SETTING**

feature/pond_shore_plants.json

- `pond_shore_plants.json:2` · type = "minecraft:simple_block" · **STAY**
- `pond_shore_plants.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `pond_shore_plants.json:7` · to_place.entries.0.data = "minecraft:short_grass" · **SETTING**
- `pond_shore_plants.json:8` · to_place.entries.0.weight = 3 · **SETTING**
- `pond_shore_plants.json:11` · to_place.entries.1.data = "minecraft:fern" · **SETTING**
- `pond_shore_plants.json:12` · to_place.entries.1.weight = 4 · **SETTING**
- `pond_shore_plants.json:15` · to_place.entries.2.data = "minecraft:tall_grass" · **SETTING**
- `pond_shore_plants.json:16` · to_place.entries.2.weight = 3 · **SETTING**
- `pond_shore_plants.json:19` · to_place.entries.3.data = "minecraft:large_fern" · **SETTING**
- `pond_shore_plants.json:20` · to_place.entries.3.weight = 3 · **SETTING**
- `pond_shore_plants.json:23` · to_place.entries.4.data = "minecraft:bush" · **SETTING**
- `pond_shore_plants.json:24` · to_place.entries.4.weight = 2 · **SETTING**
- `pond_shore_plants.json:27` · to_place.entries.5.data = "minecraft:firefly_bush" · **SETTING**
- `pond_shore_plants.json:28` · to_place.entries.5.weight = 2 · **SETTING**

feature/sea_pickles.json

- `sea_pickles.json:2` · type = "minecraft:simple_block" · **STAY**
- `sea_pickles.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `sea_pickles.json:8` · to_place.entries.0.data.id = "minecraft:sea_pickle" · **SETTING**
- `sea_pickles.json:10` · to_place.entries.0.data.properties.pickles = "1" · **SETTING**
- `sea_pickles.json:11` · to_place.entries.0.data.properties.waterlogged = "true" · **SETTING**
- `sea_pickles.json:14` · to_place.entries.0.weight = 4 · **SETTING**
- `sea_pickles.json:18` · to_place.entries.1.data.id = "minecraft:sea_pickle" · **SETTING**
- `sea_pickles.json:20` · to_place.entries.1.data.properties.pickles = "2" · **SETTING**
- `sea_pickles.json:21` · to_place.entries.1.data.properties.waterlogged = "true" · **SETTING**
- `sea_pickles.json:24` · to_place.entries.1.weight = 3 · **SETTING**
- `sea_pickles.json:28` · to_place.entries.2.data.id = "minecraft:sea_pickle" · **SETTING**
- `sea_pickles.json:30` · to_place.entries.2.data.properties.pickles = "3" · **SETTING**
- `sea_pickles.json:31` · to_place.entries.2.data.properties.waterlogged = "true" · **SETTING**
- `sea_pickles.json:34` · to_place.entries.2.weight = 2 · **SETTING**

feature/seagrass.json

- `seagrass.json:2` · type = "minecraft:simple_block" · **STAY**
- `seagrass.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `seagrass.json:7` · to_place.entries.0.data = "minecraft:seagrass" · **SETTING**
- `seagrass.json:8` · to_place.entries.0.weight = 1 · **SETTING**

feature/shore_boulders.json

- `shore_boulders.json:2` · type = "minecraft:block_blob" · **STAY**
- `shore_boulders.json:4` · can_place_on.type = "minecraft:matching_blocks" · **STAY**
- `shore_boulders.json:5` · can_place_on.blocks = ["minecraft:mud", "minecraft:moss_block"] · **SETTING**
- `shore_boulders.json:7` · state = "minecraft:mossy_cobblestone" · **SETTING**

feature/slope_boulders.json

- `slope_boulders.json:2` · type = "minecraft:block_blob" · **STAY**
- `slope_boulders.json:4` · can_place_on.type = "minecraft:matching_blocks" · **STAY**
- `slope_boulders.json:5` · can_place_on.blocks = ["minecraft:grass_block", "minecraft:mycelium"] · **SETTING**
- `slope_boulders.json:7` · state = "minecraft:mossy_cobblestone" · **SETTING**

feature/teal_glade_plants.json

- `teal_glade_plants.json:2` · type = "minecraft:simple_block" · **STAY**
- `teal_glade_plants.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `teal_glade_plants.json:7` · to_place.entries.0.data = "minecraft:nether_sprouts" · **SETTING**
- `teal_glade_plants.json:8` · to_place.entries.0.weight = 8 · **SETTING**
- `teal_glade_plants.json:11` · to_place.entries.1.data = "minecraft:warped_roots" · **SETTING**
- `teal_glade_plants.json:12` · to_place.entries.1.weight = 6 · **SETTING**
- `teal_glade_plants.json:15` · to_place.entries.2.data = "minecraft:warped_fungus" · **SETTING**
- `teal_glade_plants.json:16` · to_place.entries.2.weight = 1 · **SETTING**

feature/torchflowers.json

- `torchflowers.json:2` · type = "minecraft:simple_block" · **STAY**
- `torchflowers.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `torchflowers.json:7` · to_place.entries.0.data = "minecraft:torchflower" · **SETTING**
- `torchflowers.json:8` · to_place.entries.0.weight = 1 · **SETTING**

feature/violet_glade_plants.json

- `violet_glade_plants.json:2` · type = "minecraft:simple_block" · **STAY**
- `violet_glade_plants.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `violet_glade_plants.json:7` · to_place.entries.0.data = "minecraft:open_eyeblossom" · **SETTING**
- `violet_glade_plants.json:8` · to_place.entries.0.weight = 4 · **SETTING**
- `violet_glade_plants.json:11` · to_place.entries.1.data = "minecraft:allium" · **SETTING**
- `violet_glade_plants.json:12` · to_place.entries.1.weight = 3 · **SETTING**
- `violet_glade_plants.json:15` · to_place.entries.2.data = "minecraft:short_grass" · **SETTING**
- `violet_glade_plants.json:16` · to_place.entries.2.weight = 9 · **SETTING**
- `violet_glade_plants.json:19` · to_place.entries.3.data = "minecraft:brown_mushroom" · **SETTING**
- `violet_glade_plants.json:20` · to_place.entries.3.weight = 1 · **SETTING**

feature/wild_grass.json

- `wild_grass.json:2` · type = "minecraft:simple_block" · **STAY**
- `wild_grass.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `wild_grass.json:7` · to_place.entries.0.data = "minecraft:short_grass" · **SETTING**
- `wild_grass.json:8` · to_place.entries.0.weight = 14 · **SETTING**
- `wild_grass.json:11` · to_place.entries.1.data = "minecraft:fern" · **SETTING**
- `wild_grass.json:12` · to_place.entries.1.weight = 3 · **SETTING**
- `wild_grass.json:15` · to_place.entries.2.data = "minecraft:bush" · **SETTING**
- `wild_grass.json:16` · to_place.entries.2.weight = 1 · **SETTING**

feature/wildflowers.json

- `wildflowers.json:2` · type = "minecraft:simple_block" · **STAY**
- `wildflowers.json:4` · to_place.type = "minecraft:weighted" · **STAY**
- `wildflowers.json:8` · to_place.entries.0.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:10` · to_place.entries.0.data.properties.facing = "north" · **SETTING**
- `wildflowers.json:11` · to_place.entries.0.data.properties.flower_amount = "2" · **SETTING**
- `wildflowers.json:14` · to_place.entries.0.weight = 1 · **SETTING**
- `wildflowers.json:18` · to_place.entries.1.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:20` · to_place.entries.1.data.properties.facing = "north" · **SETTING**
- `wildflowers.json:21` · to_place.entries.1.data.properties.flower_amount = "3" · **SETTING**
- `wildflowers.json:24` · to_place.entries.1.weight = 1 · **SETTING**
- `wildflowers.json:28` · to_place.entries.2.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:30` · to_place.entries.2.data.properties.facing = "north" · **SETTING**
- `wildflowers.json:31` · to_place.entries.2.data.properties.flower_amount = "4" · **SETTING**
- `wildflowers.json:34` · to_place.entries.2.weight = 1 · **SETTING**
- `wildflowers.json:38` · to_place.entries.3.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:40` · to_place.entries.3.data.properties.facing = "east" · **SETTING**
- `wildflowers.json:41` · to_place.entries.3.data.properties.flower_amount = "2" · **SETTING**
- `wildflowers.json:44` · to_place.entries.3.weight = 1 · **SETTING**
- `wildflowers.json:48` · to_place.entries.4.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:50` · to_place.entries.4.data.properties.facing = "east" · **SETTING**
- `wildflowers.json:51` · to_place.entries.4.data.properties.flower_amount = "3" · **SETTING**
- `wildflowers.json:54` · to_place.entries.4.weight = 1 · **SETTING**
- `wildflowers.json:58` · to_place.entries.5.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:60` · to_place.entries.5.data.properties.facing = "east" · **SETTING**
- `wildflowers.json:61` · to_place.entries.5.data.properties.flower_amount = "4" · **SETTING**
- `wildflowers.json:64` · to_place.entries.5.weight = 1 · **SETTING**
- `wildflowers.json:68` · to_place.entries.6.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:70` · to_place.entries.6.data.properties.facing = "south" · **SETTING**
- `wildflowers.json:71` · to_place.entries.6.data.properties.flower_amount = "2" · **SETTING**
- `wildflowers.json:74` · to_place.entries.6.weight = 1 · **SETTING**
- `wildflowers.json:78` · to_place.entries.7.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:80` · to_place.entries.7.data.properties.facing = "south" · **SETTING**
- `wildflowers.json:81` · to_place.entries.7.data.properties.flower_amount = "3" · **SETTING**
- `wildflowers.json:84` · to_place.entries.7.weight = 1 · **SETTING**
- `wildflowers.json:88` · to_place.entries.8.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:90` · to_place.entries.8.data.properties.facing = "south" · **SETTING**
- `wildflowers.json:91` · to_place.entries.8.data.properties.flower_amount = "4" · **SETTING**
- `wildflowers.json:94` · to_place.entries.8.weight = 1 · **SETTING**
- `wildflowers.json:98` · to_place.entries.9.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:100` · to_place.entries.9.data.properties.facing = "west" · **SETTING**
- `wildflowers.json:101` · to_place.entries.9.data.properties.flower_amount = "2" · **SETTING**
- `wildflowers.json:104` · to_place.entries.9.weight = 1 · **SETTING**
- `wildflowers.json:108` · to_place.entries.10.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:110` · to_place.entries.10.data.properties.facing = "west" · **SETTING**
- `wildflowers.json:111` · to_place.entries.10.data.properties.flower_amount = "3" · **SETTING**
- `wildflowers.json:114` · to_place.entries.10.weight = 1 · **SETTING**
- `wildflowers.json:118` · to_place.entries.11.data.id = "minecraft:wildflowers" · **SETTING**
- `wildflowers.json:120` · to_place.entries.11.data.properties.facing = "west" · **SETTING**
- `wildflowers.json:121` · to_place.entries.11.data.properties.flower_amount = "4" · **SETTING**
- `wildflowers.json:124` · to_place.entries.11.weight = 1 · **SETTING**

placed_feature/blue_flowers.json

- `blue_flowers.json:2` · feature = "codecity:blue_flowers" · **SETTING**
- `blue_flowers.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `blue_flowers.json:6` · placement.0.what = "FLOWERS" · **STAY**
- `blue_flowers.json:7` · placement.0.count = 26 · **SETTING**
- `blue_flowers.json:8` · placement.0.drift = 26 · **SETTING**
- `blue_flowers.json:9` · placement.0.share = 0.28 · **SETTING**
- `blue_flowers.json:10` · placement.0.edge = 1 · **SETTING**
- `blue_flowers.json:11` · placement.0.from = 0.45 · **SETTING**
- `blue_flowers.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `blue_flowers.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `blue_flowers.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `blue_flowers.json:20` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `blue_flowers.json:21` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/crystals.json

- `crystals.json:2` · feature = "codecity:crystals" · **SETTING**
- `crystals.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `crystals.json:6` · placement.0.what = "GLOW" · **STAY**
- `crystals.json:7` · placement.0.count = 16 · **SETTING**
- `crystals.json:8` · placement.0.drift = 10 · **SETTING**
- `crystals.json:9` · placement.0.share = 0.18 · **SETTING**
- `crystals.json:10` · placement.0.edge = 3 · **SETTING**
- `crystals.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `crystals.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `crystals.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `crystals.json:19` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `crystals.json:20` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/eyeblossoms.json

- `eyeblossoms.json:2` · feature = "codecity:eyeblossoms" · **SETTING**
- `eyeblossoms.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `eyeblossoms.json:6` · placement.0.what = "FLOWERS" · **STAY**
- `eyeblossoms.json:7` · placement.0.count = 26 · **SETTING**
- `eyeblossoms.json:8` · placement.0.drift = 34 · **SETTING**
- `eyeblossoms.json:9` · placement.0.share = 0.24 · **SETTING**
- `eyeblossoms.json:10` · placement.0.edge = 1 · **SETTING**
- `eyeblossoms.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `eyeblossoms.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `eyeblossoms.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `eyeblossoms.json:19` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `eyeblossoms.json:20` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/fallen_logs.json

- `fallen_logs.json:2` · feature = "codecity:fallen_logs" · **SETTING**
- `fallen_logs.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `fallen_logs.json:6` · placement.0.what = "LOGS" · **STAY**
- `fallen_logs.json:7` · placement.0.count = 0.5 · **SETTING**
- `fallen_logs.json:8` · placement.0.drift = 20 · **SETTING**
- `fallen_logs.json:9` · placement.0.share = 0.5 · **SETTING**
- `fallen_logs.json:10` · placement.0.edge = 9 · **SETTING**
- `fallen_logs.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `fallen_logs.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `fallen_logs.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `fallen_logs.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `fallen_logs.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `fallen_logs.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `fallen_logs.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `fallen_logs.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `fallen_logs.json:28` · placement.2.predicate.predicates.1.blocks = ["minecraft:podzol", "minecraft:moss_block"] · **STAY**

placed_feature/fireflies.json

- `fireflies.json:2` · feature = "codecity:fireflies" · **SETTING**
- `fireflies.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `fireflies.json:6` · placement.0.what = "GLOW" · **STAY**
- `fireflies.json:7` · placement.0.count = 16 · **SETTING**
- `fireflies.json:8` · placement.0.drift = 18 · **SETTING**
- `fireflies.json:9` · placement.0.share = 0.32 · **SETTING**
- `fireflies.json:10` · placement.0.edge = 2 · **SETTING**
- `fireflies.json:11` · placement.0.to = 0.55 · **SETTING**
- `fireflies.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `fireflies.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `fireflies.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `fireflies.json:20` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `fireflies.json:21` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/glowing_ground.json

- `glowing_ground.json:2` · feature = "codecity:glowing_ground" · **SETTING**
- `glowing_ground.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `glowing_ground.json:6` · placement.0.what = "GLOW" · **STAY**
- `glowing_ground.json:7` · placement.0.count = 45 · **SETTING**
- `glowing_ground.json:8` · placement.0.drift = 16 · **SETTING**
- `glowing_ground.json:9` · placement.0.share = 0.3 · **SETTING**
- `glowing_ground.json:10` · placement.0.edge = 2 · **SETTING**
- `glowing_ground.json:11` · placement.0.from = 0.45 · **SETTING**
- `glowing_ground.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `glowing_ground.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `glowing_ground.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `glowing_ground.json:20` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `glowing_ground.json:21` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/hill_crystals.json

- `hill_crystals.json:2` · feature = "codecity:hill_crystals" · **SETTING**
- `hill_crystals.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `hill_crystals.json:6` · placement.0.what = "PLACES" · **STAY**
- `hill_crystals.json:7` · placement.0.count = 24 · **SETTING**
- `hill_crystals.json:8` · placement.0.drift = 14 · **SETTING**
- `hill_crystals.json:9` · placement.0.share = 0.22 · **SETTING**
- `hill_crystals.json:10` · placement.0.edge = 3 · **SETTING**
- `hill_crystals.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `hill_crystals.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `hill_crystals.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `hill_crystals.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `hill_crystals.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `hill_crystals.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `hill_crystals.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `hill_crystals.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `hill_crystals.json:28` · placement.2.predicate.predicates.1.blocks = ["minecraft:mycelium"] · **STAY**

placed_feature/lily_pads.json

- `lily_pads.json:2` · feature = "codecity:lily_pads" · **SETTING**
- `lily_pads.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `lily_pads.json:6` · placement.0.what = "POND" · **STAY**
- `lily_pads.json:7` · placement.0.count = 60 · **SETTING**
- `lily_pads.json:8` · placement.0.drift = 10 · **SETTING**
- `lily_pads.json:9` · placement.0.share = 0.5 · **SETTING**
- `lily_pads.json:10` · placement.0.edge = 2 · **SETTING**
- `lily_pads.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `lily_pads.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `lily_pads.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `lily_pads.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `lily_pads.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `lily_pads.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `lily_pads.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_fluids" · **STAY**
- `lily_pads.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `lily_pads.json:28` · placement.2.predicate.predicates.1.fluids = "minecraft:water" · **STAY**
- `lily_pads.json:31` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `lily_pads.json:33` · placement.2.predicate.predicates.2.state.id = "minecraft:lily_pad" · **STAY**

placed_feature/marsh_plants.json

- `marsh_plants.json:2` · feature = "codecity:marsh_plants" · **SETTING**
- `marsh_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `marsh_plants.json:6` · placement.0.what = "PLACES" · **STAY**
- `marsh_plants.json:7` · placement.0.count = 50 · **SETTING**
- `marsh_plants.json:8` · placement.0.drift = 12 · **SETTING**
- `marsh_plants.json:9` · placement.0.share = 0.5 · **SETTING**
- `marsh_plants.json:10` · placement.0.edge = 2 · **SETTING**
- `marsh_plants.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `marsh_plants.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `marsh_plants.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `marsh_plants.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `marsh_plants.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `marsh_plants.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `marsh_plants.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `marsh_plants.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `marsh_plants.json:28` · placement.2.predicate.predicates.1.blocks = ["minecraft:mud"] · **STAY**

placed_feature/marsh_reeds.json

- `marsh_reeds.json:2` · feature = "codecity:pond_reeds" · **SETTING**
- `marsh_reeds.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `marsh_reeds.json:6` · placement.0.what = "PLACES" · **STAY**
- `marsh_reeds.json:7` · placement.0.count = 300 · **SETTING**
- `marsh_reeds.json:8` · placement.0.drift = 8 · **SETTING**
- `marsh_reeds.json:9` · placement.0.share = 0.6 · **SETTING**
- `marsh_reeds.json:10` · placement.0.edge = 2 · **SETTING**
- `marsh_reeds.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `marsh_reeds.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `marsh_reeds.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `marsh_reeds.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `marsh_reeds.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `marsh_reeds.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `marsh_reeds.json:26` · placement.2.predicate.predicates.1.type = "minecraft:would_survive" · **STAY**
- `marsh_reeds.json:28` · placement.2.predicate.predicates.1.state.id = "minecraft:sugar_cane" · **STAY**
- `marsh_reeds.json:32` · placement.2.predicate.predicates.2.type = "minecraft:matching_blocks" · **STAY**
- `marsh_reeds.json:33` · placement.2.predicate.predicates.2.offset = [0, -1, 0] · **STAY**
- `marsh_reeds.json:34` · placement.2.predicate.predicates.2.blocks = "minecraft:mud" · **STAY**

placed_feature/moss_glade_plants.json

- `moss_glade_plants.json:2` · feature = "codecity:moss_glade_plants" · **SETTING**
- `moss_glade_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `moss_glade_plants.json:6` · placement.0.what = "MOSS" · **STAY**
- `moss_glade_plants.json:7` · placement.0.count = 130 · **SETTING**
- `moss_glade_plants.json:8` · placement.0.drift = 24 · **SETTING**
- `moss_glade_plants.json:9` · placement.0.share = 0.85 · **SETTING**
- `moss_glade_plants.json:10` · placement.0.edge = 2 · **SETTING**
- `moss_glade_plants.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `moss_glade_plants.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `moss_glade_plants.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `moss_glade_plants.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `moss_glade_plants.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `moss_glade_plants.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `moss_glade_plants.json:26` · placement.2.predicate.predicates.1.type = "minecraft:any_of" · **STAY**
- `moss_glade_plants.json:29` · placement.2.predicate.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:30` · placement.2.predicate.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `moss_glade_plants.json:31` · placement.2.predicate.predicates.1.predicates.0.blocks = "minecraft:moss_block" · **STAY**
- `moss_glade_plants.json:34` · placement.2.predicate.predicates.1.predicates.1.type = "minecraft:all_of" · **STAY**
- `moss_glade_plants.json:37` · placement.2.predicate.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:38` · placement.2.predicate.predicates.1.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `moss_glade_plants.json:39` · placement.2.predicate.predicates.1.predicates.1.predicates.0.blocks = "minecraft:grass_block" · **STAY**
- `moss_glade_plants.json:42` · placement.2.predicate.predicates.1.predicates.1.predicates.1.type = "minecraft:any_of" · **STAY**
- `moss_glade_plants.json:45` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:46` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.offset = [3, -1, 0] · **STAY**
- `moss_glade_plants.json:47` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.blocks = "minecraft:moss_block" · **STAY**
- `moss_glade_plants.json:50` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:51` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.offset = [-3, -1, 0] · **STAY**
- `moss_glade_plants.json:52` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.blocks = "minecraft:moss_block" · **STAY**
- `moss_glade_plants.json:55` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:56` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.offset = [0, -1, 3] · **STAY**
- `moss_glade_plants.json:57` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.blocks = "minecraft:moss_block" · **STAY**
- `moss_glade_plants.json:60` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.type = "minecraft:matching_blocks" · **STAY**
- `moss_glade_plants.json:61` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.offset = [0, -1, -3] · **STAY**
- `moss_glade_plants.json:62` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.blocks = "minecraft:moss_block" · **STAY**

placed_feature/mushroom_patch.json

- `mushroom_patch.json:2` · feature = "codecity:mushroom_patch" · **SETTING**
- `mushroom_patch.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `mushroom_patch.json:6` · placement.0.what = "PLACES" · **STAY**
- `mushroom_patch.json:7` · placement.0.count = 50 · **SETTING**
- `mushroom_patch.json:8` · placement.0.drift = 12 · **SETTING**
- `mushroom_patch.json:9` · placement.0.share = 0.7 · **SETTING**
- `mushroom_patch.json:10` · placement.0.edge = 2 · **SETTING**
- `mushroom_patch.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `mushroom_patch.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `mushroom_patch.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `mushroom_patch.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `mushroom_patch.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `mushroom_patch.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `mushroom_patch.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `mushroom_patch.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `mushroom_patch.json:28` · placement.2.predicate.predicates.1.blocks = ["minecraft:podzol"] · **STAY**

placed_feature/petals.json

- `petals.json:2` · feature = "codecity:petals" · **SETTING**
- `petals.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `petals.json:6` · placement.0.what = "FLOWERS" · **STAY**
- `petals.json:7` · placement.0.count = 60 · **SETTING**
- `petals.json:8` · placement.0.drift = 42 · **SETTING**
- `petals.json:9` · placement.0.share = 0.23 · **SETTING**
- `petals.json:10` · placement.0.edge = 1 · **SETTING**
- `petals.json:11` · placement.0.from = 0.2 · **SETTING**
- `petals.json:12` · placement.0.to = 0.8 · **SETTING**
- `petals.json:15` · placement.1.type = "minecraft:heightmap" · **STAY**
- `petals.json:16` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `petals.json:19` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `petals.json:21` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `petals.json:22` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/pond_dripleaves.json

- `pond_dripleaves.json:2` · feature = "codecity:pond_dripleaves" · **SETTING**
- `pond_dripleaves.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `pond_dripleaves.json:6` · placement.0.what = "POND" · **STAY**
- `pond_dripleaves.json:7` · placement.0.count = 90 · **SETTING**
- `pond_dripleaves.json:8` · placement.0.drift = 7 · **SETTING**
- `pond_dripleaves.json:9` · placement.0.share = 0.45 · **SETTING**
- `pond_dripleaves.json:10` · placement.0.edge = 1 · **SETTING**
- `pond_dripleaves.json:11` · placement.0.pond = 0 · **SETTING**
- `pond_dripleaves.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `pond_dripleaves.json:15` · placement.1.heightmap = "OCEAN_FLOOR" · **STAY**
- `pond_dripleaves.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `pond_dripleaves.json:20` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `pond_dripleaves.json:23` · placement.2.predicate.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `pond_dripleaves.json:24` · placement.2.predicate.predicates.0.blocks = "minecraft:water" · **STAY**
- `pond_dripleaves.json:27` · placement.2.predicate.predicates.1.type = "minecraft:matching_block_tag" · **STAY**
- `pond_dripleaves.json:28` · placement.2.predicate.predicates.1.tag = "minecraft:air" · **STAY**
- `pond_dripleaves.json:29` · placement.2.predicate.predicates.1.offset = [0, 1, 0] · **STAY**
- `pond_dripleaves.json:32` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `pond_dripleaves.json:34` · placement.2.predicate.predicates.2.state.id = "minecraft:big_dripleaf" · **STAY**

placed_feature/pond_far_plants.json

- `pond_far_plants.json:2` · feature = "codecity:pond_shore_plants" · **SETTING**
- `pond_far_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `pond_far_plants.json:6` · placement.0.what = "POND" · **STAY**
- `pond_far_plants.json:7` · placement.0.count = 130 · **SETTING**
- `pond_far_plants.json:8` · placement.0.drift = 11 · **SETTING**
- `pond_far_plants.json:9` · placement.0.share = 0.55 · **SETTING**
- `pond_far_plants.json:10` · placement.0.edge = 1 · **SETTING**
- `pond_far_plants.json:11` · placement.0.pond = 13 · **SETTING**
- `pond_far_plants.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `pond_far_plants.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `pond_far_plants.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `pond_far_plants.json:20` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `pond_far_plants.json:23` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_far_plants.json:24` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_far_plants.json:27` · placement.2.predicate.predicates.1.type = "minecraft:matching_block_tag" · **STAY**
- `pond_far_plants.json:28` · placement.2.predicate.predicates.1.tag = "minecraft:air" · **STAY**
- `pond_far_plants.json:29` · placement.2.predicate.predicates.1.offset = [0, 1, 0] · **STAY**
- `pond_far_plants.json:32` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `pond_far_plants.json:34` · placement.2.predicate.predicates.2.state.id = "minecraft:fern" · **STAY**

placed_feature/pond_reeds.json

- `pond_reeds.json:2` · feature = "codecity:pond_reeds" · **SETTING**
- `pond_reeds.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `pond_reeds.json:6` · placement.0.what = "POND" · **STAY**
- `pond_reeds.json:7` · placement.0.count = 400 · **SETTING**
- `pond_reeds.json:8` · placement.0.drift = 7 · **SETTING**
- `pond_reeds.json:9` · placement.0.share = 0.5 · **SETTING**
- `pond_reeds.json:10` · placement.0.edge = 1 · **SETTING**
- `pond_reeds.json:11` · placement.0.pond = 1.5 · **SETTING**
- `pond_reeds.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `pond_reeds.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `pond_reeds.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `pond_reeds.json:20` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `pond_reeds.json:23` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_reeds.json:24` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_reeds.json:27` · placement.2.predicate.predicates.1.type = "minecraft:would_survive" · **STAY**
- `pond_reeds.json:29` · placement.2.predicate.predicates.1.state.id = "minecraft:sugar_cane" · **STAY**

placed_feature/pond_shore_plants.json

- `pond_shore_plants.json:2` · feature = "codecity:pond_shore_plants" · **SETTING**
- `pond_shore_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `pond_shore_plants.json:6` · placement.0.what = "POND" · **STAY**
- `pond_shore_plants.json:7` · placement.0.count = 230 · **SETTING**
- `pond_shore_plants.json:8` · placement.0.drift = 8 · **SETTING**
- `pond_shore_plants.json:9` · placement.0.share = 0.75 · **SETTING**
- `pond_shore_plants.json:10` · placement.0.edge = 1 · **SETTING**
- `pond_shore_plants.json:11` · placement.0.pond = 5 · **SETTING**
- `pond_shore_plants.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `pond_shore_plants.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `pond_shore_plants.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `pond_shore_plants.json:20` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `pond_shore_plants.json:23` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `pond_shore_plants.json:24` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `pond_shore_plants.json:27` · placement.2.predicate.predicates.1.type = "minecraft:matching_block_tag" · **STAY**
- `pond_shore_plants.json:28` · placement.2.predicate.predicates.1.tag = "minecraft:air" · **STAY**
- `pond_shore_plants.json:29` · placement.2.predicate.predicates.1.offset = [0, 1, 0] · **STAY**
- `pond_shore_plants.json:32` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `pond_shore_plants.json:34` · placement.2.predicate.predicates.2.state.id = "minecraft:fern" · **STAY**

placed_feature/sea_pickles.json

- `sea_pickles.json:2` · feature = "codecity:sea_pickles" · **SETTING**
- `sea_pickles.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `sea_pickles.json:6` · placement.0.what = "POND" · **STAY**
- `sea_pickles.json:7` · placement.0.count = 40 · **SETTING**
- `sea_pickles.json:8` · placement.0.drift = 8 · **SETTING**
- `sea_pickles.json:9` · placement.0.share = 0.6 · **SETTING**
- `sea_pickles.json:10` · placement.0.edge = 2 · **SETTING**
- `sea_pickles.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `sea_pickles.json:14` · placement.1.heightmap = "OCEAN_FLOOR" · **STAY**
- `sea_pickles.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `sea_pickles.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `sea_pickles.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `sea_pickles.json:23` · placement.2.predicate.predicates.0.blocks = "minecraft:water" · **STAY**
- `sea_pickles.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_fluids" · **STAY**
- `sea_pickles.json:27` · placement.2.predicate.predicates.1.fluids = "minecraft:water" · **STAY**
- `sea_pickles.json:30` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `sea_pickles.json:32` · placement.2.predicate.predicates.2.state.id = "minecraft:sea_pickle" · **STAY**
- `sea_pickles.json:34` · placement.2.predicate.predicates.2.state.properties.pickles = "1" · **STAY**
- `sea_pickles.json:35` · placement.2.predicate.predicates.2.state.properties.waterlogged = "true" · **STAY**

placed_feature/seagrass.json

- `seagrass.json:2` · feature = "codecity:seagrass" · **SETTING**
- `seagrass.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `seagrass.json:6` · placement.0.what = "POND" · **STAY**
- `seagrass.json:7` · placement.0.count = 70 · **SETTING**
- `seagrass.json:8` · placement.0.drift = 8 · **SETTING**
- `seagrass.json:9` · placement.0.share = 0.7 · **SETTING**
- `seagrass.json:10` · placement.0.edge = 2 · **SETTING**
- `seagrass.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `seagrass.json:14` · placement.1.heightmap = "OCEAN_FLOOR" · **STAY**
- `seagrass.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `seagrass.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `seagrass.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `seagrass.json:23` · placement.2.predicate.predicates.0.blocks = "minecraft:water" · **STAY**
- `seagrass.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_fluids" · **STAY**
- `seagrass.json:27` · placement.2.predicate.predicates.1.fluids = "minecraft:water" · **STAY**
- `seagrass.json:30` · placement.2.predicate.predicates.2.type = "minecraft:would_survive" · **STAY**
- `seagrass.json:32` · placement.2.predicate.predicates.2.state.id = "minecraft:seagrass" · **STAY**

placed_feature/shore_boulders.json

- `shore_boulders.json:2` · feature = "codecity:shore_boulders" · **SETTING**
- `shore_boulders.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `shore_boulders.json:6` · placement.0.what = "BOULDERS" · **STAY**
- `shore_boulders.json:7` · placement.0.count = 2 · **SETTING**
- `shore_boulders.json:8` · placement.0.drift = 10 · **SETTING**
- `shore_boulders.json:9` · placement.0.share = 0.5 · **SETTING**
- `shore_boulders.json:10` · placement.0.edge = 5 · **SETTING**
- `shore_boulders.json:11` · placement.0.pond = 9 · **SETTING**
- `shore_boulders.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `shore_boulders.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `shore_boulders.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `shore_boulders.json:20` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `shore_boulders.json:23` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `shore_boulders.json:24` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `shore_boulders.json:27` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `shore_boulders.json:28` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `shore_boulders.json:29` · placement.2.predicate.predicates.1.blocks = ["minecraft:mud", "minecraft:moss_block"] · **STAY**

placed_feature/slope_boulders.json

- `slope_boulders.json:2` · feature = "codecity:slope_boulders" · **SETTING**
- `slope_boulders.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `slope_boulders.json:6` · placement.0.what = "BOULDERS" · **STAY**
- `slope_boulders.json:7` · placement.0.count = 1.5 · **SETTING**
- `slope_boulders.json:8` · placement.0.drift = 16 · **SETTING**
- `slope_boulders.json:9` · placement.0.share = 0.45 · **SETTING**
- `slope_boulders.json:10` · placement.0.edge = 5 · **SETTING**
- `slope_boulders.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `slope_boulders.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `slope_boulders.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `slope_boulders.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `slope_boulders.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `slope_boulders.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `slope_boulders.json:26` · placement.2.predicate.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `slope_boulders.json:27` · placement.2.predicate.predicates.1.offset = [0, -1, 0] · **STAY**
- `slope_boulders.json:28` · placement.2.predicate.predicates.1.blocks = ["minecraft:grass_block", "minecraft:mycelium"] · **STAY**
- `slope_boulders.json:31` · placement.2.predicate.predicates.2.type = "minecraft:any_of" · **STAY**
- `slope_boulders.json:34` · placement.2.predicate.predicates.2.predicates.0.type = "minecraft:solid" · **STAY**
- `slope_boulders.json:35` · placement.2.predicate.predicates.2.predicates.0.offset = [1, 0, 0] · **STAY**
- `slope_boulders.json:38` · placement.2.predicate.predicates.2.predicates.1.type = "minecraft:solid" · **STAY**
- `slope_boulders.json:39` · placement.2.predicate.predicates.2.predicates.1.offset = [-1, 0, 0] · **STAY**
- `slope_boulders.json:42` · placement.2.predicate.predicates.2.predicates.2.type = "minecraft:solid" · **STAY**
- `slope_boulders.json:43` · placement.2.predicate.predicates.2.predicates.2.offset = [0, 0, 1] · **STAY**
- `slope_boulders.json:46` · placement.2.predicate.predicates.2.predicates.3.type = "minecraft:solid" · **STAY**
- `slope_boulders.json:47` · placement.2.predicate.predicates.2.predicates.3.offset = [0, 0, -1] · **STAY**

placed_feature/teal_glade_plants.json

- `teal_glade_plants.json:2` · feature = "codecity:teal_glade_plants" · **SETTING**
- `teal_glade_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `teal_glade_plants.json:6` · placement.0.what = "GLADES" · **STAY**
- `teal_glade_plants.json:7` · placement.0.count = 110 · **SETTING**
- `teal_glade_plants.json:8` · placement.0.drift = 24 · **SETTING**
- `teal_glade_plants.json:9` · placement.0.share = 0.85 · **SETTING**
- `teal_glade_plants.json:10` · placement.0.edge = 2 · **SETTING**
- `teal_glade_plants.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `teal_glade_plants.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `teal_glade_plants.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `teal_glade_plants.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `teal_glade_plants.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `teal_glade_plants.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `teal_glade_plants.json:26` · placement.2.predicate.predicates.1.type = "minecraft:any_of" · **STAY**
- `teal_glade_plants.json:29` · placement.2.predicate.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:30` · placement.2.predicate.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `teal_glade_plants.json:31` · placement.2.predicate.predicates.1.predicates.0.blocks = "minecraft:warped_nylium" · **STAY**
- `teal_glade_plants.json:34` · placement.2.predicate.predicates.1.predicates.1.type = "minecraft:all_of" · **STAY**
- `teal_glade_plants.json:37` · placement.2.predicate.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:38` · placement.2.predicate.predicates.1.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `teal_glade_plants.json:39` · placement.2.predicate.predicates.1.predicates.1.predicates.0.blocks = "minecraft:grass_block" · **STAY**
- `teal_glade_plants.json:42` · placement.2.predicate.predicates.1.predicates.1.predicates.1.type = "minecraft:any_of" · **STAY**
- `teal_glade_plants.json:45` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:46` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.offset = [3, -1, 0] · **STAY**
- `teal_glade_plants.json:47` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.blocks = "minecraft:warped_nylium" · **STAY**
- `teal_glade_plants.json:50` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:51` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.offset = [-3, -1, 0] · **STAY**
- `teal_glade_plants.json:52` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.blocks = "minecraft:warped_nylium" · **STAY**
- `teal_glade_plants.json:55` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:56` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.offset = [0, -1, 3] · **STAY**
- `teal_glade_plants.json:57` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.blocks = "minecraft:warped_nylium" · **STAY**
- `teal_glade_plants.json:60` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.type = "minecraft:matching_blocks" · **STAY**
- `teal_glade_plants.json:61` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.offset = [0, -1, -3] · **STAY**
- `teal_glade_plants.json:62` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.blocks = "minecraft:warped_nylium" · **STAY**

placed_feature/torchflowers.json

- `torchflowers.json:2` · feature = "codecity:torchflowers" · **SETTING**
- `torchflowers.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `torchflowers.json:6` · placement.0.what = "GLOW" · **STAY**
- `torchflowers.json:7` · placement.0.count = 18 · **SETTING**
- `torchflowers.json:8` · placement.0.drift = 14 · **SETTING**
- `torchflowers.json:9` · placement.0.share = 0.25 · **SETTING**
- `torchflowers.json:10` · placement.0.edge = 2 · **SETTING**
- `torchflowers.json:11` · placement.0.to = 0.3 · **SETTING**
- `torchflowers.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `torchflowers.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `torchflowers.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `torchflowers.json:20` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `torchflowers.json:21` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/violet_glade_plants.json

- `violet_glade_plants.json:2` · feature = "codecity:violet_glade_plants" · **SETTING**
- `violet_glade_plants.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `violet_glade_plants.json:6` · placement.0.what = "GLADES" · **STAY**
- `violet_glade_plants.json:7` · placement.0.count = 130 · **SETTING**
- `violet_glade_plants.json:8` · placement.0.drift = 24 · **SETTING**
- `violet_glade_plants.json:9` · placement.0.share = 0.85 · **SETTING**
- `violet_glade_plants.json:10` · placement.0.edge = 2 · **SETTING**
- `violet_glade_plants.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `violet_glade_plants.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `violet_glade_plants.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `violet_glade_plants.json:19` · placement.2.predicate.type = "minecraft:all_of" · **STAY**
- `violet_glade_plants.json:22` · placement.2.predicate.predicates.0.type = "minecraft:matching_block_tag" · **STAY**
- `violet_glade_plants.json:23` · placement.2.predicate.predicates.0.tag = "minecraft:air" · **STAY**
- `violet_glade_plants.json:26` · placement.2.predicate.predicates.1.type = "minecraft:any_of" · **STAY**
- `violet_glade_plants.json:29` · placement.2.predicate.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:30` · placement.2.predicate.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `violet_glade_plants.json:31` · placement.2.predicate.predicates.1.predicates.0.blocks = "minecraft:mycelium" · **STAY**
- `violet_glade_plants.json:34` · placement.2.predicate.predicates.1.predicates.1.type = "minecraft:all_of" · **STAY**
- `violet_glade_plants.json:37` · placement.2.predicate.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:38` · placement.2.predicate.predicates.1.predicates.1.predicates.0.offset = [0, -1, 0] · **STAY**
- `violet_glade_plants.json:39` · placement.2.predicate.predicates.1.predicates.1.predicates.0.blocks = "minecraft:grass_block" · **STAY**
- `violet_glade_plants.json:42` · placement.2.predicate.predicates.1.predicates.1.predicates.1.type = "minecraft:any_of" · **STAY**
- `violet_glade_plants.json:45` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:46` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.offset = [3, -1, 0] · **STAY**
- `violet_glade_plants.json:47` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.0.blocks = "minecraft:mycelium" · **STAY**
- `violet_glade_plants.json:50` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:51` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.offset = [-3, -1, 0] · **STAY**
- `violet_glade_plants.json:52` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.1.blocks = "minecraft:mycelium" · **STAY**
- `violet_glade_plants.json:55` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:56` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.offset = [0, -1, 3] · **STAY**
- `violet_glade_plants.json:57` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.2.blocks = "minecraft:mycelium" · **STAY**
- `violet_glade_plants.json:60` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.type = "minecraft:matching_blocks" · **STAY**
- `violet_glade_plants.json:61` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.offset = [0, -1, -3] · **STAY**
- `violet_glade_plants.json:62` · placement.2.predicate.predicates.1.predicates.1.predicates.1.predicates.3.blocks = "minecraft:mycelium" · **STAY**

placed_feature/wild_grass.json

- `wild_grass.json:2` · feature = "codecity:wild_grass" · **SETTING**
- `wild_grass.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `wild_grass.json:6` · placement.0.what = "GRASS" · **STAY**
- `wild_grass.json:7` · placement.0.count = 70 · **SETTING**
- `wild_grass.json:8` · placement.0.drift = 30 · **SETTING**
- `wild_grass.json:9` · placement.0.share = 0.8 · **SETTING**
- `wild_grass.json:10` · placement.0.edge = 1 · **SETTING**
- `wild_grass.json:13` · placement.1.type = "minecraft:heightmap" · **STAY**
- `wild_grass.json:14` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `wild_grass.json:17` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `wild_grass.json:19` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `wild_grass.json:20` · placement.2.predicate.tag = "minecraft:air" · **STAY**

placed_feature/wildflowers.json

- `wildflowers.json:2` · feature = "codecity:wildflowers" · **SETTING**
- `wildflowers.json:5` · placement.0.type = "codecity:wild" · **STAY**
- `wildflowers.json:6` · placement.0.what = "FLOWERS" · **STAY**
- `wildflowers.json:7` · placement.0.count = 34 · **SETTING**
- `wildflowers.json:8` · placement.0.drift = 38 · **SETTING**
- `wildflowers.json:9` · placement.0.share = 0.2 · **SETTING**
- `wildflowers.json:10` · placement.0.edge = 1 · **SETTING**
- `wildflowers.json:11` · placement.0.to = 0.55 · **SETTING**
- `wildflowers.json:14` · placement.1.type = "minecraft:heightmap" · **STAY**
- `wildflowers.json:15` · placement.1.heightmap = "MOTION_BLOCKING_NO_LEAVES" · **STAY**
- `wildflowers.json:18` · placement.2.type = "minecraft:block_predicate_filter" · **STAY**
- `wildflowers.json:20` · placement.2.predicate.type = "minecraft:matching_block_tag" · **STAY**
- `wildflowers.json:21` · placement.2.predicate.tag = "minecraft:air" · **STAY**

# 23. Web settings the mod treats differently

`settings-coverage.json`. "left-out" is not in the mod at all, "built-in" is never in the menu, "adapted" means something else in the mod.

- `settings-coverage.json:3` · BUILDING_DIMENSIONS.MIN_FLOORS · built-in · **SETTING**
- `settings-coverage.json:6` · BUILDING_DIMENSIONS.FLOOR_HEIGHT · built-in · **SETTING**
- `settings-coverage.json:7` · BUILDING_DIMENSIONS.EMPTY_SLAB_FLOORS · adapted · **UNSURE**
- `settings-coverage.json:8` · BUILDING_DIMENSIONS.MIN_WIDTH · built-in · **SETTING**
- `settings-coverage.json:9` · BUILDING_DIMENSIONS.MAX_WIDTH · built-in · **SETTING**
- `settings-coverage.json:16` · BUILDINGS.SATURATION_MIN · adapted · **UNSURE**
- `settings-coverage.json:17` · BUILDINGS.SATURATION_MAX · adapted · **UNSURE**
- `settings-coverage.json:18` · BUILDINGS.LIGHTNESS_MIN · adapted · **UNSURE**
- `settings-coverage.json:19` · BUILDINGS.LIGHTNESS_MAX · adapted · **UNSURE**
- `settings-coverage.json:21` · BUILDINGS.OUTLINE_WIDTH · left-out · **UNSURE**
- `settings-coverage.json:22` · BUILDINGS.OUTLINE_HOVER_COLOR · left-out · **UNSURE**
- `settings-coverage.json:23` · BUILDINGS.OUTLINE_HOVER_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:24` · BUILDINGS.OUTLINE_SELECTED_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:25` · BUILDINGS.BUILDING_TRANSITION_MS · adapted · **UNSURE**
- `settings-coverage.json:26` · BUILDINGS.SLAB_HEIGHT_FRAC · adapted · **UNSURE**
- `settings-coverage.json:27` · BUILDINGS.WINDOW_WIDTH_FRAC · adapted · **UNSURE**
- `settings-coverage.json:28` · BUILDINGS.WINDOW_HEIGHT_FRAC · adapted · **UNSURE**
- `settings-coverage.json:29` · BUILDINGS.WINDOW_MARGIN_FRAC · adapted · **UNSURE**
- `settings-coverage.json:30` · BUILDINGS.DOOR_HEIGHT_FRAC · adapted · **UNSURE**
- `settings-coverage.json:31` · BUILDINGS.ROOF_BORDER_FRAC · adapted · **UNSURE**
- `settings-coverage.json:34` · BUILDINGS.DOOR_WIDTH_FRAC · adapted · **UNSURE**
- `settings-coverage.json:35` · BUILDINGS.SLAB_LIGHTNESS_DELTA · adapted · **UNSURE**
- `settings-coverage.json:36` · BUILDINGS.DOOR_LIGHTNESS_DELTA · adapted · **UNSURE**
- `settings-coverage.json:37` · BUILDINGS.UNLIT_LIGHTNESS_DELTA · adapted · **UNSURE**
- `settings-coverage.json:41` · BUILDINGS.DIM_GLOW_COLOR · adapted · **UNSURE**
- `settings-coverage.json:42` · BUILDINGS.WINDOW_EMISSION · left-out · **UNSURE**
- `settings-coverage.json:46` · BUILDINGS.MEDIA_PLACEHOLDER_COLOR · adapted · **UNSURE**
- `settings-coverage.json:47` · BUILDINGS.MEDIA_EMISSION · left-out · **UNSURE**
- `settings-coverage.json:49` · BUILDINGS.DATA_COLOR · adapted · **UNSURE**
- `settings-coverage.json:50` · BUILDINGS.DATA_EMISSION · left-out · **UNSURE**
- `settings-coverage.json:54` · BUILDINGS.DEFAULT_DETAIL · left-out · **UNSURE**
- `settings-coverage.json:55` · BUILDINGS.DEFAULT_OUTLINE · left-out · **UNSURE**
- `settings-coverage.json:56` · BUILDINGS.DEFAULT_BODY_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:57` · BUILDINGS.DEFAULT_OUTLINE_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:58` · BUILDINGS.LEVEL1_DETAIL · left-out · **UNSURE**
- `settings-coverage.json:59` · BUILDINGS.LEVEL1_OUTLINE · left-out · **UNSURE**
- `settings-coverage.json:60` · BUILDINGS.LEVEL1_BODY_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:61` · BUILDINGS.LEVEL1_OUTLINE_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:62` · BUILDINGS.LEVEL2_DETAIL · left-out · **UNSURE**
- `settings-coverage.json:63` · BUILDINGS.LEVEL2_OUTLINE · left-out · **UNSURE**
- `settings-coverage.json:64` · BUILDINGS.LEVEL2_BODY_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:65` · BUILDINGS.LEVEL2_OUTLINE_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:66` · BUILDINGS.LEVEL3_DETAIL · left-out · **UNSURE**
- `settings-coverage.json:67` · BUILDINGS.LEVEL3_OUTLINE · left-out · **UNSURE**
- `settings-coverage.json:68` · BUILDINGS.LEVEL3_BODY_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:69` · BUILDINGS.LEVEL3_OUTLINE_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:70` · BUILDINGS.LEVEL4_DETAIL · left-out · **UNSURE**
- `settings-coverage.json:71` · BUILDINGS.LEVEL4_OUTLINE · left-out · **UNSURE**
- `settings-coverage.json:72` · BUILDINGS.LEVEL4_BODY_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:73` · BUILDINGS.LEVEL4_OUTLINE_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:76` · CAMERA.ELEVATION · left-out · **UNSURE**
- `settings-coverage.json:77` · CAMERA.AZIMUTH · left-out · **UNSURE**
- `settings-coverage.json:80` · RAINBOW.SPEED · left-out · **UNSURE**
- `settings-coverage.json:81` · RAINBOW.SATURATION · left-out · **UNSURE**
- `settings-coverage.json:82` · RAINBOW.LIGHTNESS · left-out · **UNSURE**
- `settings-coverage.json:85` · BLOOM.ENABLED · left-out · **UNSURE**
- `settings-coverage.json:86` · BLOOM.STRENGTH · left-out · **UNSURE**
- `settings-coverage.json:87` · BLOOM.RADIUS · left-out · **UNSURE**
- `settings-coverage.json:88` · BLOOM.THRESHOLD · left-out · **UNSURE**
- `settings-coverage.json:92` · FIREFLIES.SCALE_MIN · adapted · **UNSURE**
- `settings-coverage.json:93` · FIREFLIES.SCALE_MAX · adapted · **UNSURE**
- `settings-coverage.json:97` · FIREFLIES.EMISSION_STRENGTH · adapted · **UNSURE**
- `settings-coverage.json:101` · FIREFLIES.ORBIT_RING_ENABLED · left-out · **UNSURE**
- `settings-coverage.json:102` · FIREFLIES.ORBIT_RING_THICKNESS · left-out · **UNSURE**
- `settings-coverage.json:106` · FOOTPRINT.COLOR · adapted · **UNSURE**
- `settings-coverage.json:123` · GEM.GLOW_INNER_SCALE · adapted · **UNSURE**
- `settings-coverage.json:124` · GEM.GLOW_INNER_OPACITY · adapted · **UNSURE**
- `settings-coverage.json:125` · GEM.GLOW_OUTER_SCALE · adapted · **UNSURE**
- `settings-coverage.json:126` · GEM.GLOW_OUTER_OPACITY · adapted · **UNSURE**
- `settings-coverage.json:129` · GEM.GLOW_EMISSION · adapted · **UNSURE**
- `settings-coverage.json:133` · GEM.HOVER_SCALE · left-out · **UNSURE**
- `settings-coverage.json:134` · GEM.SCALE_LERP_SPEED · left-out · **UNSURE**
- `settings-coverage.json:144` · REPO_LABEL.ANIMATION_SPEED · left-out · **UNSURE**
- `settings-coverage.json:150` · HOME_BACKDROP.ELEVATION · left-out · **UNSURE**
- `settings-coverage.json:151` · HOME_BACKDROP.AZIMUTH · left-out · **UNSURE**
- `settings-coverage.json:152` · HOME_BACKDROP.DISTANCE · left-out · **UNSURE**
- `settings-coverage.json:153` · HOME_BACKDROP.ROTATE_SPEED · left-out · **UNSURE**
- `settings-coverage.json:156` · ISLAND.ENABLED · adapted · **UNSURE**
- `settings-coverage.json:160` · ISLAND.DEPTH · adapted · **UNSURE**
- `settings-coverage.json:163` · ISLAND.GRASS_TEXTURE · adapted · **UNSURE**
- `settings-coverage.json:164` · ISLAND.GRASS_PATCH_SIZE · adapted · **UNSURE**
- `settings-coverage.json:165` · ISLAND.ROCK_TEXTURE · adapted · **UNSURE**
- `settings-coverage.json:166` · ISLAND.ROCK_PATCH_SIZE · adapted · **UNSURE**
- `settings-coverage.json:168` · ISLAND.GRASS_SIDE_COLOR · adapted · **UNSURE**
- `settings-coverage.json:169` · ISLAND.ROCK_COLOR · adapted · **UNSURE**
- `settings-coverage.json:170` · ISLAND.HEMI_SKY_COLOR · left-out · **UNSURE**
- `settings-coverage.json:171` · ISLAND.HEMI_GROUND_COLOR · left-out · **UNSURE**
- `settings-coverage.json:177` · RUINS.ENABLED · left-out · **UNSURE**
- `settings-coverage.json:178` · RUINS.BUILDING_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:179` · RUINS.STUB_HEIGHT · left-out · **UNSURE**
- `settings-coverage.json:180` · RUINS.DESATURATION · left-out · **UNSURE**
- `settings-coverage.json:181` · RUINS.X_ENABLED · left-out · **UNSURE**
- `settings-coverage.json:182` · RUINS.X_COLOR · left-out · **UNSURE**
- `settings-coverage.json:183` · RUINS.X_WIDTH · left-out · **UNSURE**
- `settings-coverage.json:184` · RUINS.ROAD_COLOR · left-out · **UNSURE**
- `settings-coverage.json:185` · RUINS.SIDEWALK_COLOR · left-out · **UNSURE**
- `settings-coverage.json:195` · SCENE.FOG_INTENSITY · adapted · **UNSURE**
- `settings-coverage.json:196` · SCENE.FOG_HEIGHT_FRAC · left-out · **UNSURE**
- `settings-coverage.json:199` · SCRUBBER.INDEX_WEIGHT · left-out · **UNSURE**
- `settings-coverage.json:202` · STREETS.ASPHALT_COLOR · adapted · **UNSURE**
- `settings-coverage.json:203` · STREETS.SIDEWALK_DEFAULT · left-out · **UNSURE**
- `settings-coverage.json:204` · STREETS.SIDEWALK_HOVER · left-out · **UNSURE**
- `settings-coverage.json:205` · STREETS.SIDEWALK_SELECTED · left-out · **UNSURE**
- `settings-coverage.json:207` · STREETS.LABEL_STROKE · adapted · **UNSURE**
- `settings-coverage.json:208` · STREETS.LABEL_STROKE_WIDTH_FRAC · left-out · **UNSURE**
- `settings-coverage.json:210` · STREETS.PATH_LINEWIDTH_PCT · left-out · **UNSURE**
- `settings-coverage.json:211` · STREETS.PATH_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:212` · STREETS.HOVER_PATH_COLOR · left-out · **UNSURE**
- `settings-coverage.json:213` · STREETS.HOVER_PATH_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:232` · TREES.COLOR_BUSY_DAY · adapted · **UNSURE**
- `settings-coverage.json:233` · TREES.COLOR_SOLO_DAY · adapted · **UNSURE**
- `settings-coverage.json:234` · TREES.TRUNK_COLOR · adapted · **UNSURE**
- `settings-coverage.json:235` · TREES.SHADING_STRENGTH · left-out · **UNSURE**
- `settings-coverage.json:239` · TREES.TRUNK_HEIGHT_FRAC · adapted · **UNSURE**
- `settings-coverage.json:240` · TREES.CANOPY_TRUNK_OVERLAP_FRAC · adapted · **UNSURE**
- `settings-coverage.json:243` · TREES.TRUNK_RADIUS_FRAC · adapted · **UNSURE**
- `settings-coverage.json:245` · TREES.OUTLINE_WIDTH · left-out · **UNSURE**
- `settings-coverage.json:246` · TREES.OUTLINE_HOVER_COLOR · left-out · **UNSURE**
- `settings-coverage.json:247` · TREES.OUTLINE_HOVER_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:248` · TREES.OUTLINE_SELECTED_OPACITY · left-out · **UNSURE**
- `settings-coverage.json:251` · LIVE_UPDATES.ENABLED · adapted · **UNSURE**
- `settings-coverage.json:252` · LIVE_UPDATES.POLL_SECONDS · adapted · **UNSURE**

Marked "same", so they work as on the web (name :line): BUILDING_DIMENSIONS.MAX_FLOORS :4, BUILDING_DIMENSIONS.FULL_HEIGHT_LINES :5, BUILDING_DIMENSIONS.FULL_WIDTH_KB :10, BUILDING_DIMENSIONS.DISTANCE_FROM_ROAD :11, BUILDING_DIMENSIONS.DATA_HEIGHT_RATIO :12, BUILDINGS.HALF_LIFE_DAYS :15, BUILDINGS.HUE_EXT_MAP :20, BUILDINGS.WINDOW_COLS_MAX :32, BUILDINGS.WIDTH_PER_WINDOW_COL :33, BUILDINGS.GAP_BASE_THRESHOLD :38, BUILDINGS.GAP_AGE_BONUS :39, BUILDINGS.LIT_FRESHNESS_EXPONENT :40, BUILDINGS.MEDIA_ENABLED :43, BUILDINGS.MEDIA_SIDE_MARGIN_FRAC :44, BUILDINGS.MEDIA_BOTTOM_OFFSET_FLOORS :45, BUILDINGS.DATA_ENABLED :48, BUILDINGS.GRIME_ENABLED :51, BUILDINGS.GRIME_INTENSITY :52, BUILDINGS.GRIME_COVERAGE :53, FIREFLIES.ENABLED :91, FIREFLIES.ORBIT_SPEED :94, FIREFLIES.BOB_AMPLITUDE :95, FIREFLIES.BOB_SPEED :96, FIREFLIES.PULSE_AMPLITUDE :98, FIREFLIES.PULSE_SPEED :99, FIREFLIES.FLICKER_AMOUNT :100, FOOTPRINT.ENABLED :105, FOOTPRINT.HALO_WIDTH :107, FOOTPRINT.CORNER_RADIUS :108, GEM.SIDES :111, GEM.EDGE_COLOR :112, GEM.BODY_OPACITY :113, GEM.FACE_1 :114, GEM.FACE_2 :115, GEM.FACE_3 :116, GEM.FACE_4 :117, GEM.FACE_5 :118, GEM.FACE_6 :119, GEM.FACE_7 :120, GEM.FACE_8 :121, GEM.GLOW_ENABLED :122, GEM.GLOW_ANIMATE_COLORS :127, GEM.GLOW_CYCLE_PERIOD_SECONDS :128, GEM.ROTATION_SPEED :130, GEM.BOB_FREQUENCY :131, GEM.BOB_AMPLITUDE_FRAC :132, GEM_SIZING.RADIUS_AS_STREET_FRAC :137, GEM_SIZING.MIN_RADIUS :138, REPO_LABEL.ENABLED :141, REPO_LABEL.HEIGHT_PCT :142, REPO_LABEL.FONT_SIZE :143, REPO_LABEL.OPACITY :145, REPO_LABEL.BEAM_COLOR :146, REPO_LABEL.TEXT_COLOR :147, ISLAND.SIDES :157, ISLAND.IRREGULARITY :158, ISLAND.TIERS :159, ISLAND.ROUNDNESS :161, ISLAND.GRASS_THICKNESS :162, ISLAND.GRASS_COLOR :167, WORLD.GROUND_BUFFER_PERCENT :174, SCENE.SKY_COLOR :188, SCENE.STARS_ENABLED :189, SCENE.STARS_DENSITY :190, SCENE.AURORA_ENABLED :191, SCENE.AURORA_INTENSITY :192, SCENE.FOG_ENABLED :193, SCENE.FOG_COLOR :194, STREETS.LABEL_FILL :206, STREETS.LABEL_HEIGHT_FRAC :209, STREET_TIERS.TIERS :216, STREET_LAYOUT.BUILDING_GAP :219, STREET_LAYOUT.STREET_GAP :220, STREET_LAYOUT.ROOT_END_PAD :221, STREET_LAYOUT.PARENT_JOIN_PAD :222, STREET_LAYOUT.END_BUFFER :223, TREES.ENABLED :226, TREES.CITY_CLEARANCE_PERCENT :227, TREES.CITY_CLEARANCE_LIMITS :228, TREES.DENSITY_FALLOFF :229, TREES.EDGE_INSET_PERCENT :230, TREES.EDGE_INSET_LIMITS :231, TREES.MIN_HEIGHT :236, TREES.MAX_HEIGHT :237, TREES.HALF_LIFE_DAYS :238, TREES.MIN_WIDTH :241, TREES.MAX_WIDTH :242, TREES.WIDTH_AGE_FLOOR :244

- `settings-coverage.json:8-9` · says the smallest and largest width are built in, but `WorldSettingsTest` shows they can be changed · the list is out of date · **UNSURE**

# 24. Which files were covered

Every one of the 876 files in the copy is in exactly one of these lists.

## Read fully (185)

Test files were printed without imports and empty lines, and with very long lines cut at 160 to 180 letters. So the end of a very long line in a test may have been missed.

- `BUILD-SYSTEM.md`
- `MINECRAFT-FEATURES.md`
- `README.md`
- `build.gradle`
- `core/build.gradle`
- `core/src/main/resources/codecity/colour-families.json`
- `core/src/main/resources/codecity/file-colors.json`
- `core/src/main/resources/codecity/file-icons.json`
- `core/src/test/java/io/codecity/core/Fixtures.java`
- `core/src/test/java/io/codecity/core/city/AuthorShapesTest.java`
- `core/src/test/java/io/codecity/core/city/BuildingColorsTest.java`
- `core/src/test/java/io/codecity/core/city/CityFactoryTest.java`
- `core/src/test/java/io/codecity/core/city/CityLoaderTest.java`
- `core/src/test/java/io/codecity/core/city/FileFactsTest.java`
- `core/src/test/java/io/codecity/core/city/FileIconsTest.java`
- `core/src/test/java/io/codecity/core/city/StreetPlanTest.java`
- `core/src/test/java/io/codecity/core/city/StreetStartTest.java`
- `core/src/test/java/io/codecity/core/city/WearTest.java`
- `core/src/test/java/io/codecity/core/client/CodeCityClientTest.java`
- `core/src/test/java/io/codecity/core/client/RepoAddressTest.java`
- `core/src/test/java/io/codecity/core/client/RepoSearchTest.java`
- `core/src/test/java/io/codecity/core/layout/DimensionsTest.java`
- `core/src/test/java/io/codecity/core/layout/LayoutParityTest.java`
- `core/src/test/java/io/codecity/core/layout/OccupancyTest.java`
- `core/src/test/java/io/codecity/core/layout/StemSolverTest.java`
- `core/src/test/java/io/codecity/core/layout/StreetEndTest.java`
- `core/src/test/java/io/codecity/core/layout/StreetMarginTest.java`
- `core/src/test/java/io/codecity/core/pack/ChooseTest.java`
- `core/src/test/java/io/codecity/core/pack/ErasTest.java`
- `core/src/test/java/io/codecity/core/pack/GrowTest.java`
- `core/src/test/java/io/codecity/core/pack/PackDraftTest.java`
- `core/src/test/java/io/codecity/core/pack/PaletteTest.java`
- `core/src/test/java/io/codecity/core/pack/ShapeTest.java`
- `core/src/test/java/io/codecity/core/pack/StreetErasTest.java`
- `core/src/test/java/io/codecity/core/pack/TimelineTest.java`
- `core/src/test/java/io/codecity/core/pack/WearTest.java`
- `core/src/test/java/io/codecity/core/render/AheadTest.java`
- `core/src/test/java/io/codecity/core/render/BlockGridTest.java`
- `core/src/test/java/io/codecity/core/render/BlockRectTest.java`
- `core/src/test/java/io/codecity/core/render/CityMapTest.java`
- `core/src/test/java/io/codecity/core/render/CityRendererTest.java`
- `core/src/test/java/io/codecity/core/render/GroundsTest.java`
- `core/src/test/java/io/codecity/core/render/HeadingTest.java`
- `core/src/test/java/io/codecity/core/render/MapViewTest.java`
- `core/src/test/java/io/codecity/core/render/ReliefTest.java`
- `core/src/test/java/io/codecity/core/render/ShortenedTest.java`
- `core/src/test/java/io/codecity/core/render/SkinTest.java`
- `core/src/test/java/io/codecity/core/render/WallSpaceTest.java`
- `core/src/test/java/io/codecity/core/scan/ManifestParserTest.java`
- `core/src/test/java/io/codecity/core/settings/AgeFadeTest.java`
- `core/src/test/java/io/codecity/core/settings/AgingTest.java`
- `core/src/test/java/io/codecity/core/settings/AllayLookTest.java`
- `core/src/test/java/io/codecity/core/settings/GroundNameTest.java`
- `core/src/test/java/io/codecity/core/settings/NameFadeTest.java`
- `core/src/test/java/io/codecity/core/settings/SettingsLoaderTest.java`
- `core/src/test/java/io/codecity/core/settings/SkyChangeTest.java`
- `core/src/test/java/io/codecity/core/settings/SkyDayTest.java`
- `core/src/test/java/io/codecity/core/settings/WildLookTest.java`
- `core/src/test/java/io/codecity/core/settings/WorldSettingsTest.java`
- `core/src/test/java/io/codecity/core/store/CityStoreTest.java`
- `core/src/test/java/io/codecity/core/tree/FlightTest.java`
- `core/src/test/java/io/codecity/core/tree/ForestTest.java`
- `core/src/test/java/io/codecity/core/tree/MoonlightTest.java`
- `core/src/test/java/io/codecity/core/tree/SpiralTest.java`
- `core/src/test/java/io/codecity/core/tree/TreeTest.java`
- `core/src/test/resources/junit-platform.properties`
- `core/src/test/resources/parity/hues.json`
- `core/src/test/resources/parity/icons.json`
- `core/src/test/resources/parity/one-file.json`
- `editor/build.gradle`
- `editor/src/gametest/java/io/codecity/editor/UseTheEditor.java`
- `editor/src/gametest/java/io/codecity/editor/WorkshopGameTest.java`
- `editor/src/gametest/resources/fabric.mod.json`
- `editor/src/main/resources/assets/codecity-editor/blockstates/ground.json`
- `editor/src/main/resources/assets/codecity-editor/models/block/ground.json`
- `editor/src/main/resources/codecity-editor.mixins.json`
- `editor/src/main/resources/fabric.mod.json`
- `gradle.properties`
- `gradle/wrapper/gradle-wrapper.properties`
- `mod/build.gradle`
- `mod/src/gametest/java/io/codecity/mod/CityBuildingsGameTest.java`
- `mod/src/gametest/java/io/codecity/mod/CityWorldsGameTest.java`
- `mod/src/gametest/java/io/codecity/mod/FakeCodeCity.java`
- `mod/src/gametest/java/io/codecity/mod/LookAround.java`
- `mod/src/gametest/java/io/codecity/mod/TestCities.java`
- `mod/src/gametest/java/io/codecity/mod/TestPlayer.java`
- `mod/src/gametest/java/io/codecity/mod/TravelGameTest.java`
- `mod/src/gametest/java/io/codecity/mod/mixin/GameTestServerMixin.java`
- `mod/src/gametest/java/io/codecity/mod/pack/BuilderGameTest.java`
- `mod/src/gametest/resources/codecity-test.mixins.json`
- `mod/src/gametest/resources/fabric.mod.json`
- `mod/src/main/resources/assets/codecity/font/map.json`
- `mod/src/main/resources/assets/codecity/lang/en_us.json`
- `mod/src/main/resources/assets/codecity/shaders/core/city_river.fsh`
- `mod/src/main/resources/assets/codecity/shaders/core/city_sky.fsh`
- `mod/src/main/resources/assets/codecity/shaders/core/city_sky.vsh`
- `mod/src/main/resources/assets/codecity/shaders/include/sky.glsl`
- `mod/src/main/resources/assets/codecity/sounds.json`
- `mod/src/main/resources/assets/codecity/textures/file-icons-license.txt`
- `mod/src/main/resources/assets/codecity/textures/file-icons.png.mcmeta`
- `mod/src/main/resources/assets/codecity/textures/symbols/license.txt`
- `mod/src/main/resources/assets/codecity/waypoint_style/folder.json`
- `mod/src/main/resources/assets/codecity/waypoint_style/gate.json`
- `mod/src/main/resources/assets/codecity/waypoint_style/gem.json`
- `mod/src/main/resources/assets/codecity/waypoint_style/portal.json`
- `mod/src/main/resources/codecity.accesswidener`
- `mod/src/main/resources/codecity.mixins.json`
- `mod/src/main/resources/data/codecity/dimension_type/city.json`
- `mod/src/main/resources/data/codecity/world_clock/city.json`
- `mod/src/main/resources/data/codecity/worldgen/biome/city.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/blue_flowers.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/crystals.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/eyeblossoms.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/fallen_logs.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/fireflies.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/glowing_ground.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/hill_crystals.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/lily_pads.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/marsh_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/moss_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/mushroom_patch.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/petals.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/pond_dripleaves.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/pond_reeds.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/pond_shore_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/sea_pickles.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/seagrass.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/shore_boulders.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/slope_boulders.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/teal_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/torchflowers.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/violet_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/wild_grass.json`
- `mod/src/main/resources/data/codecity/worldgen/feature/wildflowers.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/blue_flowers.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/crystals.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/eyeblossoms.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/fallen_logs.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/fireflies.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/glowing_ground.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/hill_crystals.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/lily_pads.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/marsh_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/marsh_reeds.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/moss_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/mushroom_patch.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/petals.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/pond_dripleaves.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/pond_far_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/pond_reeds.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/pond_shore_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/sea_pickles.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/seagrass.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/shore_boulders.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/slope_boulders.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/teal_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/torchflowers.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/violet_glade_plants.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/wild_grass.json`
- `mod/src/main/resources/data/codecity/worldgen/placed_feature/wildflowers.json`
- `mod/src/main/resources/data/codecity/worldgen/world_preset/codecity.json`
- `mod/src/main/resources/data/minecraft/tags/worldgen/world_preset/normal.json`
- `mod/src/main/resources/fabric.mod.json`
- `settings-coverage.json`
- `settings.gradle`
- `studio/README.md`
- `studio/day/build.gradle`
- `studio/day/src/main/resources/fabric.mod.json`
- `studio/day2/build.gradle`
- `studio/day2/src/main/resources/fabric.mod.json`
- `studio/grow/build.gradle`
- `studio/grow/src/gametest/resources/fabric.mod.json`
- `studio/judge/deco.txt`
- `studio/judge/medieval-ageing.txt`
- `studio/judge/medieval.txt`
- `studio/judge/neon-ageing.txt`
- `studio/judge/neon.txt`
- `studio/judge/tech.txt`
- `studio/judge/victorian.txt`
- `studio/night/build.gradle`
- `studio/night/src/main/resources/fabric.mod.json`
- `studio/photo/photo.gradle`
- `studio/photo/src/gametest/resources/fabric.mod.json`
- `studio/symbols/LICENSE`
- `update-modrinth.sh`

## Checked only by script (217)

The script opened every entry and block. I didn't look at each by eye. The comparison cities were only counted or looked at in part. Every style row is in `mod/src/main/resources/data/codecity/codecity/pack/`.

- `core/src/test/resources/parity/edge-files.json`
- `core/src/test/resources/parity/names.json`
- `core/src/test/resources/parity/nested-600.json`
- `core/src/test/resources/parity/weighted-200.json`
- `core/src/test/resources/parity/weighted-2000.json`
- `mod/src/main/resources/data/codecity/codecity/pack/deco.json`
- `mod/src/main/resources/data/codecity/codecity/pack/medieval.json`
- `mod/src/main/resources/data/codecity/codecity/pack/neon.json`
- `mod/src/main/resources/data/codecity/codecity/pack/tech.json`
- `mod/src/main/resources/data/codecity/codecity/pack/victorian.json`
- `mod/src/main/resources/data/codecity/structure/deco/avenue.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/avenue_end.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/balcony_house.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/bow_house.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/city_gate_11.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/city_gate_15.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/city_gate_5.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/city_gate_7.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/city_gate_9.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/corner_house.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/corner_house_low.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/court.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/crossing.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/doorway.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/empty.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/high_street.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/high_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/jar.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/lane.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/lane_end.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/low_lane.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/low_street.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/main_street.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/main_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/office.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/pavilion.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/plaza.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/plot.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/poster.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/stepped_house.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/street.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/sun_shop.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/terrace_house.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/tower.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/urn.nbt`
- `mod/src/main/resources/data/codecity/structure/deco/zigzag_house.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/cherry.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/crimson.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/dark_oak.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/jungle.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/mangrove.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/oak.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/pale_oak.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/spruce.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/bench/warped.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/garden.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/room.nbt`
- `mod/src/main/resources/data/codecity/structure/lobby/way_back.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/avenue.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/avenue_end.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/avenue_turned.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/bale.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/barrel.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/bothy.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/city_gate_11.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/city_gate_15.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/city_gate_5.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/city_gate_7.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/city_gate_9.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/cottage.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/crossing.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/doorway.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/empty.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/great_tower.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/hall.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/high_street.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/high_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/high_street_turned.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/hung_cloth.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/hut.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/inn.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/lane.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/lane_end.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/loft.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/low_lane.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/low_street.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/main_street.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/main_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/manor.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/painted_board.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/plaza.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/plot.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/pot.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/slim_house.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/street.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/tall_tower.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/tower.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/townhouse.nbt`
- `mod/src/main/resources/data/codecity/structure/medieval/turret_house.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/avenue.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/avenue_end.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/big_screen.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/blade.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/city_gate_11.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/city_gate_15.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/city_gate_5.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/city_gate_7.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/city_gate_9.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/crossing.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/crystal.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/crystal_works.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/crystal_works_tall.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/doorway.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/empty.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/fin_hall.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/glass_slope.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/glow_garden.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/hanging_garden.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/high_street.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/high_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/lane.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/lane_end.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/main_street.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/main_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/plant.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/plaza.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/plot.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/pod.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/round_top.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/sky_bridges.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/stacks.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/stacks_even.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/street.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/towers.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/towers_slim.nbt`
- `mod/src/main/resources/data/codecity/structure/neon/vine_wall.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/avenue.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/avenue_end.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/capsule.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/city_gate_11.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/city_gate_15.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/city_gate_5.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/city_gate_7.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/city_gate_9.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/crossed.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/crossing.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/doorway.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/drums.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/empty.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/gallery.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/glass_house.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/glass_house_low.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/high_street.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/high_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/lane.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/lane_end.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/lift_house.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/light.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/main_street.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/main_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/mast_hall.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/planter.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/plaza.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/plot.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/rounded.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/served.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/stair_house.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/street.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/vaults.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/vaults_low.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/wall_screen.nbt`
- `mod/src/main/resources/data/codecity/structure/tech/workshop.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/avenue.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/avenue_end.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/bay_house.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/bay_house_low.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/bay_tower.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/city_gate_11.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/city_gate_15.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/city_gate_5.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/city_gate_7.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/city_gate_9.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/corner_block.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/corner_shop.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/cottage.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/cottage_low.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/crossing.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/doorway.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/empty.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/flats.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/flower_tub.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/galleries.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/glasshouse.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/glasshouse_wide.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/high_street.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/high_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/kiosk.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/lane.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/lane_end.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/low_lane.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/low_street.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/main_street.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/main_street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/painted_advert.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/plaza.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/plot.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/porch_house.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/pot.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/shop.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/street.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/street_end.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/terrace.nbt`
- `mod/src/main/resources/data/codecity/structure/victorian/works.nbt`

## Drawn symbols, listed by name only (18)

The shapes were not checked.

- `studio/symbols/building-community.svg`
- `studio/symbols/building.svg`
- `studio/symbols/crown.svg`
- `studio/symbols/door-closed.svg`
- `studio/symbols/file-text.svg`
- `studio/symbols/file.svg`
- `studio/symbols/fire.svg`
- `studio/symbols/flag.svg`
- `studio/symbols/folder.svg`
- `studio/symbols/hourglass.svg`
- `studio/symbols/moon.svg`
- `studio/symbols/open.svg`
- `studio/symbols/package.svg`
- `studio/symbols/pencil.svg`
- `studio/symbols/sparkle.svg`
- `studio/symbols/star.svg`
- `studio/symbols/tree-pine.svg`
- `studio/symbols/trophy.svg`

## Pictures: only their size was checked (29)

No auditor looked at what is in them: their colors and shapes are fixed too. Most are 24 by 24 symbols; file-icons is 2048 by 768, sparkles 32 by 8, the map arrow 15 by 15, the marks on the bar 9 by 9, the editor floor 16 by 16, white 1 by 1.

- `editor/src/main/resources/assets/codecity-editor/textures/block/ground.png`
- `mod/src/main/resources/assets/codecity/textures/file-icons.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/folder_0.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/folder_1.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/folder_2.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/gate.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/gem.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/hud/locator_bar_dot/portal.png`
- `mod/src/main/resources/assets/codecity/textures/gui/sprites/map/move.png`
- `mod/src/main/resources/assets/codecity/textures/sparkles.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/building-community.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/building.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/crown.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/door-closed.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/file-text.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/file.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/fire.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/flag.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/folder.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/hourglass.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/moon.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/open.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/package.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/pencil.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/sparkle.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/star.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/tree-pine.png`
- `mod/src/main/resources/assets/codecity/textures/symbols/trophy.png`
- `mod/src/main/resources/assets/codecity/textures/white.png`

## Not covered by anyone (70)

Made by tools: leftovers of running Python, and the standard Gradle starter. Nothing of ours is written in them.

- `gradle/wrapper/gradle-wrapper.jar`
- `gradlew`
- `gradlew.bat`
- `studio/styles/deco/__pycache__/corner.cpython-313.pyc`
- `studio/styles/deco/__pycache__/court.cpython-313.pyc`
- `studio/styles/deco/__pycache__/deco.cpython-313.pyc`
- `studio/styles/deco/__pycache__/dkit.cpython-313.pyc`
- `studio/styles/deco/__pycache__/pack.cpython-313.pyc`
- `studio/styles/deco/__pycache__/rough.cpython-313.pyc`
- `studio/styles/deco/__pycache__/shapes.cpython-313.pyc`
- `studio/styles/deco/__pycache__/slab.cpython-313.pyc`
- `studio/styles/deco/__pycache__/stepped.cpython-313.pyc`
- `studio/styles/deco/__pycache__/tower.cpython-313.pyc`
- `studio/styles/deco/__pycache__/yard.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/arch.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/arch2.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/g.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/grow.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/h.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/k.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/kit.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/l.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/medieval.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/o.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/pack.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/roofs3.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/s.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/skin.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/street.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/t.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/u.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/v.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/w.cpython-313.pyc`
- `studio/styles/medieval/__pycache__/yard.cpython-313.pyc`
- `studio/styles/neon/__pycache__/b5.cpython-313.pyc`
- `studio/styles/neon/__pycache__/br4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/c4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/m4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/neon.cpython-313.pyc`
- `studio/styles/neon/__pycache__/nkit.cpython-313.pyc`
- `studio/styles/neon/__pycache__/p4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/pack.cpython-313.pyc`
- `studio/styles/neon/__pycache__/s4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/shapes.cpython-313.pyc`
- `studio/styles/neon/__pycache__/t4.cpython-313.pyc`
- `studio/styles/neon/__pycache__/yard.cpython-313.pyc`
- `studio/styles/shared/__pycache__/packing.cpython-313.pyc`
- `studio/styles/shared/__pycache__/yards.cpython-313.pyc`
- `studio/styles/tech/__pycache__/pack.cpython-313.pyc`
- `studio/styles/tech/__pycache__/rough.cpython-313.pyc`
- `studio/styles/tech/__pycache__/shapes.cpython-313.pyc`
- `studio/styles/tech/__pycache__/small.cpython-313.pyc`
- `studio/styles/tech/__pycache__/tall.cpython-313.pyc`
- `studio/styles/tech/__pycache__/tech.cpython-313.pyc`
- `studio/styles/tech/__pycache__/tkit.cpython-313.pyc`
- `studio/styles/tech/__pycache__/yard.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/block.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/flats.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/house.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/pack.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/shapes.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/terrace.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/victorian.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/villa.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/vkit.cpython-313.pyc`
- `studio/styles/victorian/__pycache__/yard.cpython-313.pyc`
- `studio/tools/__pycache__/games.cpython-313.pyc`
- `studio/tools/__pycache__/lobby.cpython-313.pyc`
- `studio/tools/__pycache__/look.cpython-313.pyc`
- `studio/tools/__pycache__/write.cpython-313.pyc`

## Given to the other auditors (357)

I did not check whether they covered each one.

- `core/src/main/java/io/codecity/core/city/AuthorColors.java`
- `core/src/main/java/io/codecity/core/city/AuthorShapes.java`
- `core/src/main/java/io/codecity/core/city/BuildingColors.java`
- `core/src/main/java/io/codecity/core/city/City.java`
- `core/src/main/java/io/codecity/core/city/CityBuilding.java`
- `core/src/main/java/io/codecity/core/city/CityFactory.java`
- `core/src/main/java/io/codecity/core/city/CityLoader.java`
- `core/src/main/java/io/codecity/core/city/CityStreet.java`
- `core/src/main/java/io/codecity/core/city/ColorStep.java`
- `core/src/main/java/io/codecity/core/city/FileFacts.java`
- `core/src/main/java/io/codecity/core/city/FileIcons.java`
- `core/src/main/java/io/codecity/core/city/FolderFacts.java`
- `core/src/main/java/io/codecity/core/city/MostCommon.java`
- `core/src/main/java/io/codecity/core/city/Picture.java`
- `core/src/main/java/io/codecity/core/city/StreetPlan.java`
- `core/src/main/java/io/codecity/core/city/Styles.java`
- `core/src/main/java/io/codecity/core/city/Wear.java`
- `core/src/main/java/io/codecity/core/city/WearWords.java`
- `core/src/main/java/io/codecity/core/client/CodeCityClient.java`
- `core/src/main/java/io/codecity/core/client/LoadException.java`
- `core/src/main/java/io/codecity/core/client/ReplyStream.java`
- `core/src/main/java/io/codecity/core/client/RepoAddress.java`
- `core/src/main/java/io/codecity/core/client/RepoSearch.java`
- `core/src/main/java/io/codecity/core/client/ScanProgress.java`
- `core/src/main/java/io/codecity/core/client/ScanSource.java`
- `core/src/main/java/io/codecity/core/client/SseReader.java`
- `core/src/main/java/io/codecity/core/layout/Axis.java`
- `core/src/main/java/io/codecity/core/layout/BuildingSize.java`
- `core/src/main/java/io/codecity/core/layout/CityLayout.java`
- `core/src/main/java/io/codecity/core/layout/Dimensions.java`
- `core/src/main/java/io/codecity/core/layout/Facing.java`
- `core/src/main/java/io/codecity/core/layout/LayoutEngine.java`
- `core/src/main/java/io/codecity/core/layout/Occupancy.java`
- `core/src/main/java/io/codecity/core/layout/PlacedBuilding.java`
- `core/src/main/java/io/codecity/core/layout/PlacedStreet.java`
- `core/src/main/java/io/codecity/core/layout/Rect.java`
- `core/src/main/java/io/codecity/core/layout/StartArea.java`
- `core/src/main/java/io/codecity/core/layout/StemSolver.java`
- `core/src/main/java/io/codecity/core/pack/Air.java`
- `core/src/main/java/io/codecity/core/pack/Badge.java`
- `core/src/main/java/io/codecity/core/pack/Choose.java`
- `core/src/main/java/io/codecity/core/pack/Eras.java`
- `core/src/main/java/io/codecity/core/pack/Grow.java`
- `core/src/main/java/io/codecity/core/pack/PackDraft.java`
- `core/src/main/java/io/codecity/core/pack/Palette.java`
- `core/src/main/java/io/codecity/core/pack/Shape.java`
- `core/src/main/java/io/codecity/core/pack/StreetEras.java`
- `core/src/main/java/io/codecity/core/pack/Timeline.java`
- `core/src/main/java/io/codecity/core/render/Ahead.java`
- `core/src/main/java/io/codecity/core/render/Benches.java`
- `core/src/main/java/io/codecity/core/render/BlockGrid.java`
- `core/src/main/java/io/codecity/core/render/BlockRect.java`
- `core/src/main/java/io/codecity/core/render/BlockSink.java`
- `core/src/main/java/io/codecity/core/render/CityMap.java`
- `core/src/main/java/io/codecity/core/render/CityRenderer.java`
- `core/src/main/java/io/codecity/core/render/Cover.java`
- `core/src/main/java/io/codecity/core/render/Grounds.java`
- `core/src/main/java/io/codecity/core/render/Heading.java`
- `core/src/main/java/io/codecity/core/render/Island.java`
- `core/src/main/java/io/codecity/core/render/MapView.java`
- `core/src/main/java/io/codecity/core/render/Plains.java`
- `core/src/main/java/io/codecity/core/render/Relief.java`
- `core/src/main/java/io/codecity/core/render/Room.java`
- `core/src/main/java/io/codecity/core/render/Shortened.java`
- `core/src/main/java/io/codecity/core/render/Skin.java`
- `core/src/main/java/io/codecity/core/render/Trees.java`
- `core/src/main/java/io/codecity/core/render/WallSpace.java`
- `core/src/main/java/io/codecity/core/render/Waters.java`
- `core/src/main/java/io/codecity/core/scan/Author.java`
- `core/src/main/java/io/codecity/core/scan/Commit.java`
- `core/src/main/java/io/codecity/core/scan/DirNode.java`
- `core/src/main/java/io/codecity/core/scan/FileNode.java`
- `core/src/main/java/io/codecity/core/scan/Manifest.java`
- `core/src/main/java/io/codecity/core/scan/ManifestFormatException.java`
- `core/src/main/java/io/codecity/core/scan/ManifestParser.java`
- `core/src/main/java/io/codecity/core/scan/MediaKind.java`
- `core/src/main/java/io/codecity/core/scan/RangeStat.java`
- `core/src/main/java/io/codecity/core/scan/TreeNode.java`
- `core/src/main/java/io/codecity/core/settings/AgeFade.java`
- `core/src/main/java/io/codecity/core/settings/Aging.java`
- `core/src/main/java/io/codecity/core/settings/AllayLook.java`
- `core/src/main/java/io/codecity/core/settings/ArrivalGlow.java`
- `core/src/main/java/io/codecity/core/settings/FileLabels.java`
- `core/src/main/java/io/codecity/core/settings/FogSettings.java`
- `core/src/main/java/io/codecity/core/settings/GemLook.java`
- `core/src/main/java/io/codecity/core/settings/GroundName.java`
- `core/src/main/java/io/codecity/core/settings/HoverLook.java`
- `core/src/main/java/io/codecity/core/settings/LayoutSettings.java`
- `core/src/main/java/io/codecity/core/settings/MapColors.java`
- `core/src/main/java/io/codecity/core/settings/MapLabels.java`
- `core/src/main/java/io/codecity/core/settings/NameFade.java`
- `core/src/main/java/io/codecity/core/settings/NameLook.java`
- `core/src/main/java/io/codecity/core/settings/PaletteSettings.java`
- `core/src/main/java/io/codecity/core/settings/PictureSettings.java`
- `core/src/main/java/io/codecity/core/settings/RainSky.java`
- `core/src/main/java/io/codecity/core/settings/SettingsLoader.java`
- `core/src/main/java/io/codecity/core/settings/SkyChange.java`
- `core/src/main/java/io/codecity/core/settings/SkyDay.java`
- `core/src/main/java/io/codecity/core/settings/SkyLook.java`
- `core/src/main/java/io/codecity/core/settings/SkySettings.java`
- `core/src/main/java/io/codecity/core/settings/StreetLook.java`
- `core/src/main/java/io/codecity/core/settings/TitleLook.java`
- `core/src/main/java/io/codecity/core/settings/TreeLook.java`
- `core/src/main/java/io/codecity/core/settings/WildLook.java`
- `core/src/main/java/io/codecity/core/settings/WorldSettings.java`
- `core/src/main/java/io/codecity/core/store/CityStore.java`
- `core/src/main/java/io/codecity/core/store/SafeFiles.java`
- `core/src/main/java/io/codecity/core/tree/CityTree.java`
- `core/src/main/java/io/codecity/core/tree/Flight.java`
- `core/src/main/java/io/codecity/core/tree/Forest.java`
- `core/src/main/java/io/codecity/core/tree/Litter.java`
- `core/src/main/java/io/codecity/core/tree/Moonlight.java`
- `core/src/main/java/io/codecity/core/tree/OldForest.java`
- `core/src/main/java/io/codecity/core/tree/Place.java`
- `core/src/main/java/io/codecity/core/tree/Spiral.java`
- `core/src/main/java/io/codecity/core/tree/Tree.java`
- `core/src/main/java/io/codecity/core/tree/TreeForm.java`
- `core/src/main/java/io/codecity/core/tree/Trip.java`
- `core/src/main/resources/codecity/settings-defaults.json`
- `core/src/main/resources/codecity/settings-minecraft.json`
- `core/src/main/resources/codecity/settings-own.json`
- `editor/src/main/java/io/codecity/editor/BlockPicker.java`
- `editor/src/main/java/io/codecity/editor/BuildingsTab.java`
- `editor/src/main/java/io/codecity/editor/CityFile.java`
- `editor/src/main/java/io/codecity/editor/EditorClient.java`
- `editor/src/main/java/io/codecity/editor/EditorMod.java`
- `editor/src/main/java/io/codecity/editor/EditorScreen.java`
- `editor/src/main/java/io/codecity/editor/Ground.java`
- `editor/src/main/java/io/codecity/editor/LabelsTab.java`
- `editor/src/main/java/io/codecity/editor/Look.java`
- `editor/src/main/java/io/codecity/editor/Night.java`
- `editor/src/main/java/io/codecity/editor/PackState.java`
- `editor/src/main/java/io/codecity/editor/PackTab.java`
- `editor/src/main/java/io/codecity/editor/PalettesTab.java`
- `editor/src/main/java/io/codecity/editor/Pictures.java`
- `editor/src/main/java/io/codecity/editor/PreviewTab.java`
- `editor/src/main/java/io/codecity/editor/SettingsTab.java`
- `editor/src/main/java/io/codecity/editor/Ui.java`
- `editor/src/main/java/io/codecity/editor/Workshop.java`
- `editor/src/main/java/io/codecity/editor/WorldView.java`
- `editor/src/main/java/io/codecity/editor/mixin/ClientLevelMixin.java`
- `mod/src/main/java/io/codecity/mod/Allays.java`
- `mod/src/main/java/io/codecity/mod/ArchSounds.java`
- `mod/src/main/java/io/codecity/mod/ArrivalShimmer.java`
- `mod/src/main/java/io/codecity/mod/Atlas.java`
- `mod/src/main/java/io/codecity/mod/AtlasScreen.java`
- `mod/src/main/java/io/codecity/mod/BlockLetters.java`
- `mod/src/main/java/io/codecity/mod/Card.java`
- `mod/src/main/java/io/codecity/mod/CityAir.java`
- `mod/src/main/java/io/codecity/mod/CityBats.java`
- `mod/src/main/java/io/codecity/mod/CityBuildings.java`
- `mod/src/main/java/io/codecity/mod/CityChunkGenerator.java`
- `mod/src/main/java/io/codecity/mod/CityDay.java`
- `mod/src/main/java/io/codecity/mod/CityDrawing.java`
- `mod/src/main/java/io/codecity/mod/CityForest.java`
- `mod/src/main/java/io/codecity/mod/CityGuests.java`
- `mod/src/main/java/io/codecity/mod/CityIcons.java`
- `mod/src/main/java/io/codecity/mod/CityLand.java`
- `mod/src/main/java/io/codecity/mod/CityLife.java`
- `mod/src/main/java/io/codecity/mod/CityMapSent.java`
- `mod/src/main/java/io/codecity/mod/CityMaps.java`
- `mod/src/main/java/io/codecity/mod/CityName.java`
- `mod/src/main/java/io/codecity/mod/CityPicture.java`
- `mod/src/main/java/io/codecity/mod/CityPictures.java`
- `mod/src/main/java/io/codecity/mod/CitySky.java`
- `mod/src/main/java/io/codecity/mod/CityStreets.java`
- `mod/src/main/java/io/codecity/mod/CityTitle.java`
- `mod/src/main/java/io/codecity/mod/CityTouch.java`
- `mod/src/main/java/io/codecity/mod/CityTravel.java`
- `mod/src/main/java/io/codecity/mod/CityWorlds.java`
- `mod/src/main/java/io/codecity/mod/CodeCityMod.java`
- `mod/src/main/java/io/codecity/mod/CodeCityModClient.java`
- `mod/src/main/java/io/codecity/mod/ColoredAllay.java`
- `mod/src/main/java/io/codecity/mod/Discoveries.java`
- `mod/src/main/java/io/codecity/mod/Drifts.java`
- `mod/src/main/java/io/codecity/mod/FileCard.java`
- `mod/src/main/java/io/codecity/mod/FloatingLabel.java`
- `mod/src/main/java/io/codecity/mod/Friends.java`
- `mod/src/main/java/io/codecity/mod/FriendsSent.java`
- `mod/src/main/java/io/codecity/mod/GemRenderer.java`
- `mod/src/main/java/io/codecity/mod/GemShape.java`
- `mod/src/main/java/io/codecity/mod/GrassColor.java`
- `mod/src/main/java/io/codecity/mod/GroundNameRenderer.java`
- `mod/src/main/java/io/codecity/mod/Hover.java`
- `mod/src/main/java/io/codecity/mod/IconRenderer.java`
- `mod/src/main/java/io/codecity/mod/Journey.java`
- `mod/src/main/java/io/codecity/mod/KnowsItsMap.java`
- `mod/src/main/java/io/codecity/mod/Landmarks.java`
- `mod/src/main/java/io/codecity/mod/Layers.java`
- `mod/src/main/java/io/codecity/mod/LetterColors.java`
- `mod/src/main/java/io/codecity/mod/LiveMouse.java`
- `mod/src/main/java/io/codecity/mod/LobbyCats.java`
- `mod/src/main/java/io/codecity/mod/MapDrawer.java`
- `mod/src/main/java/io/codecity/mod/MapGround.java`
- `mod/src/main/java/io/codecity/mod/MapMarks.java`
- `mod/src/main/java/io/codecity/mod/MapPage.java`
- `mod/src/main/java/io/codecity/mod/MapRoom.java`
- `mod/src/main/java/io/codecity/mod/MapScreen.java`
- `mod/src/main/java/io/codecity/mod/MapTip.java`
- `mod/src/main/java/io/codecity/mod/MapTravel.java`
- `mod/src/main/java/io/codecity/mod/Mist.java`
- `mod/src/main/java/io/codecity/mod/NamedBlocks.java`
- `mod/src/main/java/io/codecity/mod/Nearest.java`
- `mod/src/main/java/io/codecity/mod/Outline.java`
- `mod/src/main/java/io/codecity/mod/PictureFile.java`
- `mod/src/main/java/io/codecity/mod/PictureRenderer.java`
- `mod/src/main/java/io/codecity/mod/PlaceName.java`
- `mod/src/main/java/io/codecity/mod/Safely.java`
- `mod/src/main/java/io/codecity/mod/ShaderSky.java`
- `mod/src/main/java/io/codecity/mod/Shaders.java`
- `mod/src/main/java/io/codecity/mod/StreetNameRenderer.java`
- `mod/src/main/java/io/codecity/mod/StreetSounds.java`
- `mod/src/main/java/io/codecity/mod/Tesseract.java`
- `mod/src/main/java/io/codecity/mod/WildPlants.java`
- `mod/src/main/java/io/codecity/mod/WorldRules.java`
- `mod/src/main/java/io/codecity/mod/mixin/AllayRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/BatMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/ClientLevelMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/FirstPersonHandsMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/FogRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/HudMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/InventoryChangeTriggerMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/LevelMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/LevelRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/LivingEntityRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/MapRenderStateMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/MapRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/MinecraftServerAccessor.java`
- `mod/src/main/java/io/codecity/mod/mixin/OctreeMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/PlayerSpawnFinderMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/PortalsMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/SectionOcclusionGraphMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/ServerLevelMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/SingleQuadParticleMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/SkyRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/SnowMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/WorldBorderRendererMixin.java`
- `mod/src/main/java/io/codecity/mod/mixin/WorldOpenFlowsMixin.java`
- `mod/src/main/java/io/codecity/mod/pack/AirNames.java`
- `mod/src/main/java/io/codecity/mod/pack/Billboards.java`
- `mod/src/main/java/io/codecity/mod/pack/Builder.java`
- `mod/src/main/java/io/codecity/mod/pack/Building.java`
- `mod/src/main/java/io/codecity/mod/pack/BuildingPack.java`
- `mod/src/main/java/io/codecity/mod/pack/Exposed.java`
- `mod/src/main/java/io/codecity/mod/pack/Held.java`
- `mod/src/main/java/io/codecity/mod/pack/Hung.java`
- `mod/src/main/java/io/codecity/mod/pack/Packs.java`
- `mod/src/main/java/io/codecity/mod/pack/Turned.java`
- `studio/grow/src/gametest/java/io/codecity/studio/Check.java`
- `studio/grow/src/gametest/java/io/codecity/studio/GrowPlots.java`
- `studio/night/src/main/resources/assets/minecraft/shaders/core/sky.fsh`
- `studio/night/src/main/resources/assets/minecraft/shaders/core/sky.vsh`
- `studio/night/src/main/resources/assets/minecraft/shaders/core/stars.vsh`
- `studio/night/src/main/resources/data/minecraft/dimension_type/overworld.json`
- `studio/photo/src/gametest/java/io/codecity/studio/Photo.java`
- `studio/styles/deco/boards.py`
- `studio/styles/deco/corner.py`
- `studio/styles/deco/court.py`
- `studio/styles/deco/deco.py`
- `studio/styles/deco/dkit.py`
- `studio/styles/deco/pack.py`
- `studio/styles/deco/rough.py`
- `studio/styles/deco/shapes.py`
- `studio/styles/deco/slab.py`
- `studio/styles/deco/small.py`
- `studio/styles/deco/stepped.py`
- `studio/styles/deco/street.py`
- `studio/styles/deco/tower.py`
- `studio/styles/medieval/arch.py`
- `studio/styles/medieval/arch2.py`
- `studio/styles/medieval/boards.py`
- `studio/styles/medieval/bothy.py`
- `studio/styles/medieval/g.py`
- `studio/styles/medieval/gable.py`
- `studio/styles/medieval/grow.py`
- `studio/styles/medieval/h.py`
- `studio/styles/medieval/inn.py`
- `studio/styles/medieval/k.py`
- `studio/styles/medieval/l.py`
- `studio/styles/medieval/loft.py`
- `studio/styles/medieval/medieval.py`
- `studio/styles/medieval/o.py`
- `studio/styles/medieval/pack.py`
- `studio/styles/medieval/roofs3.py`
- `studio/styles/medieval/s.py`
- `studio/styles/medieval/skin.py`
- `studio/styles/medieval/small.py`
- `studio/styles/medieval/street.py`
- `studio/styles/medieval/t.py`
- `studio/styles/medieval/turret.py`
- `studio/styles/medieval/u.py`
- `studio/styles/medieval/v.py`
- `studio/styles/medieval/w.py`
- `studio/styles/neon/b5.py`
- `studio/styles/neon/boards.py`
- `studio/styles/neon/br4.py`
- `studio/styles/neon/c4.py`
- `studio/styles/neon/m4.py`
- `studio/styles/neon/neon.py`
- `studio/styles/neon/nkit.py`
- `studio/styles/neon/p4.py`
- `studio/styles/neon/pack.py`
- `studio/styles/neon/s4.py`
- `studio/styles/neon/shapes.py`
- `studio/styles/neon/small.py`
- `studio/styles/neon/street.py`
- `studio/styles/neon/t4.py`
- `studio/styles/shared/kit.py`
- `studio/styles/shared/packing.py`
- `studio/styles/shared/streets.py`
- `studio/styles/tech/boards.py`
- `studio/styles/tech/little.py`
- `studio/styles/tech/middle.py`
- `studio/styles/tech/pack.py`
- `studio/styles/tech/rough.py`
- `studio/styles/tech/shapes.py`
- `studio/styles/tech/small.py`
- `studio/styles/tech/street.py`
- `studio/styles/tech/tall.py`
- `studio/styles/tech/tech.py`
- `studio/styles/tech/tkit.py`
- `studio/styles/victorian/block.py`
- `studio/styles/victorian/boards.py`
- `studio/styles/victorian/flats.py`
- `studio/styles/victorian/house.py`
- `studio/styles/victorian/middle.py`
- `studio/styles/victorian/pack.py`
- `studio/styles/victorian/shapes.py`
- `studio/styles/victorian/slim.py`
- `studio/styles/victorian/street.py`
- `studio/styles/victorian/terrace.py`
- `studio/styles/victorian/tiny.py`
- `studio/styles/victorian/victorian.py`
- `studio/styles/victorian/villa.py`
- `studio/styles/victorian/vkit.py`
- `studio/tools/backs.py`
- `studio/tools/common.py`
- `studio/tools/corner.py`
- `studio/tools/flat.py`
- `studio/tools/games.py`
- `studio/tools/gates.py`
- `studio/tools/grow.py`
- `studio/tools/lobby.py`
- `studio/tools/look.py`
- `studio/tools/loose.py`
- `studio/tools/markers.py`
- `studio/tools/nbt.py`
- `studio/tools/pack.py`
- `studio/tools/plain.py`
- `studio/tools/roads.py`
- `studio/tools/sheet.py`
- `studio/tools/sparkles.py`
- `studio/tools/standing.py`
- `studio/tools/street.py`
- `studio/tools/symbols.py`
- `studio/tools/views.py`
- `studio/tools/write.py`
