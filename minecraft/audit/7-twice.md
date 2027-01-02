# The same thing done twice

Read across all files, not against CITY.md. 36 findings, the biggest wins first. Paths: `C:` is `core/src/main/java/io/codecity/core/`, `M:` is `mod/src/main/java/io/codecity/mod/`, `E:` is `editor/src/main/java/io/codecity/editor/`, `T:` is `studio/tools/`, `S:` is `studio/styles/shared/`.

"Visible" means someone in the city (or in the editor, where said) sees or hears the difference. "Intended" is my judgement from the comments and CITY.md, not something anyone told me.

**What SYSTEM.md lists as shared, and what it is today**

| Shared part                | Exists                          | Who goes around it                                                                                                                                             |
| -------------------------- | ------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Scale                      | yes                             | the web app's sizing is still beside it, unused (12). Turning a share into a step is done 13 times (13). The map's zoom has a log scale of its own, twice (20) |
| Wear                       | yes                             | the map has its own "what a ruin keeps" (6)                                                                                                                    |
| Nearest                    | yes                             | bats, landmarks (4). Fading by distance is done again in 4 more places (5)                                                                                     |
| What each thing stands for | partly                          | the picking of a street's era, gate and wear is worked out 3 times per city (2)                                                                                |
| Placing                    | no                              | 7 ways (7)                                                                                                                                                     |
| Patches                    | partly (`Shape.wave`, `Drifts`) | 3 more kinds of patch, and the numbers of the noises are kept apart by hand (8)                                                                                |
| Names                      | partly (`FloatingLabel`)        | each name still works out its own size (3)                                                                                                                     |
| Coming and going           | no                              | 13 ways (1)                                                                                                                                                    |
| Who wins                   | no                              | 2 orders, and 7 answers to "which street is this" (9)                                                                                                          |
| Sky                        | partly                          | nothing found twice in Java. I did not read the shader files                                                                                                   |

## Part 1. The big ones

### 1. Coming and going: 13 ways to fade, each with its own clock

| Where                                                                               | How it moves                                                               | If the time is 0           |
| ----------------------------------------------------------------------------------- | -------------------------------------------------------------------------- | -------------------------- |
| `M:Hover.java:75-84`                                                                | evenly, a time in and a time out, by the frame                             | there at once              |
| `M:GroundNameRenderer.java:139`                                                     | evenly, same time both ways, by the frame                                  | divides by 0.001           |
| `M:Landmarks.java:100,106,235`                                                      | evenly, by the game tick. The slide is drawn between ticks, the fade isn't | at once                    |
| `M:MapMarks.java:65,129`                                                            | evenly, by key, for names and icons of the map                             | at once                    |
| `M:FileCard.java:275,286`                                                           | evenly, then bent: `(1-t)²`                                                | at once, or at least 0.001 |
| `M:CityTitle.java:45,70`                                                            | in, stay, out, by ticks. Two formulas for its two ends                     | at once                    |
| `C:settings/ArrivalGlow.java:11`                                                    | out only, `t²`                                                             | gone                       |
| `M:Allays.java:625`                                                                 | grows in, never shrinks out. Uses Hover's time                             | at once                    |
| `M:CityLife.java:189` (light 103, fog 184, and the hum at `M:StreetSounds.java:51`) | a share of what is left, each tick                                         | at once                    |
| `M:CityName.java:108`                                                               | a share of what is left, by the frame (`1-exp(-speed·dt)`)                 |                            |
| `M:GroundNameRenderer.java:133`                                                     | a share of what is left, by the frame (`min(1, speed·dt)`)                 |                            |
| `M:CityTouch.java:193`                                                              | +2 or -1 light step every 2 ticks                                          |                            |
| `M:Friends.java:22`                                                                 | slides between two messages                                                |                            |

**How they differ.** Visible: cards slow down towards their place, hover and landmarks don't, and the landmark's color changes 20 times a second while its slide is smooth. The one setting "Fading" already moves ten of these times together (`settings.json`, `LANDMARKS.SLIDE`), so they are meant to feel alike. `GroundNameRenderer.java:133` also depends on the frame rate in a way `CityName.java:108` avoids.

**One piece.** `C:settings/Fade.java`: `step(now, wanted, seconds in, seconds out, passed)` for the ones with an end, and `near(now, wanted, seconds, passed)` for the ones that follow something. Beside it in the mod a small `Fades<K>` that keeps one value for each thing by key (Hover's map, Landmarks' map and `MapMarks.Fading` are the same class written three times) and one clock for a frame, instead of the `last` in Hover, GroundNameRenderer, MapMarks, Allays, CityName and FileCard.
**Keep apart:** `CityTouch` (real light blocks have whole steps) and `Friends` (fills gaps in the network, nothing comes or goes).

### 2. What a street is gets worked out three times for every city

`M:CityStreets.java:110` (the constructor), `:176` (`gates`) and `:193` (`gateDepths`) each run `StreetPlan.of(city)`, `times()`, `busy()` and then `drawing()` and `entrance()` for every street. `M:CityDrawing.java` calls two of them one after the other. Under those, every file walks up all its folders twice, in `C:city/FolderFacts.java:67` and `C:pack/StreetEras.java:20`, and `C:city/CityFactory.java:120,128` adds up a third set (files right in it, lately).

