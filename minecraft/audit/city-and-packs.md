# Audit part 1: core/{settings,city,pack,tree}

Paths are under `core/src/main/java/io/codecity/core/`. One bullet = one finding, format: `file:line` · value · what it does · **verdict** reason.

Verdicts

- **SETTING**: fixed in code, should be a setting (or the existing setting cannot reach it)
- **HAS-SETTING**: a rule that holds back, delays or caps something, and its value already comes from a setting. Listed because the rule itself is still a choice
- **PACK**: belongs in a building pack
- **STAY**: technical limit, Minecraft limit, or no visible effect. Listed so the owner can overrule it
- **UNSURE**: could go either way

Percentages for wear below are calculated from the formulas and the shipped defaults (CURVE 2, WINDOWS 1.5, LEAD 0.6, WORN 33, OLD 67), not seen in the game.

---

# settings/

## settings/SettingsLoader.java

Fixed in the code

- `SettingsLoader.java:39` · 365 · days in a year, turns "years to ruin" into days · **STAY** calendar
- `SettingsLoader.java:41` · 10 · widths rounded to a tenth of a unit, only for the web app's own layout; Minecraft rounds to a whole block (line 71) · **STAY** not used for the Minecraft city
- `SettingsLoader.java:43` · 8 · the gem always has exactly 8 colors, FACE_1 to FACE_8 · **STAY** mirrors the web app's fixed list; a 9th color is impossible
- `SettingsLoader.java:45` · `rgba(...)` pattern · see-through web colors lose their see-through part (299-306) · **STAY** file format
- `SettingsLoader.java:64,71,100-101,114,190,788-789,803,844-849` · divide or multiply by 4 (BlockGrid.UNITS_PER_BLOCK) · 4 web units are one block, so this fixes the whole city's scale · **UNSURE** lives in render/BlockGrid, a city scale would be a big change
- `SettingsLoader.java:65,191,646,662-663,847,851` · /100 · percent to share · **STAY** unit
- `SettingsLoader.java:68` · 1024 · bytes in a KB · **STAY** unit
- `SettingsLoader.java:71` · 1/4 unit steps · every plot is rounded to whole blocks · **STAY** Minecraft has whole blocks
- `SettingsLoader.java:188` · tallest = MAX_FLOORS · the city name hangs relative to the tallest building that COULD exist, not the tallest this city has, so it is just as high over a tiny repo · **SETTING** a choice between "possible" and "real" tallest
- `SettingsLoader.java:483-487` · left 0, right 1, anything else 0.5 · where cards slide in; only three places · **STAY** the setting offers exactly these
- `SettingsLoader.java:634` · Benches NONE · the lobby never has the land's benches, whatever BENCHES says · **UNSURE** its garden draws its own
- `SettingsLoader.java:645,665-667,678` · no cap on block lists but they end at the first missing number · the lists of blocks (LAYER, SEAM, GEM, SOIL, WET, WOODS, BESIDE, SHALLOW, MIDDLE, DEEP) have as many entries as the settings file; a player cannot add or remove one · **SETTING** list length is fixed by the file
- `SettingsLoader.java:715` · 1 · all four sky looks replace the night's own light color completely · **SETTING** every neighbor in this look is one, this isn't
- `SettingsLoader.java:768-777` · FLOWERS, GLOW, GRASS, GLADES, MOSS, PLACES, BOULDERS, LOGS, POND · the fixed kinds of wild plants that have an amount · **STAY** each already has its own amount
- `SettingsLoader.java:762` · lobby plants = city plants times LOBBY.PLANTS · the lobby can't have its own mix, only more or fewer · **UNSURE**
- `SettingsLoader.java:856-862` · 4 seasons times exactly 3 woods · a season can't have 1, 2 or 4 woods · **SETTING** list length is fixed
- `SettingsLoader.java:863-865` · one leaf block per calendar month · no mixed leaves in one month · **UNSURE**
- `SettingsLoader.java:866` · YOUNG_TREES with layers 0 and snow 0 · a young tree never has evergreen skirts of its own or snow of its own; the other four kinds have LAYERS and SNOW settings, this one doesn't · **SETTING** missing pair of settings
- `SettingsLoader.java:874-876` · one litter block per season · **UNSURE** woods get three, litter one
- `SettingsLoader.java:893` · 2 · grass blends between exactly two colors · **UNSURE**
- `SettingsLoader.java:1012` · max(ATLAS_LEAST, ATLAS_MOST) · a biggest map set under the smallest is ignored silently · **STAY** keeps an impossible pair possible
- `SettingsLoader.java:1054` · min(1, MEDIA_EMISSION) · pictures never glow over the file's own brightness even though the setting goes higher · **STAY** the game can't draw over full brightness
- `SettingsLoader.java:1055` · min(1, DATA_EMISSION) · same for byte patterns · **STAY** same
- `SettingsLoader.java:1099-1103` · first grass color · the night map uses only the first of the two grass colors · **SETTING** NIGHT_MAP has no grass color of its own, day has
- `SettingsLoader.java:1107-1115` · GLOW, HILLS, STREET_ERAS, TREES, TREES_FAR, STREET_FADE, GLOW_REACH, PATCHES = 0, DETAIL = 1 · the day map has no hills, glow, era-colored streets, tree colors or worn-street fading at all · **SETTING** night has all nine, day has them off in code
- `SettingsLoader.java:1116-1122` · MOWN, SHADOW, SOFT, GATES, SMALL_FROM from CITY_MAP · the night map must share these with the day map · **UNSURE**
- `SettingsLoader.java:1123` · 0xFFFFFFFF · map paper tint is always white by day · **SETTING** night has TINT
- `SettingsLoader.java:1130-1131` · BUILDINGS SATURATION_MIN/MAX and LIGHTNESS_MIN/MAX · how dull old buildings get on the map comes from web settings that are NOT in the in-game list (see WorldSettings), so only the web file changes them · **SETTING** reachable only by editing the file
- `SettingsLoader.java:1130-1131` · max(1, ...) · guards a division by zero · **STAY** no visible effect at the defaults
- `SettingsLoader.java:1136` · 0xFF000000 · those colors are always solid · **STAY** the setting has no see-through part
- `SettingsLoader.java:1158` · min(NAME_SIZE, NAME_LEAST) · smallest name never over the largest · **STAY** consistency
- `SettingsLoader.java:1163` · MapLabels.ROOM = 4 · on the held map a building narrower than 4 map dots gets no icon; the big map has ICON_FROM for this · **SETTING** see MapLabels
- `SettingsLoader.java:1162-1164` · straight line from ground to height · how names, icons, badges and quietness change as you fly up · **STAY** plain blend; ends are settings
- `SettingsLoader.java:1171-1172` · 0 badge, 0 "over" · the big map never has a badge behind icons and never lets an icon be wider than its roof · **SETTING** the held map's badge is a setting
- `SettingsLoader.java:1377,1378` · FLOOR_HEIGHT 16 and EMPTY_SLAB_FLOORS 0.05 · used for layout but not in the in-game list · **STAY** buildings are 4 blocks a floor and empty files a flat lot, so they'd do little
- `SettingsLoader.java:1411-1419` · HUE_EXT_MAP and file-colors.json · which color each file type has; neither has any control in the settings screen · **SETTING** the most visible color rule in the city
- `SettingsLoader.java:1290` · a group in both files is an error · **STAY** startup check
- `SettingsLoader.java:1299-1305,1331-1334,1433,1353` · format conversion and "missing setting" errors · **STAY** file format

Holds back, delays or caps, from a setting

