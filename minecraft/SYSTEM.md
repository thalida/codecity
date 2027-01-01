# One system that builds a city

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

- A pack has a short table of **materials**: stone, wood, metal, cloth, paving, curb, gate, lamp, plant and so on. Each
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
| Benches                            | placing                             | how many look at water, over the edge and at the city, how open the view must be, how far from the city, how far from water | BENCHES                                                                                                         |
| Trees                              | placing, patches, ground and plants | about 30 rules of their shape                                                                                               | TREES, FOREST, LEAVES, TREE_WOOD, TREE_LIGHT, YOUNG_TREES, WINTER_TREES, SPRING_TREES, SUMMER_TREES, FALL_TREES |
| What lies under trees              | patches                             | how thick it is and how uneven                                                                                              | TREE_LITTER                                                                                                     |
| Old groves                         | placing                             | how far apart they are                                                                                                      | FOREST                                                                                                          |
| Lakes and waterfalls               | placing, patches                    | how round and deep they are, how wide gaps may get, the mist                                                                | WATER, POND                                                                                                     |
| Hills and the invisible wall       | placing                             | how the land comes back to its own height                                                                                   | PLAINS, WORLD                                                                                                   |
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

There were 682 settings in the editor. Most of the extra ones are one knob repeated. Every setting is in one of the three lists
below, and is cleaned up together with the part it belongs to. Values that were chosen on purpose stay as they are.

|                               | Today   | After           |
| ----------------------------- | ------- | --------------- |
| Turned into a table or a list | 249     | 13              |
| Covered by a shared setting   | 125     | 31              |
| Looked at again with its part | 308     | at most 308     |
| **All**                       | **682** | **at most 352** |

Also:

- 113 settings of the website are in the mod's list although it never reads them. They were never in the editor. They leave the list, which is then made from the code.
- Settings that don't do what they say are fixed or go: floor height doesn't change floors, picture brightness does nothing above 1, glades at 0 also removes marshes, and "Ground name stays" never ends at 60.
- Explanations that are wrong or unclear are rewritten.
- No new setting is added where one that exists, or a shared one, could do it.

### Turned into a table or a list

Nothing you can change is lost. It is in one place, next to what belongs with it.

| Becomes                                                                                                                    | Settings today                                                                                                                                                                                             | Today | After |
| -------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----- | ----- |
| One table: a row per season and one for young trees, a column per part of the shape, with its woods and what lies under it | `YOUNG_TREES` (all); `WINTER_TREES` (all); `SPRING_TREES` (all); `SUMMER_TREES` (all); `FALL_TREES` (all); `TREE_WOOD` (all); `TREE_LITTER`: WINTER, SPRING, SUMMER, FALL                                  | 94    | 1     |
| One table: a leaf per month                                                                                                | `LEAVES` (all)                                                                                                                                                                                             | 12    | 1     |
| One table: a row per time of day                                                                                           | `TWILIGHT_SKY` (all); `SUNRISE_SKY` (all); `DAY_SKY` (all); `SUNSET_SKY` (all)                                                                                                                             | 36    | 1     |
| One table: the blocks of a lake, from its shore to its deepest part                                                        | `POND`: BESIDE, BESIDE_2, BESIDE_3, BESIDE_4, SHALLOW, SHALLOW_2, SHALLOW_3, SHALLOW_4, MIDDLE, MIDDLE_2, MIDDLE_3, MIDDLE_4, DEEP, DEEP_2, DEEP_3, DEEP_4                                                 | 16    | 1     |
| One table: the soil, layers and seams under the island                                                                     | `UNDERSIDE`: SOIL, SOIL_2, SOIL_3, WET, WET_2, WET_3, WOODS, WOODS_2, LAYER, LAYER_2, LAYER_3, LAYER_4, LAYER_5, SEAM, SEAM_2, SEAM_3, SEAM_4, SEAM_5                                                      | 18    | 1     |
| One list: the ores under the island                                                                                        | `UNDERSIDE`: GEM, GEM_2, GEM_3, GEM_4, GEM_5, GEM_6, GEM_7                                                                                                                                                 | 7     | 1     |
| One list: the gem's colors                                                                                                 | `GEM`: FACE_1, FACE_2, FACE_3, FACE_4, FACE_5, FACE_6, FACE_7, FACE_8                                                                                                                                      | 8     | 1     |
| One table: the landmarks, each with its symbol, and the four pin colors                                                    | `CITY_MAP`: OLDEST, LATEST, MOST_EDITED, LONGEST, BIGGEST_FILE, FIRST_COMMIT, LAST_COMMIT, BIGGEST_COMMIT, BIGGEST_FOLDER, FRESHEST, STALEST, PORTAL, FILE_COLOR, COMMIT_COLOR, FOLDER_COLOR, PORTAL_COLOR | 16    | 1     |
| One table: a row per wear word, from which percent it starts and its icon                                                  | `WEAR`: LIGHT, WORN, OLD; `WEAR_ICONS` (all)                                                                                                                                                               | 7     | 1     |
| One list each: the star river's colors, and the grass colors                                                               | `STAR_RIVER`: EDGE, MIDDLE, HEART; `WILD`: GRASS_COLOR, GRASS_COLOR_2                                                                                                                                      | 5     | 2     |
| One table for both maps: a color per thing, by day and by night                                                            | `CITY_MAP`: PAPER, INK, GRASS, EARTH, WATER, FALLS, PORTAL_GROUND, BENCH; `NIGHT_MAP`: TINT, PAGE, PAPER, INK, EARTH, WATER, FALLS, PORTAL_GROUND, BENCH                                                   | 17    | 1     |
| One list: which lines and cards show                                                                                       | `FILE_CARD`: ROADS, GROUND_NAME, DOOR, KIND, PATH, FINDS, ERA, WEAR, TREE, ALLAYS, LOOKS, WHY, NEXT                                                                                                        | 13    | 1     |

