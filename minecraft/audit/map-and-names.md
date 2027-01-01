# Fixed rules, part 2: FriendsSent.java to WorldRules.java, and the small resource files

Verdicts: PACK 9, SETTING 562, STAY 424, UNSURE 2 (997 lines).
SETTING: should be a setting. PACK: belongs in a building pack or structure. STAY: my reason is given, but it is the owner's call. UNSURE: I can't tell from these files.
Lines marked "a setting" under STAY are rules that hold something back with a value that already comes from a setting.
Each line is `file:line` · value · what it does · verdict: reason. Nothing is only counted: plain code is grouped at the end of each file with its lines.

The 37 Java files: FriendsSent.java, GemRenderer.java, GemShape.java, GrassColor.java, GroundNameRenderer.java, Hover.java, IconRenderer.java, Journey.java, KnowsItsMap.java, Landmarks.java, Layers.java, LetterColors.java, LiveMouse.java, LobbyCats.java, MapDrawer.java, MapGround.java, MapMarks.java, MapPage.java, MapRoom.java, MapScreen.java, MapTip.java, MapTravel.java, Mist.java, NamedBlocks.java, Nearest.java, Outline.java, PictureFile.java, PictureRenderer.java, PlaceName.java, Safely.java, ShaderSky.java, Shaders.java, StreetNameRenderer.java, StreetSounds.java, Tesseract.java, WildPlants.java, WorldRules.java.

## FriendsSent.java

- `FriendsSent.java:20,21,36,37` · x and z only, as short decimals · A friend's height is never sent, so the map can't show who is up in the air. · STAY: message format; nothing shows height today
- `FriendsSent.java:25` · "friends" · Name of the message. · STAY: internal name, never seen
- `FriendsSent.java:33` · not yourself, no spectators, no invisible players · Who is left off everyone's map as a friend. · SETTING: a hiding rule; the list of who is hidden is a choice

## GemRenderer.java

- `GemRenderer.java:43` · textures/white.png · Plain white picture the gem is painted with, so it has flat sides and no texture. · STAY: technical; color comes from settings
- `GemRenderer.java:44,155,156` · the game's highest beam (MAX_RENDER_Y) · Where the gem's beam ends at the top. · STAY: Minecraft's own limit
- `GemRenderer.java:46,47,127,141` · the game's own glow ratio · How much wider the soft light around the beam is than the beam. · SETTING: visible shape of the beam, only its width is a setting
- `GemRenderer.java:48,141` · 20 a second, starts over every 800 · How fast the beam's pattern runs and when it repeats. · SETTING: visible speed
- `GemRenderer.java:50,127,137` · 96 blocks · From here on the beam is drawn wider so it stays as wide to the eye. · SETTING: distance cutoff
- `GemRenderer.java:52,145` · 0.45 · How solid the far, plain version of the beam is. · SETTING: visible strength
- `GemRenderer.java:53,54` · four flat sides · The far beam is a square column. · STAY: same form as the game's own beam
- `GemRenderer.java:105,106` · view distance x 16; at most 1 · Beyond the view distance the gem is drawn nearer and smaller so it is never cut off. · STAY: technical trick with no visible effect
- `GemRenderer.java:110,111` · bob is a sine wave around its middle · The gem floats up and down in an even swing. · STAY: height and speed are settings; only the wave form is fixed
- `GemRenderer.java:113` · turns around its upright axis only · The gem never tilts. · SETTING: look; only the speed can be set
- `GemRenderer.java:115,120` · PLAIN or tesseract · Which of the two drawings is used. · STAY: follows the form setting
- `GemRenderer.java:118,119,190,191` · outer light is half a color cycle from the inner · The two halos always show opposite colors. · SETTING: visible color rule
- `GemRenderer.java:140` · game's beam picture (BEAM_LOCATION) · The near beam looks like a beacon's. · STAY: Minecraft's own beam, chosen on purpose
- `GemRenderer.java:143,144` · far / view distance x 2 - 0.5, from 0 to 1 · The plain beam starts at a quarter of the view distance and is complete at three quarters. · SETTING: hidden start and end of a fade
- `GemRenderer.java:155,156` · fades from full to clear toward the top · The far beam always dies away upward. · SETTING: look of the beam
- `GemRenderer.java:163` · only when a shader pack is on · Gem is dimmed then; the amount is a setting. · STAY: amount is a setting, condition is technical
- `GemRenderer.java:181,186,201` · inner half solid, clear by the middle (1 - 2 x nearness) · How fast the tesseract's sides go from solid to glass. · SETTING: fixed curve; only the end value can be set
- `GemRenderer.java:185,266` · sides take the colors in turn · Order of the gem's colors over its sides. · STAY: colors themselves are a setting
- `GemRenderer.java:186` · 0.000001 · Guard against dividing by nothing. · STAY: maths guard
- `GemRenderer.java:218` · nothing with "improved transparency" · The cover that hides glass behind the gem is left out then. · STAY: technical
- `GemRenderer.java:221` · order 1 · Cover comes after the gem. · STAY: drawing order
- `GemRenderer.java:226,227,293` · 4 corners · Sides are drawn in fours. · STAY: graphics format
- `GemRenderer.java:251` · always full brightness · Night, shade and caves never darken the gem. · SETTING: look: it always glows
- `GemRenderer.java:259-262,270` · solid at 255, see-through under it · A fully solid gem is drawn another way and hides its beam. · STAY: technical result of the opacity setting
- `GemRenderer.java:274-276,286` · the game's own line width · How thick the gem's edges are. · SETTING: visible; edge color is a setting, width is not
- `GemRenderer.java:299` · strength 0 is none · No halo is drawn. · STAY: plain off switch
- `GemRenderer.java:300,301` · strength capped at 1, width halved · A halo can't be stronger than solid. · STAY: color limit
- `GemRenderer.java:304-337` · one flat, even color in the gem's outline · The halo has no soft fade to its edge. · SETTING: look of the glow
- `GemRenderer.java:310` · 0.001 · Guard for looking straight up. · STAY: maths guard
- `GemRenderer.java:324` · 0.1 blocks · The halo vanishes when any of it would be this close to the eye. · STAY: technical, or it would flip over
- `GemRenderer.java:60,63,66,67,83` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `GemRenderer.java:68,138,146,153,154,202,210,249,252,263,281,351,366,367,368` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `GemRenderer.java:99,203,257` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `GemRenderer.java:112,361,371,372` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `GemRenderer.java:136` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size

## GemShape.java

- `GemShape.java:9` · 1.618 (golden ratio) · Corners of the twenty sided gem. · STAY: geometry of that solid
- `GemShape.java:11-14,15-20,21-33,35-43` · 4, 8, 20 and 6 sided shapes · The only gem shapes there are. · STAY: geometry; but see the next line
- `GemShape.java:46-51` · only 4, 8 or 20; anything else becomes 8 · A number of sides the gem can't have quietly shows the usual gem. · SETTING: hidden fallback: the setting should only offer what works
- `GemShape.java:60` · every corner one block from the middle · All shapes get the same reach, whatever the form. · STAY: size is a setting
- `GemShape.java:63,64,65` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## GrassColor.java

- `GrassColor.java:28,29` · only in a city or the lobby · Other worlds keep their own grass. · STAY: nothing outside a city may change
- `GrassColor.java:29,30,33` · only redraws when a color changed · New grass color shows after the whole view is rebuilt. · STAY: technical
- `GrassColor.java:41` · one color · All leaves in a city have a single color, with no drift. · UNSURE: color is a setting; that it never varies is fixed
- `GrassColor.java:51,53` · exactly two colors, straight blend · Grass can only run between two colors. · SETTING: a list of colors would allow more
- `GrassColor.java:52` · (wave + 1) / 2 · How the land drifts between its two colors. · STAY: turns a wave into 0 to 1; the wave's size lives in Drifts, outside this list
- `GrassColor.java:24` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `GrassColor.java:47` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## GroundNameRenderer.java

- `GroundNameRenderer.java:28,144,173,176` · 0.13 blocks · How high the name lies over the road; also what counts as an obstacle for it. · SETTING: tied to carpet height, visible as floating
- `GroundNameRenderer.java:30,144` · 1.3 blocks · How high it lies over the road for someone in the air. · SETTING: visible height
- `GroundNameRenderer.java:32,128,170` · 0.5 blocks · Step it moves closer by when something is in the way. · SETTING: placement; or STAY as search fineness
- `GroundNameRenderer.java:35,104,124,125` · 1 block · What is kept free for the curb on each side. · PACK: curb width belongs to the street's style
- `GroundNameRenderer.java:67-69` · size 0 turns it off · No name on the ground. · STAY: off switch
- `GroundNameRenderer.java:70,79,113,119,144` · two modes: on foot or above · On foot it turns with you, from above it follows the street. · SETTING: behavior choice
- `GroundNameRenderer.java:73-77` · starts over on a new street or mode · The name vanishes at once and fades in anew. · SETTING: only the coming is faded, the going isn't
- `GroundNameRenderer.java:86` · you stay on a street until you leave it · At a crossing the old street's name wins. · SETTING: rule for who wins
- `GroundNameRenderer.java:91` · equally near: the wider street wins · Which street's name shows between two. · SETTING: rule for who wins
- `GroundNameRenderer.java:111` · the smaller of the height rule and the screen share · The name is held back by both. · STAY: both values are settings
- `GroundNameRenderer.java:112-115` · above: street width x room, length x room; on foot: only width x room · How much the name may fill. · STAY: share is a setting
- `GroundNameRenderer.java:117-122` · turned the one of two ways nearer to upright · Map-like reading direction from above. · STAY: or it would be upside down
- `GroundNameRenderer.java:126-130` · moves closer until free; if nothing is free it stays put · The name can lie under plants or benches when there is no room. · SETTING: fallback
- `GroundNameRenderer.java:133` · moves by the same share each moment · It glides, fast at first. · STAY: speed is a setting; only the curve is fixed
- `GroundNameRenderer.java:134-137` · hidden while the same name can be read over the entrance · Never the same name twice. · STAY: threshold is a setting (GIVES_WAY)
- `GroundNameRenderer.java:139` · at least 0.001 s · Guard for a fade of 0. · STAY: maths guard
- `GroundNameRenderer.java:139` · straight fade · How it comes and goes. · STAY: length is a setting
- `GroundNameRenderer.java:150` · main street's icon in the gem's color, others in the name's color · Which color the symbol has. · SETTING: special case for one street
- `GroundNameRenderer.java:182-185` · in the middle if the road is too narrow · Where a name lies that doesn't fit. · STAY: only place left
- `GroundNameRenderer.java:53` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `GroundNameRenderer.java:71` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `GroundNameRenderer.java:103,116,123,147` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size
- `GroundNameRenderer.java:140` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## Hover.java

- `Hover.java:50` · the brighter of the two wins · Distance fade is overruled for what is lit. · STAY: needed for hover to show
- `Hover.java:53-55` · what you look at is always drawn, however many are nearer · Goes past the "at most" settings. · SETTING: special case
- `Hover.java:66` · outline off · No line. · STAY: a setting
- `Hover.java:68-71` · half lit (0.5) · The line around a building starts only halfway through the fade and goes at half. · SETTING: a hold-back: delays the line by half of the fade time
- `Hover.java:79` · cleared at once outside a city · No fade when you leave. · STAY: nothing of a city may show outside
- `Hover.java:81-83` · straight fade; 0 is at once · How it lights up. · STAY: times are settings
- `Hover.java:29` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `Hover.java:38,42,48,65,84` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `Hover.java:61` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `Hover.java:80` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## IconRenderer.java

- `IconRenderer.java:41` · 4 halvings · How often the icon picture is halved for far away; decides how soft far icons are. · STAY: technical quality
- `IconRenderer.java:43,156,162` · white · The color icons start from, and turn to while you look at them. · SETTING: visible color
- `IconRenderer.java:99-103` · roof icons under door names · Drawing order. · STAY: order
- `IconRenderer.java:108-113` · size 0 turns roof icons off · No icons. · STAY: off switch
- `IconRenderer.java:111` · icon's lower edge is at the height · Where the icon floats. · STAY: height is a setting
- `IconRenderer.java:113,124` · all the icons count, also behind you · The nearest 40 are taken before looking at what is in view, so icons behind you use up the limit. · SETTING: hidden effect on the "at most" setting
- `IconRenderer.java:136-151` · name and icon share one color and the outline of street names · Door names can't have an outline of their own. · SETTING: shared setting
- `IconRenderer.java:139` · the longer side of the building · How wide a door name may be. · SETTING: rule for the room
- `IconRenderer.java:141` · no street known: front of the building · Fallback for the street's width. · STAY: only when the server sent none
- `IconRenderer.java:142` · the smaller of building and street, times room · Long file names get shortened. · STAY: share is a setting
- `IconRenderer.java:143-146` · full name only when looked at · Long names lose their middle until you look. · STAY: a setting
- `IconRenderer.java:147-151` · screen share shrinks icon and name together · Close names get smaller. · STAY: share is a setting
- `IconRenderer.java:174,183-185` · badge only over 0 · Dark disc behind icons. · STAY: a setting
- `IconRenderer.java:183-188` · badge is always the same round shape, never tinted · Look of the disc. · SETTING: shape and its color are fixed in the picture
- `IconRenderer.java:186` · 0.002 nearer · Icon lies over its badge. · STAY: technical
- `IconRenderer.java:194-198` · from standing eye height to the icon's own height, straight · How icons grow from street size to full size as you climb. · SETTING: fixed curve; only the small size can be set
- `IconRenderer.java:195` · Player.DEFAULT_EYE_HEIGHT (1.62) · What counts as being on the ground. · STAY: Minecraft's player
- `IconRenderer.java:196` · at least 1 block · Guard for low buildings. · STAY: maths guard
- `IconRenderer.java:215` · always full brightness · Icons glow at night. · SETTING: look
- `IconRenderer.java:39,71` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `IconRenderer.java:115,122` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size
- `IconRenderer.java:120` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `IconRenderer.java:170,171` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `IconRenderer.java:203` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds

## Journey.java

- `Journey.java:22,83-93` · 182 wide · Width of the progress bar. · STAY: size of the game's own picture
- `Journey.java:23,85-93` · 5 high · Height of the bar. · STAY: same
- `Journey.java:25,84` · 9 · From the words to the bar. · SETTING: spacing; or STAY as the game's own boss bar spacing
- `Journey.java:27` · purple, empty · Color of the bar's track. · SETTING: color
- `Journey.java:28` · purple, full · Color of the progress. · SETTING: color
- `Journey.java:29` · white · Color of the light that runs over it. · SETTING: color
- `Journey.java:31,89` · 1.6 seconds · How long the light takes across. · SETTING: timing
- `Journey.java:32,89-91` · 0.2 of the bar · How long the light is. · SETTING: look
- `Journey.java:37,59,86` · -1 is unknown, shows an empty bar · Before any news nothing fills. · STAY: no number yet
- `Journey.java:58` · "On the way…" · First words shown while traveling. · SETTING: text; should at least be in the language file
- `Journey.java:68` · news of another repo is ignored · Old messages don't show. · STAY: correctness
- `Journey.java:80` · " · " · Between the repo and what is happening. · SETTING: text
- `Journey.java:82` · repo name is shortened, the news never · What gives way when it is tight. · SETTING: rule
- `Journey.java:82` · white (-1) · Color of the words. · SETTING: color
- `Journey.java:35,36,48,63` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `Journey.java:71,78` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## KnowsItsMap.java

nothing: only a form that other code fills in, no fixed value.

## Landmarks.java

- `Landmarks.java:56,386,409` · 60 degrees · How far aside something can be and still be on the bar; also caps the setting "within". · STAY: the game's own locator bar
- `Landmarks.java:57,408-418` · 9 · Marker size next to the name, and gaps around it. · STAY: size of the game's own markers
- `Landmarks.java:58,418` · white with a shadow · Color of the name over the bar. · SETTING: color
- `Landmarks.java:61,329-338` · the way back counts as a landmark with no folder · Special case for the portal. · STAY: internal name
- `Landmarks.java:67,408,418` · 3 · Gap between picture and name. · SETTING: spacing
- `Landmarks.java:70,219` · every 10 ticks (half a second) · How often it looks again for what is near. · SETTING: delay; you can walk on for half a second with old markers
- `Landmarks.java:96` · "gem", "portal", "gate", "folder" styles · Pictures used for each kind. · SETTING: which picture stands for what
- `Landmarks.java:101` · 255 · Fade to a color. · STAY: color format
- `Landmarks.java:112` · smoothstep · How a marker glides to the middle. · SETTING: fixed easing; its time is a setting
- `Landmarks.java:113` · what is straight ahead slides to the exact middle · The marker stops showing its true direction. · SETTING: behavior
- `Landmarks.java:131-136` · ahead: the spot you face, others: nearest spot · Where an up or down arrow points. · STAY: follows from the bar's design
- `Landmarks.java:161` · the way out always on top · Drawn over whatever is ahead. · SETTING: order rule
- `Landmarks.java:162` · what is ahead goes over the rest · Drawing order. · STAY: order
- `Landmarks.java:218` · none in the lobby · The bar is empty in the lobby. · SETTING: special case for a place
- `Landmarks.java:218` · off by setting · No landmarks. · STAY: a setting
- `Landmarks.java:235` · 20 ticks a second · Time to steps. · STAY: Minecraft
- `Landmarks.java:246` · same wait as hover delay (HOVER/DELAY) · How long a street must stay ahead before it takes the middle. · SETTING: hold-back that borrows an unrelated setting, its name doesn't say so
- `Landmarks.java:263-266` · flying: the entrance you point at wins · Another street than the one straight ahead is named. · SETTING: special case
- `Landmarks.java:270` · streets you stand on are never ahead · Left out. · STAY: you are on it
- `Landmarks.java:290,301,363-370` · gem gets the first gem color, folders share the rest · Colors of the markers. · SETTING: a rule; can't be picked
- `Landmarks.java:294-302` · on the main street the portal replaces the gem · One or the other, never both. · SETTING: special case
- `Landmarks.java:299-301` · icon "gem" · The repo's marker. · SETTING: picture
- `Landmarks.java:307` · no main street, none you are on · Left out of the nearby folders. · STAY: they have their own marker
- `Landmarks.java:311-312` · the street ahead is always among them · Goes first in the limit. · STAY: or it could be missing from the bar
- `Landmarks.java:313-314` · distance / files^pull, at least 1 file · Which folders count as worth showing. · STAY: pull is a setting
- `Landmarks.java:315` · at most so many · Limit. · STAY: a setting
- `Landmarks.java:320` · picture folder_0 · The name always shows the biggest folder picture. · STAY: sizes come from the distance
- `Landmarks.java:348` · where two streets meet the smaller one · Whose entrance is shown. · SETTING: rule
- `Landmarks.java:356` · "<name> entrance" · Words for the way out. · SETTING: text, belongs in the language file
- `Landmarks.java:356` · white (0xFFFFFF) · Color of the way out. · SETTING: color
- `Landmarks.java:357` · one block · The way out points at the entrance's middle. · STAY: a point
- `Landmarks.java:364-369` · first color if there is no other · Fallback when the gem has one color. · STAY: only choice left
- `Landmarks.java:384-390` · ahead first, else the one nearest the middle · Whose name shows. · SETTING: rule; only the range can be set
- `Landmarks.java:398` · hidden while the city's title is on screen · The name is held back then. · SETTING: hold-back
- `Landmarks.java:404,409` · the name of what is ahead is centered · The others sit over their marker. · STAY: follows from the slide
- `Landmarks.java:406` · whole blocks · Distance is rounded. · SETTING: number format
- `Landmarks.java:407` · "<name> <n> blocks", no number at 0 · How a distance reads. · SETTING: text, belongs in the language file
- `Landmarks.java:411` · 3 over the bar · Gap. · SETTING: spacing
- `Landmarks.java:413` · 2 x 9 + 2 higher in survival · Moves over hearts and food. · STAY: the game's own rows
- `Landmarks.java:416` · 1 up · Lines picture and letters up. · STAY: pixel alignment
- `Landmarks.java:437-439` · flying or gliding · What counts as being in the air. · SETTING: a special case; standing on a roof doesn't count
- `Landmarks.java:54,64,88,194` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `Landmarks.java:100,107,124` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `Landmarks.java:129,130,243,375,376,399,400` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `Landmarks.java:142,149,212,227,236,242,254,373,397,402` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## Layers.java

- `Layers.java:25,31` · 0.002 · How much nearer each layer of letters is. · STAY: technical, can't be seen
- `Layers.java:39-43` · order 0 and 1, no shadow, no background · Outlined letters have no shadow. · SETTING: look of all floating names
- `Layers.java:39` · the game's own 8 sided outline, one dot wide · How thick the outline is. · STAY: Minecraft's own letters
- `Layers.java:70` · always full brightness · Names glow at night. · SETTING: look
- `Layers.java:65` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen

## LetterColors.java

- `LetterColors.java:17,26,27,28` · 5 dots · How wide the light over the city's name is. · SETTING: look
- `LetterColors.java:18,27` · 6 seconds · How long it takes across the name; then starts again. · SETTING: timing; the speed setting changes all motion at once
- `LetterColors.java:23` · one whole round of colors over the name · How the colors spread. · SETTING: look
- `LetterColors.java:25` · 0.35 at the top to 1 at the bottom (0.35 + 0.65) · How much of the gem's color the letters have from top to bottom. · SETTING: hidden gradient next to the tint setting
- `LetterColors.java:26` · 4 extra widths · Pause before the light comes back. · SETTING: timing
- `LetterColors.java:28` · row / 2 · The light leans by this much. · SETTING: look
- `LetterColors.java:29` · white · Color of the light. · SETTING: color
- `LetterColors.java:24` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `LetterColors.java:33` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds

## LiveMouse.java

- `LiveMouse.java:21` · 128 moves · How many mouse moves are looked through at once. · STAY: technical, never reached
- `LiveMouse.java:54-60` · hidden while dragging · The computer's own cursor goes away over the map. · STAY: another one is drawn
- `LiveMouse.java:43` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## LobbyCats.java

- `LobbyCats.java:9,17` · "codecity.asleep" · The cat with this mark always lies. · PACK: set in the room's structure, which is data
- `LobbyCats.java:10,18` · "codecity.awake" · The cat with this mark may walk about. · PACK: same
- `LobbyCats.java:11,22` · 2 blocks · How far from the walls the cat turns back. · SETTING: behavior
- `LobbyCats.java:19-22` · a circle around the middle, as wide as the shorter side · Where the cat may walk; corners are out of reach. · SETTING: behavior

## MapDrawer.java

- `MapDrawer.java:39,209,212` · white picture · What the map is painted with. · STAY: technical
- `MapDrawer.java:40` · the game's map paper · Look of the page. · STAY: Minecraft's own paper, tinted by a setting
- `MapDrawer.java:43,46` · the game's own arrow · Your marker. · SETTING: which picture; size and color are settings
- `MapDrawer.java:47,351,362` · 8 · Size of the arrow's picture. · STAY: picture size
- `MapDrawer.java:50,185,275,276` · 7 · How far the paper reaches past the map in your hand. · STAY: Minecraft's own page
- `MapDrawer.java:52,138,161,372` · 7 · Empty edge around the city on the page. · SETTING: look
- `MapDrawer.java:53,56` · 128 - 14 = 114 · Size of the city on the page. · SETTING: follows from the edge
- `MapDrawer.java:59,370` · 5 · Height of the city's name on the map. · SETTING: size
- `MapDrawer.java:60,237` · 7, one off the edge · Size and corner (lower right) of the compass. · SETTING: size, place, and no off switch
- `MapDrawer.java:61,236` · 6 · Size of the gem on the map. · SETTING: size
- `MapDrawer.java:63,224,229` · 24 steps up · Order of layers for a map in a frame. · STAY: technical
- `MapDrawer.java:66,67` · face and hat · Which part of a skin is a face. · STAY: Minecraft's skin format
- `MapDrawer.java:68,340` · 1.12 · How much bigger hair and hats are than the face. · SETTING: look; the game's own hat ratio is close
- `MapDrawer.java:70,343,344` · 5 · Height of a friend's name. · SETTING: size
- `MapDrawer.java:72,301` · 0.05 · Names fainter than this aren't drawn. · STAY: the game draws them solid otherwise
- `MapDrawer.java:75-79` · order of names, signs, faces, friends, you · You are always on top. · STAY: order
- `MapDrawer.java:103` · only with someone in the game · Otherwise the game's own map. · STAY: technical
- `MapDrawer.java:112` · empty page until the city is known · What you see before the map arrives. · STAY: nothing known yet
- `MapDrawer.java:128,129,245-250` · around you, or all of it outside the city · A map held elsewhere or in a frame shows everything. · SETTING: rule
- `MapDrawer.java:131` · framed or far away: looks as from high up · Names and icons of the far kind. · SETTING: rule
- `MapDrawer.java:133,140,141` · friends and you only in the city and never in a frame · Left out. · SETTING: hiding rule
- `MapDrawer.java:159` · smaller than the game's letters: left out · Names too small to read are hidden on the big map. · SETTING: threshold
- `MapDrawer.java:162` · a picture is drawn at time 0 · The gem stands still on the big map and in the atlas. · SETTING: no motion there
- `MapDrawer.java:163` · title only on the big map · Cards of the atlas have no name on the map. · SETTING: rule
- `MapDrawer.java:179,180,331,332,354` · held at the edge · Friends, you and the start stick to the border when off the map. · SETTING: behavior
- `MapDrawer.java:215,224,229,343,355,372` · layers 6 to 10 · Order of height. · STAY: technical
- `MapDrawer.java:219-225` · badges over every roof · Icons with a badge show through roofs. · STAY: or roofs cut into them
- `MapDrawer.java:227-231` · names show through roofs in your hand, lie over them on a wall · Order. · STAY: technical
- `MapDrawer.java:237` · compass always there · No way to turn it off. · SETTING: look
- `MapDrawer.java:249` · height x zoom setting, straight · The map widens as you climb. · STAY: a setting
- `MapDrawer.java:253` · from street height, never below · Below ground counts as the ground. · STAY: nothing below the street
- `MapDrawer.java:258,268-270` · smoothstep up to FAR_HEIGHT · How the map turns into its far form. · SETTING: fixed easing
- `MapDrawer.java:262-266` · by how many times farther out it is (logarithm) · The same for the big map. · SETTING: fixed curve
- `MapDrawer.java:298-301` · fades over half the letter height at the edge · Names dim near the border. · SETTING: fade width
- `MapDrawer.java:303-309` · letters cut one by one · Names run off the map. · STAY: streets do too
- `MapDrawer.java:315` · 90 degrees to the left · Names of streets that run north read upward. · SETTING: reading direction
- `MapDrawer.java:334` · no skin yet: only the name · Fallback. · STAY: not loaded yet
- `MapDrawer.java:341,356` · 180 · Arrow points where you look. · STAY: the picture points up
- `MapDrawer.java:344` · friends' names never fade or shrink · Always 5 tall. · SETTING: size
- `MapDrawer.java:370` · shrinks to the page's width · Long city names. · STAY: has to fit
- `MapDrawer.java:372` · half the edge + 0.6 · Where the title sits. · STAY: centers the letters
- `MapDrawer.java:385-386,389` · ink on an outline of paper · All writing on the map. · STAY: both colors are settings
- `MapDrawer.java:41,44,45,58` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `MapDrawer.java:97` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `MapDrawer.java:114,207,278,316,339,357,373,382,390,392` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapDrawer.java:119,173,217,282` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `MapDrawer.java:284,312,329,383,384` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size

## MapGround.java

- `MapGround.java:15,44` · 4 blocks · The finest patch of land on the map. · SETTING: look; only the coarse end is a setting
- `MapGround.java:17,78,79` · 2 squares to each side, 9 spots · How much small hills are smoothed away. · SETTING: look
- `MapGround.java:18,47` · 8 · How many painted maps are kept. · STAY: memory
- `MapGround.java:45` · doubles each time · Patches jump between 4, 8, 16, 32 blocks as you zoom. · SETTING: visible jump
- `MapGround.java:75,76` · no land, no color · The page shows there. · STAY: nothing there
- `MapGround.java:85-88` · three shades only: high, level, low · Land on the map has three levels. · SETTING: number of steps
- `MapGround.java:89` · the game's own map shades (HIGH, NORMAL, LOW) · How much lighter and darker. · STAY: strength is a setting (HILLS)
- `MapGround.java:61,65` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `MapGround.java:70` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `MapGround.java:77,90` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapGround.java:82,83` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size