**How they differ.** `gateDepths` asks for a gate on a road 256 long, the other two on the real road. So the gate whose room was kept and the gate that stands there are two choices that only usually agree. Visible if they ever don't: a gate that is deeper or shallower than its gap. The 256 is intended, the second choice is not.

**One piece.** `M:StreetStyles` (one list, made once per city): for each street its plan, era, badge, gate, air and wear. `CityStreets`, `CityBuildings`, `CityMaps`, the map and the layout read it. And one walk up the folders in core (`C:city/Folders.java`) that gives files, folders, average wear, usual day, most common era and lately.
This is the biggest saving in time too, as it happens at every build of a city.

### 3. How big a name is: one rule written five times

"As big as asked, no wider than its room, no more than this share of the screen" is in `M:IconRenderer.java:149-164` (doors), `M:StreetNameRenderer.java:61-76`, `M:PlaceName.java:58-74`, `M:GroundNameRenderer.java:111-115` and `C:settings/NameLook.java:31` (the city). All five use `CityName.screenWide()`.

**How they differ, all visible:** a long file name loses its middle, a long street name gets smaller, the lobby's name gets smaller, the name on the ground gets smaller and also grows with height. Losing the middle at a door is intended (names there have one size). The rest is the same rule by accident written differently.
Also: `SHOWN` for street names also turns off the lobby's name (`PlaceName.java:60`), and the lobby's name fades by the street names' rule (`:75`), because it has no values of its own.

**One piece.** A record `C:settings/NameRule(size, room, screen, growsFrom, fade, shortens)` with `tall(wide, away, screenWide, roomHere)`. `FloatingLabel` takes the rule and does the rest. Each name only gives values, as SYSTEM.md part 6 says. Settings: one group per name with the same keys, in place of `ROOM`, `SCREEN`, `SIZE` read by a dozen or so getters in `SettingsLoader.java:212-262,908-960`.

### 4. Too many at once: two things go around Nearest

- `M:CityBats.java:54-65`: sorts all worn buildings itself, those behind someone last, and takes the same `mostShown()`. It measures on the ground to the nearest wall, `Nearest` to the middle and with height. Runs on the server, which has no picture, so `Nearest.of` can't be called there as it is.
- `M:Landmarks.java:307-316`: nearest first, divided by how much is in a folder, up to 8. SYSTEM.md lists landmarks under this part.
- `M:Allays.java:259-264` and `M:PictureRenderer.java:174,178` both ask twice, once for what is in the picture and once for all around, and join the two lists. So up to 200 of each are kept.

**Visible:** a bat behind you can take a place while `Nearest` says what is behind doesn't count. With 100 places that is rare.

**One piece.** Split `Nearest`: the picking in core (`C:render/Nearest.java`: things, distance, is it in view, how many, how the order is weighed) and the fading and the frustum in the mod. Bats and landmarks give their own distance and weight. Add `aroundToo` for the two that ask twice.

### 5. Fading with distance: five rules, multiplied with each other

`M:Nearest.java:53` (the last tenth), `C:settings/NameFade.java:16` (from, to, faint), `C:settings/AllayLook.java:101` (the second half of the way), `C:settings/MapColors.java:49` and `M:MapPage.java:254` (`2·(a/b-1)`, the same shape for small things on the map), `M:StreetNameRenderer.java:91` (close up), and the air of streets, `1 - away/reach`, at `M:CityLife.java:111,132,182` and `M:StreetSounds.java:83`.

**How they differ.** Icons, doors and street names are `Nearest × NameFade`. Trees take the smaller of the two (`Allays.java:500`). Icons are also measured by `Nearest` with the larger of across and up, and flying allays as a straight line. Visible: the edge of what you see is soft for icons and a different softness for sparkles. Not intended, as "Seen from" moves them together.

**One piece.** `NameFade` becomes the one fade by distance (`C:settings/Far.java`: from, to, left), used by all of these. `Nearest` returns a distance, and the caller's `Far` is limited by where the list ends, so nothing is multiplied twice.

### 7. Placing things with room between them: seven searches

| Where                                      | How it looks for a place                                                                 | How many                            |
| ------------------------------------------ | ---------------------------------------------------------------------------------------- | ----------------------------------- |
| `C:render/Benches.java:80-95`              | 400 tries at random for each                                                             | 8 for each 100 blocks of radius     |
| `C:render/Waters.java:209`                 | 24 tries around the edge, smaller each time                                              | fixed, fewer on an island under 100 |
| `M:CityStreets.java:533`                   | every spot once, in an order that never changes                                          | so many on each block of street     |
| `C:render/Island.java:345,418,433`         | one for each square, moved about inside it. Written three times (gems, lights, crystals) | one a square                        |
| `C:tree/OldForest.java:45`                 | evenly along an outline                                                                  | by length                           |
| `M:WildPlants.java:57`                     | at random in each chunk, by patches                                                      | so many a chunk                     |
| `C:render/CityRenderer.java:346` (puddles) | every block that passes five checks of distance                                          | as many as pass                     |

