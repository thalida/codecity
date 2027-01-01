# Audit: fixed rules in mod/src/main/java/io/codecity/mod, files 1 to 37 (Allays to Friends)

Every line is one fixed rule (trivial identical ones share a line, each with its place).
Verdicts: SETTING = should be a setting. PACK = belongs to the building pack. STAY = technical, Minecraft's own, or no effect. STAY* = same verdict, but a player could notice it, so the owner should decide. UNSURE = owner's call.
"Limits" marks a rule that holds something back, delays it or caps it.

## Allays.java

- `Allays.java:77` · 10 ticks · how often the nearest trees are looked for, so allays and sparkles react up to half a second late (limits) · SETTING timing of the city's life
- `Allays.java:79` · 1.2 · 20% more trees kept ready than are drawn · STAY performance buffer
- `Allays.java:82-85` · glitter_0 to glitter_7, played backwards · which pictures a sparkle goes through as it goes out · SETTING look of sparkles
- `Allays.java:87` · textures/sparkles.png · the picture with everyone's sparkle shapes · STAY* a resource pack can replace it
- `Allays.java:88, 733-735, 741-742` · corners and whole-picture coordinates · drawing a square · STAY drawing maths
- `Allays.java:90, 92, 626, 653-662` · the game's allay picture turned gray, then colored; face drawn in the see-through "eyes" way at full brightness · every allay is a glowing single-color ghost, never lit by its surroundings · SETTING how it glows is a look
- `Allays.java:93, 629-634` · outline only from half lit (0.5) · the line around an allay snaps on halfway through the fade · STAY* the game's outline can't fade; the 0.5 is a choice
- `Allays.java:95, 616` · 0.15 · how far a flying allay leans forward · SETTING movement look
- `Allays.java:96, 615` · 20 ticks a second, wrapped at 100,000, offset by name up to 1000 · wing animation speed and that they don't flap together · STAY the game's own clock
- `Allays.java:98` · 0.05 s · pieces of flight that leave sparkles; how smooth a trail is · STAY accuracy of the drawing
- `Allays.java:100, 460` · 0.5 s · after a stutter longer than this a trail has a gap (limits) · STAY protects against catching up
- `Allays.java:102, 308` · 2 blocks · room an allay needs around it to count as out of view · STAY size of the model
- `Allays.java:104, 289` · 8 · sides of a tree tried for a hidden starting place · STAY accuracy
- `Allays.java:106, 621-622` · -1.501 and mirrored · where the game's models have their feet · STAY Minecraft's own
- `Allays.java:173` · commits divided by the most anyone made, in a straight line · sets allay and trail size; one very busy person makes all others tiny · SETTING the curve of size
- `Allays.java:189` · hue from the name, 0 commits · color and smallest size of someone nobody counted · STAY* fallback for old scans
- `Allays.java:213` · 1 · busiest when nobody made commits · STAY avoids dividing by 0
- `Allays.java:226, 231` · 1 shape when the picture can't be read · everyone gets the same shape then · STAY fallback for an error
- `Allays.java:254, 256` · all allays vanish at once when you leave the city; rest every 10 ticks · STAY cleanup
- `Allays.java:269` · trees too far to see are left out of an allay's rounds (limits) · STAY* follows from the distance setting
- `Allays.java:277` · the `among` closest trees (setting), where trees ahead count as nearer · how many trees one person flies between (limits) · STAY already settings
- `Allays.java:290-293` · an allay that has to jump starts on a side you can't see, if there is one · SETTING behavior rule
- `Allays.java:302` · only what the game counts as visible blocks hides it · STAY
- `Allays.java:312-313, 332, 314` · +0.5, +1, half the height · middle of a tree · STAY maths
- `Allays.java:327-335, 698-700` · mixing by 31, random start, random left or right, random distance between the near and far settings · how each person's spiral differs; clockwise is always 50/50 · STAY* chance
- `Allays.java:340-352` · worked out in the background · an allay or sparkles can be missing for a moment (limits) · STAY prevents stutter
- `Allays.java:403-418` · sparkles brought stay while the allay was there at their birth · only the current and the previous tree count · STAY bookkeeping
- `Allays.java:421-430` · a burst at both ends of a jump, when seen · SETTING rule that there is one at each end (the amount is a setting)
- `Allays.java:434` · burst spreads as far as the allay is big · how wide the burst is · SETTING look
- `Allays.java:438, 702` · color off by up to the setting, evenly to both sides · STAY a setting
- `Allays.java:441` · a trail sparkle floats off equally in all directions, a twinkle only upwards (701, 704) · SETTING direction of drift
- `Allays.java:453-454` · called to a far tree it first circles that one · STAY behavior of the "comes" setting
- `Allays.java:473-475` · first sparkle half an allay behind its middle · STAY* so it doesn't cover it
- `Allays.java:484` · wave, offset by name modulo 20 · bobbing up and down; height and speed are settings · STAY
- `Allays.java:497` · nothing at all when off or no tree near · STAY
- `Allays.java:500` · only the `trees` setting's nearest trees sparkle (limits) · STAY a setting
- `Allays.java:505, 589` · whatever is looked at shows even where it would be faded · STAY* behavior of looking
- `Allays.java:533-538` · allays are only put elsewhere while out of sight, and only removed once invisible and their trail is gone (limits) · STAY* so nobody pops away
- `Allays.java:539, 567-574` · the very first time someone starts at their tree nearest the gem, else nearest a road, afterwards at the tree nearest you · SETTING starting rule
- `Allays.java:551` · a called allay goes free only after the light on its tree has faded fully (limits) · STAY* prevents flicker
- `Allays.java:560` · comes in on the side facing you · SETTING behavior rule
- `Allays.java:587` · fully visible at the looked-at tree at any distance · STAY* follows looking
- `Allays.java:598` · height over the top counts from the middle plus half · STAY maths
- `Allays.java:609-610, 612` · grows from nothing in a straight line over the hover time · an arriving allay's appearing is tied to the "comes" number · SETTING own easing
- `Allays.java:620, 619` · 180 degrees, half height · faces where it flies · STAY model orientation
- `Allays.java:627, 720` · 255 and full clamps · brightness steps · STAY color format
- `Allays.java:693, 705-706` · fades in and out as half a wave · how twinkles come and go · SETTING easing
- `Allays.java:697` · most twinkles only while their allay is at that tree (limits) · STAY the share is a setting
- `Allays.java:719` · far away only every nth sparkle shows (limits) · STAY a setting (`skips`)
- `Allays.java:720` · twinkle phase modulo 1000 · STAY chance
- `Allays.java:722` · shrinks in a straight line to half its size · sparkles never get smaller than half · SETTING look
- `Allays.java:723` · starts mixed with pure white (0xffffffff), less with age · the color new sparkles start from is always white · SETTING the amount is one, the color isn't
- `Allays.java:724-725` · glitter pictures advance evenly with age · SETTING with the glitter list
- `Allays.java:743` · full brightness · sparkles are never dark · STAY* they are lights

## ArchSounds.java