## MapMarks.java

- `MapMarks.java:24,51,52` · 1.25 · Names and icons are picked anew each time the map is this much wider. · SETTING: visible as a change of names
- `MapMarks.java:26,51-53` · 0.3 of a step · Extra you have to climb before it changes. · SETTING: hold-back
- `MapMarks.java:28,53` · 4 steps · In how many jumps the map changes with height. · SETTING: visible jumps
- `MapMarks.java:50` · never closer than the map · Names don't touch. · STAY: correctness
- `MapMarks.java:54` · never wider than the city · Limit. · STAY: nothing more to show
- `MapMarks.java:65,133-139` · straight fade · Old names go as new ones come. · STAY: time is a setting
- `MapMarks.java:68` · a name is the same if text and place match · What fades and what moves. · STAY: technical
- `MapMarks.java:107,114` · 0 is none · No names, no icons. · STAY: off switch
- `MapMarks.java:117` · biggest first · Which icon wins where two would touch. · SETTING: rule for who wins
- `MapMarks.java:142` · no fade the first time · All there at once when a map is first looked at. · SETTING: special case
- `MapMarks.java:88,89,104` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapMarks.java:140` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## MapPage.java

- `MapPage.java:35,37,55` · 0.01, 5 times that with shaders · Distance between layers. · STAY: the game's own, can't be seen
- `MapPage.java:39,315` · white · Icons are white without a badge and in the file's color on one. · SETTING: color rule
- `MapPage.java:41,177-203,230-232` · 16 blocks · Size of the squares of mown grass on the day map. · SETTING: look
- `MapPage.java:42,79-83` · 0.35 · Width of the ink line along streets and the plaza on the day map. · SETTING: look
- `MapPage.java:44,139,143` · 3 rings · In how many steps a street's light goes out at night. · SETTING: look; visible as bands
- `MapPage.java:47,272,278,324` · 0.6 · How far roofs lean north, so walls show. · SETTING: look; only the height is a setting
- `MapPage.java:50,250,266-268` · 1.5 · Under this width on the page a house is only a dab, and its height grows from here to twice as much. · SETTING: threshold
- `MapPage.java:52,181,255` · 4 to 6 wide · Where mown squares begin and are complete as you zoom in. · SETTING: threshold (from MapLabels.ROOM)
- `MapPage.java:60-63,143,153,162,187,192,224,261-297` · order of what lies over what · Water under streets, trees over streets, houses over all. · STAY: order
- `MapPage.java:66,67` · night shows land, day shows a lawn · The day map has no hills. · SETTING: what each kind of map shows
- `MapPage.java:70-84,134-137` · ink line by day, light by night · The day map has no glow and the night map no line. · SETTING: what each kind shows
- `MapPage.java:89` · plaza a bit over streets · Order. · STAY: order
- `MapPage.java:95` · the first street within 1 block · The plaza takes the color of this street. · STAY: the street that starts there
- `MapPage.java:98` · plain road color if there is none · Fallback for the plaza. · STAY: only for a city without streets
- `MapPage.java:103` · no trees on the day map · Commits' trees are missing there. · SETTING: hides something
- `MapPage.java:111` · benches only when zoomed in · Hidden far out. · STAY: a setting (SMALL_FROM)
- `MapPage.java:111,120` · only benches are "small" · Other small things never fade. · SETTING: a list in code
- `MapPage.java:116,117,118,119,120` · water, falls, gate, portal, bench · The only things a map can show besides streets, houses and trees. · STAY: what the world has; colors are settings
- `MapPage.java:129` · no wear on the day map · Worn streets look new there. · SETTING: hides wear
- `MapPage.java:129` · straight with wear x street fade · Starts at the first bit of wear. · STAY: a setting
- `MapPage.java:138,144` · light is counted from the street's shorter side · Wide streets shine farther. · STAY: share is a setting
- `MapPage.java:139` · glow split evenly over the rings · The light is strongest at the street. · STAY: sum is a setting
- `MapPage.java:142` · 0.2 apart · Streets that run two ways don't flicker. · STAY: technical
- `MapPage.java:153` · 0.6 · How dark the shady side of a tree is. · SETTING: look
- `MapPage.java:156,157` · 0.14 · How much smaller the lit part of a crown is. · SETTING: look
- `MapPage.java:158-161` · half of that, to the upper left · Where the light on trees comes from. · SETTING: look
- `MapPage.java:167-170` · a quarter of each corner cut · Trees are a fat plus, not round. · SETTING: look
- `MapPage.java:184-190` · neighbors joined · Less to draw. · STAY: technical
- `MapPage.java:187` · every other square · Checkered lawn. · STAY: strength is a setting (MOWN)
- `MapPage.java:235` · north to south · Nearer houses cover farther ones. · STAY: order
- `MapPage.java:245-250` · height = tallness x square root(height x width) / 2 · Tall buildings are held back a lot on the map: twice as tall is only 1.4 times. · SETTING: formula that holds something back
- `MapPage.java:247,261-263` · an empty file is a flat patch of earth · No house, no roof, no era. · SETTING: special case for empty files
- `MapPage.java:255` · 2 x (width / 4 - 1) · How fast small things appear. · SETTING: fixed fade
- `MapPage.java:273-276` · 0.35 of the height to the right, half of that up · Length and side of the shadow. · SETTING: look
- `MapPage.java:282` · 0.62 · Brightness of the south wall. · SETTING: look
- `MapPage.java:285` · 0.45 · Brightness of the east wall. · SETTING: look
- `MapPage.java:288` · 0.75 · Brightness of the west wall. · SETTING: look
- `MapPage.java:289-292` · the era's color as a double rim around the roof at night · How a building's era shows on the map. · SETTING: look
- `MapPage.java:294,295` · 0.8, and no era by day · Rim of a roof on the day map is a darker own color; the era is not shown. · SETTING: look, and it hides the era
- `MapPage.java:301` · wear, then fading into the ground · Order of the two. · STAY: order, both are settings
- `MapPage.java:310,311` · icons fade at the edge · None when nothing is left. · STAY: has to end somewhere
- `MapPage.java:313-317` · badge white x strength · The icon takes its file's color only where it has a badge. · SETTING: color rule
- `MapPage.java:328-352` · always an eight sided gem · On the map it looks the same for every gem form. · SETTING: the chosen form isn't used
- `MapPage.java:331,332` · held at the page's edge · The gem shows the way to the start. · SETTING: behavior
- `MapPage.java:333` · 0.12 · How far the map's gem bobs. · SETTING: motion; the real gem's own setting isn't used
- `MapPage.java:335` · 0.75 · Gem on the map: height. · SETTING: look
- `MapPage.java:336` · 0.5 · Gem on the map: width. · SETTING: look
- `MapPage.java:337` · its tip on the spot · Where it stands. · STAY: points at the start
- `MapPage.java:338-341` · glow x 0.35, from 2.5 times as wide down in steps of 0.5 · Shine around the map's gem at night. · SETTING: look
- `MapPage.java:342` · 0.6 wide, 0.8 tall · Ink edge around it by day. · SETTING: look
- `MapPage.java:345` · 0.4 of a round · How different its two halves' colors are. · SETTING: look
- `MapPage.java:349,351` · 0.7 · How dark the lower half is. · SETTING: look
- `MapPage.java:356-363` · 4 points, 0.7 as long but north, 0.2 wide · Form of the compass. · SETTING: look
- `MapPage.java:363` · red #C0392B · Color of the compass's north. · SETTING: color
- `MapPage.java:363` · brown #8A6A45 by day · Color of its other points. · SETTING: color; at night it is the soft ink
- `MapPage.java:368` · 0.55 · How dark each point's other half is. · SETTING: look
- `MapPage.java:380` · no border at night · The night map has no frame. · SETTING: what each kind shows
- `MapPage.java:382,383` · 1 out, 0.6 thick · Border of the day map. · SETTING: look
- `MapPage.java:392` · 0.06 of the shorter side · How wide a roof's rim is. · SETTING: look
- `MapPage.java:417-423` · 0.5 · Middle of the white picture. · STAY: technical
- `MapPage.java:429` · always full brightness · A map can be read in the dark. · STAY: like the game's own glowing frames; or a setting if wanted
- `MapPage.java:88,220,222,223,225` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapPage.java:154,312` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `MapPage.java:175,210` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size
- `MapPage.java:318` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds

## MapRoom.java