- `SettingsLoader.java:144-151` · WEAR.CURVE 2, WEAR.WINDOWS 1.5 · wear stays nearly unseen at first · **HAS-SETTING** see WearWords for what it really does
- `SettingsLoader.java:154-160` · WEAR.WORN 33, WEAR.OLD 67 · no holes and no "Worn" before 33 · **HAS-SETTING**
- `SettingsLoader.java:163-180` · RUNS 0.5, PUDDLES 0.2, PUDDLE 2, LEAD 0.6 · damp runs, road spots, and how long sheltered walls wait · **HAS-SETTING** see Palette:191
- `SettingsLoader.java:187-205` · CITY_NAME WIDEST, FAR, LOWEST, SCREEN, HIGHEST, FOLLOW_SPEED · caps on the name's size, place and speed · **HAS-SETTING**
- `SettingsLoader.java:220` · FILE_ICONS.MOST 40 · only the 40 nearest buildings have an icon at once, so from above most of a big city has none · **HAS-SETTING** cap
- `SettingsLoader.java:231` · DOOR_LABELS.MOST 60 · most door labels at once · **HAS-SETTING** cap
- `SettingsLoader.java:235-250` · FADE_FROM / FADE_TO / FAINT · icons, door names and street names fade with distance · **HAS-SETTING**
- `SettingsLoader.java:254-265` · DOOR_LABELS ROOM 1, SCREEN 0.35 · long names are cut, near ones shrunk · **HAS-SETTING** cap
- `SettingsLoader.java:276-278` · HOVER DELAY, FADE, FADE_OUT · delay before something lights up · **HAS-SETTING** delay
- `SettingsLoader.java:284` · FILE_CARD DISTANCE / FLYING · no card beyond this · **HAS-SETTING** cap
- `SettingsLoader.java:334,386,391,411,416,463,835` · FILE_CARD AUTHORS, WIDE, MESSAGE, DROP, LATER, SLIDE, TALLEST · caps on and delays of cards · **HAS-SETTING**
- `SettingsLoader.java:473-478` · GROUND_NAME (13 values) · when the name on the road shows, how long, how big · **HAS-SETTING**
- `SettingsLoader.java:496-525` · LANDMARKS MOST, PULL, FADE, SLIDE, WITHIN · how many folders are on the bar and when they are named · **HAS-SETTING**
- `SettingsLoader.java:539-602` · STREET_LIFE AIR_CLEAR, REACH, TOUCH_REACH, WAKE_REACH, ARCH_AGAIN 5s, WAKE_RISE, FOG_SIGHT, FOG, LIGHT_FADE, SOUND_FADE, FOG_FADE · reach, quiet time and fades of street life · **HAS-SETTING**
- `SettingsLoader.java:625-626,633-634,644-672` · LEVEL, RISE, buffer, CALM, ponds, falls, gaps, benches · shape and limits of the land · **HAS-SETTING**
- `SettingsLoader.java:692` · PLAINS.WALL · how far past the edge you can fly · **HAS-SETTING** cap
- `SettingsLoader.java:733-748` · BATS MOST 6, NEAR 40, ROAM 6, FROM 45 · no bats under 45% wear · **HAS-SETTING** threshold
- `SettingsLoader.java:786-830` · ALLAYS and FIREFLIES: AMONG 4, MOST 300, SEEN 96, FAR 20, LEAST 0.75 and the rest · which trees have allays and sparkles and from how far · **HAS-SETTING** caps
- `SettingsLoader.java:847,850-855,870-873,877-878` · GROWN_AT 50, WIDTH_AGE_FLOOR, clearance, falloff, VARY, OLD_GROVE, TREE_LIGHT, TREE_LITTER · tree growth and placement · **HAS-SETTING**
- `SettingsLoader.java:921-922,927-982` · STREET_NAMES MOST 500, SCREEN, ROOM, CROSSING_ROOM, FRONT, SYMBOL · caps on street names · **HAS-SETTING**
- `SettingsLoader.java:943-956` · STREET_LOOK (14 values) · what may stand on a street and where not · **HAS-SETTING**
- `SettingsLoader.java:1006-1026` · ATLAS_LEAST, ATLAS_MOST, SEARCH_MOST, SEARCH_WAIT · atlas caps and delay · **HAS-SETTING**
- `SettingsLoader.java:1041` · CREAKS_EVERY · seconds between creaks · **HAS-SETTING**
- `SettingsLoader.java:1056-1060` · PICTURES MOST 24, PIXELS 16, DIMS, LEAST, UNEVEN · only the 24 nearest pictures show, 16 pixels a block · **HAS-SETTING** cap
- `SettingsLoader.java:1083` · GUESTS.ROCKET · how long a rocket pushes · **HAS-SETTING**
- `SettingsLoader.java:1141-1278` · CITY_MAP DISTANCE, OPENS, CLOSEST, READY, FAR_HEIGHT, FADE, FRESH_DAYS 30, HEIGHT_ZOOM and the rest · map zoom limits, when it closes, what counts as fresh · **HAS-SETTING**
- `SettingsLoader.java:1386` · DATA_HEIGHT_RATIO · binary files follow another height rule than text · **HAS-SETTING** special case by file type
- `SettingsLoader.java:1407` · ERAS.LAST 12 · weeks of edits for the newest era · **HAS-SETTING** threshold
- `SettingsLoader.java:916` · # then base 16 · **STAY** color format

## settings/WorldSettings.java

- `WorldSettings.java:23` · " Requires Bloom enabled…" · cut out of descriptions · **STAY** web-only remark
- `WorldSettings.java:26-701` · the fixed list of settings that show in the editor · a setting missing here can only be changed in the file. Every own (Minecraft) setting is in it. Read by the loader but NOT in it: BUILDINGS.SATURATION_MIN 50, SATURATION_MAX 100, LIGHTNESS_MIN 5, LIGHTNESS_MAX 40, HUE_EXT_MAP, BUILDING_DIMENSIONS.FLOOR_HEIGHT, EMPTY_SLAB_FLOORS · **SETTING** the four map colors and the hue list should be in it
- `WorldSettings.java:714-717,754-757` · title rules: one-word names get their group's name in front; only the first letter is a capital · **STAY** editor wording
- `WorldSettings.java:730` · "<title>'s <kind>." · text for a setting without a description · **STAY** editor wording
- `WorldSettings.java:746` · 1 · step of a number that names none · **STAY** editor only
- `WorldSettings.java:811-812` · min and max from the settings file · the editor refuses anything outside. Some of those ends are look rules themselves: WEAR.CURVE and WEAR.WINDOWS can't go under 1, so wear can never be made to show faster than evenly; WEAR.LEAD stops at 0.9; RAIN_SKY.DARK at 0.6; UNDERSIDE.LANTERNS at 0.05; BATS.MOST at 20; FOREST.VARY at 0.8 · **UNSURE** each end is a fixed choice, kept in settings-own.json
- `WorldSettings.java:818-819` · # and six digits · colors only in this form · **STAY** file format
- `WorldSettings.java:831-832` · no spaces · refuses "wall color" as a land block · **STAY** only buildings have one
- `WorldSettings.java:838` · 1 · a street is at least 1 unit (a quarter block) wide · **STAY** zero can't be laid out
- `WorldSettings.java:845-854` · first width step starts at 0, each later one above the one before · **STAY** order is needed
- `WorldSettings.java:836-854` · number of street widths · widths can be changed but no step added or removed (5 now) · **SETTING** how many street sizes there are is fixed by the file
- `WorldSettings.java:869` · smallest can't be over largest · **STAY** impossible pair
- `WorldSettings.java:903` · 6 digits · rounding of saved numbers · **STAY** invisible

## settings/AgeFade.java

- `AgeFade.java:15` · clamp 0 to 1, straight line · how a map color fades with age; done before 100 if AGE_FADE is over 1 · **STAY** speed is a setting
- `AgeFade.java:16-17` · min(1, ...) · old buildings never get richer or lighter than new ones · **STAY** guards swapped settings; could be noticed only then
- `AgeFade.java:21` · (most + least) / 2 · fades towards the gray of the color's own lightness · **STAY** color math
- `AgeFade.java:18-24` · 255, 16, 8, 24 · color bits · **STAY** format

## settings/Aging.java

- `Aging.java:13` · at least 1 day · half-life floor · **STAY** avoids dividing by zero
- `Aging.java:14` · ruin at least half + 1 day · **STAY** keeps the curve valid, but silently moves RUIN if it is set under the half-life
- `Aging.java:15` · at least 1 edit · **STAY** same
- `Aging.java:20` · 100% and no more · nothing wears past RUIN · **STAY** end of the scale
- `Aging.java:19-23` · logarithm · wear comes fast at first, then ever slower. The two fixed points are settings, the kind of curve is not · **UNSURE** the shape of time itself; even aging needs half = ruin/2
- `Aging.java:32-35` · log of (1+FIXES)^(1-worn) + 1 · each edit repairs less than the one before, and the amount is fixed by FIXES · **UNSURE** the amount is a setting, the falling-off isn't
- `Aging.java:39` · bend formula · makes half-life exact · **STAY** math
- `Aging.java:28` · straight line if half is exactly ruin/2 · **STAY** math, the same curve backwards