**How they differ.** Only the street's way fits CITY.md as it is now ("tried in an order that never changes, until there are enough or no room is left"). A bench that fails 400 times is silently missing, which is visible on a small island and not intended.

**One piece.** `C:render/Placer.java`: candidate spots, in an order by a steady number, a check, a distance from each other and from other things, and how many for so much land. Benches, ponds and things on streets use it first. The three in `Island` become one `Scattered(size of a square, which one)`, also used by `Palette.patchAt` (`C:pack/Palette.java:228`), which is the same idea in 3D.
**Keep apart:** `Forest` (thousands of trees with sizes, near their own street) and the puddles, which are a patch and not placed.

### 8. Patches: four kinds of noise, and numbers kept apart by hand

- `M:Drifts.java:22` is the shared one, reached through `Plains.Shape.wave` (`C:render/Plains.java:44`).
- `C:tree/Litter.java:38-55` makes its own soft noise from scratch.
- `C:pack/Palette.java:228` makes round patches of its own, and `T:roads.py:20-45` has a Python copy of it with another random number (see 22).
- Turning a wave into "this much of the land, with soft edges" is done by `M:Drifts.java:39`, `C:render/Cover.java:94` and `C:render/Island.java:369`, each with its own bend.
- Each wave has a number so that no two are alike (`Plains.java:41`), but the numbers are spread over five files: Island 1 to 9, Waters 11 and 12, Cover 13, 14, 17, 19, 20, CityRenderer 15, 16, 18, Drifts 7. **7 is used twice**, by the rock's patches (`Island.java:50`) and the color of the grass (`Drifts.java:13`). Not visible, as they have other sizes, but it is the mistake a hand-kept list makes.

**One piece.** An enum `C:render/Patch.java` with each patch's name, width, share and softness, which gives `at(x, z)` from 0 to 1. `Drifts.at` is its formula. Litter and Cover use it. The round patches on walls stay their own (one block must be wholly in or out).

### 9. Which street is this, and who wins

| Where                             | Which street it says                                                                                    |
| --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `M:GroundNameRenderer.java:85`    | the one you are on, kept while you are on it, else the nearest, the narrower in a tie. The plaza counts |
| `M:Landmarks.java:346` and `:281` | all you are on, the smallest first. The plaza counts                                                    |
| `M:FileCard.java:178`             | the one pointed at, the smallest first. The plaza counts                                                |
| `M:CityLife.java:156`             | the nearest in 3D, the first in the list in a tie. The plaza does **not** count                         |
| `M:StreetNameRenderer.java:141`   | on its road, past the gate and not over it. The plaza does not count                                    |
| `M:WildPlants.java:84`            | nearest to its untrimmed rectangle                                                                      |
| `M:MapTravel.java:146-149`        | the first whose road holds the spot                                                                     |

**Visible:** on the plaza the ground says you are on the main street, while the fog, the air, the light and the music treat you as beside it and fade with the distance to its gate (reach 16, and the plaza is about 28 deep). "The smaller where two meet" can hardly happen any more: `C:city/StreetPlan.java:51` already cuts each road off at its parent, so two roads only share an edge.

Apart from that, two places each decide who wins when several things are under the mouse: `M:FileCard.java:122-146` (a creature, the gem, then a tree, a building or a name) and `M:MapScreen.java:292-348` (a pin, then the nearest of building, tree and road). `M:Discoveries.java` is about ties and is fine.

**One piece.** `CityIcons.streetAt(x, z)` and `CityIcons.nearestStreet(x, y, z)` on the city you are in, used by all of them, with one answer to whether the plaza belongs to the main street. And one `Target` order (creature, gem, tree, name, building, road) in one place for the card and the map.

### 10. Ten ways for the editor to add its own city