- `MapRoom.java:35,36,37` · lobby/room, garden, way_back · Which drawings are the lobby, its garden and the way back. · PACK: structure files already; the names are fixed
- `MapRoom.java:39,112-119` · every drawing in lobby/bench · All kinds of benches, one picked by chance for each place. · PACK: already data, but not tied to a pack or era
- `MapRoom.java:41,86-90` · 2, 0, 1 · Where the seat is in a bench's drawing; also caps its size at 5 by 5 by 2. · PACK: a limit on every new bench drawing
- `MapRoom.java:42,55` · "CodeCity" · Name of the lobby: over the gem and on its card. · SETTING: text
- `MapRoom.java:43,55` · codecity.io · The address the lobby has as its repo. · STAY: identity of the mod
- `MapRoom.java:45,66,74,124` · one under the streets · Height of the lobby's floor. · STAY: has to line up with the street
- `MapRoom.java:52,53` · the plaza is exactly the room's size · The lobby is as big as its drawing. · STAY: follows the drawing
- `MapRoom.java:55` · no streets, no buildings, no trees · The lobby is an empty city. · STAY: there is no repo
- `MapRoom.java:97-103` · four turns · A bench faces its view. · STAY: the game only turns in fours
- `MapRoom.java:106` · chance from its place · The same bench each time. · STAY: stable on rebuild
- `MapRoom.java:124,125` · garden centered on the room's floor · Where the garden is. · STAY: drawing decides the rest
- `MapRoom.java:146` · water isn't added by the game · Drawings keep their own water. · STAY: technical
- `MapRoom.java:152,153` · -384 to 895 · Lowest and highest block. · STAY: the size of this world
- `MapRoom.java:158-162` · shelves are locked in the lobby for guests · Nobody can take the books. · SETTING: a rule on what players can do
- `MapRoom.java:160` · who may build still can · Exception. · STAY: the owner's own room
- `MapRoom.java:165-168` · shelf and chiseled bookshelf · The list of blocks that are locked. · SETTING: a list in code; other containers aren't on it
- `MapRoom.java:173-175` · in the middle of the plaza's south edge · Where the way back stands. · SETTING: placement
- `MapRoom.java:191` · "Lobby" · The name over the way back. · SETTING: text
- `MapRoom.java:191` · as wide as the portal · How big that name is. · SETTING: size rule
- `MapRoom.java:195,196` · the first enchanting table · What the atlas is in the room's drawing. · PACK: marked by block type
- `MapRoom.java:196` · fails without one · A room without that table breaks. · PACK: a silent demand on the drawing
- `MapRoom.java:198` · one block more on each side (3 wide) · How big the atlas's name is. · SETTING: size
- `MapRoom.java:199` · Atlas.NAME · The atlas's name. · SETTING: text
- `MapRoom.java:203-214` · nether portal blocks · What counts as the way back. · PACK: a drawing with another block wouldn't work
- `MapRoom.java:213-214` · standing in it is enough · No waiting time. · SETTING: timing; the game itself waits 4 seconds
- `MapRoom.java:67,68` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapRoom.java:126,139,176,182` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## MapScreen.java

- `MapScreen.java:50,146,495,513` · 8 · Empty edge around the big map. · SETTING: spacing
- `MapScreen.java:52,617,622` · 8 · Size of the arrow's picture. · STAY: picture size
- `MapScreen.java:53,633,634` · 8 · Size of a face's picture. · STAY: Minecraft's skin
- `MapScreen.java:55,212` · 1.25 · How much one notch of the wheel zooms. · SETTING: feel
- `MapScreen.java:57,406,428` · 16 · Size of a pin's picture. · STAY: picture size
- `MapScreen.java:58,496` · 140 · The legend is left out with less room than this beside the map. · SETTING: threshold that hides something
- `MapScreen.java:60,606` · own hand picture · Cursor while you drag. · SETTING: look
- `MapScreen.java:61,605` · 15 · Its size. · STAY: picture size
- `MapScreen.java:65,227` · 1 pixel · More than this is a drag and not a click. · SETTING: feel
- `MapScreen.java:66,240` · 0.3 seconds · A longer press isn't a click. · SETTING: timing
- `MapScreen.java:68,264` · 0.12 seconds · A click waits this long before you leave. · SETTING: delay on every click
- `MapScreen.java:69,263` · 4 pixels · A mouse that moves on this far cancels the click. · SETTING: feel
- `MapScreen.java:71,320` · 4 pixels · How far beside something you can point. · SETTING: feel
- `MapScreen.java:72,444,450` · white · The line around what you point at. · SETTING: color; the world's own hover color isn't used
- `MapScreen.java:73,508` · " · " · Between an era and its weeks. · SETTING: text
- `MapScreen.java:75,376,379` · 200 · Longest name of a commit in the tip. · SETTING: width; only commits are cut, file names aren't
- `MapScreen.java:78,157` · 4 ticks · After a trip the map stays until nothing new was drawn this long. · SETTING: delay before you see where you are
- `MapScreen.java:80,157` · 5 seconds · It closes then in any case. · SETTING: timing
- `MapScreen.java:132` · M · Key that opens the map. · STAY: the player can change it in the game's controls
- `MapScreen.java:137,138` · only in a city and with no other screen open · M does nothing in the lobby. · SETTING: special case for a place
- `MapScreen.java:139,516-518,528` · page turn, full volume, normal pitch · Sound when it opens and closes. · SETTING: sound
- `MapScreen.java:146` · the shorter side of the window · The big map is as large as fits. · SETTING: size
- `MapScreen.java:147,148` · centered · Where it is. · STAY: follows from the size
- `MapScreen.java:156` · 0 closes at once · No waiting. · STAY: a setting (READY)
- `MapScreen.java:165` · not past the view distance, one less · What has to be there. · STAY: the rest never loads
- `MapScreen.java:168` · round · Shape of what has to be there. · STAY: technical
- `MapScreen.java:192-194` · opens around you every time · The last zoom and place are forgotten. · SETTING: behavior
- `MapScreen.java:207,236` · nothing while you travel · Wheel and clicks are off. · STAY: you have already picked
- `MapScreen.java:211-212` · zoom goes to the mouse · What stays in place. · STAY: usual for maps
- `MapScreen.java:233,544` · left button only · Other buttons do nothing. · STAY: Minecraft's use of buttons
- `MapScreen.java:240` · no going while dragging · Nothing happens. · STAY: it was a drag
- `MapScreen.java:244,245` · travel off, or a server without the mod · A click does nothing. · STAY: a setting, and nobody to ask
- `MapScreen.java:254,255` · inside what was picked · A click beside it still counts. · STAY: correctness
- `MapScreen.java:300-317` · pins first · A pin wins over what is under it. · SETTING: rule for who wins
- `MapScreen.java:301-303` · whole box of the pin · Its corners count too. · STAY: feel, tiny
- `MapScreen.java:308-310` · "Portal" · Word for the way back in the tip. · SETTING: text
- `MapScreen.java:318-347` · building, then tree, then street · Only something nearer wins over the one before; at equal distance buildings win over trees and streets. · SETTING: rule for who wins
- `MapScreen.java:325` · the one farther south · Of two roofs the front one. · STAY: as they are drawn
- `MapScreen.java:355-358` · "File" with no name · When the city has none by that place. · STAY: shouldn't happen
- `MapScreen.java:357,363` · "File" · Word for a building. · SETTING: text
- `MapScreen.java:359,369` · "/" before a path · How folders read. · SETTING: text
- `MapScreen.java:360-362` · how long untouched, capital first letter · Third line of a file's tip. · SETTING: what the tip tells is fixed
- `MapScreen.java:363-379` · kind, name, folder, age, finds · What the tips say: no size, lines, edits or era. · SETTING: a fixed list of facts
- `MapScreen.java:369` · main street without a path · No second line. · SETTING: special case
- `MapScreen.java:377` · "..." · Ending of what is cut. · SETTING: text; the cards use another sign
- `MapScreen.java:379` · "Commit" · Word for a tree. · SETTING: text
- `MapScreen.java:399,400` · straight from near to far · How pins shrink. · STAY: the far size is a setting
- `MapScreen.java:406-409` · whole pixels, never under 1 · Pins change size in jumps. · STAY: keeps them sharp
- `MapScreen.java:412,413` · one pin for one place · Several finds share a pin; the first one gives its picture. · SETTING: rule for who wins
- `MapScreen.java:416` · no pins off the map · Left out instead of held at the edge. · SETTING: behavior; the gem, friends and you are held
- `MapScreen.java:419` · south over north · Order. · STAY: order
- `MapScreen.java:433-453` · 1 pixel · Width of the line around what you point at. · SETTING: look
- `MapScreen.java:472` · hand cursor · Only when a click goes somewhere. · STAY: the computer's own sign
- `MapScreen.java:475` · bold · The name in the tip. · SETTING: look
- `MapScreen.java:495` · left and right edge of 8 each · Room for the legend, always on the right. · SETTING: place
- `MapScreen.java:497` · "Places" · Heading. · SETTING: text
- `MapScreen.java:503` · heading goes when it is empty · Nothing to list. · STAY: nothing to show
- `MapScreen.java:504` · "Styles by edit weeks" · Heading. · SETTING: text
- `MapScreen.java:507` · the card's bar color · For an era without a color. · STAY: a setting
- `MapScreen.java:508` · "12+" · How an era's start reads. · SETTING: text
- `MapScreen.java:511` · "Legend" · Title. · SETTING: text
- `MapScreen.java:512` · places, then styles · All the legend explains: no trees, wear, water, icons of file types. · SETTING: a fixed list
- `MapScreen.java:557` · the game runs on · The map never pauses. · STAY: shared worlds can't pause
- `MapScreen.java:566` · closed in the lobby · Nothing is drawn. · STAY: no city there
- `MapScreen.java:568-571` · a loading picture · Until the map arrives. · STAY: nothing known yet
- `MapScreen.java:585` · dark gray (Card.INSIDE) over the whole screen · What is behind the map while you travel. · SETTING: color
- `MapScreen.java:591,592` · friends with a name under them · Always with their name. · SETTING: look
- `MapScreen.java:593` · your arrow shrinks with the pins · Friends don't. · SETTING: rule that treats them differently
- `MapScreen.java:598` · "On the way..." · Shown while you travel. · SETTING: text; Journey uses another ending
- `MapScreen.java:602` · no line while you drag · Goes as soon as you move. · SETTING: behavior
- `MapScreen.java:620` · 180 · Arrow's direction. · STAY: the picture points up
- `MapScreen.java:637` · half its size + 1 · Where a friend's name is. · STAY: spacing of one dot
- `MapScreen.java:638` · white (-1) · Color of friends' names. · SETTING: color; the map in your hand uses ink
- `MapScreen.java:49,131,502` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `MapScreen.java:113,155` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `MapScreen.java:154,162,171,189,199,283,295,297,563,573,596,599,608` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `MapScreen.java:208,209,391,462,463,464,465` · 0 to 1, 255 and 1000 · Plain code, grouped. · STAY: shares, color steps and milliseconds
- `MapScreen.java:414,415,426` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size

## MapTip.java

- `MapTip.java:22,40,50-56` · 10 · Height of a line in the map's tooltip. · SETTING: spacing; the game's own is 10
- `MapTip.java:23,24` · 3, and 8 from the cards · Empty edge in the tooltip. · STAY: 3 is the game's own; 8 belongs to Card
- `MapTip.java:28` · empty parts are left out · No gap for them. · STAY: nothing to show
- `MapTip.java:30` · at the mouse, the game's own way · Where the tip sits. · STAY: Minecraft's own tooltip
- `MapTip.java:34` · 10 x the card's room setting · Gap between parts. · STAY: a setting
- `MapTip.java:53` · white with a shadow · Color when a line has none of its own. · SETTING: color: the name is always white
- `MapTip.java:45` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## MapTravel.java

- `MapTravel.java:27,142` · 2.5 blocks · How far from a front door you land. · SETTING: distance
- `MapTravel.java:29,108` · 4 blocks · How far from a tree's crown you land. · SETTING: distance
- `MapTravel.java:30,108` · 0.25 for each block of height · How much farther from tall trees. · SETTING: distance
- `MapTravel.java:32,91` · 0.4 of its height · How far up a tree you look. · SETTING: view
- `MapTravel.java:33,110-112` · 16 spots · How many places around a tree are tried. · STAY: search fineness
- `MapTravel.java:35,121` · 4 blocks · How much higher or lower than the trunk you may stand. · SETTING: threshold
- `MapTravel.java:37,178` · 6 blocks · How far aside a free spot is looked for. · SETTING: distance; past it you land in whatever is there
- `MapTravel.java:77,78` · not while dead, only in cities · Nothing happens. · STAY: no place to go
- `MapTravel.java:86-88` · only the trunk's exact block · The server takes a tree only from its trunk. · STAY: the map sends just that
- `MapTravel.java:98` · level view · You look straight ahead at a building, however tall it is. · SETTING: view; trees get a look up
- `MapTravel.java:103-107` · on the side of the plaza · Which side of a tree you land on. · SETTING: placement
- `MapTravel.java:115` · never on a building's plot · Left out. · STAY: you would be inside
- `MapTravel.java:118` · leaves don't count as ground · You stand under crowns. · STAY: or you would be in a tree
- `MapTravel.java:120` · never on water · Left out. · SETTING: rule
- `MapTravel.java:124` · 1.5 blocks beside the trunk · Fallback when no spot is good. · SETTING: fallback
- `MapTravel.java:137-139` · turned to face the portal · How you land at the way back. · SETTING: view
- `MapTravel.java:143` · facing the door · How you land at a building. · SETTING: view
- `MapTravel.java:145` · where everyone arrives · Plaza. · STAY: the arrival spot
- `MapTravel.java:150` · nothing for anything else · No trip. · STAY: no place to go
- `MapTravel.java:152-155` · middle of the road, where you clicked along it · How you land on a street. · SETTING: placement
- `MapTravel.java:157` · away from its entrance · Which way you look on a street. · SETTING: view
- `MapTravel.java:178-187` · nearest in squares, then the spot itself · Fallback: you may land inside a lamp. · SETTING: fallback
- `MapTravel.java:43,55` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `MapTravel.java:90,113,114,119` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size
- `MapTravel.java:95` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `MapTravel.java:117,163,164,165,166` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## Mist.java

- `Mist.java:27,71` · 220 blocks · No mist is made from farther away. · SETTING: distance cutoff
- `Mist.java:29,65` · 0.09 each tick · How often a waterfall's end puffs. · SETTING: amount; the mist setting multiplies it
- `Mist.java:31,73` · 14 blocks · How far up it reaches. · SETTING: look
- `Mist.java:32,73` · 5 blocks · How far down. · SETTING: look
- `Mist.java:33,78,79` · 1.6 blocks · How far to the sides. · SETTING: look
- `Mist.java:34,80` · 0.02 · How fast it drifts, always down. · SETTING: motion
- `Mist.java:36,82` · 60 ticks (3 seconds) · How long a puff lasts. · SETTING: timing; 60 is the game's fade
- `Mist.java:37,83` · 1.5 · Smallest puff. · SETTING: size
- `Mist.java:38,83` · up to 2 more · Biggest puff. · SETTING: size
- `Mist.java:40,41,84` · red 0.55, green 0.78, blue 1 · Color of the mist. · SETTING: color; the same for day and night
- `Mist.java:59` · structure void blocks · Where water ends. · STAY: unseen marker
- `Mist.java:66` · none while paused or at 0 · Stops. · STAY: off switch
- `Mist.java:73` · thicker at the water's end (chance x chance) · How the mist thins upward. · SETTING: look
- `Mist.java:74-77` · campfire smoke · Which particle the mist is. · SETTING: look
- `Mist.java:74-80` · the game's particle option isn't asked · Someone with few particles still gets all of it. · SETTING: goes past a player's own choice
- `Mist.java:49,51` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `Mist.java:56,60,64,81` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## NamedBlocks.java

- `NamedBlocks.java:24` · a state the block lacks is dropped · The plain block is used. · STAY: nothing better
- `NamedBlocks.java:25-29` · stone · What a name that isn't a block becomes. · SETTING: visible fallback: a typing mistake in a setting shows as stone with no word in the game

## Nearest.java

- `Nearest.java:22,29` · view distance x 16 · Nothing floats past the view distance. · STAY: the buildings are gone there too
- `Nearest.java:24,45` · last tenth (0.1) · Over how much of the way names and icons fade out. · SETTING: fade width
- `Nearest.java:34` · the farther of sideways and up · How distance is measured. · STAY: the game's own fog does so
- `Nearest.java:35-41` · nearest first · Who is left out when there are too many. · SETTING: rule for who wins
- `Nearest.java:40` · fade toward the first one left out · The limit never pops. · STAY: follows from "at most"

## Outline.java

- `Outline.java:36` · the game's own glowing line · Thickness and form of the line. · STAY: Minecraft's own
- `Outline.java:39,69` · 1 second · How often its shape is worked out again. · STAY: technical; a door that opens is late by up to 1 s
- `Outline.java:41,148` · 0.25 blocks · What is this thin on the ground isn't part of a building. · SETTING: threshold
- `Outline.java:42,121` · 0.5 blocks · How deep the line of a street reaches. · SETTING: look
- `Outline.java:76` · always solid · The line can't be see-through. · STAY: limit of the game's line
- `Outline.java:87-92` · files, streets, trees · Only these get a line: no benches, allays, portal or gem. · SETTING: a fixed list
- `Outline.java:105,115` · at least 1 high · Flat plots still have a shape. · STAY: guard
- `Outline.java:115` · up to the top of the gate · What is above isn't outlined. · STAY: the gate ends there
- `Outline.java:146` · unseen blocks don't count · Left out. · STAY: nothing to see
- `Outline.java:152-157` · thinner than a block both ways · Lamps and chains aren't part of an entrance. · SETTING: rule on what counts
- `Outline.java:176` · hanging lamps count for buildings, not for entrances · Different rules for the two. · SETTING: special case
- `Outline.java:74` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `Outline.java:97,134,172,192,193,195` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## PictureFile.java

- `PictureFile.java:41,61` · 1024 · Bigger pictures are read with pixels left out. · STAY: far finer than what is painted
- `PictureFile.java:44,103` · 0.2 · How faint the weakest marks of a byte pattern are. · SETTING: look
- `PictureFile.java:47,59` · 268 million pixels · A bigger picture shows its bytes instead. · STAY: protects memory
- `PictureFile.java:53` · only what Java reads (PNG, JPEG, GIF, BMP, TIFF) · WebP, AVIF and others show a byte pattern. · STAY: technical; a player could wonder why
- `PictureFile.java:63` · first picture only · Moving GIFs stand still. · SETTING: behavior
- `PictureFile.java:89` · no marks: empty sheet · An empty file's pattern. · STAY: nothing to show
- `PictureFile.java:90,91` · faintest and strongest twentieth (5%) · Where the pattern's range begins and ends. · SETTING: look
- `PictureFile.java:96` · white until tinted · The pattern's color. · STAY: a setting colors it
- `PictureFile.java:102` · solid when all are alike · Fallback. · STAY: no range
- `PictureFile.java:114-140,153` · stretched to the wall's place · A picture is fitted without regard to its own form here. · UNSURE: depends on how CityPictures picks the place, outside this list
- `PictureFile.java:118,124` · down to one pixel a block, averaged · How it looks from afar. · STAY: technical
- `PictureFile.java:132` · halved step by step · Sharper small versions. · STAY: technical
- `PictureFile.java:135` · small pictures stay sharp, large ones are smoothed · Pixel art looks like pixel art. · SETTING: rule by size
- `PictureFile.java:140` · solid, over the board's color · See-through pictures get a colored back. · STAY: a setting
- `PictureFile.java:57,58,62,93` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `PictureFile.java:65` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `PictureFile.java:87,88,101` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## PictureRenderer.java

- `PictureRenderer.java:50,238` · 4 at once · How many pictures load at the same time. · SETTING: speed at which pictures appear
- `PictureRenderer.java:52,169` · 3 times as many · How many stay in memory. · STAY: memory
- `PictureRenderer.java:54,248` · 100 ticks (5 seconds) · Wait before asking again. · SETTING: delay you can see
- `PictureRenderer.java:56,202,238,250` · 20 tries · After this a wall stays empty. · SETTING: gives up for good until you walk away
- `PictureRenderer.java:58,333,356` · 0.01 blocks · How far a picture is in front of its wall. · STAY: can't be seen
- `PictureRenderer.java:77-79` · no block, no picture · Holes in a ruined wall show in the picture. · STAY: nothing to hang on
- `PictureRenderer.java:80-82` · a lit block shines through · Brightness on screens. · STAY: follows the block
- `PictureRenderer.java:174,175` · nearest first · Who gets a picture when there are too many. · SETTING: rule for who wins
- `PictureRenderer.java:182-185` · one building a tick · Pictures come one after another. · STAY: technical; up to a second or so with 24
- `PictureRenderer.java:191` · no place, no loading · Waits for the wall. · STAY: nothing to hang on
- `PictureRenderer.java:219-222` · painted for its largest wall · Smaller places show the same picture. · STAY: one file, one picture
- `PictureRenderer.java:233` · byte patterns on the file's own color, pictures on the board color · Color behind. · SETTING: rule
- `PictureRenderer.java:249-251` · any other error: never again · The wall stays empty with no word. · SETTING: fallback
- `PictureRenderer.java:263-272` · a picture that can't be read shows its bytes · Fallback. · SETTING: fallback
- `PictureRenderer.java:268` · letters for fonts · What a font shows. · STAY: a setting turns it off
- `PictureRenderer.java:302-304` · always counted from where you look · Limit. · STAY: a setting
- `PictureRenderer.java:304` · the sample pictures never fade · No distance fade outside cities. · STAY: only for the editor
- `PictureRenderer.java:312` · 15 x setting · The least light on a picture. · STAY: a setting
- `PictureRenderer.java:314` · darker by wear · Fades. · STAY: a setting (DIMS, LEAST)
- `PictureRenderer.java:356` · 0.02 over the edge · No gap at the side. · STAY: can't be seen
- `PictureRenderer.java:49,104,110,116` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `PictureRenderer.java:69,73,337,342,344,345,349` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions
- `PictureRenderer.java:138,144,165,217,224,239,274,299,310` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `PictureRenderer.java:158,334,346` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size

## PlaceName.java

- `PlaceName.java:37` · only in the lobby · Letters fly to the atlas. · STAY: the atlas is there
- `PlaceName.java:39` · none with few particles · Stops. · STAY: the player's own choice
- `PlaceName.java:40,53` · the gem's colors, by chance · Colors of the letters. · SETTING: shared, can't be picked
- `PlaceName.java:43,44` · a second's worth / tick rate · How many. · STAY: a setting
- `PlaceName.java:46` · half to one time the name's width · How far off the letters start. · SETTING: look
- `PlaceName.java:50` · enchanting letters · Which particle. · SETTING: look
- `PlaceName.java:50` · 1 block over the name · Where they fly to. · SETTING: placement
- `PlaceName.java:51` · from up to 1 block below · Where they start. · SETTING: look
- `PlaceName.java:60` · hidden when street names are off · The names of the atlas and the way back go too. · SETTING: a switch with a side effect
- `PlaceName.java:62-64,68,73-75` · size, room, screen share, fade and color of street names · The lobby's names can't be set on their own. · SETTING: shared settings; only the atlas has a color of its own
- `PlaceName.java:66` · its middle one letter height over the spot · How high the name is. · SETTING: placement
- `PlaceName.java:72` · no icon · Names of places have none. · SETTING: look
- `PlaceName.java:29,31` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `PlaceName.java:69` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## Safely.java

- `Safely.java:23-27` · something else instead · What fails is replaced and only the log says so. · SETTING: a silent fallback; a word in the game would help
- `Safely.java:31-41` · one failure turns a whole part off until restart · Names, gem, pictures or landmarks can vanish for good. · SETTING: a rule that takes something away with no word to the player

## ShaderSky.java

- `ShaderSky.java:21` · name for graphics tools · Never seen. · STAY: internal name
- `ShaderSky.java:26,27` · only with Iris and a pack on · Otherwise the usual way. · STAY: technical
- `ShaderSky.java:30` · under everything solid · The sky goes first. · STAY: technical
- `ShaderSky.java:34` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## Shaders.java

- `Shaders.java:11` · "iris" · Only this shader mod is known. Under another one nothing is dimmed. · STAY: technical; the only one for this game version
- `Shaders.java:16` · counts as off when it can't be asked · Fallback. · STAY: technical

## StreetNameRenderer.java

- `StreetNameRenderer.java:30,85` · 2 blocks · Within this much of an entrance's middle the name slides to the other side. · SETTING: distance
- `StreetNameRenderer.java:32,91` · 3 blocks · Over this much the name comes back after you were under it. · SETTING: distance
- `StreetNameRenderer.java:35,168` · 8 blocks · How far outside an entrance the next street may begin. · SETTING: distance
- `StreetNameRenderer.java:62-69` · someone on the street reads where it leads, not its own name · Special case. · SETTING: behavior
- `StreetNameRenderer.java:64` · no folder picture then · Left out. · SETTING: look
- `StreetNameRenderer.java:71,72` · no gate: as tall as the street is wide · Height of a name over an open end. · SETTING: fallback
- `StreetNameRenderer.java:73` · never so low that it touches the ground · Lowest place. · STAY: correctness
- `StreetNameRenderer.java:75,76` · screen share · Close names get smaller. · STAY: a setting
- `StreetNameRenderer.java:82-84` · farther out the more you see it from the side · Stays clear of the stones. · STAY: correctness
- `StreetNameRenderer.java:97` · as deep as it is wide · What counts as pointing at a name. · SETTING: feel: also beside the letters
- `StreetNameRenderer.java:101-104` · the main street has no name over its entrance · Left out. · SETTING: special case
- `StreetNameRenderer.java:117` · 0 is none · Off. · STAY: a setting
- `StreetNameRenderer.java:128` · only names in view count · Limit. · STAY: better use of the limit, unlike roof icons
- `StreetNameRenderer.java:136` · folder picture in the name's color · Its color. · SETTING: color
- `StreetNameRenderer.java:143-147` · on the road, inside, and not over the gate · What counts as on a street. · STAY: correctness
- `StreetNameRenderer.java:149-162` · "← " and " →" · Arrows to where you can go. · SETTING: text
- `StreetNameRenderer.java:162` · both arrows · When no street is found outside. · SETTING: fallback that may be wrong
- `StreetNameRenderer.java:182` · more than the street's own width · How much street counts as going on. · SETTING: threshold
- `StreetNameRenderer.java:194-203` · all there, big enough, in view, nothing in between · What counts as readable. · STAY: the size is a setting
- `StreetNameRenderer.java:43` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `StreetNameRenderer.java:77` · halves and middles (0.5, / 2) · Plain code, grouped. · STAY: middle of a block or half of a size
- `StreetNameRenderer.java:123,125,180,181,192` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## StreetSounds.java

- `StreetSounds.java:22,24` · street.hum, street.old · Names of the sounds. · STAY: sounds.json says which
- `StreetSounds.java:27,82,84,114,115` · 16 blocks · How far a street is heard. · SETTING: distance
- `StreetSounds.java:28,78` · 20 ticks · Time to steps. · STAY: Minecraft
- `StreetSounds.java:40,109` · "Ambient" volume slider · Which of the player's sliders rules it. · STAY: Minecraft's own group
- `StreetSounds.java:40-43` · the same from all sides · The hum has no direction. · SETTING: behavior
- `StreetSounds.java:45` · 0.01 · Where the hum starts. · STAY: the game doesn't start silent sounds
- `StreetSounds.java:72` · stops at once · When you leave the city. · STAY: nothing may follow you out
- `StreetSounds.java:83-85` · worn under half hums, over half creaks · The middle (50% worn) is silent, and each grows from there. · SETTING: a hidden threshold: wear makes no sound until 50%
- `StreetSounds.java:84` · only the loudest street · Hums don't add up. · SETTING: rule
- `StreetSounds.java:84` · straight down with distance · How it gets quieter. · SETTING: curve
- `StreetSounds.java:85` · chance grows with wear · How often it creaks. · STAY: a setting
- `StreetSounds.java:103,104,114-116` · within 8 blocks of you · Where creaks come from. · SETTING: distance
- `StreetSounds.java:105` · 0.8 to 1.1 · Pitch of creaks. · SETTING: sound
- `StreetSounds.java:109` · 1 block over the street · Where they come from. · STAY: can't be heard
- `StreetSounds.java:56,70,74,91,92` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `StreetSounds.java:76` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## Tesseract.java

- `Tesseract.java:24` · as long that way as its edges · Form of the fourth direction. · STAY: geometry
- `Tesseract.java:25,26,34` · from the setting "inside" · How much smaller the inner one is. · STAY: a setting
- `Tesseract.java:27,32,33` · turns at an even speed in one plane (up and the fourth) · It turns inside out from top to bottom only. · SETTING: motion; only the time is a setting
- `Tesseract.java:41,43,44,50,52` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## WildPlants.java

- `WildPlants.java:45,46,47` · from 0, to 1, pond -1 · What a plant gets when its file says nothing: every era, anywhere. · STAY: means no limit
- `WildPlants.java:50,71,72,98` · 16 · Size of a chunk. · STAY: Minecraft
- `WildPlants.java:53` · "wild" · Name of the rule in the plant files. · STAY: internal name
- `WildPlants.java:61,62` · count x setting · How many tries. · STAY: a setting times the file's number
- `WildPlants.java:67-69` · no era rule at 0 to 1 · Left out. · STAY: same result
- `WildPlants.java:74` · pond distance · Only so near a pond. · SETTING: value is in each plant file
- `WildPlants.java:77` · edge · None this near to buildings and streets. · SETTING: hold-back; value is in each plant file
- `WildPlants.java:78` · drift and share · Size and number of patches. · SETTING: value is in each plant file, only multiplied by a setting
- `WildPlants.java:79` · nearness to buildings x era · Fewer near the city. WildLook adds a fixed 0.25 right beside it (core, outside this list). · SETTING: hold-back with a fixed part
- `WildPlants.java:79` · one kind for each block · Later plants can't stand where an earlier one is. · STAY: order is in the biome file
- `WildPlants.java:86` · no street: its own era · Grows freely. · STAY: nothing to go by
- `WildPlants.java:93` · in its era all, outside it only far from the street · Hard edge between eras. · SETTING: no blending at the borders of an era
- `WildPlants.java:40,41,42,43,44` · internal names · Plain code, grouped. · STAY: names for the log, the game or the message format; never seen
- `WildPlants.java:59,63` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there
- `WildPlants.java:65,70,76` · counting, corners and signs (0, 1, 2, 3, -1) · Plain code, grouped. · STAY: plain counting and directions

## WorldRules.java

- `WorldRules.java:13,26` · 20 minutes · The game's own day. · STAY: Minecraft
- `WorldRules.java:22` · weather on, each time · Turned on again at every start, even if the owner of the world turned it off. · SETTING: overrules the player
- `WorldRules.java:24-26` · set at start only · A new day length shows after a restart. · STAY: technical; worth telling
- `WorldRules.java:27` · the rest only once · Later changes in the code never reach old worlds. · STAY: lets owners change them
- `WorldRules.java:29-31` · you return at the arrival spot, exactly (radius 0) · After dying. · SETTING: behavior
- `WorldRules.java:33` · you keep what you carry · After dying. · SETTING: rule
- `WorldRules.java:35` · no phantoms · Left out. · SETTING: rule
- `WorldRules.java:36` · no patrols · Left out. · SETTING: rule
- `WorldRules.java:37` · no traveling traders · Left out. · SETTING: rule
- `WorldRules.java:38` · fire doesn't spread (0) · Rule. · SETTING: rule
- `WorldRules.java:39` · vines don't spread · Rule. · SETTING: rule
- `WorldRules.java:19` · nothing to do (none, empty, 0) · Plain code, grouped. · STAY: stops where there is nothing to draw or nobody there

## assets/codecity/font/map.json

- `map.json:5` · the game's player arrow · Picture of your marker on the map. · SETTING: a fixed picture
- `map.json:6,7` · 7 and 8 · Its height as a letter. · STAY: picture size
- `map.json:8` · one unused letter (U+E000) · Stands for the arrow. · STAY: internal

## assets/codecity/lang/en_us.json

- `en_us.json:1` · only English, 5 texts · Every other text a player reads is written in the code instead (see Journey, Landmarks, MapRoom, MapScreen). · SETTING: texts should all be here
- `en_us.json:2` · "CodeCity" · Heading in the game's controls. · STAY: language file, can be translated
- `en_us.json:3` · "Open the City Map" · Name of the key. · STAY: language file
- `en_us.json:4` · "Street hums" · Subtitle of the hum. · STAY: language file
- `en_us.json:5` · "Old street creaks" · Subtitle of creaks and drips alike. · STAY: language file
- `en_us.json:6` · "CodeCity" · Name of the world type. · STAY: language file

## assets/codecity/shaders/core/city_river.fsh

- `city_river.fsh:11-19` · smooth noise · Base of all forms. · STAY: maths
- `city_river.fsh:22` · 2.03, 11.3, half each time · How clouds break into finer ones. · STAY: maths of the form
- `city_river.fsh:28` · 2.6, 3, 2.1, 7.7, 0.55 · How thin and crisp the threads are. · SETTING: look
- `city_river.fsh:32` · peach (1.00, 0.55, 0.42) · A color in the river's bright middle. · SETTING: color not in the STAR_RIVER settings
- `city_river.fsh:33` · pale violet (0.80, 0.72, 1.00) · A second one. · SETTING: color not in the STAR_RIVER settings
- `city_river.fsh:37` · 0.62, 0.62, -0.48 · Which way the river runs across the sky; the same for every city. · SETTING: placement
- `city_river.fsh:38` · 1.4; seeds 3.1, 9.4, 17 · Size of its bends; the same form for every city. · SETTING: look
- `city_river.fsh:39` · 0.16 · How much it winds. · SETTING: look
- `city_river.fsh:40` · 2.6, 0.9 · Size of its clouds. · SETTING: look
- `city_river.fsh:41` · 0.06 · How wide the river is. · SETTING: look
- `city_river.fsh:42` · 0.012 · How wide its bright middle is. · SETTING: look
- `city_river.fsh:43` · 1.7, -0.18 to 0.42, 6 levels · How cloudy it is. · SETTING: look
- `city_river.fsh:44` · 2.4, 0 to 0.26, 0.07, 0.012 · Where the dark dust lies. · SETTING: look; only its strength is a setting
- `city_river.fsh:45` · 1.3, 5 levels · Size of the threads. · SETTING: look
- `city_river.fsh:46` · 0.5, 1.6, 1.9 · How its colors spread. · SETTING: look
- `city_river.fsh:47` · 0.15 to 0.45 · Where the edge color turns into the middle one. · SETTING: look
- `city_river.fsh:48` · 0.50 to 0.85 · Where that turns into the heart color. · SETTING: look
- `city_river.fsh:49` · 0.32 + clouds squared · Lowest brightness. · SETTING: look
- `city_river.fsh:50` · 0.35 peach, 0.6 mixed in, 0.35 · Color and light of the bright middle. · SETTING: look
- `city_river.fsh:51` · 0.5, 0.9 · Color and light of the threads. · SETTING: look
- `city_river.fsh:53` · stars crowd in the same form · Fewer where there is dust. · STAY: follows the river
- `city_river.fsh:58-64` · six sides · Which part of the sky is painted. · STAY: technical
- `city_river.fsh:68` · 0.10 · How high the glow at the horizon reaches. · SETTING: look; only its strength is a setting
- `city_river.fsh:69` · 2, seed 60 · How its two colors change around. · SETTING: look

## assets/codecity/shaders/core/city_sky.fsh

- `city_sky.fsh:23,38` · 0.5 · How fast stars twinkle. · SETTING: motion
- `city_sky.fsh:24,25` · starts over every 20 minutes · Twinkling repeats. · STAY: can't be noticed
- `city_sky.fsh:30,33` · 19.7 · Seeds of chance. · STAY: chance only
- `city_sky.fsh:34` · 0.6 to 1 times · How different stars are in size. · SETTING: look
- `city_sky.fsh:35` · inside the middle half of its cell · Where a star can be. · STAY: or it would be cut off
- `city_sky.fsh:37` · 0.4 · How soft a star's edge is. · SETTING: look
- `city_sky.fsh:38` · 0.5 to 1.5 times · How different their rhythm is. · SETTING: motion
- `city_sky.fsh:39` · 60% white, 20% blue, 12% orange, 8% violet · Colors of the stars and how many have each. · SETTING: four colors and three shares in the code
- `city_sky.fsh:40` · 0.12 to 1, squared · Most stars are faint, few are bright. · SETTING: look
- `city_sky.fsh:40` · 0.6 · How strongly they twinkle. · SETTING: motion
- `city_sky.fsh:45` · 7 · How many big stars fit on a side of the sky. · SETTING: amount
- `city_sky.fsh:46` · 71 · Seed of chance. · STAY: chance only
- `city_sky.fsh:47` · 0.62 · 38% of the places have a big star. · SETTING: amount; the BIG_STARS setting only changes brightness
- `city_sky.fsh:49` · 0.3 + 0.4, 0.29 · Where in its place it is, and its size. · SETTING: look
- `city_sky.fsh:51` · 0.75 to 1, speed 0.7 · How big stars pulse. · SETTING: motion
- `city_sky.fsh:52` · 0.055 to 0.085 · Where their glow ends. · SETTING: look
- `city_sky.fsh:53` · 0.0000035 · Size of the bright middle. · SETTING: look
- `city_sky.fsh:54` · 0.00045, 0.0022, 0.35 · Strength of the glow. · SETTING: look
- `city_sky.fsh:56` · 0.0006, 0.012, 0.5 · Thickness, length and strength of the four points. · SETTING: look
- `city_sky.fsh:57` · light blue to pink · Colors of big stars. · SETTING: color
- `city_sky.fsh:58` · 0.35 to 1 · How different they are in brightness. · SETTING: look
- `city_sky.fsh:71-73` · river off at 0 · No river. · STAY: a setting
- `city_sky.fsh:74` · no stars at 0 · Off, the big ones too. · STAY: a setting
- `city_sky.fsh:75` · 160 cells, 0.16, 0.75, 0.3 · First kind of star: how dense, how big, how bright, how much they crowd in the river. · SETTING: amount and look
- `city_sky.fsh:76` · 260 cells, 0.20, 0.25 · Second, finer kind of star. · SETTING: amount and look
- `city_sky.fsh:83-86` · fixed film curve, 0.6 and others · How bright colors are softened. · STAY: same as the web app's formula
- `city_sky.fsh:91` · 0 is none · No haze. · STAY: a setting
- `city_sky.fsh:92` · 0.25 · How high the haze reaches over the horizon. · SETTING: look; the strength setting moves both
- `city_sky.fsh:97` · 1.8 · How strongly the river shows as clouds by day. · SETTING: look
- `city_sky.fsh:99` · half the horizon's color, 0.6 of the river's · Color of the clouds. · SETTING: look
- `city_sky.fsh:100` · 0.03 to 0.8 · Where clouds begin and are full. · SETTING: threshold
- `city_sky.fsh:107` · 0.55 · How fast the sky goes from its low to its top color. · SETTING: gradient curve
- `city_sky.fsh:108` · 0.55 as bright, complete at 0.7 · The sky below the island. · SETTING: look
- `city_sky.fsh:109` · 0 is none · No clouds. · STAY: a setting
- `city_sky.fsh:110` · the sun goes from side to side through the top · Path of the sun. · STAY: same as the game's
- `city_sky.fsh:111` · 6 and 0.28, 90 and 0.35 · A wide and a narrow glow around the sun. · SETTING: look: size and strength
- `city_sky.fsh:112` · no disc · The sun is only a glow. · SETTING: look
- `city_sky.fsh:114` · screen blend · Stars stay a veil over the day. · STAY: formula; strength is a setting
- `city_sky.fsh:117` · under 1/255 · Noise against stripes. · STAY: can't be seen

## assets/codecity/shaders/core/city_sky.vsh

- `city_sky.vsh:11` · the whole screen · Where the sky is drawn. · STAY: technical
- `city_sky.vsh:12-15` · the sky doesn't sway while you walk · Stands still. · STAY: too far away to move

## assets/codecity/shaders/include/sky.glsl

- `sky.glsl:6-18` · which setting is where · Hand over. · STAY: technical
- `sky.glsl:20-22` · standard color formula · sRGB. · STAY: standard
- `sky.glsl:23-32` · chance formulas · Spread the stars. · STAY: maths; the same stars for everyone
- `sky.glsl:36` · 3 by 2 · The six sides in one picture. · STAY: technical
- `sky.glsl:37` · 4 pixels · Overlap so no line shows. · STAY: technical
- `sky.glsl:39-46` · six sides of a cube · Directions. · STAY: technical

## assets/codecity/sounds.json

- `sounds.json:6` · the game's beacon hum · Sound of a street edited lately. · SETTING: which sound
- `sounds.json:7,19,26` · "event" · Kind of entry. · STAY: format
- `sounds.json:8,9,10` · volume 1, pitch 1, weight 1 · How the hum sounds. · SETTING: STREET_LIFE/HUM only sets how loud
- `sounds.json:18,20,21` · the game's dripping stalactite, volume 1, pitch 1 · First sound of an old street. · SETTING: which sound
- `sounds.json:22,29` · 4 to 2 · Two drips for each creak. · SETTING: balance
- `sounds.json:25` · the game's hanging sign · Second sound of an old street. · SETTING: which sound
- `sounds.json:27` · 0.8 · How loud the sign is next to the drip. · SETTING: balance
- `sounds.json:28` · 0.6 · The sign sounds deep. · SETTING: pitch

## assets/codecity/textures/file-icons-license.txt

nothing: no fixed value.

## assets/codecity/textures/file-icons.png.mcmeta

- `file-icons.png.mcmeta:1` · blurred, edges held, averaged · Icons are smooth and not blocky. · SETTING: look: soft, not pixel style

## assets/codecity/textures/symbols/license.txt

nothing: no fixed value.

## assets/codecity/waypoint_style/folder.json

- `folder.json:2` · 48 blocks · Up to here a folder's marker is at its biggest. · SETTING: distance cutoff; the game's own default is 128
- `folder.json:3` · 320 blocks · From here it is at its smallest. · SETTING: distance cutoff; the game's own default is 332
- `folder.json:4` · 3 pictures · How many sizes there are. · STAY: how many pictures were drawn

## assets/codecity/waypoint_style/gate.json

- `gate.json:1` · one picture: gate · The way out has one size however far it is. · SETTING: unlike folders

## assets/codecity/waypoint_style/gem.json

- `gem.json:1` · one picture: gem · The repo's marker has one size however far it is. · SETTING: unlike folders

## assets/codecity/waypoint_style/portal.json

- `portal.json:1` · one picture: portal · The portal's marker has one size. · SETTING: unlike folders

## codecity.accesswidener

- `codecity.accesswidener:1-4` · two doors into the game's code · Lets landmarks and the gem work. · STAY: technical

## codecity.mixins.json

- `codecity.mixins.json:2-35` · 7 common and 16 client changes to the game, each needed · The game stops with an error if one doesn't fit. · STAY: technical; what each does is outside this list

## data/codecity/dimension_type/city.json

- `city.json:2` · 0.5 · Base light everywhere, also in the dark. · SETTING: how dark the darkest spot can be
- `city.json:4-7` · beds: never sleep, never set a spawn · A bed does nothing. · SETTING: rule for players
- `city.json:8` · respawn anchors don't work · Rule. · SETTING: rule for players
- `city.json:9-12` · straw beds: never · Same as beds. · SETTING: rule for players
- `city.json:13` · #B0ACA8 · Color of the light in the dark at night. NIGHT/BRIGHTNESS only dims it. · SETTING: color, live in the city
- `city.json:14` · 0 · Where the moon is. · STAY: replaced by the day's own (CityAir)
- `city.json:15` · #010005 · Sky behind everything. · STAY: replaced by the fog's color (CityAir)
- `city.json:16` · #7A7AFF (blue) · Color of moonlight at night. · SETTING: color, live in the city; the day has one in the settings, the night hasn't
- `city.json:17` · 0.24 · How bright the night sky lights the city, before NIGHT/BRIGHTNESS. · SETTING: a second, hidden brightness
- `city.json:18` · 0.5 · The game's own stars. · STAY: CodeCity draws its own sky
- `city.json:19` · 180 · Where the sun is. · STAY: replaced by the day's own
- `city.json:21` · 1 · No stretching between worlds. · STAY: no travel by nether
- `city.json:22` · codecity:city · Its own clock. · STAY: technical
- `city.json:23,24,25,32` · no ceiling, no dragon, sky light, usual sky · Kind of world. · STAY: technical
- `city.json:26,28,29` · 1280 high, from -384 to 895 · How tall a city can get at most: nothing can be over 895. · STAY: has to be fixed when the game starts; but it caps MAX_FLOORS
- `city.json:27` · as in the overworld · What burns forever. · STAY: never met
- `city.json:30,31` · 0 · No monsters even in the dark. · STAY: no monsters live here anyway

## data/codecity/world_clock/city.json

- `city.json:1` · empty · A clock of its own for cities. · STAY: speed is set from DAY/MINUTES

## data/codecity/worldgen/biome/city.json

- `city.json:3-18` · nothing lives here (8 empty lists) · No animals, fish or monsters of the game. · SETTING: a choice about the world's life
- `city.json:19` · always open · Eyeblossoms glow by day as well. · SETTING: rule
- `city.json:21` · none · No caves. · STAY: an island in the air
- `city.json:22` · 0.4 · Dampness. · STAY: only colors grass, which is set elsewhere
- `city.json:24` · #3F76E4 · Color of all water: ponds, falls. · SETTING: color; the grass and leaves have settings, water hasn't
- `city.json:25` · #4FA08C · Grass color when the game asks the biome itself. · STAY: covered by the WILD colors in a city
- `city.json:26` · #4F8F86 · Leaf color, the same way. · STAY: covered by the WILD color
- `city.json:28-66` · 26 plants in this order · Which plants there are, and who gets a spot first: boulders, logs, crystals, then glades, grass, flowers, ponds. · SETTING: a fixed list and order
- `city.json:67` · rain · It can rain. · STAY: how often is a setting
- `city.json:68` · 2.0 (hot) · It never snows, whatever the season or height. · SETTING: rule on weather

## data/codecity/worldgen/feature/blue_flowers.json

- `blue_flowers.json:5` · allium x4, blue_orchid x4, cornflower x3, azure_bluet x2 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/crystals.json

- `crystals.json:1` · always facing up, dry · Buds only stand on the ground. · STAY: grown from the ground
- `crystals.json:5` · small_amethyst_bud x3, medium_amethyst_bud x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/eyeblossoms.json

- `eyeblossoms.json:1` · always the open eyeblossom · Glowing form by day too. · SETTING: block
- `eyeblossoms.json:5` · open_eyeblossom x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/fallen_logs.json

- `fallen_logs.json:24` · 0.4: brown mushroom x2, red mushroom x1, moss carpet x4 · How often something grows on top of a log, and what. · SETTING: block list and chance
- `fallen_logs.json:27` · 0.8 · How often shelf mushrooms grow on its side. · SETTING: chance
- `fallen_logs.json:31` · 3 to 5 blocks · Length of a log. · SETTING: size
- `fallen_logs.json:36` · none · Nothing grows on the stump. · SETTING: list
- `fallen_logs.json:37` · spruce log · Every fallen log is spruce, whatever trees stand around. · SETTING: block

## data/codecity/worldgen/feature/fireflies.json

- `fireflies.json:5` · firefly_bush x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/glowing_ground.json

- `glowing_ground.json:1` · lies on the ground only · Lichen never climbs walls. · STAY: ground plant
- `glowing_ground.json:5` · glow_lichen x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/hill_crystals.json

- `hill_crystals.json:1` · always facing up, dry · Buds only stand on the ground. · STAY: grown from the ground
- `hill_crystals.json:5` · medium_amethyst_bud x2, large_amethyst_bud x3, amethyst_cluster x3 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/lily_pads.json

- `lily_pads.json:5` · lily_pad x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/marsh_plants.json

- `marsh_plants.json:5` · blue_orchid x3, firefly_bush x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/moss_glade_plants.json

- `moss_glade_plants.json:5` · moss_carpet x10, fern x8, short_grass x8, azalea x3, flowering_azalea x4, bush x3 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/mushroom_patch.json

- `mushroom_patch.json:5` · brown_mushroom x3, red_mushroom x3 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/petals.json

- `petals.json:5` · pink_petals, 2, 3 or 4 flowers in any direction, all as likely · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/pond_dripleaves.json

- `pond_dripleaves.json:3` · big dripleaf, in any of 4 directions · Which plant and which way, all as likely. · SETTING: block
- `pond_dripleaves.json:7` · only through air or water · Where it can go. · STAY: else it would cut into things
- `pond_dripleaves.json:24` · one stem, one leaf · Always 2 blocks tall. · SETTING: size

## data/codecity/worldgen/feature/pond_reeds.json

- `pond_reeds.json:10` · 1 to 4 high, mostly low · How tall reeds are. · SETTING: size
- `pond_reeds.json:16` · sugar cane · Reeds at ponds and in marshes are always this. · SETTING: block

## data/codecity/worldgen/feature/pond_shore_plants.json

- `pond_shore_plants.json:5` · short_grass x3, fern x4, tall_grass x3, large_fern x3, bush x2, firefly_bush x2 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/sea_pickles.json

- `sea_pickles.json:1` · 1, 2 or 3 in a bunch, never 4 · Size of a bunch of sea pickles and so its light. · SETTING: size
- `sea_pickles.json:5` · sea_pickle pickles=1 x4, sea_pickle pickles=2 x3, sea_pickle pickles=3 x2 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/seagrass.json

- `seagrass.json:5` · seagrass x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/shore_boulders.json

- `shore_boulders.json:2` · the game's own blob · Size and form of a boulder. · STAY: fixed in Minecraft
- `shore_boulders.json:3` · mud, moss block · Which ground they lie on. The list does not follow the pond settings (POND/BESIDE): another bank block means no boulders. · SETTING: list out of step with a setting
- `shore_boulders.json:7` · mossy cobblestone · What boulders at ponds are made of. · SETTING: block

## data/codecity/worldgen/feature/slope_boulders.json

- `slope_boulders.json:2` · the game's own blob · Size and form of a boulder. · STAY: fixed in Minecraft
- `slope_boulders.json:3` · grass block, mycelium · Which ground they lie on. · SETTING: list
- `slope_boulders.json:7` · mossy cobblestone · What boulders on slopes are made of. · SETTING: block

## data/codecity/worldgen/feature/teal_glade_plants.json

- `teal_glade_plants.json:5` · nether_sprouts x8, warped_roots x6, warped_fungus x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/torchflowers.json

- `torchflowers.json:5` · torchflower x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/violet_glade_plants.json

- `violet_glade_plants.json:1` · always the open eyeblossom · Glowing form by day too. · SETTING: block
- `violet_glade_plants.json:5` · open_eyeblossom x4, allium x3, short_grass x9, brown_mushroom x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/wild_grass.json

- `wild_grass.json:5` · short_grass x14, fern x3, bush x1 · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/feature/wildflowers.json

- `wildflowers.json:5` · wildflowers, 2, 3 or 4 flowers in any direction, all as likely · Which blocks grow here and how often each comes up against the others. · SETTING: a fixed list of blocks and shares; only the amount of the whole kind can be set

## data/codecity/worldgen/placed_feature/blue_flowers.json

- `blue_flowers.json:6` · FLOWERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `blue_flowers.json:7` · 26 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `blue_flowers.json:8` · 26 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `blue_flowers.json:9` · 0.28 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `blue_flowers.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `blue_flowers.json:11` · 0.45 · None beside streets older than this (0 is the first era, 1 the last). · SETTING: hard era cutoff, no slider
- `blue_flowers.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `blue_flowers.json:19` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/crystals.json

- `crystals.json:6` · GLOW · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `crystals.json:7` · 16 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `crystals.json:8` · 10 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `crystals.json:9` · 0.18 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `crystals.json:10` · 3 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `crystals.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `crystals.json:18` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/eyeblossoms.json

