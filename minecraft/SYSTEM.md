# One system that builds a city

**[CITY.md](CITY.md) decides what the city does.** Thalida went through it on 2027-01-02. Where this plan says otherwise, that page wins.

The plan for turning the mod's many separate rules into one system. It comes from reading every row of the
[audit](AUDIT.md) and all 794 settings. Work from this file, and tick a part off here when it is done.

## The goal

Any repo goes in, and one system builds its city. Each job is done in one place, and everything uses it: buildings,
streets, gates, trees, land and the map. A new style needs a pack and no code.

- **The code** says how something works, never what it looks like.
- **A pack** says what its era looks like and how that ages.
- **A setting** is a real choice about all cities. It is in the editor.
- **Everything else goes.**

## What happens to each rule

Ask in this order, and stop at the first yes:

1. Does a shared part below already cover it? **Delete it.**
2. Would another style want it to be different? **Move it to the pack.**
3. Would someone want it different for all cities? **Make it a setting**, or use the one there is.
4. Otherwise **keep it**, and write down why.

A rule never becomes a setting only because it is a number. At the end every rule is listed by name under one of
these four, with how many there were and how many are left.

## What stays the same

- The five approved styles, apart from the changes named below.
- What things mean: a file is a building, a folder a street, a commit a tree, a person an allay.
- The main gate's size, the rain, the maps' starting zoom, and everything else under "Just how it should be" in the audit.

To prove it, a check works out every label of every palette at every percent of wear, before and after. Each difference
has to be one that is named here.

## The shared parts

### 1. Wear

One path for everything that ages:

**days and edits → how worn (0 to 100) → how much of it shows → which spots go first → what they turn into**

- One table says how much of each **kind of part** is gone from a ruin, for every style: roof, wall, window, trim, fittings,
  garden plants, and what holds a building up, which stays. Another says how much of a road is moss, earth and holes. They are
  `GONE`, `KINDS`, `BARE` and `MOSSY` in `tools/write.py`. `just mc-wear` lists every part that styles don't agree on.
- Still to do: a pack has a short table of **materials**: stone, wood, metal, cloth, paving, curb, gate, lamp, plant and so on. Each
  says how much still looks new, how much is gone and how much is mossy, at any ages the pack likes.
- A label names its material, its new blocks and its worn ones. Only a label that really is different has its own ages.
- A palette is the pack's shared rows plus what it changes. Today 52 of the rows all styles share are the same in all 19 palettes.
- What gathers with age, such as cobwebs, moss and bats, uses the same path. The amount follows the wear, and the
  spot you see from the street is first in line, so no number is needed for when it begins.

**Replaces:** the ageing numbers in `tools/write.py`, `packing.py` and `streets.py`, "at least one from age", medieval's
own second ageing, the jumps at 25, 33, 67 and 75, and the looks that could only be given at 0, 50 and 100.

**You will see:**

- Cobwebs come gradually. An old building still always has one.
- Bats come gradually instead of all from 45.
- Pictures and billboards get dark at the same pace as their building. They keep more light in between than before.
- Ruins are more ruined, and every style falls apart as much as the others. Overgrown walls can have holes too, which moss kept
  from happening. Wear comes slowly at first and then ever faster.
- Roads wear from their edges in. The separate damp squares in their middle are gone, and the lower edge of a wall's damp
  part is uneven only from its own patches.
- Street and door lamps never go missing. They dim in all five styles, as decided before.
- Medieval roofs lose about as much as other roofs, and its beams and carved stone age too. Its weeds and cobwebs come once, not twice.
- Two roof tips that stayed new forever, one Victorian and one art deco, age.

### 2. Too many at once

One rule picks what shows: what is in view, nearest first, fading out at the end of the list. `Nearest` does part of this.

**Used by:** file icons, door labels, street names, pictures, sparkles, bats and landmarks.
**You will see:** buildings behind you no longer use up icons, so more of those in front have one. The limits for icons and
pictures go up only as far as the game stays fast.

### 3. Placing things

One placer: where something may stand, how far it stays from what, how many, and how even. The amount follows the size
of the island or street.

**Used by:** lakes, benches, lamps, barrels, boulders, groves, crystals, gems and wild plants.
**Replaces:** a separate search with its own number of tries and distances for each of them.