- `ArchSounds.java:27, 63` · 4 blocks a tick · moving faster than 80 blocks a second plays no arch sound (limits) · STAY* tells a teleport from a step
- `ArchSounds.java:28, 93` · 12 steps, doubling · notes are half steps · STAY how music works
- `ArchSounds.java:57-58` · quiet times forgotten in each new world · STAY cleanup
- `ArchSounds.java:65` · only on the way in, under the arch, never on the way out (limits) · SETTING when it sounds is behavior
- `ArchSounds.java:68-74` · notes follow the player · STAY* heard from everywhere alike
- `ArchSounds.java:73` · AMBIENT volume slider · STAY Minecraft's own
- `ArchSounds.java:82` · silent if played less than the "again" setting ago, per street (limits) · STAY a setting
- `ArchSounds.java:87-94` · a second arch cuts off the notes of the first (limits) · SETTING or play both; audible when flying
- `ArchSounds.java:92` · each note times `fades` of the one before · STAY from the pack
- `ArchSounds.java:98` · 20 ticks a second · STAY Minecraft's own

## ArrivalShimmer.java

- `ArrivalShimmer.java:19, 62, 69` · 3 · width of a ribbon of light, in screen pixels · SETTING look
- `ArrivalShimmer.java:21` · 2.5 · waves of light on the screen at once · SETTING look
- `ArrivalShimmer.java:22` · 0.35 · how fast they pass · SETTING look
- `ArrivalShimmer.java:65` · 0.6 + 0.4 · darkest part is 20%, brightest 100% of the strength · SETTING look
- `ArrivalShimmer.java:68` · 0.35 · light at the bottom of the screen as a share of the top · SETTING look
- `ArrivalShimmer.java:64` · sine wave, from side to side · shape and direction of the ribbons · SETTING look
- `ArrivalShimmer.java:66` · the gem's colors · STAY linked to the gem settings
- `ArrivalShimmer.java:48` · waits until no screen is open (limits) · STAY* or nobody would see it
- `ArrivalShimmer.java:55-56` · ends at once on leaving the city · STAY
- `ArrivalShimmer.java:32` · drawn under the crosshair · STAY* order on the screen
- `ArrivalShimmer.java:46, 67-68` · 1000 ms, 255 · STAY units

## Atlas.java

- `Atlas.java:38` · "Atlas" · name of the book and of its screen, and how the table is recognized · SETTING text shown to players
- `Atlas.java:31, 179-180` · an enchanting table · the block the atlas is · STAY* part of the lobby's build
- `Atlas.java:39, 105` · 512 letters · longest repo text someone can send (limits) · STAY network safety
- `Atlas.java:41` · 0xC17E0002 · version of saved maps · STAY format
- `Atlas.java:45-142` · packet formats: whole numbers, text, a share; names atlas, atlas_wanted, atlas_shown, atlas_chosen, atlas_typed, atlas_closed, atlas_says · STAY network format
- `Atlas.java:127, 218` · less than 0 = nobody knows · STAY format
- `Atlas.java:170-171` · doesn't open for spectators or while sneaking (limits) · STAY* Minecraft's habit
- `Atlas.java:172, 196, 209, 214` · only works in the lobby (limits) · STAY* someone can't pick a city from inside another
- `Atlas.java:53, 190` · city visited last comes first · order of the pages · SETTING sort order
- `Atlas.java:254-268` · maps not yet kept are made one at a time (limits) · new pages can stay blank for a while · STAY memory

## AtlasScreen.java

- `AtlasScreen.java:36` · 8 · room around everything · SETTING layout
- `AtlasScreen.java:37` · 20 · height of the line to type on and its button · STAY* the game's button height
- `AtlasScreen.java:38` · 60 · width of Go / Add · SETTING layout
- `AtlasScreen.java:39` · 20 · size of the page buttons · STAY* the game's button height
- `AtlasScreen.java:41, 230` · 5 · most cities side by side, on any screen (limits) · SETTING
- `AtlasScreen.java:42` · 6 · room between maps · SETTING layout
- `AtlasScreen.java:43, 394` · 13 and 3 · room for a name and its distance under the map · SETTING layout
- `AtlasScreen.java:44, 400` · 0.5 · long names shrink no further than half, then are cut (limits) · SETTING
- `AtlasScreen.java:45, 111` · 512 letters (limits) · STAY same as the server
- `AtlasScreen.java:47` · "Enter a repo URL or owner/repo" · text · SETTING text
- `AtlasScreen.java:49` · #FF7070 · color of problems · SETTING color
- `AtlasScreen.java:50, 207, 393, 404` · #FFD24A · color of what is picked or pointed at · SETTING color
- `AtlasScreen.java:51, 208, 210, 212, 360` · #A0A0A0 · color of quiet text and the list's edge · SETTING color
- `AtlasScreen.java:207, 359, 404` · white · other text · SETTING color
- `AtlasScreen.java:67, 68` · 14 and 4 · height of a suggestion and room inside · SETTING layout
- `AtlasScreen.java:110, 131, 107, 364, 370` · halves of those sizes · placing the line, buttons, messages and progress · STAY maths
- `AtlasScreen.java:123` · waits the "Suggest after" setting (limits) · STAY a setting
- `AtlasScreen.java:128, 274` · "Go", or "Add" for a repo without a city · SETTING text
- `AtlasScreen.java:134, 139` · "<" and ">" · SETTING text
- `AtlasScreen.java:151, 156` · no suggestions while on the way somewhere (limits) · STAY* they would be in the way
- `AtlasScreen.java:168-171` · clicking a suggestion leaves at once, without asking · SETTING behavior
- `AtlasScreen.java:181` · a click elsewhere closes the suggestions · STAY usual for lists
- `AtlasScreen.java:188` · "..." at the end · long names lose their end here, but their middle on cards · SETTING one text rule for both
- `AtlasScreen.java:203` · "star" / "stars" on the right · what a suggestion tells · SETTING text
- `AtlasScreen.java:205-210` · name first, then stars, description only in what is left · SETTING layout
- `AtlasScreen.java:199` · Card.INSIDE #212121 · color behind suggestions · SETTING color
- `AtlasScreen.java:222` · hint only while empty · STAY usual
- `AtlasScreen.java:231-237` · fewer columns when maps would be under the "Smallest" setting; rows by most area filled · STAY* how the page fills
- `AtlasScreen.java:247-249` · last row and all rows centered · SETTING layout
- `AtlasScreen.java:256-257` · page buttons hidden at either end · STAY usual
- `AtlasScreen.java:268` · capped by the "Largest" setting (limits) · STAY a setting
- `AtlasScreen.java:301` · capital letters don't matter · STAY GitHub's rule
- `AtlasScreen.java:306` · same repo twice does nothing (limits) · STAY
- `AtlasScreen.java:315-331` · Enter goes, up/down pick, Page Up/Down turn pages · keys · STAY* usual keys
- `AtlasScreen.java:335-338` · every notch of the wheel turns a whole page · SETTING behavior
- `AtlasScreen.java:343-347` · closing the book cancels the trip · SETTING behavior, easy to do by accident
- `AtlasScreen.java:351` · the game goes on behind it · STAY loading needs it
- `AtlasScreen.java:359-360` · "No cities yet", "Type a repo above to add it" · SETTING text
- `AtlasScreen.java:363-368` · messages centered at the bottom · SETTING layout
- `AtlasScreen.java:392` · a page without a map yet is empty paper · STAY* loading look

## BlockLetters.java