- `eyeblossoms.json:6` · FLOWERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `eyeblossoms.json:7` · 26 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `eyeblossoms.json:8` · 34 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `eyeblossoms.json:9` · 0.24 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `eyeblossoms.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `eyeblossoms.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `eyeblossoms.json:18` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/fallen_logs.json

- `fallen_logs.json:6` · LOGS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `fallen_logs.json:7` · 0.5 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `fallen_logs.json:8` · 20 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `fallen_logs.json:9` · 0.5 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `fallen_logs.json:10` · 9 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `fallen_logs.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `fallen_logs.json:18` · only on podzol or moss · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/fireflies.json

- `fireflies.json:6` · GLOW · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `fireflies.json:7` · 16 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `fireflies.json:8` · 18 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `fireflies.json:9` · 0.32 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `fireflies.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `fireflies.json:11` · 0.55 · None beside streets newer than this. · SETTING: hard era cutoff, no slider
- `fireflies.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `fireflies.json:19` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/glowing_ground.json

- `glowing_ground.json:6` · GLOW · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `glowing_ground.json:7` · 45 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `glowing_ground.json:8` · 16 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `glowing_ground.json:9` · 0.3 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `glowing_ground.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `glowing_ground.json:11` · 0.45 · None beside streets older than this (0 is the first era, 1 the last). · SETTING: hard era cutoff, no slider
- `glowing_ground.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `glowing_ground.json:19` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/hill_crystals.json

- `hill_crystals.json:6` · PLACES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `hill_crystals.json:7` · 24 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `hill_crystals.json:8` · 14 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `hill_crystals.json:9` · 0.22 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `hill_crystals.json:10` · 3 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `hill_crystals.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `hill_crystals.json:18` · only on mycelium · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/lily_pads.json