### 4. Patches

One way to make uneven patches with soft edges, used by ground colors, flowers, the rock below, puddles, lake beds and
worn walls. Each gives only a width and a share.

### 5. Ground and plants

One table of grounds (block, soil, where) and one of plants (blocks, where, how many, which eras). The mod makes
Minecraft's 50 plant files from it. Marshes no longer go away when glades are off.

### 6. Names

One floating name: size, room, share of the screen, fade, outline and how it is shortened. Used for streets, doors,
the ground, the city, the atlas, the lobby and friends. Each gives only its own values.

### 7. Coming and going

One fade, with a time in and a time out. Used by cards, names, outlines, allays, fog, light and sound.

### 8. Who wins

One order for when two things are in the same place, for cards, map tips and names.

### 9. Sky

One list of looks through the day, which the light, the fog and the editor's night room all read. Numbers in the
shader files move there. The rain is not touched.

### 10. Words and colors

All words in the game are in `en_us.json`, and screen colors in one list.

## Everything in the world

What each thing uses, and what is fixed in it today and can be chosen afterwards. Nothing here looks different
unless it is under "You will see". The audit has every row behind this.

### The city

| Thing                   | Shared parts it uses                     | Fixed today, a choice after                                                | Settings                                                        |
| ----------------------- | ---------------------------------------- | -------------------------------------------------------------------------- | --------------------------------------------------------------- |
| Buildings               | wear, patches                            | height of a floor, what stands in for one that can't be made               | BUILDING_DIMENSIONS, FILE_SIZES, BUILDINGS, ERAS, WEAR          |
| Windows and their light | wear                                     | none of its own, it follows its material                                   | WEAR                                                            |
| Pictures and billboards | too many at once, wear, coming and going | how far a picture may go round an uneven wall, its gaps to doors and edges | PICTURES, BUILDINGS                                             |
| Streets and door paths  | wear, patches, placing                   | the five widths, how an era is picked where streets meet                   | STREET_TIERS, STREET_LAYOUT, STREET_SPACE, STREET_LOOK, STREETS |
| Gates and dead ends     | wear                                     | how high one is, per pack. The main gate stays as it is                    | STREET_LOOK                                                     |
| Lamps, carts, barrels   | placing, wear                            | how they age, per pack                                                     | STREET_LOOK                                                     |
| Plaza you arrive on     | placing                                  | its shape and ground                                                       | PLAZA                                                           |
| Gem, its glow and beam  | coming and going, sky                    | how the glow is built up, where the beam ends                              | GEM, GEM_SIZING, START_GEM                                      |
| City's name in the sky  | names, words and colors                  | its letters' shape and shine                                               | REPO_LABEL, CITY_NAME, CITY_TITLE                               |
| Portal to the lobby     | placing, patches                         | its size, its stones and crystals, its lights                              |                                                                 |

### What lives in it

| Thing                        | Shared parts it uses               | Fixed today, a choice after                                                              | Settings          |
| ---------------------------- | ---------------------------------- | ---------------------------------------------------------------------------------------- | ----------------- |
| Allays                       | too many at once, coming and going | how size follows commits, which tree someone starts at, how far they lean, how they glow | ALLAYS, FIREFLIES |
| Their trails and sparkles    | too many at once, coming and going | how far a burst goes, which way sparkles float, how small they get, their first color    | ALLAYS            |
| A person's color and sparkle | words and colors                   | how a name becomes a color and a shape                                                   | ALLAYS            |
| Bats                         | wear, placing, too many at once    | how far they keep off walls, which animal it is, per pack                                | BATS              |
| Lobby cats                   | placing                            | how close they come to the walls                                                         |                   |
| Other people                 | names, too many at once            | how often the map hears where they are                                                   | CITY_MAP          |
| What can happen to you       |                                    | which rules of the game a city sets, and when                                            | GUESTS            |

### The land