- `BlockLetters.java:22` · textures/font/ascii.png · the letters of the city's name are the game's old ones · STAY* a resource pack can change them
- `BlockLetters.java:24, 25, 50, 55-56` · 16 across, 8 dots · layout of that picture · STAY Minecraft's own
- `BlockLetters.java:26, 51` · 3 · a space is 3 dots wide · SETTING look
- `BlockLetters.java:30` · accents left off · é is written e · STAY* picture has none
- `BlockLetters.java:37` · "?" · every letter outside plain English (Chinese, Cyrillic, emoji) becomes a question mark · UNSURE the game has another font that could be used
- `BlockLetters.java:35, 40-44` · 1 empty dot between letters and all around · letter spacing · SETTING look
- `BlockLetters.java:57` · more than 127 of 255 · which dots count as filled · STAY reading a picture
- `BlockLetters.java:74-77` · 1 dot, also slanting · how thick the dark edge is · SETTING look

## Card.java

- `Card.java:33, 128` · white · the badge under an icon isn't tinted · STAY
- `Card.java:34, 393` · "…" · what stands for lines left out · SETTING text
- `Card.java:36` · 16 · width of the picture column, and size of icons · SETTING layout
- `Card.java:37` · 11 · height of a line · STAY* the font's height plus room
- `Card.java:38` · 6 · room between pictures and words · SETTING layout
- `Card.java:41-44, 511-515` · toast/advancement.png, 160 by 32, edge 4 · the panel's look · SETTING which panel; sizes are the picture's own
- `Card.java:45, 75, 208` · #212121 · color inside a card and under dim marks · SETTING color
- `Card.java:46` · 8 · room inside a card's edge · SETTING layout
- `Card.java:48, 134-138` · 128 · a unit for cutting the icon sheet · STAY maths
- `Card.java:51` · 3 · how high a bar is · SETTING layout
- `Card.java:52, 101, 207, 235` · #0C0C0C · dark line around bars, marks and map pins · SETTING color
- `Card.java:54` · 11 · size of marks on a bar · SETTING layout
- `Card.java:74-75, 82` · 9 and 2 · size and thickness of the ring mark and the arrow · SETTING layout
- `Card.java:80` · 16 · size the game draws items · STAY Minecraft's own
- `Card.java:81` · 12 · size of item pictures on a card · SETTING layout
- `Card.java:83, 176` · -25 and 180 degrees · which way an allay on a card looks · SETTING look
- `Card.java:85` · 0.8 · how large an allay is in its room · SETTING look
- `Card.java:88-89` · 16 wide, 19 high · shape of a map pin · SETTING look
- `Card.java:91, 104-107` · 12 · size of the symbol in a pin · SETTING look
- `Card.java:112-119` · round top, straight sides to a point, 1.5 edge · the pin's shape · SETTING look
- `Card.java:108` · darkened by the "Pin symbol brightness" setting · STAY a setting
- `Card.java:163-164` · 4 by 9 dots · the arrow's shape · SETTING look
- `Card.java:200-201` · only the very next mark gets "Next mark", all later ones "Later marks" · STAY two settings
- `Card.java:210` · 0.7 · the lower half of a mark is 30% darker · SETTING look
- `Card.java:213-217` · diamond · the shape of marks · SETTING look
- `Card.java:237` · one color for how far a bar is filled · STAY a setting
- `Card.java:232, 235, 239` · bars begin and end half a mark from the sides · STAY maths
- `Card.java:263-264, 280` · titles and main lines at size 1, no shadow (300-301) · SETTING text look
- `Card.java:307` · 2 · extra room under a bar · SETTING layout
- `Card.java:309` · pictures over 16 high push lines apart · STAY prevents overlap
- `Card.java:318` · 1 · lifts pictures by a pixel · STAY font's own shape
- `Card.java:293` · names too long lose their middle (limits) · SETTING text rule
- `Card.java:330-331` · never wider than the "Card width" setting or the screen (limits) · STAY a setting
- `Card.java:357-358` · room as share of a line · STAY settings
- `Card.java:375` · no room under the last line of a part · STAY font's own shape
- `Card.java:378` · icon beside the first line that isn't a heading · SETTING layout
- `Card.java:388-397` · a card too high drops last lines of its longest part, always leaving one (limits) · SETTING which part shrinks is a choice
- `Card.java:395` · finds the longest part by what it says · STAY code
- `Card.java:443` · half · the first card keeps at least half of the height, the second gets the rest (limits) · SETTING
- `Card.java:453` · left, middle or right by a setting · STAY a setting
- `Card.java:456-461` · the second slides out from under the first · SETTING animation style (times are settings)
- `Card.java:469-478` · starts on whole pixels · STAY sharp letters
- `Card.java:493-496` · text size rounded to whole pixels, never under 1 · text size jumps between window sizes, small changes of the setting do nothing (limits) · STAY* sharp letters
- `Card.java:501-505` · only the panel's middle repeats · STAY drawing

## CityAir.java

- `CityAir.java:38, 40` · sky color = fog color · horizon and fog always match · STAY* or a stripe shows
- `CityAir.java:48` · 180 · the moon is across from the sun · STAY* as in the game
- `CityAir.java:54-58` · night light from the dimension file times "Night brightness", up to 1 by day · full daylight is always the game's brightest (limits) · STAY the share is a setting
- `CityAir.java:60-64` · straight blend from the night's color · STAY settings for both ends
- `CityAir.java:67, 70` · street air and music replace the game's own only when there is some · STAY
- `CityAir.java:82` · twice the street's fog, at most 1 · street fog is fully pale at half thickness (limits) · SETTING
- `CityAir.java:84` · pale always means white · color worn streets' fog turns to · SETTING or PACK, a color
- `CityAir.java:87` · screen blend · how day is laid over night · STAY has to match the sky's shader
- `CityAir.java:92` · no fog while the editor asks · STAY tool
- `CityAir.java:93-94` · sum of weather fog and street fog · STAY settings
- `CityAir.java:98-99` · endless at 0, else sight divided by strength · STAY maths
- `CityAir.java:102-108` · fog begins at the street's height, so as far as you are up is clear · flying removes near fog · SETTING behavior rule
- `CityAir.java:112-117` · game's own distance fog pushed back by your height · STAY* keeps the city in sight
- `CityAir.java:120` · 16 blocks a chunk · STAY Minecraft's own

## CityBats.java

- `CityBats.java:25, 48` · 20 ticks · new bats are looked for once a second (limits) · STAY* barely seen
- `CityBats.java:27, 44` · 1.6 · a bat is gone at 1.6 times the "show up from" distance · SETTING
- `CityBats.java:28, 137` · 3 · lowest a bat flies over the street · SETTING
- `CityBats.java:30, 128, 133, 135` · 1 · how far from walls it stays · STAY* or its wings go through
- `CityBats.java:32, 116` · 6 · how far it looks for its next spot · STAY* as in the game
- `CityBats.java:33, 110` · 10 · tries for a free spot · STAY accuracy
- `CityBats.java:34` · codecity.bat · STAY a mark in the save
- `CityBats.java:24, 60, 83` · one bat to a building, always a bat · PACK an era could have its own creature
- `CityBats.java:53` · only from the "Bats from age" setting (45) on, in one jump from none to one (limits) · SETTING wear should be gradual; this is a start-at rule like the one just removed
- `CityBats.java:53` · never at empty plots (limits) · STAY* nothing to live in
- `CityBats.java:50-59` · nearest old buildings first, "Bats" setting for each player (limits) · STAY a setting
- `CityBats.java:46` · vanishes at once, also in view · SETTING or fade
- `CityBats.java:88-92` · appears 1 block over the middle of the roof · STAY
- `CityBats.java:93` · silent · bats never make a sound · SETTING
- `CityBats.java:94-95` · can't be hurt and doesn't go away by itself · STAY* nothing gets hurt in cities
- `CityBats.java:134-138, 145` · roams as far as the setting, random distance from the wall · STAY a setting