## settings/AllayLook.java

- `AllayLook.java:64` · 1 - age^LINGER · how sparkles go out · **HAS-SETTING**
- `AllayLook.java:80,109` · straight line from least to most commits · allay size and trail size · **UNSURE** in a repo with one very busy person everyone else looks smallest; commit sizes use a logarithm instead (Forest:143)
- `AllayLook.java:85` · never under 1 · far sparkles grow, near ones never shrink · **STAY** growth distance is a setting
- `AllayLook.java:94` · straight from behind to ahead · trees at your side count half as much farther · **STAY** ends are settings
- `AllayLook.java:104` · 2 · sparkles are all there from HALF the distance where they begin to show · **SETTING** the setting's own text even says "from halfway"
- `AllayLook.java:114` · evenly spread pick · which sparkles stay without an allay · **STAY** which one doesn't matter
- `AllayLook.java:126` · 5.3, 7, 3.1, 3 · speed and offsets of the two twinkle waves · **SETTING** pulse speed is one, twinkle speed isn't
- `AllayLook.java:127` · flicker only ever makes it darker · **STAY** amount is a setting
- `AllayLook.java:133` · halves (1, 2, 4, 8) · far trees show only every 2nd, 4th… sparkle, bigger · **SETTING** how quickly they thin out is fixed
- `AllayLook.java:103` · never under 0 · being under a treetop doesn't shorten how far sparkles show · **STAY** distance above is a setting

## settings/ArrivalGlow.java

- `ArrivalGlow.java:13` · squared · the arrival light goes quickly at first, then slowly · **UNSURE** easing; strength and length are settings
- `ArrivalGlow.java:12` · 0 seconds means none · **STAY**

## settings/FileLabels.java

- `FileLabels.java:11` · 0 means none · no other rule · **STAY**

## settings/FogSettings.java

Nothing.

## settings/GemLook.java

- `GemLook.java:26-30` · GEM, CUBE, PLAIN · the three shapes there are · **STAY** each is a drawing
- `GemLook.java:37` · never under MIN_RADIUS · small cities still get a visible gem · **HAS-SETTING**
- `GemLook.java:42` · 2 + bob · highest point of the gem · **STAY** geometry
- `GemLook.java:47,53-56` · colors in order, blended evenly, wrapping round · **STAY** period is a setting
- `GemLook.java:61-64` · 16, 8, 255 · color bits · **STAY** format

## settings/GroundName.java

- `GroundName.java:25` · 60 · STAYS at 60 secretly means "always" · **UNSURE** it is the slider's top end, but nothing tells the player
- `GroundName.java:29` · from above it always shows · flying ignores both STAYS and DOWN · **SETTING** no way to have it only when looked at from the air
- `GroundName.java:39` · plus your height when above · the name lies farther ahead the higher you are, one block per block · **SETTING** fixed 1:1
- `GroundName.java:41` · never farther than AHEAD · **HAS-SETTING**
- `GroundName.java:46` · never under 1 · grows from GROWS blocks up · **HAS-SETTING**

## settings/HoverLook.java

- `HoverLook.java:19` · straight line · size grows evenly with the light · **STAY** ends are settings

## settings/LayoutSettings.java

Nothing (holds values only).

## settings/MapColors.java

- `MapColors.java:50` · 2 · small things begin at SMALL_FROM blocks and are all there at two thirds of that · **SETTING** how soft that change is
- `MapColors.java:55` · by day a road has one color · era colors only at night · **SETTING** same as SettingsLoader:1107
- `MapColors.java:60,65` · mixes with 0 (black) · shaded grass and shadows always go towards black · **SETTING** shadow color; only strength is one
- `MapColors.java:45,70,75,80` · which color mixes with which (gate with ink, soft writing with page, leaves and quiet buildings with grass) · **UNSURE** amounts are settings
- `MapColors.java:84-88` · color bits · **STAY** format

## settings/MapLabels.java

- `MapLabels.java:19` · ROOM = 4 · a building narrower than 4 map dots has no icon on the held map (also used by mod/MapPage.java:52) · **SETTING** big map has ICON_FROM 6

## settings/NameFade.java

- `NameFade.java:17` · straight line · names fade evenly between the two distances · **STAY** ends are settings
- `NameFade.java:18` · looking at one brings it back fully · **STAY** intended by the settings' own text

## settings/NameLook.java

- `NameLook.java:32` · min(1, widest/wide), max(1, away/far) · long names shrink, far ones grow · **HAS-SETTING**
- `NameLook.java:33` · screen cap · **HAS-SETTING**
- `NameLook.java:44` · tall / 2 · the middle of the name follows where you look · **STAY** centered
- `NameLook.java:44` · clamp between gem + LOWEST and HIGHEST · **HAS-SETTING**

## settings/PaletteSettings.java

Nothing (holds values only).

## settings/PictureSettings.java

- `PictureSettings.java:41-42` · LEAST + (1 - LEAST) * (1 - age)^DIMS · pictures go darker with wear · **HAS-SETTING**
- `PictureSettings.java:49` · fonts and byte patterns share one on/off · **UNSURE** same switch as the web app

## settings/RainSky.java

- `RainSky.java:14` · STORM = 0.7 · a thunderstorm darkens 70% more on top of rain · **SETTING** rain's own darkness is one
- `RainSky.java:17` · NIGHT_TOP = #0E0E15 · how much lighter rain clouds make the night sky above · **SETTING** fixed color
- `RainSky.java:19` · NIGHT_LOW = #181825 · the same at the horizon · **SETTING** fixed color
- `RainSky.java:21` · BLUE = #E6EBFF · the tint of every gray rain sky · **SETTING** fixed color
- `RainSky.java:27` · never under 0 · **STAY** no light below none
- `RainSky.java:38` · at least 1 tick · **STAY** game unit
- `RainSky.java:42` · average of red, green, blue · what counts as gray · **STAY** color math

## settings/SkyChange.java

- `SkyChange.java:13` · FOG_LASTS = 1.7 · fog takes 1.7 times as long to come round as the stars · **SETTING** the other two times are
- `SkyChange.java:16-24` · stars fade exactly as the river brightens · the two always swap · **UNSURE** amounts are settings, the link isn't
- `SkyChange.java:28` · sine wave, 60 · even coming and going · **STAY** plain wave; 60 is seconds in a minute

## settings/SkyDay.java

- `SkyDay.java:15-16` · noon 0.25, midnight 0.75 · day and night are always equally long · **SETTING** there is no "how much of the day is night"
- `SkyDay.java:18` · 360 · **STAY** degrees
- `SkyDay.java:32` · the sun always goes straight up to 90 degrees · no low winter sun · **UNSURE** the game draws its sun that way
- `SkyDay.java:33` · first half sunrise colors, second half sunset colors · **STAY** what they are for
- `SkyDay.java:34-36` · DARK, NEAR, HIGH · when each look is reached · **HAS-SETTING**
- `SkyDay.java:41` · 3 - 2 * part · soft start and end of each sky change · **STAY** easing nobody would name
- `SkyDay.java:26` · 0.5 · sunset is exactly half a day after sunrise · **SETTING** same rule as lines 15-16
- `SkyDay.java:40` · clamp 0 to 1 · **STAY** ends of a blend

## settings/SkyLook.java

- `SkyLook.java:24` · full river, full stars, no clouds, no light · what a city's night is · **STAY** it means "add nothing to the night", whose looks are settings
- `SkyLook.java:19-20,42` · color bits · **STAY** format

## settings/SkySettings.java

Nothing (holds values only).

## settings/StreetLook.java

- `StreetLook.java:27` · (road - CLEAR_WAY) / 2 · a street too narrow has no benches or barrels at all · **HAS-SETTING** holds back
- `StreetLook.java:27` · split evenly on both sides · **STAY** centered
- `StreetLook.java:32` · logarithm base 2 · arches grow by the same amount for each doubling · **STAY** the setting is described that way