- `lily_pads.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `lily_pads.json:7` · 60 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `lily_pads.json:8` · 10 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `lily_pads.json:9` · 0.5 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `lily_pads.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `lily_pads.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `lily_pads.json:18` · only on water · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/marsh_plants.json

- `marsh_plants.json:6` · PLACES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `marsh_plants.json:7` · 50 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `marsh_plants.json:8` · 12 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `marsh_plants.json:9` · 0.5 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `marsh_plants.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `marsh_plants.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `marsh_plants.json:18` · only on mud · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/marsh_reeds.json

- `marsh_reeds.json:6` · PLACES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `marsh_reeds.json:7` · 300 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `marsh_reeds.json:8` · 8 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `marsh_reeds.json:9` · 0.6 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `marsh_reeds.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `marsh_reeds.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `marsh_reeds.json:18` · only on mud beside water · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/moss_glade_plants.json

- `moss_glade_plants.json:6` · MOSS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `moss_glade_plants.json:7` · 130 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `moss_glade_plants.json:8` · 24 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `moss_glade_plants.json:9` · 0.85 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `moss_glade_plants.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `moss_glade_plants.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `moss_glade_plants.json:18` · on moss, or on grass exactly 3 blocks from moss · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/mushroom_patch.json

- `mushroom_patch.json:6` · PLACES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `mushroom_patch.json:7` · 50 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `mushroom_patch.json:8` · 12 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `mushroom_patch.json:9` · 0.7 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `mushroom_patch.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `mushroom_patch.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `mushroom_patch.json:18` · only on podzol · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/petals.json

- `petals.json:6` · FLOWERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `petals.json:7` · 60 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `petals.json:8` · 42 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `petals.json:9` · 0.23 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `petals.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `petals.json:11` · 0.2 · None beside streets older than this (0 is the first era, 1 the last). · SETTING: hard era cutoff, no slider
- `petals.json:12` · 0.8 · None beside streets newer than this. · SETTING: hard era cutoff, no slider
- `petals.json:16` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `petals.json:20` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/pond_dripleaves.json