## CityBuildings.java

- `CityBuildings.java:45` · 1 · height of the street's surface · STAY the city's zero
- `CityBuildings.java:47, 146, 151, 178-183` · 3 · a door should have itself and a block to each side clear of the street's gate · SETTING there is a "Clear space at doors" setting this ignores
- `CityBuildings.java:106` · 1 minute · built parts kept in memory · STAY memory
- `CityBuildings.java:83, 99, 112` · a building that can't be made leaves its plot bare or a plain box · STAY* fallback for an error
- `CityBuildings.java:115, 137` · no fitting drawing: bare ground or plain box · STAY* fallback for an incomplete pack
- `CityBuildings.java:120` · 0 floors for an empty file · an empty file is an empty plot · STAY* meaning of the city
- `CityBuildings.java:142` · whole floors only · height left over is dropped (limits) · STAY* floors are whole; BLOCKS_PER_FLOOR is in core
- `CityBuildings.java:147-152, 159-163` · drawings whose door is clear are preferred, and mirrored if that is clearer · SETTING or PACK: may a building be mirrored
- `CityBuildings.java:173, 126, 220` · the middle · where a door is when the drawing has none · STAY fallback
- `CityBuildings.java:187-190` · FNV number of the path · which drawing a file gets never changes · STAY chance
- `CityBuildings.java:209-214` · icons float over the middle of the upper part; +1 for a box · STAY position
- `CityBuildings.java:223-231` · shorter side · buildings are always square, the rest stays free (limits) · STAY* only square plots, decided before
- `CityBuildings.java:276` · pictures only for the kinds the setting allows (limits) · STAY a setting
- `CityBuildings.java:265, 280, 289` · 16-block chunks · STAY Minecraft's own

## CityChunkGenerator.java

- `CityChunkGenerator.java:77-78` · 8 · middle of a chunk · STAY maths
- `CityChunkGenerator.java:81` · 12 · extra distance for a chunk's corners · STAY maths
- `CityChunkGenerator.java:86` · lobby and city have their own plants · STAY settings
- `CityChunkGenerator.java:91` · endless without a pond · STAY
- `CityChunkGenerator.java:46, 52, 65` · one kind of land (biome) everywhere · decides grass, sounds, weather and mobs; codecity:city · STAY* from the mod's data file
- `CityChunkGenerator.java:120-123` · order: blocks, pictures, portal or map room, benches · later ones win · STAY
- `CityChunkGenerator.java:135-136` · signs work as plain blocks · a pack's sign can't be read or have text · STAY* speed
- `CityChunkGenerator.java:147-151` · fences, panes, walls and stairs join what is beside them · STAY Minecraft's own
- `CityChunkGenerator.java:139` · "DUMMY" · STAY Minecraft's format
- `CityChunkGenerator.java:154-158` · no structures (villages and so on) · STAY* only the city stands there
- `CityChunkGenerator.java:167` · no animals when land is made · cities have no animals · SETTING
- `CityChunkGenerator.java:163, 175-185` · sea level at the very bottom · no sea · STAY

## CityDay.java

- `CityDay.java:18` · 24,000 · ticks in a day · STAY Minecraft's own
- `CityDay.java:21, 91` · 0.05 · sun and moon fade in over about 6 degrees around the horizon · SETTING look
- `CityDay.java:37, 44` · always midnight when days are off · what time it stays at · SETTING someone may want endless dusk or day
- `CityDay.java:46, 51, 72, 77` · whole turns, minus 90 degrees · STAY maths
- `CityDay.java:57-62` · rain and thunder as strong as the game says; none when the editor shows a time · STAY
- `CityDay.java:86` · moon across from the sun · STAY* as in the game
- `CityDay.java:91` · 1 minus rain · sun and moon are gone in full rain · SETTING there are rain settings for stars and sky, not for these
- `CityDay.java:94-97` · a new moon shape each day, 8 in all · STAY Minecraft's own

## CityDrawing.java

- `CityDrawing.java:36` · the plaza's top is the street's height · STAY
- `CityDrawing.java:57` · edge land as the "halo" setting · STAY a setting
- `CityDrawing.java:58` · land from the city's name · a renamed repo gets other hills · STAY* chance
- `CityDrawing.java:59` · a building that can't be made is drawn as a box · STAY* fallback for an error
- `CityDrawing.java:64-69` · order: ground, streets, buildings · buildings cover streets where they meet · STAY* order
- `CityDrawing.java:49-51` · lobby has no buildings and no gates · STAY

## CityForest.java

- `CityForest.java:20-65` · packet formats and the name "forest" · STAY network format
- `CityForest.java:67-73` · every tree and every author is sent, none left out · STAY

## CityGuests.java

- `CityGuests.java:27, 72` · 20 · food bar kept full while hunger is off · STAY Minecraft's own
- `CityGuests.java:29` · codecity.gift · STAY a mark on items
- `CityGuests.java:35` · Survival becomes Adventure on each arrival · nobody can break or place · SETTING no switch for it
- `CityGuests.java:38-41` · after dying you arrive at the start again · STAY*
- `CityGuests.java:46-49` · no harm unless "Get hurt"; /kill still works · STAY a setting
- `CityGuests.java:53, 59, 68, 75` · rocket set to 2 as one is used, back to 1 · never runs out · SETTING with "Wings and rocket"; no way to have a limited one
- `CityGuests.java:95-105` · an elytra and one firework rocket · what people get · SETTING list of gifts
- `CityGuests.java:97` · unbreakable · STAY* wings in a city that never wear out
- `CityGuests.java:98-100` · worn at once if nothing is on the chest, else into the bag · STAY* usual
- `CityGuests.java:91-92` · given only on coming into the lobby, not into a city (limits) · SETTING when
- `CityGuests.java:109` · flight time as the setting, no stars · STAY a setting
- `CityGuests.java:77-78` · a rocket from before gets the new strength · STAY

## CityIcons.java

- `CityIcons.java:45-181, 153-169, 252-268, 280-304, 344-363` · packet formats, and the name "icons" · STAY network format
- `CityIcons.java:365` · 134 million bytes · biggest city that can be sent (limits) · STAY room for millions of files
- `CityIcons.java:212` · "Repo root", "Folder" · what a card calls a street · SETTING text
- `CityIcons.java:221-223` · gem for the main street, folder for others · SETTING icon
- `CityIcons.java:226-228` · over the entrance, or as high as the street is wide · from when you count as above a street · SETTING it switches what names do
- `CityIcons.java:233-238` · as deep as the street is wide, half to each side · the ground counted as an entrance · STAY maths
- `CityIcons.java:243` · past the middle of the arch · when someone is in a street · STAY
- `CityIcons.java:249` · between the sides, from 1 under the road to the arch's top · where "under the arch" is; over it there is no sound · STAY*
- `CityIcons.java:306-310` · +1, halves · name floats right over what it names · STAY maths
- `CityIcons.java:314-326` · the 12 places to find and their names: "Oldest file", "Newest edit", "Most edited", "Longest file", "Biggest file", "Oldest commit", "Newest commit", "Biggest commit", "Biggest folder", "Freshest folder", "Stalest folder", "Lobby portal" · SETTING which there are, in which order, and their words (symbols and colors are settings)
- `CityIcons.java:337-339` · one color for all places of a type · a file can't have its own pin color (limits) · STAY* colors by type are settings
- `CityIcons.java:392-393` · the portal is marked only in cities · STAY
- `CityIcons.java:400-411` · without a gate the gem hangs as high as the street is wide · SETTING
- `CityIcons.java:415-417` · in the lobby halfway between atlas and dome · SETTING or the lobby's build
- `CityIcons.java:428-434` · quarter turns · STAY maths
- `CityIcons.java:440` · only the main street's ground includes the plaza · STAY
- `CityIcons.java:439` · the main street comes out on itself · its name has no "from" · STAY
- `CityIcons.java:461` · an empty plot counts as made · STAY