## settings/TitleLook.java

Nothing.

## settings/TreeLook.java

- `TreeLook.java:44` · never over 1, grown at GROWN_AT · trees stop growing when a building of that age is 50% worn · **HAS-SETTING** cap
- `TreeLook.java:48` · straight line · height follows grown-ness · **STAY** ends are settings
- `TreeLook.java:53` · straight line · width by commit size and age · **STAY** ends are settings
- `TreeLook.java:59` · 0.5 · if all widths are the same a commit counts as middling · **STAY** only for the words on a card
- `TreeLook.java:74-75` · snow comes from the time of year only · not from weather or where the city is · **STAY** the amounts are settings
- `TreeLook.java:80` · over 0 is "Snowy" · the word on the card and the map · **STAY** any snow is snow
- `TreeLook.java:86` · even chance · the three woods of a season are equally common · **SETTING** packs have "how often", trees don't
- `TreeLook.java:95,104` · half before, half after · the blend is centered on a season's first day · **STAY** centered
- `TreeLook.java:103,108-109` · 3, 13, 12, 24 · four seasons of three months, winter starting in December · southern half of the world has it upside down · **SETTING** when seasons start
- `TreeLook.java:114` · leaves change on the first of a month, no blend · **UNSURE** ground litter and snow blend, leaves don't; the setting's text says so

## settings/WildLook.java

- `WildLook.java:16` · BESIDE = 0.25 · right beside a building a quarter of the plants still grow · **SETTING** CALM only says how far the thinning goes
- `WildLook.java:33` · straight line, at most 1 · plants of other eras come back evenly over ERAS blocks · **HAS-SETTING**
- `WildLook.java:38` · straight line, at most 1 · plants thicken evenly over CALM blocks · **HAS-SETTING**

---

# city/

## city/AuthorShapes.java

- `AuthorShapes.java:23-27` · most commits first, then by name · who gets their first-choice sparkle shape · **UNSURE** a player may wonder why theirs isn't the same in every repo
- `AuthorShapes.java:29` · no shape twice until all are used · **STAY** helps tell people apart
- `AuthorShapes.java:39` · 31 · picks a shape from the name; nobody can choose theirs · **STAY** needs a fixed pick; SETTING if people should choose

## city/Wear.java

- `Wear.java:15` · 86400 · seconds in a day · **STAY** unit
- `Wear.java:17` · UNKNOWN = 50 · a file without any date looks half worn · **SETTING** visible on whole folders in repos where dates are missing
- `Wear.java:24,26` · with git history wear follows every edit, without it only the last date · **STAY** uses what is known
- `Wear.java:35` · never under 0 · a date in the future is new · **STAY**
- `Wear.java:42-43` · a new era builds it anew · wear from before the last era change is forgotten · **SETTING** a real rule: one edit that reaches a new era takes off all wear, whatever FIXES says
- `Wear.java:49-51` · each week a file was worked on repairs once, however much was done in it · **STAY** same counting as for eras; a player may notice that a busy week repairs no more than one small edit
- `Wear.java:31` · 0 or less is 0 days · **STAY** editor preview

## city/FileFacts.java

- `FileFacts.java:30-31,148-153` · 1024, KB and MB, one decimal · sizes on cards; 3 GB reads "3072.0 MB" · **STAY** wording; no GB step
- `FileFacts.java:32-33` · "MMM d, yyyy", English · dates on every card, US order, whatever the game's language · **SETTING** text rule
- `FileFacts.java:38` · no line count for binary files and media · **STAY** they have none
- `FileFacts.java:55-61` · the earlier of git's date and the first work · **STAY** corrects moved files
- `FileFacts.java:65-66,49-52` · UTC · "today" and days are the same for everyone, so near midnight a commit can read a day off · **UNSURE**
- `FileFacts.java:71-73` · 1 · anything but a picture with a known size hangs square · **UNSURE** letters and byte patterns are always square
- `FileFacts.java:79-81` · "×", "line", "size unknown" · order and words · **SETTING** text rule
- `FileFacts.java:107,111,114,121,128,133` · "committed today", "committed … ago", "Edited", "Created", "edited today", "no edits for", "avg … without edits", "no files changed", "edited … files" · the words on cards · **SETTING** text rule (or a language file)
- `FileFacts.java:111-114` · the created date only if there is no edited date · **SETTING** a card never has both
- `FileFacts.java:137-142` · only the largest whole unit · 1 year 11 months reads "1 year"; no weeks · **SETTING** text rule a player notices
- `FileFacts.java:145` · thousands comma, adds "s" · English only · **STAY** grammar; goes with a language file

## city/CityLoader.java

- `CityLoader.java:36` · 29,999,983 · a city past this is refused · **STAY** Minecraft's world edge
- `CityLoader.java:43-46` · "Resolving source", "Cloning", "Scanning files", "Building city" · loading words · **STAY** same as the web app
- `CityLoader.java:77-82` · "Counting", "Downloading", "Unpacking", "Writing files" · **STAY** wording
- `CityLoader.java:72,264,272,277` · "…", "· n MB", "n files", "n ahead of you" · **STAY** wording
- `CityLoader.java:99` · progress never goes back a stage · **STAY** deliberate; would read as starting over
- `CityLoader.java:130,144,167` · how many load at once (passed in; `LOADS_AT_ONCE` in mod/CodeCityMod.java:140) · others queue · **UNSURE** a server owner may want it; value is outside this part
- `CityLoader.java:158-159` · one load per player, a second replaces the first · **STAY** one person goes one place
- `CityLoader.java:192-195` · a load nobody waits for stops · leaving the screen throws its progress away · **UNSURE**
- `CityLoader.java:132-133` · settings are read once when the loader is made · a changed size or color setting only reaches cities once a new loader is made · **UNSURE** trees and plaza (237-238) are read each time
- `CityLoader.java:203` · 64 MB stack · **STAY** technical, see CityFactory
- `CityLoader.java:221,253,302` · three error texts · **STAY** wording
- `CityLoader.java:244` · 1,000,000 · nanoseconds to ms for the log · **STAY** log only
- `CityLoader.java:267` · 100, -1 for unknown · **STAY** percent for the loading bar

## city/WearWords.java

- `WearWords.java:7-10` · "Fresh", "A little worn", "Worn", "Very worn" · the four words, and that there are four · **SETTING** text rule; the limits are settings, the words aren't
- `WearWords.java:24` · at least 1%, rounded down · 0.2% reads 1%, 32.9% reads 32% · **STAY** honest at both ends
- `WearWords.java:24` · "Fresh" has no percent · **STAY**
- `WearWords.java:30,38` · fresh is only exactly 0 · **STAY** what the owner asked for: any wear counts
- `WearWords.java:32` · OLD never under WORN · **STAY** order
- `WearWords.java:48-50` · (age/100)^CURVE, CURVE 2 · **holds wear back**: at 1% a building shows 0.01% of its wear, at 10% 1%, at 33% 11%, at 50% 25% · **HAS-SETTING** the largest remaining version of "looks new until"
- `WearWords.java:53-55` · (age/100)^1.5 · windows: 0.1% at 1%, 3% at 10%, 35% at 50% (mod/Builder.java:139-140 makes sure the first window does go at any wear) · **HAS-SETTING**
- `WearWords.java:58-60` · no hole at all until WORN (33), then from tiny to full, with the same CURVE · **HAS-SETTING** a second threshold; holes can't be told to start apart from the word "Worn"
- `WearWords.java:63` · a power curve · the kind of easing · **STAY** strength is a setting

## city/Picture.java

- `Picture.java:19,26` · ".svg" · SVG files never show their picture · **STAY** Minecraft can't draw SVG; a player does notice blank buildings
- `Picture.java:22` · .woff2, .woff, .ttf, .otf · which files are fonts · **SETTING** list of file types
- `Picture.java:25` · empty files have none · **STAY**
- `Picture.java:26` · other image kinds as the scan says · **STAY** decided by the scan
- `Picture.java:28` · every other binary or media file gets a byte pattern, videos and sounds too · **SETTING** which file kinds do what is fixed

## city/Styles.java