### Covered by a shared setting

These go. One setting, or the shared part itself, does the job for all of them.

| Shared by                                                                                                                              | Settings today                                                                                                                                                                                                                            | Today | After |
| -------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----- | ----- |
| Wear: the shared curve and "damp first" cover them (done)                                                                              | `WEAR`: WINDOWS, RUNS, PUDDLES, PUDDLE; `BATS`: FROM; `PICTURES`: DIMS                                                                                                                                                                    | 6     | 0     |
| Coming and going: one time for what is on your screen and one for the world                                                            | `HOVER`: FADE, FADE_OUT; `FILE_CARD`: SLIDE; `LANDMARKS`: FADE, SLIDE; `GROUND_NAME`: FADE, SLIDE; `CITY_TITLE`: FADE; `CITY_MAP`: FADE; `STREET_LIFE`: FOG_FADE, LIGHT_FADE, SOUND_FADE                                                  | 12    | 2     |
| Names: one way to fade with distance, one largest size and one room around a name. Each kind keeps its own size and how far it is seen | `FILE_ICONS`: FADE_FROM, FADE_TO, FAINT; `DOOR_LABELS`: FADE_FROM, FADE_TO, FAINT, ROOM, SCREEN; `STREET_NAMES`: FADE_FROM, FADE_TO, FAINT, ROOM, SCREEN; `GROUND_NAME`: ROOM, SCREEN; `CITY_NAME`: SCREEN, FAR                           | 17    | 7     |
| Too many at once: nearest first, with one setting for how much your computer can take                                                  | `FILE_ICONS`: MOST; `DOOR_LABELS`: MOST; `STREET_NAMES`: MOST; `PICTURES`: MOST; `ALLAYS`: MOST, FAR, SEEN, SEEN_ABOVE; `BATS`: NEAR                                                                                                      | 9     | 1     |
| Under a shader pack: one setting for both                                                                                              | `START_GEM`: SHADED; `CITY_NAME`: SHADED                                                                                                                                                                                                  | 2     | 1     |
| The lobby's land follows the same settings as every island                                                                             | `LOBBY`: LEVEL, RISE, CALM                                                                                                                                                                                                                | 3     | 0     |
| Words on cards: one text color, one quieter one, and sizes that follow the name's                                                      | `FILE_CARD`: INK, FACTS, TITLE, KIND_SIZE, NAME, LINES, ROOM, APART, LATER, DROP                                                                                                                                                          | 10    | 3     |
| Placing: one "room around things" and one number of tries                                                                              | `STREET_LOOK`: LAMP_ROOM, THINGS_ROOM, THINGS_BESIDE, THINGS_TRIES, ENTRANCE_ROOM, DOOR_ROOM; `BENCHES`: APART; `WATER`: TRIES, AWAY                                                                                                      | 9     | 4     |
| Patches: one size and one softness for everything that grows in patches                                                                | `WILD`: SOFT, CALM, DRIFTS, ERAS, FROM; `UNDERSIDE`: WAVES, GEMS_FROM, CRYSTALS_FROM; `FOREST`: BLEND                                                                                                                                     | 9     | 2     |
| Sparkles: one size, one length and one light, and the small ones follow them                                                           | `ALLAYS`: TRAIL_LASTS, TRAIL_SMALL_LASTS, TRAIL_LIT, SPARKLES, SPARKLES_SMALL, SPARKLE_SIZE, SPARKLE_SMALL, LINGER, LINGER_SMALL, TRAIL_LIGHT, SPARKLE_WHITE, SPARKLE_COLORS, SPARKLE_DRIFT, BURST_LASTS, LEFT_SIZE, LEFT_STAY, LEFT_AWAY | 17    | 5     |
| Allays: how high and how far they circle become one setting each                                                                       | `ALLAYS`: LOWEST, HIGHEST, NEAREST, FARTHEST, LEAST                                                                                                                                                                                       | 5     | 2     |
| Map sizes: one size for symbols and one for names, and the far view follows them                                                       | `CITY_MAP`: PLACE_SIZE, FAR_MARKS, NAME_SIZE, NAME_LEAST, FAR_NAME_SIZE, FAR_ICON_SIZE, ICON_SIZE, MARKER_SIZE, FRIEND_SIZE, SMALL_FROM                                                                                                   | 10    | 2     |
| Plants: one amount, and each kind keeps an on/off share in one table                                                                   | `WILD`: FLOWERS, GLOW, GLADES, MOSS, SHADE, MARSH, PLACES, BOULDERS, LOGS, GRASS; `POND`: PLANTS; `UNDERSIDE`: GARDENS, VINES, LANTERNS, GROWTH; `LOBBY`: PLANTS                                                                          | 16    | 2     |