## CityLand.java

- `CityLand.java:23-26, 66, 70` · the game's own noise (base_3d_noise, overworld ridges) · the shape of hills · STAY* land as Minecraft makes it
- `CityLand.java:28, 30-32` · 16, 4, 8 · the game's grid · STAY Minecraft's own
- `CityLand.java:35` · 0.17 · how fast plains turn solid; how smooth hills are · SETTING shape of the land
- `CityLand.java:37, 87` · 0.25 · overhangs and bumps upward are 4 times softer · SETTING shape of the land
- `CityLand.java:40, 71` · 10 · "Hill height" 10 means as in the game · STAY scale of that setting
- `CityLand.java:82` · 10 / 2 · broad hills are up to half the setting high, the rest is roughness · SETTING mix
- `CityLand.java:76` · 3 times the hill height, in layers of 8, and never lower than for height 10 · highest and lowest land possible (limits) · STAY* room for the land
- `CityLand.java:80-81` · positions rounded to whole blocks · STAY accuracy
- `CityLand.java:42, 98` · 100,000 · how far cities' edges are moved apart · STAY chance

## CityLife.java

- `CityLife.java:33, 63` · 100 · wear goes from 0 to 100 · STAY scale
- `CityLife.java:36, 159` · 32 and the square root of 3 · how far the game puts particles (limits) · STAY Minecraft's own
- `CityLife.java:38, 177` · 0.05 · a fade counts as done with 5% left, slower towards the end · shape of all street fades · STAY* times are settings
- `CityLife.java:105, 123, 168` · straight line from the road to the reach · how light, air and fog thin out with distance · SETTING easing
- `CityLife.java:112` · first light is there at once, later ones fade · STAY
- `CityLife.java:113` · together at most 1 (limits) · STAY
- `CityLife.java:130` · shared where streets overlap · a crossing has no more particles than one street (limits) · STAY*
- `CityLife.java:142-145` · music of the nearest street only (limits) · STAY one song at a time
- `CityLife.java:150` · everything stops while paused · STAY
- `CityLife.java:163-168` · touch and fog only from the nearest street (limits) · STAY* or a worn street fogs its neighbor
- `CityLife.java:168` · fog in a straight line with wear, from the first bit on · STAY* gradual, as asked; not by the wear curve
- `CityLife.java:185` · at most 1 (limits) · chance of a particle · STAY Minecraft's own
- `CityLife.java:182` · setting divided by 100 · STAY units
- `CityLife.java:191` · no music where the pack names none · STAY from the pack
- `CityLife.java:199` · an unknown name in a pack is left out, with a note in the log · STAY* fallback for an error

## CityMapSent.java

- `CityMapSent.java:19-79` · packet formats and the name "map" · STAY network format

## CityMaps.java

- `CityMaps.java:51` · 128 · dots on the map in your hand · STAY Minecraft's own
- `CityMaps.java:53, 73, 188` · from the highest number down; over half of it is ours · map numbers · STAY* a world with over a billion maps would mix them up
- `CityMaps.java:55, 144` · -1 · paper shows there · STAY format
- `CityMaps.java:56` · codecity.lent · STAY a mark on items
- `CityMaps.java:97` · as far past the city as "Map distance" (limits) · STAY a setting
- `CityMaps.java:110-118` · water, falls, gates, the portal, benches, in this order · what else is on the map, and what covers what · SETTING list (colors are settings)
- `CityMaps.java:102-103` · no era and no wear for a street without entrance · STAY fallback
- `CityMaps.java:123` · color of the card's bar for a building without an era · SETTING borrows an unrelated setting
- `CityMaps.java:130-132` · leaves' own map color, snow's when snowy, litter picked at 0.5 · tree colors on the map · STAY* follows the leaf settings
- `CityMaps.java:151-163` · nearest of the game's 61 colors, all channels alike · STAY Minecraft's own
- `CityMaps.java:176` · zoom 0, locked, no markers outside · nobody can draw on it · STAY*
- `CityMaps.java:193` · a filled map · STAY Minecraft's own
- `CityMaps.java:196` · called like the repo, not slanted · SETTING text look
- `CityMaps.java:211` · no second one if you have it (limits) · STAY
- `CityMaps.java:220-221` · "Yours while you're in this city", gray · SETTING text
- `CityMaps.java:223-224` · into the left hand if free, else the bag · SETTING which hand
- `CityMaps.java:227-234` · taken away on leaving, and given again on each arrival · SETTING keep it or not
- `CityMaps.java:206` · dropped at your feet when the bag is full · STAY Minecraft's own

## CityName.java

- `CityName.java:22-24` · 0.6, 0.5, 1 · brightness of the sides, bottom and top of letters · SETTING look; taken from the game's blocks
- `CityName.java:26, 100` · 89 degrees · looking up steeper counts as the top (limits) · STAY maths
- `CityName.java:29, 78` · 0.2 · right under it, the name comes no nearer than a fifth (limits) · STAY*
- `CityName.java:42` · hidden until the title on the screen is gone (limits) · SETTING see CityTitle
- `CityName.java:50-52` · drawn inside the view distance, smaller · STAY looks the same
- `CityName.java:58` · always turns fully to you, also up and down · SETTING behavior
- `CityName.java:60` · centered · STAY
- `CityName.java:63` · brightness setting for shader packs · STAY a setting
- `CityName.java:77` · always in front of the beam · STAY* readable
- `CityName.java:92-93` · uses your field of view setting, not running · STAY
- `CityName.java:104` · starts where you look, not under the top · STAY
- `CityName.java:108` · slows down towards its place · easing of following · STAY* speed is a setting
- `CityName.java:140-144, 148-151` · edge 1 dot thick, letters as deep as the setting · SETTING edge depth
- `CityName.java:159-161, 171-175` · sides only where seen, 255 · STAY drawing

## CityPicture.java

- `CityPicture.java:32` · whole city with its margin · atlas pages always show all of it · STAY*
- `CityPicture.java:41-42` · empty paper, tinted, while loading · STAY* color is a setting
- `CityPicture.java:67-73` · drawn again only when it changes · STAY speed
- `CityPicture.java:55, 77, 83-86` · halves and scale · STAY maths

## CityPictures.java

- `CityPictures.java:37-46` · format and the name "pictures" · STAY save format
- `CityPictures.java:54, 59-60, 74-75` · 16-block chunks, -1 at the end · STAY maths
- `CityPictures.java:76` · only pictures in loaded chunks (limits) · STAY Minecraft's own

## CitySky.java