- `Styles.java:17` · one era, no gates · without packs · **STAY** fallback when nothing is installed

## city/MostCommon.java

- `MostCommon.java:12` · 1e-9 · ties · **STAY** rounding
- `MostCommon.java:29` · near^distance · neighbors two steps off count that much of that much · **HAS-SETTING** NEAR_ERAS
- `MostCommon.java:26` · which one wins a tie is decided by the caller · see StreetEras:44 and FolderFacts:44 · **STAY** here

## city/BuildingColors.java

- `BuildingColors.java:20,109-112` · colour-families.json · the 11 colors, the hue each starts at, and for each its three blocks (concrete, wool, terracotta) and icon color · no control anywhere · **SETTING** a list of block names and colors outside both settings and packs
- `BuildingColors.java:32-37` · hash of the ending · a file type nobody listed gets a made-up hue · **STAY** same as the web app, needs some pick; a player sees odd colors on unknown types
- `BuildingColors.java:34,37` · 5, 360 · **STAY** hash and degrees
- `BuildingColors.java:41-45` · from_hue limits, red wraps round · **SETTING** part of colour-families.json
- `BuildingColors.java:65` · a color that isn't in the list falls back to the hue · **STAY**
- `BuildingColors.java:80-81,87-89` · UTC, 10 letters is a bare date · **STAY** date format
- `BuildingColors.java:101-103` · exactly three steps: vivid, muted, faded · **STAY** matches the three ages packs have
- `BuildingColors.java:75` · # then base 16 · **STAY** color format

## city/AuthorColors.java

- `AuthorColors.java:5` · LIGHT = 0.78 · how light every author's color is · **SETTING** allay and sparkle color
- `AuthorColors.java:6` · STRONG = 0.18 · how strong it is · **SETTING** same
- `AuthorColors.java:14-19` · 0.3963…, 0.2158… and 13 more · OKLCH to RGB · **STAY** color standard
- `AuthorColors.java:24` · 0.0031308, 12.92, 1.055, 2.4, 0.055, 255 · sRGB · **STAY** color standard
- `AuthorColors.java:23` · clamp · **STAY**

## city/StreetPlan.java

- `StreetPlan.java:42` · a folder without files looks like the one it is in · **STAY** nothing else is known
- `StreetPlan.java:42` · the top one without any is new and empty · **STAY**
- `StreetPlan.java:54-57` · the main street is entered from the south · **STAY** the city runs north by design, see CityFactory:141
- `StreetPlan.java:58-73` · a side street's entrance is at its parent's edge · **STAY** geometry
- `StreetPlan.java:78-84` · the part in front of a side street is as deep as that street is wide · **STAY** geometry

## city/FolderFacts.java

- `FolderFacts.java:36,44-45` · the most common wear WORD wins, then the average of only those buildings · a folder with 60 fresh and 40 very worn files has a street with no wear at all · **SETTING** holds street wear back; "average" would be progressive
- `FolderFacts.java:44` · false: a tie goes to the less worn · **SETTING** tie rule, and the opposite of StreetEras
- `FolderFacts.java:41` · NEAR_ERAS is used for wear too · one setting drives two things · **UNSURE**
- `FolderFacts.java:36` · groups follow WORN and OLD · changing when something is CALLED worn also changes how streets look · **SETTING** side effect
- `FolderFacts.java:53` · rounded to a day · **STAY**
- `FolderFacts.java:66-74` · everything at any depth counts the same · **UNSURE** a busy subfolder can decide the main street's look
- `FolderFacts.java:82-83` · empty folders copy age · **STAY**
- `FolderFacts.java:88-89` · "n files", "n folders", folders only if any · **STAY** wording
- `FolderFacts.java:38` · the latest edit of any file is the street's date · **UNSURE** the card's date can be today while the street looks worn

## city/CityFactory.java

- `CityFactory.java:38` · 64 MB · **STAY** technical
- `CityFactory.java:49-53` · laid out twice so gates have room · **STAY** technical
- `CityFactory.java:66-67` · ROOT_END_PAD / PARENT_JOIN_PAD plus the gate's depth · **HAS-SETTING**
- `CityFactory.java:79` · BLOCKS_PER_FLOOR = 4 · every floor of every building is 4 blocks · **UNSURE** packs are drawn for it, so changing it needs new drawings; constant is in render/BlockGrid
- `CityFactory.java:84` · 0 floors is an empty lot · **STAY** empty file
- `CityFactory.java:97,108` · the main street is called after the repo · **STAY**
- `CityFactory.java:126-131` · only files right in the folder, within FRESH_DAYS · what makes a folder "freshest" on the map · **HAS-SETTING**
- `CityFactory.java:133-138` · plaza centered at the start · **STAY** size is a setting
- `CityFactory.java:141-152` · turned a quarter · every city's main street runs north · **UNSURE** a choice, though everything counts on it
- `CityFactory.java:154-164` · wear is measured at the scan's date, not today · a city opened from an old scan does not age · **UNSURE** the cards count from today (FileFacts:65), so card and building can disagree

## city/City.java

- `City.java:21-22,30-38` · missing lists and names filled in for old saves · **STAY** old file format

## city/CityBuilding.java

- `CityBuilding.java:24-26` · one wall block by wear word · the plain box when no pack can build a file · **STAY** emergency fallback; its look is ColorStep

## city/ColorStep.java

- `ColorStep.java:9-15` · Fresh and A little worn = vivid, Worn = muted, Very worn = faded · the fallback box jumps in color at 33 and 67 and shows nothing before 33 · **SETTING** a step, not progressive; only on fallback boxes
- `ColorStep.java:5-7` · three steps · **STAY** matches the packs' ages

## city/CityStreet.java

Nothing (geometry).

## city/FileIcons.java

- `FileIcons.java:19-27` · file-icons.json: names, endings, and which icon is for a plain file, data, folder and repo · the whole icon table has no control · **SETTING** list; same table as the web app
- `FileIcons.java:39-43` · exact name first, then ending, then data, then plain · **STAY** same order as the web app
- `FileIcons.java:52` · unknown icon is a plain file · **STAY** fallback
- `FileIcons.java:30` · the badge is the last picture on the sheet · **STAY** file format
- `FileIcons.java:55-65` · example icons · **STAY** editor preview only
- `FileIcons.java:89-96` · sheet rows and columns · **STAY** file format

---

# pack/

## pack/Eras.java

- `Eras.java:14` · MIDDLE = 50 · a file with unknown edits gets the palettes of the middle of its era · **STAY** unknown has to be somewhere
- `Eras.java:24` · last^(i / (many-1)) · each era takes about as many times longer as the one before. With LAST 12 and five packs: 1, 2, 3, 6, 12 weeks · **SETTING** a player can only move the last one; the steps between are a formula
- `Eras.java:25` · at least one week more than the last · with many packs the real last era can come after LAST · **STAY** otherwise an era would be empty
- `Eras.java:31-35` · unknown counts as 0 edits, so the oldest style · **UNSURE** visible on repos without history
- `Eras.java:8,12` · only ever up · a building never goes back an era · **STAY** edits only add up
- `Eras.java:45-46` · 100 * start / edits · in the last era the palettes shift ever slower and never end · **PACK** how the last era moves through its palettes is fixed
- `Eras.java:49` · 0.5 · middle of a week · **STAY** rounding
- `Eras.java:55-58` · the same backwards · **STAY** editor preview only

## pack/Badge.java

- `Badge.java:12-13,17` · color format, empty badge · **STAY** format

## pack/Air.java

- `Air.java:16,48` · silent, one note, 0.2 s apart, no echo, loudness 0.5 · what a pack without an arrival sound has · **STAY** it is silent; 0.2 and 0.5 are only the editor's starting values
- `Air.java:51,59-61` · 12 half steps either way · **STAY** Minecraft's pitch range
- `Air.java:56-57` · 0 to 5 seconds between notes · **UNSURE** 5 is an arbitrary top
- `Air.java:65-66` · 0 to 1 · **STAY** loudness scale
- `Air.java:78-80` · straight line from fresh to old · particles change evenly with the street's age · **STAY** both ends are in the pack
- `Air.java:19-20` · color format · **STAY** format

## pack/Choose.java