`alsoShow`, `alsoOn`, `alsoOver`, `clearWhen`, `show`: `M:Allays.java:143`, `M:CityLife.java:89`, `M:CityAir.java:33`, `M:CityDay.java:31`, `M:CitySky.java:76`, `M:GemRenderer.java:87`, `M:Hover.java:33`, `M:IconRenderer.java:76`, `M:PictureRenderer.java:134`, `M:StreetNameRenderer.java:47`. Nearly all are filled in `E:EditorClient.java:78-87` from the same `PreviewTab` (the sky's in `E:Night.java:20`). In the mod that is 10 fields and 10 joined lists.

The same scattering on the receiving side: what the server sent is held in `M:IconRenderer.java` (`city`), `M:Allays.java` (`forest`), `M:MapDrawer.java` (`CITIES`) and `M:Friends.java`, each with its own "is this the world I'm in" (`IconRenderer.java:94`, `Allays.java:239`, `MapDrawer.java`) and its own cleaning up on leaving. The comment "Another world's cities have the same numbers" is there three times.

**Not visible.** But `Allays.java:244` has to ask `IconRenderer` too, because the two don't arrive together.

**One piece.** `M:Here.java`: the one place that holds the icons, forest, map and friends of the city you are in, forgets them, and can be given another source. The editor gives it one `CityIcons` and one `CityForest`. Every renderer asks `Here`. The time of day and the fog stay two switches beside it.

## Part 2. Medium

### 11. One thing, sent twice, and matched up by its rectangle

`CityIcons.Icon` (`M:CityIcons.java:141`) and `CityMap.House` (`C:render/CityMap.java:49`) both hold a file's ground, type icon, wear and color. `CityIcons.Street` and `CityMap.Street` both hold a street's road, name, era and wear. The big map then finds one from the other by comparing rectangles: `M:MapScreen.java:275,300-318,355`, and so do the finds (`M:CityIcons.java:386`, `Find.at`). The color of the era travels as text in one and as a number in the other.
Each has its own codec for a rectangle: `BASE` with short numbers (`CityIcons.java:45`) and `RECT` with whole ones (`CityMapSent.java:19`). Short ones cost 5 bytes for every number below 0, which is most of a city.

**One piece.** One `Codecs` class in the mod (rectangle, enum by its place, "null if unknown"). Houses and streets carry their path, and a find says which thing it is (kind and path or commit), so nothing is matched by shape. Whether the map can be made from the icons alone in a city you are in is worth trying, but the atlas needs the map without them.

### 12. The web app's own sizing is still there beside Scale

`C:layout/Dimensions.java:39-47,63-75,80-90` do it the web app's way when `repo()` is null. The only caller in the game is `C:city/CityFactory.java:49`, which always sets it. Only tests use the rest (`SettingsLoader.layoutDefaults`, `LayoutParityTest`, `DimensionsTest`).
With it go `LayoutSettings.Tier.minDescendants`, `fullHeightLines`, `fullWidthKb`, `RangeStat`, `Manifest.lines` and `bytes`, their part of `ManifestParser`, `clamp01`, and `min_descendants` in `settings.json`. The tip of "Street widths" in the editor still explains streets by it ("per descendant-count tier"), which is no longer true.

### 13. From a share to one of several: 13 times

"How far along, so which of these": `C:layout/Dimensions.java:41`, `C:render/CityRenderer.java:394,419`, `C:render/Island.java:319,331,362`, `C:settings/TreeLook.java:83`, `C:pack/Palette.java:173`, `M:Allays.java:740`, `M:FileCard.java:529,530,559`, `C:city/WearWords.java:38`.

**Visible in one place:** the three words for how wide a tree is and how big an allay is split the scale in equal thirds (`529`, `559`), one by `size - 0.01` and the other by a limit. How grown a tree is keeps its last word for exactly 100% (`530`), which its comment says is intended.

**One piece.** `C:settings/Steps.java`: `in(list, share)`. Used by all but the last.

### 14. Mixing colors: 5 versions

`C:settings/GemLook.java:59`, `C:settings/MapColors.java:83`, `C:settings/SkyLook.java:39`, `M:LetterColors.java:32` and the game's own `ARGB.srgbLerp` (used in Hover, FileCard, Card, MapPage and others). The first three are the same line by line, except that MapColors makes it solid. Making a color duller is in `C:settings/AgeFade.java:16` and `C:settings/RainSky.java:41`, one around the middle of the lightest and darkest part and the other around the average of the three.

Reading a color from text is done 7 times: `SettingsLoader.java:903`, `BuildingColors.java:75`, `M:CityLife.java:117`, `M:CityMaps.java:123`, `M:FileCard.java:479`, `M:MapScreen.java:507`, `E:SettingsTab.java:200`. Three of those are the same whole rule, "the era's color, or else that of the bar". Checking that it is a color is done 3 times (`Air.java:19`, `Badge.java:12`, `WorldSettings.java:204`).

**One piece.** `C:settings/Rgb.java`: `of(text)`, `check`, `mix`, `duller`. And `Badge.rgb(or)`.

### 15. Sliding between two numbers, and softly

Plain: `TreeForm.java:89`, `Litter.java:48`, `SettingsLoader.java:1151`, `AllayLook.java:73`, `SkyLook.java:35`, `Scale.java:49`, and written out in `Air.java:78`, `TreeLook.java:45,50`, `HoverLook.java:19`. Softly (`t·t·(3-2t)`): `Spiral.java:116`, `Trip.java:49`, `SkyDay.java:41`, `Island.java:401`, `Plains.java:79`, `M:MapDrawer.java:268`, and the game's `Mth.smoothstep` at `M:Landmarks.java:113`. All give the same.
**One piece.** `Scale.slide(from, to, share)` and `Scale.soft(share)` as the two static ones, since this is the city's one formula.

### 16. "Once it has stayed the same for long enough"

`M:FileCard.java:114-118` and `M:Landmarks.java:244-249` count ticks the same way, with the same setting (`HOVER.DELAY`). And "start on arrival, but not behind a loading screen" is in `M:CityTitle.java:57-66` and `M:ArrivalShimmer.java:44-53`, with the same comment.
**One piece.** `Settled<T>` (give it what is there now, it says what counts) and `Arrival` (who has arrived and since when), which the card's `greeted` can use as well.

### 17. Steady numbers by chance: 6 recipes

The shared one is `Palette.part` (`C:pack/Palette.java:258`), used by Choose, Grow, TreeForm, TreeLook, CityStreets and CityBats. Beside it: three hashes of a spot with the same magic numbers (`Tree.java:363`, `Litter.java:29,53`), one with others (`Island.java:426`), `Mth.murmurHash3Mixer` (`M:CityTouch.java:145`) and `RandomSource.create(seat)` (`M:MapRoom.java:106`).
A number from a name: `CityBuildings.number` (`M:CityBuildings.java:187`, FNV), `String.hashCode()` for bats (`CityBats.java:70`), allays (`Allays.java:188,322,395,479,631,714`), sparkles (`AuthorShapes.java:38`) and the city itself (`CityRenderer.java:133,149`, `CityDrawing.java:58`).
And "which choice this is" is a bare number each time: 0 (wood), 1 (building, bat), 2 (palette, spot), 3 (frame), 4 (pack), 6 and up (repeats).

**How they differ.** Not visible. Two recipes for a file's path means the bat and the building are chosen apart, which is fine but looks like a mistake.
**One piece.** `C:pack/Luck.java`: `of(name)`, `at(seed, x, y, z)`, `part(seed, For.PALETTE)` with an enum for what it is for. `Palette` is the wrong home for it: `TreeForm` and `CityBats` have nothing to do with palettes.

### 18. All that touches: 7 floods in Java, 5 in Python

`M:pack/Held.java:35,125,178`, `M:pack/BuildingPack.java:478`, `M:pack/Builder.java:139,217`, `C:tree/Tree.java:194`. In Python `T:backs.py:61`, `T:loose.py:25`, `T:standing.py:9`, `T:symbols.py:90`, `T:write.py:31`.
**One piece.** In the mod `Touching.group(first, next)` and `Touching.from(starts, next)`, where `next` says which neighbor counts. In Python the same pair in `common.py`. `Tree` is in core with its own `Spot`, so make the class generic and put it in core.
**Keep apart:** `Waters.slope` (`C:render/Waters.java:345`), which carries the nearest shore along, and the growth in `write.py:111`, which has costs.

### 19. Seen from above: one rule in 6 shapes

Height over the street: `M:CityAir.java:106-111` (over or under), `M:MapDrawer.java:252` (over only), `M:GroundNameRenderer.java` (over that road), `M:IconRenderer.java:207` (next to the icon). Whether someone is "up": `M:Landmarks.java:438` (flying or gliding) and `M:CityIcons.java:226` (over the gate).
**Visible:** standing on a roof, the name on the ground is the one for the air, while the card still reaches only as far as on foot. CITY.md says "on foot" and "flying", so the card is right.
**One piece.** Small: `Here.up(eye)` for the height. The two meanings of "up" can stay, with names that tell them apart.

### 20. The same formulas for the map

- How far out it is: `C:render/MapView.java:86` (`near`) and `M:MapDrawer.java:262` (`above`) are one formula, one being 1 minus the other. `M:MapMarks.java:49` takes the same logarithm in steps.
- You, and your friends, are drawn twice: `M:MapDrawer.java:327,349` in your hand and `M:MapScreen.java:614,626` on the screen. Same arrow, same sizes. Visible: a friend's name has an outline in your hand and a plain shadow on the big map, the hat of a face is drawn by another rule, and the arrow shrinks on the big map when far out but not in your hand.
- `M:MapScreen.java:180` and `M:CityPicture.java:54` both work out how big a dot is.

**One piece.** `MapView.near` for all, and the big map draws people through `MapDrawer` as part of its picture, if that stays as smooth. If not, one `MapPeople` with the place, size and look, drawn by both.

### 21. Roads on the map are cut a second time

`C:render/CityMap.java:135` cuts a street at its parent with `BlockRect.upTo`. `C:city/StreetPlan.java:51-74` does it with the direction of the street. Same result, but `M:CityMaps.java:95-104` already has the plan of each street in its hand. Let `CityMap.of` take the plans. `upTo` then goes.

### 22. Python with its own copy of a Java rule

| Python                                                                        | Java                                     | What is wrong                                                                                                                                      |
| ----------------------------------------------------------------------------- | ---------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| `T:roads.py:20-45` (patches and picking)                                      | `C:pack/Palette.java:228,212`            | another random number, so its picture never shows the patches the game makes. It also shows all blocks worn, and never the wear the mod gives them |
| `T:loose.py:11-34` (what holds what)                                          | `M:pack/Held.java:35,210-234`            | knows slabs only, not fences, chains or lanterns                                                                                                   |
| `T:write.py:18`, `T:roads.py:12` (the stages), `write.py:17` (`patch`, `all`) | `PackDraft.java:22,35-41`                | match by hand                                                                                                                                      |
| `S:streets.py:279` (the gem's 8 colors)                                       | `GEM.FACE_1` to `FACE_8` in the settings | match by hand. The gates and the gem would part if one is changed in the editor                                                                    |
| `T:symbols.py:18` (the 12 places)                                             | `M:CityIcons.java:314`                   | match by hand, see 24                                                                                                                              |

**One piece.** For the first two, let the game do it: the `grow` test already builds plots with the real code, so it can write a road and what is loose as well, and `roads.py` only paints. For the rest a small file that both sides read (`core/src/main/resources/codecity/`), as `colour-families.json` is already.

### 23. Python tools among themselves

- Writing a PNG: 4 times (`T:flat.py:194`, `T:markers.py:77`, `T:sparkles.py:64`, `T:symbols.py:101`).
- Reading a grown plot: 4 times (`T:common.py:84`, `T:views.py:4`, `T:standing.py:4`, `T:plain.py:24`). Writing one: 3 times (`T:gates.py`, `T:street.py`, `T:plain.py`).
- Which blocks are not whole, which shine, which hang on others, as lists of parts of names: 11 lists (`T:backs.py:10`, `T:write.py:11,16,75`, `T:flat.py:15`, `T:plain.py:8`, `T:corner.py:9`, `T:lobby.py:151`, `S:packing.py:24`, `S:kit.py:3`, `S:streets.py:193`). No two are the same. Visible in the packs: `backs.py` counts a campfire, a ladder or a candle as a whole block, `write.py` doesn't.
- The six sides: 4 times. Reading NBT is in `flat.py:18` and writing it in `nbt.py`.

**One piece.** `T:common.py` for plots, sides and touching, `T:png.py`, reading moved to `nbt.py`, and one `S:blocks.py` with `whole`, `shines`, `hangs`. Better still, a list written once by the game, which knows all three for every block. The third point can change buildings, so compare the packs before and after.

### 24. Lists that have to match by hand

| List                                                           | Where                                                                                                                                                                                                                                             |
| -------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| The 12 places on the map                                       | `M:CityIcons.java:314`, `M:Discoveries.java:41-58`, `T:symbols.py:18`, `settings.json` (`CITY_MAP.OLDEST` and so on, and the editor's Landmarks table). A new one needs five edits                                                                |
| What a place, a street, a tree or a file is                    | a `switch` or `instanceof` over `Object` in `M:FileCard.java:253,191-201`, `M:Outline.java:87`, `M:Hover.java:46`, `M:MapScreen.java:300-318`. One sealed type `Seen` (file, street, commit) with its ground, outline, card and name would end it |
| What a drawing is for                                          | `M:pack/Building.java:75`, `use=` in `S:streets.py`, `T:roads.py:11` and `T:flat.py:173` by names of pieces, `M:CityStreets.java:244` and `E:PreviewTab.java:187` (`isRoad`, twice)                                                               |
| The height of the world                                        | `M:CityWorlds.java:49,50` and `data/codecity/dimension_type/city.json`, and `C:render/Island.java:39` (`LOWEST -376`, "a bit above where Minecraft's world ends"). They match today                                                               |
| The name "Atlas", the cats' tags, the middle of a bench's seat | `M:Atlas.java:38` and `T:lobby.py:588`. `M:LobbyCats.java:9,10` and `lobby.py:89`. `M:MapRoom.java:41` and `lobby.py:653`. The seat can be found from the size of the drawing                                                                     |
| A joined block is a pane, a wall or a stair                    | `M:CityChunkGenerator.java:147` and `E:Workshop.java:309`, and the names of what they work out in `M:pack/Building.java:128-134`                                                                                                                  |

### 25. Shortening what is too long: two rules

`C:render/Shortened.java` leaves out the middle and writes "…". `M:AtlasScreen.java:186`, `M:MapScreen.java:376` and `E:Ui.java:164` cut off the end and write three dots. `M:Card.java:34` has its own "…". "And 3 more" is in `Shortened.java:94` and written out again in `M:FileCard.java:569`.
**Visible:** a repo with a long name loses its end in the atlas (often the part that tells it apart) and its middle in the sky over the same screen (`M:Journey.java:81`). Not intended: the class says why the middle is better.
**One piece.** `Shortened` for all. Its `start` does a commit's message.

## Part 3. Small

### 26. A rectangle has no middle and no size

`BlockRect` has neither, so the middle is worked out in 13 places (`Forest:196`, `Waters:225`, `CityRenderer:278`, `CityMap:52,144`, `MapView:47`, `MapScreen:414`, `MapTravel:106,154`, `MapRoom:173`, `CityWorlds:274`, `CityBuildings:212`, `LobbyCats:20`, and `CityBats:117` has its own function) and a side in about 18 other files. The longer side is in 10 places, the shorter in 2. Add `wide()`, `deep()`, `longest()`, `middleX()`, `middleZ()`. `MapView.wide/tall`, `CityMap.House.x/z/ground`, `CityStreet.width` and `Turned.wide/deep` shrink to one line. Some round the middle down and some don't: keep that where it is a block.

### 27. How far to some ground: 6 times

`BlockRect.distance` (`C:render/BlockRect.java:58`, in blocks, to the last one in it), `Grounds.away` (`Grounds.java:32`, exact), `CityLife.Living.away` (`M:CityLife.java:70`, with height), `Heading.turn` (`Heading.java:8`), `Landmarks.nearest` (`M:Landmarks.java:122`), `Forest.Search.away` (`Forest.java:270`), and for boxes `MapScreen.away` (`:389`). `BlockRect.contains` and `Ahead.isOn` are one check, for blocks and for places. Give `BlockRect` a `closest(x, z)` and the rest follow. The nearest of everything built is in `Plains.away` (`Plains.java:83`) and again in `M:WildPlants.java:75`.

### 28. Which way is north: 9 switches over Facing

`CityFactory.java:146`, `Facing.java:10`, `Benches.java:165`, `M:MapTravel.java:161`, `M:CityIcons.java:428`, `M:MapRoom.java:97`, and three in `M:pack/Turned.java:27,36,51`. `MapRoom:97` and `Turned:27` are the same switch. `Benches:165` and `MapTravel:161` too. Let `Facing` say `dx`, `dz`, `turned()` and its angle, and one place in the mod turn it into a `Rotation`.
In the same way the way someone looks, `(-sin, cos)`, is worked out in `Ahead.java:21`, `Heading.java:23`, `M:Landmarks.java:136` and `M:GroundNameRenderer.java:160,173`.

### 29. Nearer and as much smaller

Drawing far things nearer so that the game shows them: `M:GemRenderer.java:104-108` and `M:CityName.java:50-56` are the same lines. `M:FloatingLabel.java:59` and `M:Layers.java:30` do it for other reasons. The render distance in blocks is worked out 5 times (`GemRenderer:105`, `CityName:50`, `CityAir:123`, `Nearest:37`, `MapScreen:165`). One `Near.pull(pose, at, reach)` and one `sight()`. Where the middle of the gem is, is in `GemRenderer:111` and again in `M:FileCard.java:168`, without the bobbing: `GemLook.middle(street)`.

### 30. A square that faces you

`M:IconRenderer.java:213-228`, `M:Allays.java:746-759`, `M:FloatingLabel.java:92-103`, `M:MapPage.java:401-429`, `M:PictureRenderer.java:331-356` each place four corners with color, place on the picture and full light. One `Quads.picture(to, pose, corners, spot, color)`. Pictures keep their own light. The gem has no picture on it and can stay.

### 31. How high is what you would bump into

`M:CityStreets.java:597` (0.1), `M:pack/BuildingPack.java:419` (0.5), `M:Outline.java:143` (0.25), `M:GroundNameRenderer.java:176` (0.13), `M:pack/Billboards.java:147` (any, but no leaves). One `Blocks.high(state)`, and each keeps its own limit, as they mean different things: walked over, stepped up, part of the ground, hidden by it.

### 32. The outline around points, twice

`C:tree/OldForest.java:104-142` and `M:GemRenderer.java:341-362` are the same algorithm, one in whole numbers and one in floats, with the same check for turning left. One `C:render/Hull.java`.

### 33. Chunks under some ground

`C:render/CityRenderer.java:224,199`, `C:render/Trees.java:43`, `M:CityStreets.java:252`, `M:CityPictures.java:58,72` all loop over the chunks of a rectangle. `BlockRect.chunks(use)`. The size of a chunk is a constant of its own in `CityRenderer:64`, `CityLand:28`, `WildPlants:50`, `Nearest:24`, and 20 ticks a second in `GemRenderer:48`, `StreetSounds:28`, `Allays:94`, where the game has `TICKS_PER_SECOND`.

### 34. Paths of folders, and the two names of the top one

The top folder is `"."` in the layout (`C:layout/LayoutEngine.java:30,315`) and `""` in commits (`C:scan/Commit.java`), which is why `C:tree/Forest.java:203` and `M:CityIcons.java:421` walk up by themselves. The last part of a path is taken in `C:city/City.java:34` and `CityIcons.java:145`. One `C:city/Paths.java`, with the commit's `""` turned into `"."` when it is read.
Also: a commit's day is read by `Forest.java:209` (the first ten letters) and by `BuildingColors.day` (`:79`) on its card. The server sends UTC, so both agree today. Use the second. It has nothing to do with colors either, so it belongs in `FileFacts` or a `Days` class.

### 35. In the editor

- A name nobody has yet: `E:EditorScreen.java:454`, `E:BuildingsTab.java:413`, `E:Workshop.java:766`. A file name from a title: `E:BuildingsTab.java:395` and `E:Workshop.java:766`. The second leaves a `_` at the ends, so a pack called "(new)" gets another kind of file name than a building.
- Undo: `C:settings/WorldSettings.java:245-262` and `E:Workshop.java:566,622`. The first never forgets, the second keeps 200. One `History<T>`.
- "3 blocks": `E:EditorScreen.java:449` and `C:city/FileFacts.java:144`. Writing a number short: `E:PackTab.java:238`, `E:SettingsTab.java:248`, `WorldSettings.java:268`.
- Every era of all packs: `E:PreviewTab.java:128-141` rebuilds `M:pack/Packs.java:85`.
- Where a street's name or a door is: `E:Workshop.java:333-409` rebuilds `M:CityStreets.java:310` and `M:CityBuildings.java:138-166`. The preview never swaps a building's left and right and never looks for one whose door is clear, which cities do. Mostly fine, as a preview has no gate beside it.
- `E:CityFile.java:57` writes the project's settings straight over the old file. `C:store/SafeFiles.java:18` exists for that.

### 36. Odds and ends

- Ours, on a thing someone holds: `M:CityGuests.java:38,128,154` and `M:CityMaps.java:56,236` mark and check items in the same way. One `Marked`.
- `M:CityTravel.java:342-343` writes out its own `send` (`:428`).
- Building a city in a thread with a big stack, with the same five settings: `C:city/CityLoader.java:200,235` and `C:store/CityStore.java:280-300`. One `CityFactory.build(repo, manifest, styles)` that reads the settings itself. Today the loader keeps its layout and colors from when the world opened, but reads the trees anew each time.
- Reading a JSON file of the mod: `BuildingColors.java:109`, `FileIcons.java:98`, `SettingsLoader.java:1344`.
- A call to a server: the name it goes by and the letters it takes out are in `C:client/CodeCityClient.java:30,200` and `C:client/RepoSearch.java:32,151`. The longest address is 512 in `RepoAddress.java:10`, `M:Atlas.java:39` and `M:AtlasScreen.java:45`.
- All files and folders of a repo: `LayoutSettings.Repo.of` (`:53`), `DirNode.fileCount` (`:18`), `CityFactory.depths` (`:167`) each walk the tree. One `DirNode.walk`.
- How coarse a big city is looked at: `Island.java:184`, `CityRenderer.java:135`, `Forest.java:91`, the same square root with a limit of 1, 1 and 4 million.
- The height between four measured spots: `Room.java:57` and `Relief.java:72`.
- `E:Look.java:60`, `OldForest.java:19` and `Tree.java:21` each have the golden ratio. Leave it: three lines, three meanings.
- " · " is a constant in `FileCard.java:62` and `MapScreen.java:73`, and written out in `Journey.java:80`. "On the way" ends in "…" in the atlas (`Journey.java:58`) and in "..." on the map (`MapScreen.java:598`).

## Looks the same, and should stay apart

- **Commits' trees and wild plants.** Both are "things on the land", but a tree is a commit and has to be there. Only decoration may be left out.
- **`AuthorShapes` and `Choose`.** One makes sure nobody shares a shape until all are taken, the other picks freely.
- **The city's name in the sky and across the screen** (`CityName`, `CityTitle`). They already share the letters and the colors. One is made of blocks with sides, the other is flat.
- **The icon over a roof and the name by a door.** One lies flat in one go for speed, the other is text.
- **`MapView.Taken` and `Occupancy`.** Both ask "is this free", but the layout is a port that has to give the same city, and is fast for other reasons.
- **Cards and the map's tooltip** (`Card`, `MapTip`). The tooltip follows the mouse and is the game's own. It already takes its room from the card.
- **The path of an allay, the sky's day and the camera's glide.** Only the soft formula is shared (15).
- **`Flight.next`, `Trip.between`, `StemSolver.better`, `Occupancy.closest`, `Grow.next`.** All "the best of these", with one short loop each and their own meaning of best. A shared "pick the best" would be longer than the loops.
- **The crystals, gardens and seams under the island.** Each really has its own shape. Only their squares (7) and edges (8) are shared.
- **`CityWorlds.isOurs`, `isCity`, `isLobby` and `CitySky.isOver`.** They look like four checks for one thing, but the editor's own world has a city's sky and is no city. The uses I read each ask the right one.
- **The checks "every so many ticks"** (`Allays`, `Landmarks`, `CityBats`, `CityTravel`, `CityTouch`, `EditorMod`). One line each, and a helper would hide it.
- **The lobby's own walls, moss and paving in `lobby.py`.** It is one drawing by hand, not a system.
- **The five styles' `street.py`.** They have functions of the same names (`lane`, `avenue`, `plaza`), which is how a style says what it looks like. I only looked at the names.

## An order that works

1. `BlockRect`, `Facing`, `Rgb`, `Scale.slide` and `soft`, `Steps`, `Luck`, `Paths` (13 to 15, 17, 26 to 28, 34). Nothing looks different, and the rest gets shorter.
2. Drop the web app's sizing (12).
3. `Here`, then `streetAt` (10, 9), as names, cards and sounds all need it.
4. `Fade` and `Far` with `Nearest` (1, 4, 5), then `NameRule` (3).
5. One list of streets per city (2, 21), then the map's own wear (6).
6. `Patch` and `Placer` (7, 8), together with the lakes, benches and plants that CITY.md marks as still to build.

Things someone will see change, so show them first: 3 (sizes of names), 5 (how soft the edge of what you see is), 6 (ruins on the map), 7 (benches and ponds move), 8 (litter and ground patches move), 9 (air and sound on the plaza), 20 (friends on the big map), 25 (names in the atlas). All others should give exactly the same city.

## What I read

**In full:** CITY.md, SYSTEM.md, every `.java` file under `core/src/main/java`, `mod/src/main/java` (with `mixin` and `pack`) and `editor/src/main/java`, every `.py` file in `studio/tools`, and `studio/styles/shared` (kit, packing, ruins, streets). I read them through a script that left out imports, blank lines and lone brackets, and no code. Line numbers were looked up in the files afterwards, and other work was going on there, so a few may be off by some lines.

**Only looked things up in:** `settings.json`, `settings-defaults.json`, the five packs' JSON (their keys), `city.json`, the justfile, `api/models/manifest.py` and `api/git/meta.py` (how dates are sent), and the tests (who calls what).

**Not read:** the styles' own Python (`studio/styles/deco`, `medieval`, `neon`, `tech`, `victorian`, apart from a list of their function names), the shader files, the tests and game tests, `studio/grow`, `studio/photo` and `studio/build` (not in git, with an old copy of `PackDraft.java`), and AUDIT.md.