- `CitySky.java:36-57` · shaders city_sky and city_river · the sky's whole look is there · UNSURE the shader files have fixed numbers of their own and were not part of this half
- `CitySky.java:60, 117` · 1024, 3 by 2 · sharpness of the stars' river · SETTING quality, or STAY* for memory (about 50 MB)
- `CitySky.java:62` · 16-bit colors · STAY format
- `CitySky.java:71` · only over CodeCity's own worlds · STAY
- `CitySky.java:88` · 0 without a world · STAY
- `CitySky.java:94-103, 151-155` · which number goes where in the shader · STAY format
- `CitySky.java:108-109` · painted again only when changed · STAY speed
- `CitySky.java:145, 148` · river and star brightness multiply change, time of day and setting · STAY settings
- `CitySky.java:136` · under shader packs another way of drawing · STAY

## CityStreets.java

- `CityStreets.java:57, 571` · 0.1 block · anything higher blocks the way, carpets and leaves don't · STAY* how people walk
- `CityStreets.java:59, 198, 489` · 256 · deepest gate looked for, and how far paving is copied from (limits) · STAY longer than any
- `CityStreets.java:115` · 1 minute · STAY memory
- `CityStreets.java:119` · a street that can't be made is left bare · STAY* fallback for an error
- `CityStreets.java:129, 133, 134` · style 0 without packs, style over the number of styles · STAY fallback and maths
- `CityStreets.java:135, 198, 219` · folder's age times "Street wear" · STAY a setting
- `CityStreets.java:139-142` · only the main street has a plaza · STAY* the city's start
- `CityStreets.java:144` · whether streets get an end wall is one setting for all of them · STAY a setting
- `CityStreets.java:151-153` · deepest crossing is laid last · widest one wins where two meet · SETTING order
- `CityStreets.java:180-183, 208` · gate no deeper than its street (limits) · STAY
- `CityStreets.java:223-225` · arch height by number of files for side streets; the main gate never grows · the biggest repo has the same main gate as the smallest (limits) · SETTING or PACK
- `CityStreets.java:251, 179` · nothing without room · STAY
- `CityStreets.java:266` · end wall as deep as the pack draws it · STAY from the pack
- `CityStreets.java:275-295` · without a drawing of its own, the nearest style's, newer first · STAY* fallback for an incomplete pack
- `CityStreets.java:286` · a main street without a gate gets an ordinary one · STAY* fallback
- `CityStreets.java:289` · middle palette when borrowed · color of borrowed streets · PACK
- `CityStreets.java:303` · name over the middle of the entrance · STAY
- `CityStreets.java:313-315` · doors keep "Clear space at doors" to each side, and twice that deep (limits) · SETTING the 2 isn't one
- `CityStreets.java:317` · 1 wide, 2 deep · way through an arch's foot for a door beside it (limits) · SETTING
- `CityStreets.java:320-323` · leaves around buildings and marked doors · STAY settings
- `CityStreets.java:328-331` · the way in is centered on the door, and as wide as drawn · STAY
- `CityStreets.java:351-357` · what stands comes after all ground · STAY
- `CityStreets.java:359-361, 367` · a plant goes when its soil is paved over, fallen leaves stay (limits) · STAY*
- `CityStreets.java:384-387` · an end wall opens where a street leaves it · STAY* or the way is blocked
- `CityStreets.java:399-413` · the arch always stays; only its curb opens for a door, up to 2 blocks high · PACK or SETTING
- `CityStreets.java:403, 418` · lamps nearer than "Room between lamps" to the arch or the last lamp are left out (limits) · STAY a setting
- `CityStreets.java:415-418` · one block alone isn't a lamp; pairs across the road stay together · STAY* rule for pairs
- `CityStreets.java:419-421` · a thing that leaves too little room, or is in front of a door, goes completely (limits) · STAY* width is a setting; a pack's lamp may vanish
- `CityStreets.java:425-428, 455-463` · the curb is closed again where a lamp was left out · STAY
- `CityStreets.java:430` · nothing stands on the plot's own path (limits) · STAY
- `CityStreets.java:431-433` · whatever would hang loose is dropped · STAY
- `CityStreets.java:442` · worn paving never leaves a hole · how far wear can go in a street (limits) · STAY*
- `CityStreets.java:468-473` · between the curbs, one block each side · STAY what a curb is
- `CityStreets.java:483-497` · paving from one bed's length away, farther if needed · STAY
- `CityStreets.java:500` · what counts as soil, by the game's list · STAY Minecraft's own
- `CityStreets.java:512-513` · no things within "Clear space at entrances" (limits) · STAY a setting
- `CityStreets.java:521` · as many tries as the setting; then that place stays empty (limits) · STAY a setting
- `CityStreets.java:526` · 0.5 · half of the things stand on each side · SETTING
- `CityStreets.java:527` · always right at the curb · where across the road things stand · SETTING
- `CityStreets.java:528` · anywhere within its stretch · how irregular · SETTING
- `CityStreets.java:529, 532-534` · not past the end, not near others (limits) · STAY a setting
- `CityStreets.java:552-563` · holes of half blocks under things are filled · STAY*
- `CityStreets.java:578-581` · half the street's width · how much room is free in front of a side street (limits) · SETTING
- `CityStreets.java:582-585` · a door's way in gives way to an arch · STAY
- `CityStreets.java:245-247, 450, 596` · 16-block chunks · STAY Minecraft's own

## CityTitle.java

- `CityTitle.java:21, 87` · 16 · room left and right of a long name · SETTING layout
- `CityTitle.java:23, 88` · 0.36 · how far down the screen the name is · SETTING position
- `CityTitle.java:25, 83` · 8 of 255 · fainter than this isn't drawn (limits) · STAY Minecraft draws it solid
- `CityTitle.java:45-50` · the name over the gem waits for the title to end, then fades in as long (limits) · SETTING
- `CityTitle.java:59` · stands still while paused · STAY
- `CityTitle.java:60` · gone at once on leaving · STAY
- `CityTitle.java:61-62` · waits for the last screen to close (limits) · STAY*
- `CityTitle.java:64` · also none for a city without a name · STAY
- `CityTitle.java:75, 73` · fades in and out in a straight line, equally long · SETTING easing and a time of its own for fading out
- `CityTitle.java:87` · shrinks to fit the width (limits) · STAY
- `CityTitle.java:89, 93` · colors move like those of the name in the sky · STAY linked
- `CityTitle.java:91` · centered from side to side · SETTING position
- `CityTitle.java:100-123` · undersides in the edge's color, straight down · STAY* look of the letters
- `CityTitle.java:36` · over the game's own title · STAY order

## CityTouch.java

- `CityTouch.java:43, 171, 175` · 15 · the game's brightest; lights that bright don't wake (limits) · STAY Minecraft's own
- `CityTouch.java:45, 115` · 2 ticks · how often a light gets a step · SETTING speed of waking
- `CityTouch.java:193` · 2 up, 1 down · lights wake twice as fast as they go back · SETTING speed
- `CityTouch.java:47, 134` · 3 · most sounds from one step (limits) · SETTING
- `CityTouch.java:48, 155` · 5 · sparkles for each block that answers · PACK or SETTING
- `CityTouch.java:157-158` · 0.3 · how far they spread · PACK or SETTING
- `CityTouch.java:158` · 0.02 upwards · how fast they rise · PACK or SETTING
- `CityTouch.java:50, 145, 152` · -5, -3, 0, 2, 4, 7 half steps · the notes of every era's crystals · PACK arches already have their notes in the pack
- `CityTouch.java:110` · only when you come to another block (limits) · STAY
- `CityTouch.java:118-137` · a block answers once, again after you were out of reach (limits) · STAY*
- `CityTouch.java:126-127, 206-207` · reach is a cube, not a ball; sounds reach farther at corners · STAY* barely seen
- `CityTouch.java:135` · only the first matching answer of a pack (limits) · PACK order decides
- `CityTouch.java:166, 192` · lights only wake on a street (limits) · SETTING
- `CityTouch.java:171` · windows' hidden lights never wake (limits) · STAY* they show a building's age
- `CityTouch.java:172-176` · the first free side, in the game's order · STAY
- `CityTouch.java:187-190` · gives up once something is placed there · STAY
- `CityTouch.java:192` · distance to your feet · STAY
- `CityTouch.java:151` · AMBIENT volume slider · STAY Minecraft's own
- `CityTouch.java:41` · quiet update · STAY format