### Looked at again with its part

The other 308 each change something of their own today. Each one still has to answer the four questions when its part is built.

- `FILE_ICONS`: SHOWN, SIZE, STREET_SIZE, HEIGHT, BADGE, COLOR
- `DOOR_LABELS`: SHOWN, ICON_SIZE, NAME_SIZE, HEIGHT, FULL
- `HOVER`: SHOWN, GROW, BRIGHT, OUTLINE, COLOR, DELAY
- `FILE_CARD`: SHOWN, DISTANCE, FLYING, WIDE, MESSAGE, TALLEST, AUTHORS, SIZE, AHEAD, DIM, BAR, NEW_COLOR, WORN_COLOR, SAPLING, CANOPY, YOUNG_COLOR, GROWN_COLOR, PLACE
- `LANDMARKS`: SHOWN, MOST, STARTS, PULL, NAMES, WITHIN
- `STREET_LIFE`: PARTICLES, MUSIC, REACH, AIR_CLEAR, FOG, FOG_PALE, FOG_SIGHT, TOUCH_REACH, TOUCH_SOUND, ARCH_SOUND, ARCH_AGAIN, WAKE_REACH, WAKE_RISE, HUM, CREAKS, CREAKS_EVERY, LIGHT
- `STREET_NAMES`: SHOWN, HEIGHT, FRONT, SYMBOL, CROSSING, CROSSING_ROOM
- `GROUND_NAME`: SIZE, AHEAD, BELOW, STAYS, DOWN, OFF, OPACITY, GROWS, GIVES_WAY
- `STREETS`: LABEL_HEIGHT_FRAC, LABEL_FILL, LABEL_STROKE
- `STREET_LOOK`: WEAR, NEAR_ERAS, OUTLIERS, ARCH_LOW, ARCH_GROWS, CLEAR_WAY, DOORWAYS, PLOTS, ENDS
- `GEM`: SIDES, EDGE_COLOR, BODY_OPACITY, GLOW_ENABLED, GLOW_INNER_SCALE, GLOW_INNER_OPACITY, GLOW_OUTER_SCALE, GLOW_OUTER_OPACITY, GLOW_EMISSION, GLOW_ANIMATE_COLORS, GLOW_CYCLE_PERIOD_SECONDS, ROTATION_SPEED, BOB_FREQUENCY, BOB_AMPLITUDE_FRAC
- `GEM_SIZING`: RADIUS_AS_STREET_FRAC, MIN_RADIUS
- `START_GEM`: HEIGHT, BEAM, BEAM_WIDTH, FORM, TURN, INSIDE, CLEAR
- `REPO_LABEL`: ENABLED, HEIGHT_PCT, FONT_SIZE, TEXT_COLOR, OPACITY, ANIMATION_SPEED
- `CITY_NAME`: EDGE_COLOR, TINT, GLEAM, DEPTH, WIDEST, FOLLOWS, FOLLOW_SPEED, HIGHEST, LOWEST
- `CITY_TITLE`: SHOWN, SIZE, STAY
- `PICTURES`: PIXELS, LEAST, UNEVEN
- `BUILDINGS`: MEDIA_ENABLED, MEDIA_SIDE_MARGIN_FRAC, MEDIA_BOTTOM_OFFSET_FLOORS, MEDIA_PLACEHOLDER_COLOR, MEDIA_EMISSION, DATA_ENABLED, DATA_COLOR, DATA_EMISSION, HALF_LIFE_DAYS
- `CITY_MAP`: SHOWN, DISTANCE, OPENS, CLOSEST, PLACES, SYMBOL_SHADE, DETAIL_COLOR, FRESH_DAYS, TRAVEL, READY, KEY, HEIGHT_ZOOM, FAR_HEIGHT, FAR_QUIET, MARKER_COLOR, TALLNESS, AGE_FADE, ICON_FROM, SHADOW, MOWN, SOFT, GATES, FRIENDS
- `NIGHT_MAP`: ENABLED, STREET_ERAS, STREET_FADE, TREES, TREES_FAR, GLOW, GLOW_REACH, GROUND, HILLS, PATCHES, DETAIL
- `LOBBY`: GROUND, ATLAS_COLOR, ATLAS_EDGE, ATLAS_LETTERS, ATLAS_LEAST, ATLAS_MOST, SEARCH, SEARCH_MOST, SEARCH_WAIT
- `GUESTS`: HURT, HUNGER, GIFTS, ROCKET
- `NIGHT`: BRIGHTNESS
- `SCENE`: SKY_COLOR, STARS_ENABLED, STARS_DENSITY, AURORA_ENABLED, AURORA_INTENSITY, FOG_ENABLED, FOG_COLOR, FOG_INTENSITY
- `STAR_RIVER`: DUST, CROWD, STARS, BIG_STARS, HORIZON
- `WORLD`: GROUND_BUFFER_PERCENT
- `ISLAND`: ENABLED, IRREGULARITY, DEPTH, ROUNDNESS, GRASS_THICKNESS
- `UNDERSIDE`: ROCK, GEMS, THICK, CRYSTALS, GLOW
- `PLAINS`: WALL, HILLS, LEVEL, RISE, WIDTH
- `WATER`: PONDS, SPILLING, WIDTH, GAPS, GAP_WIDTH, FALL, MIST
- `POND`: SHORE
- `BENCHES`: MANY
- `SKY_CHANGE`: AMOUNT, MINUTES, STARS, FOG
- `DAY`: CHANGES, MINUTES, DARK, NEAR, HIGH
- `RAIN_SKY`: OFTEN, STORMS, GRAY, DARK, HIDES
- `BATS`: MOST, ROAM
- `ARRIVAL_GLOW`: STRENGTH, LASTS
- `WILD`: LEAF_COLOR
- `FOOTPRINT`: ENABLED, HALO_WIDTH
- `BUILDING_DIMENSIONS`: MIN_FLOORS, MAX_FLOORS, FULL_HEIGHT_LINES, MIN_WIDTH, MAX_WIDTH, FULL_WIDTH_KB, DATA_HEIGHT_RATIO, DISTANCE_FROM_ROAD
- `FILE_SIZES`: SHORTEST, SMALLEST
- `WEAR`: RUIN, FIXES, CURVE, LEAD, UNDATED
- `ERAS`: LAST
- `STREET_LAYOUT`: BUILDING_GAP, STREET_GAP, ROOT_END_PAD, PARENT_JOIN_PAD, END_BUFFER
- `STREET_SPACE`: AROUND, FOR_BUILDINGS
- `STREET_TIERS`: TIERS
- `TREES`: ENABLED, MIN_HEIGHT, MAX_HEIGHT, MIN_WIDTH, MAX_WIDTH, WIDTH_AGE_FLOOR, CITY_CLEARANCE_PERCENT, DENSITY_FALLOFF
- `FOREST`: GROWN_AT, APART, TOGETHER, VARY, OLD_GROVE
- `TREE_LIGHT`: LEVEL, EVERY
- `TREE_LITTER`: AMOUNT, REACH
- `FIREFLIES`: ENABLED, SCALE_MIN, SCALE_MAX, ORBIT_SPEED, BOB_AMPLITUDE, BOB_SPEED, EMISSION_STRENGTH, PULSE_AMPLITUDE, PULSE_SPEED, FLICKER_AMOUNT
- `ALLAYS`: STAYS, TRAVEL, ARCH, COMES, MOVES, AMONG, BEHIND, BURST, LEFT, SHAPES
- `PLAZA`: WIDTH, DEPTH

## The packs and the editor

- A pack also says its floor height, its lamps, its sounds and what sparkles.
- File colors, the 96 file types and the materials table get controls in the editor, and so does the lobby.
- The editor reads the mod's own settings and wear instead of copies. It puts the size of Minecraft's menus back.
- Opening a list of settings is slow because each row reads the whole pack again. It will be read once.
- `settings-coverage.json` is made from what the code really reads.
- Tests read a look from the pack or setting, so changing a default doesn't break them.

## Order

Each part is finished before the next begins: the tests pass, I have looked at it in the game, it is saved and pushed.

- [x] **Wear**, with the before and after check first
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