- `pond_dripleaves.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `pond_dripleaves.json:7` · 90 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `pond_dripleaves.json:8` · 7 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `pond_dripleaves.json:9` · 0.45 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `pond_dripleaves.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `pond_dripleaves.json:11` · 0 blocks · None farther than this from a pond (0 is only in one). · SETTING: distance, no slider
- `pond_dripleaves.json:15` · OCEAN_FLOOR · Stands on the bed of the water. · STAY: correctness
- `pond_dripleaves.json:19` · only in water 1 deep · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/pond_far_plants.json

- `pond_far_plants.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `pond_far_plants.json:7` · 130 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `pond_far_plants.json:8` · 11 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `pond_far_plants.json:9` · 0.55 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `pond_far_plants.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `pond_far_plants.json:11` · 13 blocks · None farther than this from a pond (0 is only in one). · SETTING: distance, no slider
- `pond_far_plants.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `pond_far_plants.json:19` · needs 2 free blocks and ground a fern can live on · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/pond_reeds.json

- `pond_reeds.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `pond_reeds.json:7` · 400 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `pond_reeds.json:8` · 7 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `pond_reeds.json:9` · 0.5 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `pond_reeds.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `pond_reeds.json:11` · 1.5 blocks · None farther than this from a pond (0 is only in one). · SETTING: distance, no slider
- `pond_reeds.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `pond_reeds.json:19` · only where sugar cane can live · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/pond_shore_plants.json