## CityTravel.java

- `CityTravel.java:38, 278, 285-286` · 3.5 · how far from the plaza's back edge people arrive · SETTING
- `CityTravel.java:39-40, 285-286` · facing north, or east in old cities · STAY* along the main street
- `CityTravel.java:278, 285-286` · 0.5 and 1 · middle of the street, on its ground · STAY maths
- `CityTravel.java:269` · 0 · you arrive looking straight ahead, not up at the gem · SETTING
- `CityTravel.java:45, 362` · 100 ticks · empty cities are closed every 5 seconds · STAY cleanup
- `CityTravel.java:46, 376` · 5 ticks · friends' places are sent 4 times a second · STAY network
- `CityTravel.java:50` · "away" · STAY a mark in the save
- `CityTravel.java:76` · picking the same city again does nothing (limits) · STAY
- `CityTravel.java:82-91` · a city with others in it isn't built again (limits) · someone can keep everyone in an old version · SETTING
- `CityTravel.java:80-95` · otherwise it is fetched and built again on every visit, which takes time · STAY* wanted by the owner
- `CityTravel.java:154-158` · others in an older version are moved to the new one · SETTING
- `CityTravel.java:157` · " was built again" · SETTING text
- `CityTravel.java:165-169` · when the server is busy you stay in the lobby although the city is saved (limits) · SETTING
- `CityTravel.java:170` · ". This is the city as it was last built" · SETTING text
- `CityTravel.java:235-236` · "The city couldn't be saved. The server's log says why", "Something went wrong. The server's log says why" · SETTING text
- `CityTravel.java:251` · " is ready to visit", for someone who is dead · SETTING text
- `CityTravel.java:182-183` · problems are said in the chat and the atlas · SETTING
- `CityTravel.java:291` · out of a city always to the lobby · STAY
- `CityTravel.java:296, 373` · under height -384 you are taken to the lobby, not back to the city you fell from; spectators aren't · SETTING where to
- `CityTravel.java:303-306` · whoever's city is gone goes to the lobby · STAY*
- `CityTravel.java:327-330` · falling and gliding stop on arrival, no speed kept · STAY*
- `CityTravel.java:330` · no sound and no portal effect · SETTING arrival
- `CityTravel.java:336-343` · friends are sent only while there are any · STAY network
- `CityTravel.java:366` · nothing for the dead (limits) · STAY
- `CityTravel.java:373` · in the portal you leave at once, without waiting · SETTING other portals of the game take a moment
- `CityTravel.java:386-401` · icons, forest, wall and map each come when ready · a city fills in after arrival · STAY* prevents stutter

## CityWorlds.java

- `CityWorlds.java:49-50` · -384 and 1280 · lowest and highest place, also the tallest building (limits) · STAY has to match the dimension's file
- `CityWorlds.java:52, 53, 56-61` · names city/, lobby, -1 · STAY format
- `CityWorlds.java:93-96` · one weather for lobby and all cities, moved on by the lobby · STAY Minecraft's own
- `CityWorlds.java:101` · without a lobby: the ordinary world's start · STAY
- `CityWorlds.java:129-143, 173-182, 209-216` · a city's world is deleted once the last one has left and its chunks are gone · anything built there is lost, and things left behind too · SETTING or at least say so; decided before as "rebuild on every visit"
- `CityWorlds.java:248-251` · no extra spawners, daylight shared · no mobs · STAY*
- `CityWorlds.java:265` · a wall only when the city is an island · STAY a setting
- `CityWorlds.java:267-269` · the wall is a square around the longest side, and as far out as "Invisible wall" · a long thin city has much open air on two sides · STAY Minecraft's border is square
- `CityWorlds.java:270-272` · no harm, no red warning · STAY* the wall can't be noticed until you touch it

## CodeCityMod.java

- `CodeCityMod.java:39, 40` · codecity, CodeCity · STAY name
- `CodeCityMod.java:41, 140` · 2 · repos loaded at once on a server; others wait (limits) · SETTING for server owners
- `CodeCityMod.java:78-85, 106` · names and sizes of packets · STAY network format
- `CodeCityMod.java:103-104` · cats only change in the lobby · STAY*
- `CodeCityMod.java:112-115` · only bats in cities fly their own way · STAY
- `CodeCityMod.java:126` · CodeCity's own server unless started with another · which server counts the repo · SETTING now only a start option
- `CodeCityMod.java:131` · folder codecity in the save · STAY format

## CodeCityModClient.java

- `CodeCityModClient.java:12-32` · order in which 21 parts are started · decides what is drawn over what · STAY order

## ColoredAllay.java

- `ColoredAllay.java:9-14` · nothing but someone's color · STAY nothing fixed

## Discoveries.java

- `Discoveries.java:24-52` · what "oldest", "newest", "most edited", "longest", "biggest" mean: created, edited, changes, lines, size, files · STAY* meaning of the words
- `Discoveries.java:36, 41` · a commit's size is how many files it has, a folder's too, not lines · SETTING or STAY*; a choice
- `Discoveries.java:44` · freshest by edits in the "goes by" setting · STAY a setting
- `Discoveries.java:45-52` · the folder with the newest edit is never the stalest (limits) · STAY*
- `Discoveries.java:57-68` · one place for each, the closest to the start when several share it (limits) · SETTING how many
- `Discoveries.java:72` · 0 never counts as most (limits) · STAY*

## Drifts.java

- `Drifts.java:11, 41` · 0.45 · how soft the edges of patches of plants are · SETTING look of the land
- `Drifts.java:13` · 7 · which chance the grass gets · STAY chance
- `Drifts.java:14, 31` · 90 blocks · how large patches of each grass color are · SETTING "Drift size" doesn't change it
- `Drifts.java:25` · 3 times finer, moved by 50 · small bumps in the edge of patches · SETTING look of the land (the 50 is chance)
- `Drifts.java:26` · 0.8 and 0.2 · how smooth or ragged patches are · SETTING look of the land
- `Drifts.java:40-41` · 0.75 · how much land a share really covers · STAY* makes the share come out about right
- `Drifts.java:23` · same pattern in every city (grass moved only if asked) · grass() gets no city number, so two cities have the same color patches · SETTING or fix

## FileCard.java