- `Choose.java:17-20` · by frequency, always the same for the same file · **STAY** frequencies are in the pack

## pack/Grow.java

- `Grow.java:34-47` · repeats only whole marked parts · a building often ends up narrower than its plot, leaving empty ground · **STAY** nothing may be stretched; BESIDE in the pack caps the gap
- `Grow.java:40` · too wide even without repeats: not used · **STAY** doesn't fit
- `Grow.java:53-63` · takes rows from the biggest repeat first · how arches and the like are made lower · **STAY** fair shares
- `Grow.java:91-95` · a repeat without a floor in it never repeats upwards · **PACK** holds back; a pack can't have a plain band that grows
- `Grow.java:114-121` · repeats that touch are versions of each other · **PACK** a drawing rule no pack can turn off
- `Grow.java:130-133` · least used first, never the same twice if that can be helped, then chance · how versions alternate · **PACK** versions have no "how often"
- `Grow.java:150-172` · floors shared as evenly as possible between repeats · **PACK** a pack can't say "grow the middle first"
- `Grow.java:20,132,144-146` · 31, 6, 0/1 · **STAY** hash and counting

## pack/PackDraft.java

- `PackDraft.java:21` · AGES = 0, 50, 100 · a pack can describe only new, half worn and ruin; everything between is a mix of two · **PACK** fixed list; 25 or 10 can't be drawn
- `PackDraft.java:24` · file colors come from colour-families.json · **STAY** see BuildingColors
- `PackDraft.java:33,290` · 0 is "the whole building at once" · **STAY** format
- `PackDraft.java:67,211` · 0 to 100 · a palette without a part is for the whole era · **STAY** default, pack can say
- `PackDraft.java:193` · 1 · default frequency · **STAY** default, pack can say
- `PackDraft.java:249` · 1 · default patch: every block on its own · **STAY** default, pack can say
- `PackDraft.java:225-231` · no fitting palette means all of them, even ones set to never · **STAY** fallback
- `PackDraft.java:236-244` · 100 steps · share shown in the editor · **STAY** editor only
- `PackDraft.java:278-279,429-431,535-537` · 0 to 100 limits · **STAY** scale
- `PackDraft.java:199,255,574` · not below 0 / 1 · **STAY**
- `PackDraft.java:374,385-406` · a new block gets an even share, the others keep their proportions, whole percents only · nothing can be rarer than 1% · **PACK** a 0.5% detail is impossible
- `PackDraft.java:439-440` · without BESIDE any gap is fine · **STAY** default, pack can say
- `PackDraft.java:448-449` · day unless the pack says night · **STAY** only for comparing pictures
- `PackDraft.java:518` · 1 · default loudness · **STAY** default, pack can say
- `PackDraft.java:522` · empty text · **STAY** format
- `PackDraft.java:26-59` · 15 key names and the four row kinds (blocks, walls, windows, lights) · **STAY** file format
- `PackDraft.java:95,627-635` · editor messages and no two alike names · **STAY** editor wording

## pack/Palette.java

- `Palette.java:22-26` · "wall color", "window", "window light" · the only three labels that know a file's color · **STAY** format; PACK if a roof or door should be able to
- `Palette.java:27-29,216-228` · air and anything ending in "_slab" count as a hole · a slab used as ordinary wear in a wall is held back until WORN like a hole · **PACK** a name rule; stairs, walls and fences don't count
- `Palette.java:50` · window light colors only if the pack has a light row · **STAY**
- `Palette.java:60-67` · concrete, wool, terracotta for ages 0, 50, 100 · the walls of a pack that gives no wall blocks · **PACK** default blocks from colour-families.json
- `Palette.java:85-90` · the first block of the oldest age that isn't air · which block "sure" puts on a building · **PACK** order in the list decides, nothing says so
- `Palette.java:102-103` · an age left empty looks like the one before · **STAY** documented in the editor
- `Palette.java:107-109,200-203` · same as new, then changed, then hole · a spot only ever gets worse · **STAY** what makes wear progressive
- `Palette.java:113-127` · parts that carry something never fall out · a ruin never collapses under its own roof · **UNSURE** keeps buildings standing
- `Palette.java:130-133` · anything with air among its new blocks "comes with age" (moss, leaves) · **STAY** reads the pack
- `Palette.java:161-163,240-253` · for a whole-building patch the blocks go in turn, switching halfway between ages, at shown wear 25 and 75 (real age 50 and 87) · the whole building changes at once · **PACK** a jump, not progressive; the halfway points are fixed
- `Palette.java:168-172` · straight mix between two ages, each spot changes once · **STAY** this is the gradual fade
- `Palette.java:173-176` · a hole grows from the middle of its patch out, none before WORN · **HAS-SETTING** holds back
- `Palette.java:190` · window lights have no early or late spots · **STAY** windows would not be rained on
- `Palette.java:191` · sheltered spots wait for lead / 2 = 0.3 of the first stage · **with the shipped settings nothing sheltered changes until a building is about 39% worn**; exposed spots begin at once (about 5% of them by 10% wear) · **SETTING** LEAD is a setting, but the halving is not, and it is an unnamed "looks new until 39%"
- `Palette.java:191` · `!comesWithAge` · moss, leaves and other things that gather with age always wait as sheltered spots do, even in the damp where they'd start · so none before about 39% unless the pack says "sure" · **SETTING** hidden delay, backwards from real life
- `Palette.java:196` · anything over 0 is worn · **STAY** what the owner asked for
- `Palette.java:231-237` · instead of a hole, what was there before · **STAY** follows from the hole rule
- `Palette.java:262-285` · patches are uneven blobs, one middle in each cube · the shape of every patch of wear · **UNSURE** size is in the pack, shape isn't
- `Palette.java:263-265` · at patch size 1 a hole's size is chance · **STAY**
- `Palette.java:174,176,189,265,276-278` · 1 to 7 · which chance is used for what · **STAY** hash
- `Palette.java:288,293-296` · 31, 1,000,003, hex numbers, 30, 27, 31, 11 · **STAY** hash; changing one reshuffles every city

## pack/Shape.java

- `Shape.java:39` · over the pack's most floors: not used · **STAY** value is in the pack
- `Shape.java:40-42` · plots are always square, width and depth fill the same room · **STAY** decided layout
- `Shape.java:43` · all three ways have to fit · **STAY**
- `Shape.java:50` · at least 1 floor · **STAY** editor only

## pack/StreetEras.java

- `StreetEras.java:30` · files with unknown edits don't count · **STAY**
- `StreetEras.java:44` · true: a tie goes to the newer era · **SETTING** tie rule, opposite of FolderFacts
- `StreetEras.java:41-51` · the most common era wins whole · a street never mixes eras · **UNSURE** the owner asked that a street be an era it really has
- `StreetEras.java:55-60` · a street without files takes its parent's · **STAY**

## pack/Timeline.java

- `Timeline.java:19,24` · "edited across", "edited across avg" · **SETTING** text rule
- `Timeline.java:28-31` · "12+ weeks" · a file with 90 weeks of edits reads the same as one with 12 · **SETTING** hides a real number from the card
- `Timeline.java:11-15` · 0 if unknown or last · **STAY**
- `Timeline.java:39-42` · every era is equally wide on the card's bar, though later ones take far longer · **SETTING** bar could be to scale
- `Timeline.java:40` · in the last era the mark stays put · **STAY** nothing comes after

---

# tree/

## tree/CityTree.java

- `CityTree.java:20` · 7, 31 · the chance each commit's tree has · **STAY** hash

## tree/Flight.java

- `Flight.java:16` · EARLY = half a turn · an allay may leave a tree up to half a turn before the top · **SETTING** mentioned in the text of ALLAYS.HIGHEST but not adjustable
- `Flight.java:18` · TRIES = 64 · how finely it looks for the best moment · **STAY** smoothness only
- `Flight.java:95` · half a turn more at a tree it must leave · **SETTING** same constant
- `Flight.java:89-90` · waits at a tree while a closer one is still being worked out · **STAY** technical
- `Flight.java:112-128` · always the closest tree it hasn't been to, then starts over · **UNSURE** the allays' route
- `Flight.java:10` · always up around one and on to the next · never down, never rests · **UNSURE** movement style
- `Flight.java:94` · never goes back along its path · **STAY** technical