- `pond_shore_plants.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `pond_shore_plants.json:7` · 230 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `pond_shore_plants.json:8` · 8 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `pond_shore_plants.json:9` · 0.75 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `pond_shore_plants.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `pond_shore_plants.json:11` · 5 blocks · None farther than this from a pond (0 is only in one). · SETTING: distance, no slider
- `pond_shore_plants.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `pond_shore_plants.json:19` · needs 2 free blocks and ground a fern can live on · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/sea_pickles.json

- `sea_pickles.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `sea_pickles.json:7` · 40 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `sea_pickles.json:8` · 8 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `sea_pickles.json:9` · 0.6 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `sea_pickles.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `sea_pickles.json:14` · OCEAN_FLOOR · Stands on the bed of the water. · STAY: correctness
- `sea_pickles.json:18` · only under water · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/seagrass.json

- `seagrass.json:6` · POND · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `seagrass.json:7` · 70 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `seagrass.json:8` · 8 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `seagrass.json:9` · 0.7 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `seagrass.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `seagrass.json:14` · OCEAN_FLOOR · Stands on the bed of the water. · STAY: correctness
- `seagrass.json:18` · only under water · Ground it needs. · SETTING: rule of where it may be

## data/codecity/worldgen/placed_feature/shore_boulders.json

- `shore_boulders.json:6` · BOULDERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `shore_boulders.json:7` · 2 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `shore_boulders.json:8` · 10 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `shore_boulders.json:9` · 0.5 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `shore_boulders.json:10` · 5 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `shore_boulders.json:11` · 9 blocks · None farther than this from a pond (0 is only in one). · SETTING: distance, no slider
- `shore_boulders.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `shore_boulders.json:19` · only on mud or moss · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/slope_boulders.json

- `slope_boulders.json:6` · BOULDERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `slope_boulders.json:7` · 1.5 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `slope_boulders.json:8` · 16 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `slope_boulders.json:9` · 0.45 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `slope_boulders.json:10` · 5 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `slope_boulders.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `slope_boulders.json:18` · on grass or mycelium, with a solid block right beside it (a slope) · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/teal_glade_plants.json

- `teal_glade_plants.json:6` · GLADES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `teal_glade_plants.json:7` · 110 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `teal_glade_plants.json:8` · 24 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `teal_glade_plants.json:9` · 0.85 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `teal_glade_plants.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `teal_glade_plants.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `teal_glade_plants.json:18` · on warped nylium, or on grass exactly 3 blocks from it · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/torchflowers.json

- `torchflowers.json:6` · GLOW · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `torchflowers.json:7` · 18 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `torchflowers.json:8` · 14 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `torchflowers.json:9` · 0.25 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `torchflowers.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `torchflowers.json:11` · 0.3 · None beside streets newer than this. · SETTING: hard era cutoff, no slider
- `torchflowers.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `torchflowers.json:19` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/violet_glade_plants.json

- `violet_glade_plants.json:6` · GLADES · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `violet_glade_plants.json:7` · 130 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `violet_glade_plants.json:8` · 24 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `violet_glade_plants.json:9` · 0.85 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `violet_glade_plants.json:10` · 2 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `violet_glade_plants.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `violet_glade_plants.json:18` · on mycelium, or on grass exactly 3 blocks from it · Ground it needs. · SETTING: fixed block rule that has to match ground blocks named elsewhere (Cover.java in core); change the ground there and this plant silently disappears

## data/codecity/worldgen/placed_feature/wild_grass.json

- `wild_grass.json:6` · GRASS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `wild_grass.json:7` · 70 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `wild_grass.json:8` · 30 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `wild_grass.json:9` · 0.8 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `wild_grass.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `wild_grass.json:14` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `wild_grass.json:18` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/placed_feature/wildflowers.json

- `wildflowers.json:6` · FLOWERS · Which slider rules the amount of this plant. · SETTING: fixed grouping: this plant has no slider of its own
- `wildflowers.json:7` · 34 · How many are tried for in each 16 by 16 piece of land. · SETTING: fixed in this file; the settings only multiply it
- `wildflowers.json:8` · 38 blocks · How wide its patches are. · SETTING: fixed in this file; the settings only multiply it
- `wildflowers.json:9` · 0.2 · How much of the land has any at all. · SETTING: fixed in this file, no slider
- `wildflowers.json:10` · 1 blocks · None closer than this to anything built. · SETTING: hold-back, no slider
- `wildflowers.json:11` · 0.55 · None beside streets newer than this. · SETTING: hard era cutoff, no slider
- `wildflowers.json:15` · MOTION_BLOCKING_NO_LEAVES · Stands on the ground, not on leaves. · STAY: correctness
- `wildflowers.json:19` · only in free air · Never in place of something else. · STAY: correctness

## data/codecity/worldgen/world_preset/codecity.json

- `codecity.json:3-34` · the game's own overworld, nether and end · They are in the world too. · STAY: the game needs them
- `codecity.json:35-40` · a lobby · The place you start in. · STAY: what the world type is

## data/minecraft/tags/worldgen/world_preset/normal.json

- `normal.json:1` · codecity is in the normal list · The CodeCity world type shows to everyone who makes a world. · STAY: how you get one

## fabric.mod.json

- `fabric.mod.json:5,6` · "CodeCity", "Walk through any repo as a city." · What the list of mods says. · STAY: identity of the mod
- `fabric.mod.json:8-10` · codecity.io, GitHub · Links in the list of mods. · STAY: identity
- `fabric.mod.json:20-25` · which versions it needs · Where it can run. · STAY: technical

## Seen in files outside this part, worth a look by whoever has them

- `WildLook.java` (core): BESIDE 0.25, what still grows right beside a building, fixed.
- `GroundName.java` (core): ALWAYS 60, a STAYS of 60 seconds secretly means forever.
- `MapLabels.java` (core): ROOM 4, smallest roof that gets an icon on the map in your hand.
- `FloatingLabel.java`: GAP 0.4 and PULL 2; `CityName.java`: SIDE 0.6, BOTTOM 0.5, NEAREST 0.2, 89 degrees.
- `Cover.java` (core): mycelium and podzol are written in as the ground of glades and shade.
- `Card.java`: INSIDE, EDGE, PIN, LINE and other sizes and colors.

## Files fully read

Java (37): FriendsSent.java, GemRenderer.java, GemShape.java, GrassColor.java, GroundNameRenderer.java, Hover.java, IconRenderer.java, Journey.java, KnowsItsMap.java, Landmarks.java, Layers.java, LetterColors.java, LiveMouse.java, LobbyCats.java, MapDrawer.java, MapGround.java, MapMarks.java, MapPage.java, MapRoom.java, MapScreen.java, MapTip.java, MapTravel.java, Mist.java, NamedBlocks.java, Nearest.java, Outline.java, PictureFile.java, PictureRenderer.java, PlaceName.java, Safely.java, ShaderSky.java, Shaders.java, StreetNameRenderer.java, StreetSounds.java, Tesseract.java, WildPlants.java, WorldRules.java. (Their import lines were left out of what I read.)

Resources (72): assets/codecity/font/map.json, assets/codecity/lang/en_us.json, assets/codecity/shaders/core/city_river.fsh, assets/codecity/shaders/core/city_sky.fsh, assets/codecity/shaders/core/city_sky.vsh, assets/codecity/shaders/include/sky.glsl, assets/codecity/sounds.json, assets/codecity/textures/file-icons-license.txt, assets/codecity/textures/file-icons.png.mcmeta, assets/codecity/textures/symbols/license.txt, assets/codecity/waypoint_style/folder.json, assets/codecity/waypoint_style/gate.json, assets/codecity/waypoint_style/gem.json, assets/codecity/waypoint_style/portal.json, codecity.accesswidener, codecity.mixins.json, data/codecity/dimension_type/city.json, data/codecity/world_clock/city.json, data/codecity/worldgen/biome/city.json, data/codecity/worldgen/feature/blue_flowers.json, data/codecity/worldgen/feature/crystals.json, data/codecity/worldgen/feature/eyeblossoms.json, data/codecity/worldgen/feature/fallen_logs.json, data/codecity/worldgen/feature/fireflies.json, data/codecity/worldgen/feature/glowing_ground.json, data/codecity/worldgen/feature/hill_crystals.json, data/codecity/worldgen/feature/lily_pads.json, data/codecity/worldgen/feature/marsh_plants.json, data/codecity/worldgen/feature/moss_glade_plants.json, data/codecity/worldgen/feature/mushroom_patch.json, data/codecity/worldgen/feature/petals.json, data/codecity/worldgen/feature/pond_dripleaves.json, data/codecity/worldgen/feature/pond_reeds.json, data/codecity/worldgen/feature/pond_shore_plants.json, data/codecity/worldgen/feature/sea_pickles.json, data/codecity/worldgen/feature/seagrass.json, data/codecity/worldgen/feature/shore_boulders.json, data/codecity/worldgen/feature/slope_boulders.json, data/codecity/worldgen/feature/teal_glade_plants.json, data/codecity/worldgen/feature/torchflowers.json, data/codecity/worldgen/feature/violet_glade_plants.json, data/codecity/worldgen/feature/wild_grass.json, data/codecity/worldgen/feature/wildflowers.json, data/codecity/worldgen/placed_feature/blue_flowers.json, data/codecity/worldgen/placed_feature/crystals.json, data/codecity/worldgen/placed_feature/eyeblossoms.json, data/codecity/worldgen/placed_feature/fallen_logs.json, data/codecity/worldgen/placed_feature/fireflies.json, data/codecity/worldgen/placed_feature/glowing_ground.json, data/codecity/worldgen/placed_feature/hill_crystals.json, data/codecity/worldgen/placed_feature/lily_pads.json, data/codecity/worldgen/placed_feature/marsh_plants.json, data/codecity/worldgen/placed_feature/marsh_reeds.json, data/codecity/worldgen/placed_feature/moss_glade_plants.json, data/codecity/worldgen/placed_feature/mushroom_patch.json, data/codecity/worldgen/placed_feature/petals.json, data/codecity/worldgen/placed_feature/pond_dripleaves.json, data/codecity/worldgen/placed_feature/pond_far_plants.json, data/codecity/worldgen/placed_feature/pond_reeds.json, data/codecity/worldgen/placed_feature/pond_shore_plants.json, data/codecity/worldgen/placed_feature/sea_pickles.json, data/codecity/worldgen/placed_feature/seagrass.json, data/codecity/worldgen/placed_feature/shore_boulders.json, data/codecity/worldgen/placed_feature/slope_boulders.json, data/codecity/worldgen/placed_feature/teal_glade_plants.json, data/codecity/worldgen/placed_feature/torchflowers.json, data/codecity/worldgen/placed_feature/violet_glade_plants.json, data/codecity/worldgen/placed_feature/wild_grass.json, data/codecity/worldgen/placed_feature/wildflowers.json, data/codecity/worldgen/world_preset/codecity.json, data/minecraft/tags/worldgen/world_preset/normal.json, fabric.mod.json.

## Not fully read

- `data/codecity/codecity/pack/*.json` (5 files): left out as asked.
- `data/codecity/structure/**/*.nbt` (207 files): left out as asked. The lobby's room, garden, way back and benches are fixed drawings in there.
- The 28 `.png` pictures: only their names and sizes were looked at, not what they show. Icon, pin, marker and sparkle shapes are fixed in them.
- There is no `particles` JSON (the folder is empty) and no `atlases` folder.
- The files named under "outside this part" were only read in part.