- `FileCard.java:51, 532, 547` · "Slim", "Medium", "Wide" + " canopy", in equal thirds (minus 0.01) · words for a commit's size · SETTING words and limits
- `FileCard.java:53, 533` · "Sapling" under 50%, "Young" from 50%, "Full grown" only at exactly 100% (limits) · SETTING limits; a tree at 99% is still called Young
- `FileCard.java:55-56, 562` · "small", "medium", "large", in equal thirds of the busiest person's commits · SETTING words and limits
- `FileCard.java:58, 381, 412` · white · color of the folder and commit icons · SETTING color
- `FileCard.java:60, 245-246` · 6 · room between cards and the screen's edge · SETTING layout
- `FileCard.java:61` · "git" · icon of a commit · SETTING icon
- `FileCard.java:62, 454, 463, 569` · " · " · between facts · SETTING text
- `FileCard.java:63, 528` · " Leaves" cut off · "Oak Leaves" is called "Oak"; only works in English · STAY* text rule
- `FileCard.java:92` · over the crosshair · STAY order
- `FileCard.java:97-99` · one distance on foot, one when flying · STAY settings
- `FileCard.java:101, 103-107` · card gone at once on leaving · STAY
- `FileCard.java:110-113` · no card while the city's name is on the screen, and none for what you looked at on arrival until you looked away (limits) · SETTING a player may think it is broken
- `FileCard.java:114-118` · waits the "Wait before it lights up" setting; the old card stays as long (limits) · STAY a setting
- `FileCard.java:125, 130-133` · water doesn't count, people and animals in the way do (limits) · STAY*
- `FileCard.java:134-148` · order: gem, street sign, tree, building, road, street's name · what wins when several are in view · SETTING or STAY*; a choice
- `FileCard.java:143` · a road's card only when flying · STAY a setting
- `FileCard.java:154` · invisible ones don't count · STAY
- `FileCard.java:168-169` · a cube around the gem · where looking counts as the gem · STAY
- `FileCard.java:177-181` · where two roads meet, the smaller one · SETTING or STAY*; a choice
- `FileCard.java:207-208` · first match · STAY
- `FileCard.java:214-215` · only what stands over the ground, not the plot's ground (limits) · STAY*
- `FileCard.java:227` · names beyond what you look at aren't measured · STAY speed
- `FileCard.java:232-236` · entrance only over the ground and up to its top · STAY
- `FileCard.java:244-247` · slides in from its side, from above in the middle · SETTING animation style
- `FileCard.java:251, 258` · no arrow to the front while flying (limits) · SETTING
- `FileCard.java:277` · squared · slides fast, then slower · SETTING easing
- `FileCard.java:282` · second card waits a multiple of the first's slide · STAY a setting
- `FileCard.java:286-296` · at least 1 ms, 0.001 · STAY avoids dividing by 0
- `FileCard.java:294` · goes out the same way and as fast as it came · SETTING no time of its own for going
- `FileCard.java:301-312` · no arrow once you are on the front's side (limits) · STAY*
- `FileCard.java:337-343` · first card: what it is and finds; second: how it looks · SETTING order of parts
- `FileCard.java:355` · "This building couldn't be made" · SETTING text
- `FileCard.java:359` · "Front" · SETTING text
- `FileCard.java:363, 383, 414` · "File", "Commit" (and "Folder", "Repo root" from CityIcons) · SETTING text
- `FileCard.java:369, 389, 417, 418` · "Building", "Street", "Tree", "Allay" / "Allays" · SETTING text
- `FileCard.java:365, 385` · contents first, then dates · SETTING order
- `FileCard.java:374, 394` · wear is explained by how long a file is untouched, and for a street by the average · STAY*
- `FileCard.java:383` · no path for the main street · STAY
- `FileCard.java:381, 399` · the gem's first color · STAY linked to the gem
- `FileCard.java:407-414` · only as many lines of a message as the setting (limits) · STAY a setting
- `FileCard.java:438` · "/" in front of a path · SETTING text
- `FileCard.java:444-448` · facts go on a new line when they don't fit · STAY
- `FileCard.java:451-459` · as many names as fit on one line before the day (limits) · SETTING
- `FileCard.java:463` · reasons by a setting · STAY a setting
- `FileCard.java:473` · nothing about eras for a building without one · STAY
- `FileCard.java:480` · bar's color for an era without one · STAY* fallback; PACK gives it
- `FileCard.java:483` · no bar with only one era · STAY
- `FileCard.java:486` · nothing about a next era at the last one · STAY
- `FileCard.java:489-490` · "more week(s) of edits until " + era · SETTING text
- `FileCard.java:506` · fresh and a little worn share one mark (limits) · STAY both start at 0
- `FileCard.java:510` · marks' colors blend in a straight line from fresh to very worn · STAY two settings
- `FileCard.java:518` · bar filled by real wear, not by how worn it looks · STAY*
- `FileCard.java:529` · "Snowy " + the name in small letters · SETTING text
- `FileCard.java:531` · month in English · SETTING or the game's language
- `FileCard.java:538-541` · three marks evenly along the bar · SETTING goes with the words' limits
- `FileCard.java:543` · "committed in " · SETTING text
- `FileCard.java:560-561` · at most the "Most allays on cards" setting, in the order of the commit (limits) · STAY a setting
- `FileCard.java:564` · "made ", "commit(s)"; nothing when 0 · SETTING text
- `FileCard.java:572` · "and N more" · SETTING text
- `FileCard.java:579-581` · one heading above all parts, none when all are empty · STAY

## FloatingLabel.java

- `FloatingLabel.java:30, 43, 49, 75` · 0.4 · room between icon and name · SETTING layout
- `FloatingLabel.java:32, 59` · 2 blocks · names are drawn that much nearer, so they show through lamps, and through walls that close · SETTING
- `FloatingLabel.java:59` · 0.3 · never nearer than 30% of the way (limits) · STAY
- `FloatingLabel.java:37, 42-43` · shrinks to fit the room (limits) · STAY settings give the room
- `FloatingLabel.java:46-50` · loses its middle when too long (limits) · SETTING text rule
- `FloatingLabel.java:63` · always turned fully to you · SETTING behavior
- `FloatingLabel.java:28` · icon in front of the name, never after or over it · SETTING layout
- `FloatingLabel.java:76, 84, 94-98` · centered, halves · STAY maths
- `FloatingLabel.java:82-84` · always an outline · STAY* colors are settings
- `FloatingLabel.java:103` · full brightness · names never get dark · STAY* or nobody can read them

## Friends.java

- `Friends.java:18` · 5 times 50 ms · friends on the map glide to their new place in a quarter of a second · STAY as often as the server tells
- `Friends.java:22-25` · straight line, even speed · STAY
- `Friends.java:36` · all gone on leaving the server · STAY
- `Friends.java:43` · a new friend appears at once, without gliding · STAY*

# Files read completely

Allays, ArchSounds, ArrivalShimmer, Atlas, AtlasScreen, BlockLetters, Card, CityAir, CityBats, CityBuildings, CityChunkGenerator, CityDay, CityDrawing, CityForest, CityGuests, CityIcons, CityLand, CityLife, CityMapSent, CityMaps, CityName, CityPicture, CityPictures, CitySky, CityStreets, CityTitle, CityTouch, CityTravel, CityWorlds, CodeCityMod, CodeCityModClient, ColoredAllay, Discoveries, Drifts, FileCard, FloatingLabel, Friends (37 of 74).

# Not read completely

None of the 37. Classes they call were only looked at in part or not at all (SettingsLoader, AllayLook, NameLook, StreetLook, SkyDay, ArrivalGlow, WearWords, RepoSearch in part; the sky shaders, GemRenderer, Shortened, FileFacts, Plains, MapRoom not). Their fixed numbers belong to other parts.

# Seen on the way, outside this part

- `core/.../city/WearWords.java`, `broken()` · holes in buildings only start once something counts as "Worn" (setting, 33) · same kind of start-at rule as the removed 10%.