## tree/Forest.java

- `Forest.java:29` · STEP = 2 · trees only stand on every second block · **STAY** speed; hardly visible
- `Forest.java:31,90` · 4,000,000 squares · a very big forest is placed on a rougher grid (4, 6… blocks) · **STAY** memory and time
- `Forest.java:33` · FILLED = 0.5 · guess of how much of the ground trees can cover, decides how wide the forest gets · **SETTING** forest width and how big the island becomes
- `Forest.java:35` · PATCH = 16 · search squares · **STAY** speed
- `Forest.java:38` · PART = 32 blocks · commits about no folder share stretches of the main street this long; also the least room between old groves (line 158) · **SETTING** two looks on one hidden number
- `Forest.java:79,86` · max(1, APART) · below 1 the forest still gets room as if leaves only touch · **STAY** estimate
- `Forest.java:81-84` · the forest is an even band all around · **UNSURE** shape of the forest
- `Forest.java:85` · 2 * most · in a deep forest trees care less about being near any street · weakens DENSITY_FALLOFF in repos with many commits · **SETTING** holds a setting back
- `Forest.java:82` · by the city's longer side · **HAS-SETTING** clearance; the web app's floor and ceiling for it (CITY_CLEARANCE_LIMITS) are ignored
- `Forest.java:108-115,321,326` · 1 · leaves keep 1 block off everything built and off the edge · **UNSURE** small, but a second clearance on top of the setting's 0
- `Forest.java:125` · 1.5 · if trees don't fit, half as much ground again · **STAY** retry, no tree is ever left out
- `Forest.java:136` · commits without a date have no tree · **UNSURE** the only commits that don't show
- `Forest.java:137-138` · newest placed first · newest trees right by the street · **UNSURE** a rule of the city; the other way round would be as possible
- `Forest.java:141` · age counted from the scan · **STAY** same as buildings
- `Forest.java:143-144,162` · logarithm of files changed · one huge commit doesn't make all others tiny · **UNSURE** how commit size becomes width
- `Forest.java:162` · 0.5 · if all commits are as big, all trees are middling · **STAY** no difference to show
- `Forest.java:168` · commits about no folder line the main street, newest at its start · **UNSURE** a rule of the city
- `Forest.java:205-209` · a folder that has no street uses the nearest one above it · **STAY**
- `Forest.java:212-214` · first ten letters of a date · **STAY** format
- `Forest.java:301` · closest to home plus DENSITY_FALLOFF · **HAS-SETTING**
- `Forest.java:327-328` · TOGETHER and APART · **HAS-SETTING** holds trees apart
- `Forest.java:263-265,103-105` · 32 bits, largest number · **STAY** technical
- `Forest.java:161` · never under 0 days · a commit from the future is new · **STAY**
- `Forest.java:222` · part of the year from day and month · **STAY** calendar
- `Forest.java:234,277-278,296-299,320,333,337-338,341-348` · smallest and largest of · **STAY** search and distance bookkeeping, no rule of its own

## tree/Litter.java

- `Litter.java:10` · MOST = 4 · pieces of petals or leaves in a block · **STAY** Minecraft's limit
- `Litter.java:13` · PATCH = 4 · patches of petals, leaves and snow are about 4 blocks wide · **SETTING** buildings have a patch size
- `Litter.java:15,34` · four ways · **STAY** Minecraft
- `Litter.java:30` · 1 - far² · thins out slowly, then fast at the edge · **UNSURE** easing; amount and reach are settings
- `Litter.java:32` · 1 to 4 by chance · **STAY**
- `Litter.java:58` · (pieces + 1) / 2 · snow under trees is only 1 or 2 layers deep · **SETTING** snow depth
- `Litter.java:57-61` · by block name: snow has layers, leaf litter has segments, everything else "flower_amount" · any other block picked in TREE_LITTER (moss carpet, for one) has no such property · **SETTING** the setting accepts any block but only flower-like ones, leaf litter and snow fit; not tried in the game
- `Litter.java:20-21` · reaches as wide as the tree · **HAS-SETTING** REACH
- `Litter.java:26` · at least 1 block · **STAY** avoids dividing by zero

## tree/Moonlight.java

- `Moonlight.java:12` · OUT = 2 · unseen lights hang within 2 blocks of leaves · **SETTING** how far a tree's glow reaches
- `Moonlight.java:14` · LOWEST = 2 · none in the lowest two blocks, so the ground stays dark · **SETTING** same glow
- `Moonlight.java:23` · only around leaves · bare trunks stay dark · **UNSURE**

## tree/OldForest.java

- `OldForest.java:19` · golden ratio · spreads commits over their groves · **STAY** even spread
- `OldForest.java:45,60` · at least 32 blocks between groves · **SETTING** see Forest:38; can overrule OLD_GROVE in small cities, making groves bigger than asked
- `OldForest.java:60` · at least 1 grove · **STAY**
- `OldForest.java:76-78` · only the first folder of a path counts · old subfolders are never told apart · **UNSURE** grouping rule
- `OldForest.java:72-73` · each folder's stretch is as long as it has commits · **STAY** follows the data
- `OldForest.java:103-118` · straight outline, starting at the plaza · groves skip the city's bays · **UNSURE** placement rule

## tree/Place.java

Nothing (geometry).

## tree/Spiral.java

- `Spiral.java:21` · RINGS = 9 · how closely a path follows a tree's shape · **STAY** smoothness
- `Spiral.java:22` · 0.001 · step for speed · **STAY** math
- `Spiral.java:24,34` · LOWEST = 1 · an allay never flies lower than 1 block, whatever ALLAYS.LOWEST says · **STAY** or it would be in the ground
- `Spiral.java:33` · at least 1 block wide · **STAY** around a trunk
- `Spiral.java:33,64` · LEAST share of the tree's width · **HAS-SETTING**
- `Spiral.java:69` · half the allay's size extra · **STAY** keeps it out of the leaves
- `Spiral.java:52,61` · 0.5 · middle of a block · **STAY** geometry
- `Spiral.java:101-104` · slow at the bottom and the top · **UNSURE** movement easing
- `Spiral.java:116` · 3 - 2 * by · smooth between rings · **STAY** smoothness
- `Spiral.java:35,47,111-112` · never negative, half width, stay on the path · **STAY** geometry

## tree/Tree.java

Every kind of tree has 16 settings, but all of these are fixed for every tree there is.