| Thing                              | Shared parts it uses                | Fixed today, a choice after                                                                                                 | Settings                                                                                                        |
| ---------------------------------- | ----------------------------------- | --------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- |
| Benches                            | placing                             | how open the view must be, how far from the city, how far from water                                                        | BENCHES                                                                                                         |
| Trees                              | placing, patches, ground and plants | about 30 rules of their shape                                                                                               | TREES, FOREST, LEAVES, TREE_WOOD, TREE_LIGHT, YOUNG_TREES, WINTER_TREES, SPRING_TREES, SUMMER_TREES, FALL_TREES |
| What lies under trees              | patches                             | how thick it is and how uneven                                                                                              | TREE_LITTER                                                                                                     |
| Old groves                         | placing                             | how far apart they are                                                                                                      | FOREST                                                                                                          |
| Lakes and waterfalls               | placing, patches                    | how round and deep they are, how wide gaps may get, the mist                                                                | WATER, POND                                                                                                     |
| Hills and the invisible wall       | placing                             | nothing                                                                                                                     | PLAINS, WORLD                                                                                                   |
| Ground colors, glades, marshes     | patches, ground and plants          | the share and width of each, its blocks                                                                                     | WILD                                                                                                            |
| Flowers, mushrooms, boulders, logs | ground and plants, placing          | the mix of each, where it grows, which eras                                                                                 | WILD                                                                                                            |
| The island and its underside       | patches, placing                    | sizes of its layers, seams, gems and gardens                                                                                | ISLAND, UNDERSIDE, FOOTPRINT                                                                                    |

### Sky and air

| Thing                            | Shared parts it uses   | Fixed today, a choice after         | Settings                                                          |
| -------------------------------- | ---------------------- | ----------------------------------- | ----------------------------------------------------------------- |
| Day, night and their colors      | sky                    | about 45 numbers in the sky's files | DAY, TWILIGHT_SKY, SUNRISE_SKY, DAY_SKY, SUNSET_SKY, NIGHT, SCENE |
| Stars and the river of stars     | sky                    | their sizes, colors and twinkling   | STAR_RIVER, SKY_CHANGE                                            |
| Shader packs                     | sky                    | nothing. Packs are never changed    | START_GEM, CITY_NAME                                              |
| Rain and storms                  |                        | nothing. The rain stays as it is    | RAIN_SKY                                                          |
| Fog, drifting specks, lamp light | wear, coming and going | per pack                            | STREET_LIFE                                                       |
| Sounds, music, chimes, arches    | wear, coming and going | which sounds and how high, per pack | STREET_LIFE                                                       |
| Arrival light                    | coming and going       | how it washes over the screen       | ARRIVAL_GLOW                                                      |

### Finding your way

| Thing                         | Shared parts it uses                         | Fixed today, a choice after                                          | Settings                               |
| ----------------------------- | -------------------------------------------- | -------------------------------------------------------------------- | -------------------------------------- |
| Map in your hand and big map  | words and colors, too many at once, who wins | how buildings lean and are shaded, outlines, when names jump in size | CITY_MAP, NIGHT_MAP                    |
| Pins and the legend           | who wins, words and colors                   | where a pin sits on its place                                        | CITY_MAP                               |
| Going somewhere by map        | coming and going                             | how far from a place you land and how you face                       | CITY_MAP                               |
| Cards                         | who wins, coming and going, words and colors | room around the text, the order of things                            | FILE_CARD, WEAR_ICONS                  |
| Street, door and ground names | names, too many at once, who wins            | one set of rules for them all                                        | STREET_NAMES, DOOR_LABELS, GROUND_NAME |
| File icons                    | too many at once, coming and going           | the colors and icons of 96 file types                                | FILE_ICONS                             |
| Bar over your hotbar          | too many at once, coming and going           | how big its markers get, and from how far                            | LANDMARKS                              |
| Outline and lighting up       | coming and going                             | how thick the line is                                                | HOVER                                  |

### The lobby and getting in

| Thing                         | Shared parts it uses       | Fixed today, a choice after                              | Settings |
| ----------------------------- | -------------------------- | -------------------------------------------------------- | -------- |
| Room, garden and path         | placing, ground and plants | controls in the editor, as it has almost none            | LOBBY    |
| Atlas, its maps and letters   | names, words and colors    | page layout, how letters fly                             | LOBBY    |
| Adding a repo                 | words and colors           | how long it waits, what it says when something fails     | LOBBY    |
| Trip into a city and back     | coming and going           | the loading bar's colors and speed, sound on arrival     |          |
| When a city is built again    |                            | nothing. It stays as agreed                              |          |
| Cities saved on your computer |                            | nothing. It only keeps them safe                         |          |
| When a part of the mod fails  | words and colors           | it turns off until Minecraft restarts, and should say so |          |