- `Tree.java:21` · golden angle · branches spread around the trunk · **STAY** natural spread
- `Tree.java:24,166` · DEEPEST = 3 · snow on a tree is at most 3 of 8 layers · **SETTING** snow depth; ground snow has its own 2
- `Tree.java:26-28` · six sides · **STAY** geometry
- `Tree.java:58` · 0.5 · rounding to blocks · **STAY** geometry
- `Tree.java:80` · 1.6 · smallest bunch of leaves · **STAY** smaller isn't a bunch in blocks
- `Tree.java:92,97-99` · 2, 1.3, 2 · how far a tree is taken to reach · **STAY** safe estimate; only changes spacing a little
- `Tree.java:105` · over 0 layers is an evergreen, and nothing in between · **STAY** two ways of drawing
- `Tree.java:114` · 2 · an evergreen's trunk ends 2 blocks under its tip · **SETTING** tree shape
- `Tree.java:118` · at least 2 skirts · **SETTING** tree shape
- `Tree.java:122` · 1.6 · narrowest skirt · **STAY** smallest shape
- `Tree.java:123` · 0.8 · each skirt fills 80% of its step, so 20% trunk shows between · **SETTING** tree shape
- `Tree.java:134` · at least 5 points, 1.2 per block · the star shape of a skirt's edge · **SETTING** tree shape
- `Tree.java:141-144` · 0.5, straight slope · how wavy and how steep a skirt is · **UNSURE** RAGGED sets the amount
- `Tree.java:148,337` · leaves never in the lowest block and never over the tree's height · **STAY** height is a setting
- `Tree.java:164` · 4 blocks · snow drifts are 4 blocks wide · **SETTING** patch size
- `Tree.java:163` · snow only on leaves, never on branches · **SETTING** bare winter trees stay without
- `Tree.java:171,181,189` · 0.55 and 0.45 · bunches at the narrow end of a crown are about 55% as big as at its widest · **SETTING** tree shape
- `Tree.java:171` · 1.2 · trunk ends at least 1.2 under the top · **STAY** room for leaves
- `Tree.java:172` · 2 + height * BRANCHES, at least 3 · every tree has two branches on top of the setting, three at least · **SETTING** BRANCHES at 0 still gives three
- `Tree.java:178` · 0.2 to 0.8 · uneven heights of branches · **SETTING** randomness that VARY doesn't reach
- `Tree.java:179` · 0.35 either way (20 degrees) · uneven directions · **SETTING** same
- `Tree.java:182` · 0.85 to 1, 0.8 · uneven length, and how deep bunches sit in the crown · **SETTING** same
- `Tree.java:185` · 0.7 to 1.3 · uneven steepness · **SETTING** same
- `Tree.java:186` · 0.7 · branches may leave the trunk a little under where BARE says they begin · **SETTING** bends a setting
- `Tree.java:193-210` · leaves that hang on to nothing are left out · **STAY** no floating leaves
- `Tree.java:215` · 1.6 · a leaning trunk bends more near the top · **SETTING** trunk shape
- `Tree.java:216-217` · 1.1, one full turn · a twisted trunk winds round once · **SETTING** trunk shape; TWIST only sets how far
- `Tree.java:225` · 0.16, squared, 0.45 · the trunk flares in its lowest 16%, by 45% · **SETTING** trunk shape
- `Tree.java:226` · 0.75 · the trunk is a quarter as thick at the top · **SETTING** trunk shape
- `Tree.java:232-238` · 0.5 steps, always joined by whole sides · **STAY** no gaps
- `Tree.java:253` · 1 · trunks under 2 blocks wide have no roots, whatever ROOTS says · **SETTING** holds a setting back on thin trees
- `Tree.java:254` · 4 or 5 roots · **SETTING** tree shape
- `Tree.java:257-262` · 0.3, 0.5 to 1, 0.7 to 1.3, 0.6, 1.1, 0.4, -0.5 · uneven direction, length, height and bend of roots · **SETTING** tree shape, one "how wild" would do
- `Tree.java:273` · 0.6 and 0.4 · the foot of every crown is 60% as wide as its widest · **SETTING** crown shape; no kind can start narrow
- `Tree.java:275` · 0.15 · the top never gets narrower than 15% · **SETTING** crown shape; no really pointed tree
- `Tree.java:280` · 5 · how strongly TWIST bends branches next to the trunk · **SETTING** one setting, hidden factor
- `Tree.java:282-283` · 0.55, 0.2 · where and how much branches bend · **SETTING** branch shape
- `Tree.java:284` · 0.6 · a branch starts 60% as thick as the trunk there · **SETTING** branch shape
- `Tree.java:286` · 1.4 · shorter branches never fork · **SETTING** holds forks back on small trees
- `Tree.java:288` · 0.45 and 0.75 · longer ones always fork exactly twice, at these places · **SETTING** number of forks
- `Tree.java:289,292-293,296` · 0.6 to 1.1, 0.35 to 0.5, 0.5, 0.75 to 1 · direction, length, height and leaves of forks · **SETTING** branch shape
- `Tree.java:307,316` · 0.5, 0.8 · steps along a branch; thinner than 0.8 is one block · **STAY** no gaps
- `Tree.java:314` · wood lies along its longest way · **STAY** Minecraft's three directions
- `Tree.java:328-329` · 1.5, 0.85 to 1.15, 1.2 · size of each bunch · **SETTING** the 15% unevenness; 1.5 and 1.2 are smallest shapes
- `Tree.java:334` · 1.1, 0.5 · every bunch is half as deep below as above · **SETTING** leaf shape; FLAT only sets the top
- `Tree.java:353-356` · luck, edge, 0.4 and 0.6 · hanging leaves are longest at the edge, and 40% to 100% of full length · **SETTING** DRAPE and STRANDS set the rest
- `Tree.java:356` · 2 · hanging leaves stop 2 blocks over the ground · **SETTING** room to walk under
- `Tree.java:363` · three big numbers · **STAY** hash
- `Tree.java:147` · under its foot a skirt follows the trunk's lowest spot · **STAY** geometry
- `Tree.java:295` · 0.5 · forks are straight, without a bend · **SETTING** branch shape

## tree/TreeForm.java

- `TreeForm.java:46` · `old.layers > 0` · an evergreen has its old shape from its first day; YOUNG_TREES has no effect on it · **SETTING** special case for one kind of tree, not progressive
- `TreeForm.java:47-62` · straight line from young to old · **STAY** both ends are settings
- `TreeForm.java:62` · 0 · and never any skirts halfway · **STAY** two ways of drawing
- `TreeForm.java:77-83` · varies lean, twist, bare, trunk, branches, rise, roots, layers; NOT clump, raggedness, widest, round, flat, drape, strands · trees of one season always have the same crown outline · **SETTING** VARY silently skips seven of its sixteen
- `TreeForm.java:86` · even chance both ways · **STAY** amount is a setting
- `TreeForm.java:79-82` · 1 to 8 · **STAY** hash

## tree/Trip.java

- `Trip.java:15` · TRIES = 32 · sides it can join the next tree from · **STAY** smoothness
- `Trip.java:16` · LEAST = 0.1 s · shortest flight · **STAY** avoids a jump
- `Trip.java:26,31` · 2 · how much longer a trip may be to join a spiral smoothly · **UNSURE** flight style
- `Trip.java:47-50` · 2, 3 · smooth path · **STAY** curve math
- `Trip.java:52` · 16 · makes ARCH the exact height halfway · **STAY** math
- `Trip.java:39,44` · shortest time, clamp 0 to 1 · **STAY** ends of a path

---

# Files read

All read in full, first line to last (import lines of most files were filtered out on display; they hold no values):

          26 city/AuthorColors.java
          41 city/AuthorShapes.java
         119 city/BuildingColors.java
          39 city/City.java
          27 city/CityBuilding.java
         182 city/CityFactory.java
         318 city/CityLoader.java
          23 city/CityStreet.java
          16 city/ColorStep.java
         154 city/FileFacts.java
         107 city/FileIcons.java
          96 city/FolderFacts.java
          36 city/MostCommon.java
          30 city/Picture.java
          85 city/StreetPlan.java
          18 city/Styles.java
          58 city/Wear.java
          65 city/WearWords.java
          82 pack/Air.java
          18 pack/Badge.java
          24 pack/Choose.java
          64 pack/Eras.java
         186 pack/Grow.java
         637 pack/PackDraft.java
         298 pack/Palette.java
          58 pack/Shape.java
          65 pack/StreetEras.java
          43 pack/Timeline.java
          26 settings/AgeFade.java
          41 settings/Aging.java
         135 settings/AllayLook.java
          15 settings/ArrivalGlow.java
          11 settings/FileLabels.java
           4 settings/FogSettings.java
          68 settings/GemLook.java
          48 settings/GroundName.java
          21 settings/HoverLook.java
          44 settings/LayoutSettings.java
          92 settings/MapColors.java
          20 settings/MapLabels.java
          20 settings/NameFade.java
          46 settings/NameLook.java
          12 settings/PaletteSettings.java
          52 settings/PictureSettings.java
          46 settings/RainSky.java
        1437 settings/SettingsLoader.java
          30 settings/SkyChange.java
          43 settings/SkyDay.java
          45 settings/SkyLook.java
          19 settings/SkySettings.java
          34 settings/StreetLook.java
           8 settings/TitleLook.java
         116 settings/TreeLook.java
          40 settings/WildLook.java
         905 settings/WorldSettings.java
          22 tree/CityTree.java
         130 tree/Flight.java
         351 tree/Forest.java
          68 tree/Litter.java
          37 tree/Moonlight.java
         143 tree/OldForest.java
          35 tree/Place.java
         133 tree/Spiral.java
         366 tree/Tree.java
          92 tree/TreeForm.java
          55 tree/Trip.java
        7725 total

Not fully read: none in these four folders. render/, layout/, scan/, client/, mod/ and editor/ are outside this part; I only looked up single callers there.