CodeCity's website has more settings that do nothing in the game, such as its camera (CAMERA, RAINBOW, BLOOM,
HOME_BACKDROP, RUINS, SCRUBBER, LIVE_UPDATES). They stay out, and the list of them will be made from the code.

## The settings

There were 682 settings in the editor. Now there are **63**, 15 of them a table or a list. They are all in one file, `core/src/main/resources/codecity/settings.json`:

- **`values`** has every value once, also those that aren't in the editor. What isn't here is as on the website.
- **`editor`** has what there is to choose. The editor draws itself from it, so nothing else lists the settings.
- **A main setting moves others.** `with` says how much of it each one is. Those have no value of their own.
- **A table or list** keeps long choices together, such as tree shapes by season.

When adding one, ask in this order: can one that exists move it, does it belong in a pack, or is it a detail that only needs a
value? Only a real choice about all cities gets a place in the editor.

- **Everywhere:** What shows (table), Shown at once, Seen from, Fading, Brightness with shaders
- **Buildings:** Tallest building, Widest building, Full size at, Space between, Picture pixels
- **Wear and styles:** Years to a full ruin, Edits to fix a ruin, Wear starts slowly, Words for wear (table), Weeks to the newest style
- **Streets:** Street widths, Arch height, Room between lamps and things, Sparks and leaves in the air, Street fog, Street sounds
- **Gem and city name:** Gem shape, Gem colors (table), Gem size, Gem glow, Gem speed, City name size
- **Names, icons and cards:** Icon size, Name size, Card lines (table), Card colors (table), Card size, Card distance, Card place
- **Maps:** Map distance, Map names and icons, Landmarks (table), Map colors (table)
- **Sky and weather:** Sky by time of day (table), Night colors (table), Minutes in a day, Night brightness, Stars, Changing night, Rain, City fog
- **Land and water:** Land around the city, Island depth, Hills, Lakes, Benches, Blocks of the land (table), Plants, rocks and crystals (table), Plant colors (table)
- **Trees and animals:** Tree size, Room between groves, Tree shapes (table), Leaves by month (table), Wood and ground by season (table), Allay size, Allay speed, Sparkles, Bats

63 settings follow one of these, and the other values stay in the file without a control. None of them changed when they moved.

Still to fix with their parts: floor height doesn't change floors, picture brightness does nothing above 1, glades at 0 also
removes marshes, and "Ground name stays" never ends at 60. 113 settings of the website are in the mod's own list although it never
reads them.

## The packs and the editor

- A pack also says its floor height, its lamps, its sounds and what sparkles.
- File colors, the 96 file types and the materials table get controls in the editor, and so does the lobby.
- The editor reads the mod's own settings and wear instead of copies. It puts the size of Minecraft's menus back.
- Opening a list of settings is slow because each row reads the whole pack again. It will be read once.
- `settings-coverage.json` is made from what the code really reads.
- Tests read a look from the pack or setting, so changing a default doesn't break them.

## Order

Each part is finished before the next begins: the tests pass, I have looked at it in the game, it is saved and pushed.

- [ ] **Wear**, with the before and after check, and one that compares the styles with each other
- [ ] **Packs:** materials, shared rows, lamps
- [ ] **Too many at once, and coming and going:** icons, pictures, allays and their sparkles, bats, the bar over your hotbar
- [ ] **File colors and types** in the editor
- [ ] **Placing, patches, ground and plants:** benches, lakes, flowers, boulders, the island, then streets and trees
- [ ] **Sky, light and the lobby:** also the gem, the portal, the atlas, the cats and the trip into a city
- [ ] **Names, who wins, words and colors:** cards, maps, pins and every floating name
- [ ] **The editor's own fixed parts**
- [ ] **Every rule listed by name,** with the count

## Left open

- The smallest file sizes (2 KB and 40 lines) stay as they are. Nobody has asked for them to change.
- The light map shows less than the night map: no hills, trees or wear. Making them the same is an idea, and not part of this.
