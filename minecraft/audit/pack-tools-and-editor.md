# Audit: pack editor, studio tools, shared style code, style scripts

Read-only; nothing in the audit folder was changed. Paths are inside `minecraft/studio/` and `minecraft/editor/`. In each section the bare `:12` means line 12 of that section's file.

Verdicts: **SETTING** = should be a CodeCity setting. **PACK** = should be said by the pack or style (and have an editor control). **STAY** = can stay fixed, reason given so you can disagree. **UNSURE** = your call.

## What already holds up

- `WorldSettings.FIELDS` (the editor's list) was compared with the mod's own settings file: none of the mod's own settings is missing from the editor.
- No wear starts late: every age row starts at 0 and blends, and no "looks new until" number is left in the files read here.
- A style can only steer the shared tools through: BUILDINGS, LABELS, PALETTES, ERA, ROAD_LABELS, STREETS, PLAIN (backs), MORE, BY, HOLES and a palette's `lights`. Everything else in `write.py` is forced on all five.

---

# 1. Editor (editor/src/main)

## Workshop.java

- `:68` · 0 · height the workshop ground is at · **STAY** private editor world
- `:71` · 12 · empty blocks between two buildings on show · **STAY** editor room, real city uses street settings
- `:72` · 96 · how wide a row of buildings gets before a new row · **STAY** editor room
- `:74`, `:673` · 24 · aisle width, also how near you must be for edits to be noticed · **STAY** one number doing two jobs; edits further than 24 away are missed until you come near
- `:76` · 200 · undo steps kept · **STAY** memory limit
- `:78` · 4 ages · tree ages shown side by side · **STAY** preview only
- `:80` · 5 · trees shown per season · **STAY** preview only
- `:82-83` · Ada 1-30, Grace 50-150, Linus 100-280 · made-up people whose allays fly round the preview trees · **UNSURE** preview shows invented people, not the repo's
- `:87` · 0.2 · growth of trees in the "whole year" preview · **SETTING** should show the tree growth settings, not a fixed fifth
- `:88` · "standing.nbt" · name of the draft file · **STAY** file name
- `:189` · "New pack" / new_pack · first pack's name · **STAY** starting text
- `:266` · the larger of 12 and both heights · taller buildings stand further apart · **STAY** editor room
- `:309-312` · fences, walls, stairs · only these are re-joined to neighbours after a change · **UNSURE** panes and bars are left out, so they may look cut off in the editor
- `:357`, `:398`, `:452` · beside the workshop · where previews stand · **STAY** editor room
- `:421` · 4 · gap between preview trees · **STAY** editor room
- `:423-424` · 12 months, rows of 4 · layout of the year preview · **STAY** layout
- `:425`, `:430` · 0.5 · preview trees are always the middle width · **UNSURE** the real width range is never shown
- `:433` · "tree n" · made-up commit names that seed tree shape · **STAY** preview only
- `:437` · half a month · each tree is shown mid-month · **STAY** preview only
- `:507` · grows by itself · building past a building's edge makes the building bigger · **STAY** how the editor works
- `:519-521` · air · space above dug-out ground becomes air · **STAY** how digging works
- `:587` · the last pack cannot be deleted · **STAY** a city needs one
- `:767` · a-z 0-9 _ · what file names may hold · **STAY** Minecraft's rule
- no line · the preview never shows neighbours or two eras meeting, which a real street always does · **UNSURE** biggest gap between preview and city

## PreviewTab.java

- `:47` · 64 · longest street shown · **STAY** preview room
- `:49` · 32 · street length at first · **STAY** has a control
- `:51` · 12 · billboard preview size · **SETTING** should start from the PICTURES settings
- `:58` · first file color · color at the start · **STAY** has a control
- `:59` · 0 · age at the start · **STAY** has a control
- `:60` · middle of the era · place in the era at the start · **STAY** has a control
- `:71` · age to days by wear alone · the preview only knows a file's own age, not how busy its neighbours or street are · **UNSURE** real wear may mix more
- `:74` · 120 lines, 4096 bytes, no author, no start date · the made-up file behind every preview · **PACK** needs controls for lines and bytes; labels and sizes depend on them
- `:78-84` · thalida/codecity, app/src, .github/readme/gem.png, demo.mp4, bramstein/fontfaceobserver, sourcesanspro-regular.woff · the repo, folder, picture, film and font previews use · **SETTING** one person's repo; should be the open city
- `:90`, `:366` · 90 degrees · side cards are photographed from · **STAY** camera
- `:130-131` · eras of the open packs · **STAY** follows the packs
- `:148` · "src/app/NAME.example" · made-up file name on signs · **STAY** example text
- `:169`, `:179` · "src", "app" · made-up street names · **STAY** example text
- `:175-181` · narrowest street · the street in front of a previewed building is always the narrowest size · **SETTING** needs a width choice from STREET_TIERS
- `:200` · "codecity" · name over the gem · **SETTING** should be the open city's name
- `:210`, `:250` · 24 files, 3 folders · size of the folder in every street and gate preview, so the gate height never changes · **SETTING** needs a control; no way to see a small or huge folder's gate
- `:237-243` · size per kind · first size shown for each kind of piece · **STAY** starting value
- `:254-255` · street, main street, crossing, dead end, plaza, thing = age × street wear; doorway, plot, empty plot, billboard = plain age · a hand-made split of which pieces the street wear setting touches · **SETTING** must come from the same code as the city, or the preview goes wrong when that changes
- `:262-269` · sizes kept inside the settings · **STAY** follows settings
- `:344`, `:345` · 0-100 · ends of the age and era sliders · **STAY** percent
- `:378` · None, Picture, Font, Bytes · picture kinds on offer · **STAY** the kinds the mod knows
- `:405` · concrete · file colors shown as concrete swatches · **UNSURE** a style with no concrete looks different
- `:418`, `:424` · 1 · step of the + and - buttons · **STAY** control
- no line · no control for lines/bytes, author, number of edits, folder size, street width, neighbours · **PACK** see above

## EditorScreen.java

- `:19-25` · 26, 112, 156, 168, 18, 6 · sizes of the bars and lists · **STAY** screen layout
- `:25`, `:128-131` · 760 · the editor changes the player's own GUI scale until this fits, and leaves it changed · **UNSURE** should be put back on closing
- `:76` · Buildings · first tab shown · **STAY** start
- `:210` · 80 ticks (4 s) · how long a message shows · **STAY** screen
- `:236-244`, `:265-269`, `:280-291`, `:297-301`, `:350`, `:355-358` · button widths · **STAY** layout
- `:249`, `:299`, `:342`, `:381`, `:413` · #FF9A8F, white · warning and title colors · **STAY** editor only
- `:366-369` · ±1, no highest value · size buttons on a building · **UNSURE** you can set sizes larger than any plot
- `:376` · 230 · dialog width · **STAY** layout
- `:408-409` · 220, 18 · choice list width and row height · **STAY** layout
- `:491-508` · Ctrl+S, Ctrl+Z, Ctrl+Shift+Z · keys, not in the game's key settings · **STAY** everywhere the same
- `:523` · flying is switched on · **STAY** editor only
- `:533`, `:539` · game's own HUD hidden · **STAY** editor only

## BuildingsTab.java

- `:27` · 20 · row height · **STAY** layout
- `:30` · on · labels are outlined at the start · **STAY** has a button
- `:175-177` · step 1, at least 1 · building sizes · **STAY** whole blocks
- `:187-190` · hint texts · **STAY** text
- `:192` · floors and "Most floors" only for houses · **UNSURE** billboards and gates that repeat upward get no such limit in the editor
- `:194-200` · 0 = never, whole numbers · how often a building is picked · **STAY** has a control
- `:232` · warns when nothing is labelled "wall color" · **STAY** every building must show its file's color (your rule)
- `:268` · highest floor count from settings · **STAY** follows a setting
- `:327` · wall color, window · the labels the file decides · **STAY** see Look.java
- `:359` · a new repeat replaces one it overlaps · **STAY** two repeats can't share rows
- `:396` · letters, digits, _ · building names · **STAY** Minecraft's rule
- `:422-424` · smallest plot × 1 block high · size of a new building · **STAY** start
- `:292-298` · button sizes · **STAY** layout
- no line · no control for: how deep a building goes in the ground, which door is the front door (always the frontmost lowest), which blocks are the picture frame · **PACK** pack features with no control

## PalettesTab.java

- `:16`, `:17`, `:144` · 24, 100, 32 · cell and column sizes · **STAY** layout
- `:20-25` · four pages · labels, walls, windows, lights · **STAY** what a palette has
- `:107-112` · 0, 50, 100 · the only three ages a style can describe · **PACK** everything between is a straight blend; a style can't say what 10 or 75 looks like (also core `PackDraft.java:21`)
- `:121` · concrete, wool, terracotta · text says a missing color "uses its own concrete, wool and terracotta" · **PACK** that fallback is a rule in the mod, same for every style
- `:125` · "window light" · label used when a light color is not given · **STAY** name of the label; the value behind it is the problem, see write.py:19
- `:184` · percent shown whole · **STAY** display
- `:259-285` · patch size and "At least one from age" only for label rows · walls, windows and lights have them in neither the editor nor the file · **PACK** walls can't be given patch size of their own
- `:286-296` · only the `light` block has a brightness box · lit/unlit bulbs, candle counts and the like can't be set · **PACK** the packs use `lit=` and the editor can't
- `:292` · 0-15 · brightness range · **STAY** Minecraft's range
- `:313-357`, `:320`, `:348` · palette name, share and "part of the era" controls · **STAY** controls
- `:370-374` · at least 1 · share always shown as 1 in 100 or more · **STAY** text

## PackTab.java

- `:84` · 26 · spacing · **STAY** layout
- `:106` · 1, 1 · new drifting particle starts with amount 1 · **STAY** start, has a control
- `:112` · 0-100 · range of a particle amount · **STAY** percent
- `:132` · "#ffd88c" example · **STAY** hint
- `:141` · 1 · loudness of a new touch sound · **STAY** start, has a control
- `:164` · text says notes go 0 to 12 · packs use -12 to 12 · **STAY** wrong help text, should be fixed
- `:185`, `:188`, `:191` · 0.2, 1, 0.5 · what an empty box means for note gap, fading, arch loudness · **PACK** defaults live in code; shown as hint only
- `:197-201` · whole notes · **STAY** half steps are the game's pitch
- `:252` · "New pack" · **STAY** text
- no line · the plain-back rules (PLAIN), blocks that fall out (HOLES) and all street wear exist only in Python, not in the editor · **PACK** look with no control

## SettingsTab.java

- `:17`, `:37` · 18, 220 · sizes · **STAY** layout
- `:43` · WATER POND PLAINS WILD UNDERSIDE FOREST · hand-kept list of settings that say "only shows in a city" · **SETTING** each group should say so itself; BENCHES, LANDMARKS, LOBBY, CITY_MAP, NIGHT_MAP, GUESTS, STAR_RIVER, BATS, STREET_LIFE are missing
- `:52-59` · time of day per group: noon, midnight, sunrise... and rain at noon · hand-kept list, everything else at midnight · **SETTING** belongs to the group's own description
- `:64-69` · which piece is previewed: gem, street, plaza · hand-kept · **SETTING** same; other groups preview nothing
- `:74-80` · July, January, April, October, whole year · month per tree group · **SETTING** same
- `:154` · #rrggbb · color box · **STAY** control
- `:175-180` · steps 1 and 4 · folder size and street width per street size · **SETTING** street sizes can be changed but not added or removed
- `:200-204` · each setting's own step · highest and lowest allowed are not shown · **STAY** control; the limits should be visible

## EditorClient.java

- `:50-51` · "Edit building packs", codecity-pack-editor · names · **STAY** text
- `:62` · R · key · **STAY** in the game's key settings
- `:69` · 6, 6, 110, 20 · title button spot · **STAY** layout
- `:72` · opens the editor once by itself · **STAY** dev tool
- `:87` · particles cleared for tree previews · **STAY** preview
- `:94-97`, `:105` · city night light only on the pack, preview and settings tabs, midnight otherwise · **UNSURE** on the Buildings tab you see daylight, not the city's light
- `:149-169` · creative, peaceful, plains, seed 0, flat · **STAY** private world
- `:210` · message box · **STAY** layout
- no line · shows street life but no commit trees, benches, fog or water with a building · **UNSURE** preview is emptier than the city

## Look.java

- `:22-36` · 15 colors · **STAY** editor only
- `:41` · wall color, window · the two labels the file decides · **STAY** core idea of the mod
- `:44-49` · green, orange, blue, white · colors of repeats and floors · **STAY** editor only
- `:61` · .618, .08, .7 · makes a new color for every label · **STAY** editor only
- `:77-84`, `:97-119`, `:134`, `:170` · .01-.8, widths 2-6 · outline and ruler sizes · **STAY** editor only

## LabelsTab.java

- `:29`, `:72` · 20, 64 · sizes · **STAY** layout

## BlockPicker.java

- `:19-21` · 18, 14 × 9 · grid · **STAY** layout
- `:39`, `:49-54` · creative tabs, then "Not in the inventory" · **STAY** every block is there
- `:114` · plain block only · a picked block never carries a state (lit, facing, flower amount) · **PACK** the packs do use states
- `:120-125` · "wall color" button · **STAY** layout

## EditorMod.java

- `:20` · world name · **STAY** text
- `:21` · 5 ticks · how often it looks for changed blocks · **STAY** speed
- `:38-40` · only in development · **STAY** by design
- `:53` · settings file beside the game · **STAY** place
- `:68-81` · ground between buildings can't be dug · **STAY** protects the workshop
- `:86-94` · no time, weather, mobs or plant growth; noon · **STAY** private world; packs with plants look frozen as in the city

## WorldView.java

- `:15-16` · 180, 14 · first camera angle · **STAY** camera
- `:18` · 1000 · furthest · **STAY** camera
- `:33`, `:55`, `:59-60`, `:64`, `:73` · 1, 1.7, .8, -80 to 89, .88, 2, .2 · turning, zooming, staying off the ground · **STAY** camera

## Pictures.java

- `:30` · cyan_concrete · "wall color" is pictured as cyan · **UNSURE** looks like a real cyan file
- `:57-70` · 12-14 · icon sizes · **STAY** layout
- `:80` · sky blue · **STAY** editor only

## Ui.java

- `:24`, `:27-31`, `:127`, `:176`, `:185` · button height, button colors, dimming, line height, hover · **STAY** editor only
- `:214` · 200 · longest text you can type · **UNSURE** long lists of touch blocks may be cut
- `:284`, `:301`, `:305`, `:312`, `:348`, `:359` · scroll bar, scroll speed 24, click sound · **STAY** editor only
- `:367` · never below 0 · negative whole numbers can't be typed · **STAY** sizes and shares only
- `:389` · Esc, Enter, not space or comma · **STAY** keys
- `:239-241` · a missing brace makes a field that is gone crash · **STAY** a bug, not a rule; worth fixing

## PackState.java

- `:48` · a name already taken gets a number · **STAY** names must differ

## CityFile.java

nothing (reads the city file)

## Night.java

nothing of its own (switches the mod's night on)

## Ground.java

nothing (the editor's own ground block)

## mixin/ClientLevelMixin.java

nothing

## Resources: codecity-editor.mixins.json, fabric.mod.json, blockstates/ground.json, models/block/ground.json

- `models/block/ground.json` · look of the workshop floor · **STAY** editor only; the others: nothing

---

# 2. Shared tools (studio/tools)

## write.py (writes every style's pack; the biggest source of hidden rules)

- `:11` · 8 kinds of light block · what counts as "glowing" · **STAY** facts about the game, but a style using another light (candle, beacon, glow lichen, glow berries) is silently not treated as one (sea_lantern is caught by "lantern")
- `:13` · cyan glass · glass drawn in cyan takes the file's color · **STAY** drawing convention
- `:14` · pearlescent_froglight, black_concrete · white light behind every window, solid black inside every building · **PACK** same in every style; your rule, but a style can't change the light block
- `:16` · list of part-blocks · what you can see past · **STAY** facts about the game; a second, different list is in backs.py:8
- `:19` · patch 3; 50: 20/40/40 light gray, gray, black; 100: all black · how window light dies, in every style · **PACK** forced: `:339` puts this over a style's own row
- `:21` · patch 3, sure by 15, 40% by 50, all by 100 · when cobwebs come · **SETTING** forced; "sure from 15" is a hidden threshold like the old 10%
- `:22` · azalea 45% at 50; 80 azalea / 20 spruce at 100 · bushes creeping over buildings · **PACK** every style gets the same bush
- `:24` · lantern ageing from streets.py · lamps without a label · **PACK** forced
- `:25` · nothing at 50; 70/15/15 at 100 · tips of the bushes · **PACK** forced; so bush tips do not show by 50
- `:27-28` · ochre: orange, yellow; verdant: lime, green, cyan; pearlescent: the rest · which light shines behind which window · **PACK** default, a style can override with `lights`
- `:29` · what is shown on sides · **STAY** drawing help
- `:30`, `:12` · directions · **STAY** facts
- `:32-34` · how stairs and slabs cover a side · **STAY** facts
- `:36-81` · all unlabelled glass is the file's window; the inside is filled black · **STAY** your rule; a style opts out by labelling the glass
- `:82` · 5 per 100 · cobwebs at the end · **SETTING** same everywhere
- `:84-85` · steady dice from the spot · **STAY** keeps drawings the same each run
- `:86-91` · fences, rods, pots, lanterns, candles · a half slab under one becomes a whole block · **STAY** stops floating
- `:93` · .22 from roofs, .32 from the ground · how much edge gets bushes · **SETTING** same everywhere
- `:96`, `:154` · azalea_leaves · the block every bush is drawn with · **PACK** no style can pick its own plant
- `:99`, `:130` · 2 either side; 3 wide and 2 up · room kept free around doors, two different rules · **STAY** doors stay usable, but should be one rule
- `:100` · never beside a window · bushes · **STAY** windows stay readable
- `:107` · first third "bush", the rest "tips" · **PACK** decides what comes late
- `:110` · 4 × 4 · size of a clump · **SETTING** look
- `:111` · 1 to about 7 high · how far a bush climbs · **SETTING** look
- `:114-115` · at least 3 above the street; 2 to about 9 long · how far bushes hang from roofs · **SETTING** look
- `:119` · .5 · half of the blocks next to a bush go mossy · **SETTING** look
- `:120-121` · which labels can go mossy · **PACK** by a fixed table of materials, see :228
- `:123` · .42 and 12 · 42% of every wall is overgrown in the end, counted per 12 rows · **SETTING** the most visible old-age number of all
- `:124` · 3 to 11 · how far one growth spreads · **SETTING** look
- `:150` · .55 · leaves only on the inner 55% of a growth · **SETTING** look
- `:154` · .25 · inner quarter comes early, rest late · **SETTING** look
- `:160` · 1.3 / .9 / .7 / 3 / 1.2 · moss climbs, drips and spreads sideways at these costs · **STAY** shape of growth; a mix knob would be enough
- `:161` · .6 · raggedness · **STAY** shape of growth
- `:163` · within 1 of the street · counts as damp ground · **STAY** shape of growth
- `:181` · not in front of doors, not outside the plot · cobwebs · **STAY** doors stay free
- `:185` · .7, bunches of 4, corners 3× and ledges 2× likelier · where cobwebs go · **STAY** spread; the amount is :82
- `:187-194` · one cobweb 2 to 8 above the street on the front, always · **SETTING** every building at 15 gets it for sure
- `:204-205` · any unlabelled block with "lantern" in its name (sea_lantern too) becomes "old lamp" · **PACK** forced
- `:228-232` · stone brick to mossy stone brick; cobble, andesite, tuff, smooth stone to mossy cobblestone; quartz, brick, wood, concrete... to plain moss · **PACK** a fixed table by block name: a material not in it never gets moss
- `:236` · 35% at 50, 75% at 100 · how green moss spots are · **SETTING** same everywhere
- `:239-243` · "mossy ..." rows are made by themselves · **STAY** method; a style can't say no
- `:244` · .45 / .7 / 1 · share of what a style asks for that really grows on its streets when new, half and old · **SETTING** quietly changes every style's own numbers
- `:245` · leaves, moss, petals... · what counts as growth · **PACK** by block name
- `:246`, `:261`, `:295` · road, edge, path, lane, tiles, floor... · which labels are paving, by matching their English name · **PACK** three slightly different word lists; a style's label "pavement" gets no wear. Should be a mark on the row
- `:261-268` · a new street never has mud, gravel, moss or leaves · **STAY** your "new looks new" rule; forced
- `:271` · 50: 70/18/12; 100: 40/16/19/25 · what an overgrown wall is made of: mossy stone bricks, cobblestone, moss · **PACK** medieval stone on a neon tower or a white modern one
- `:272` · 45 at 50, 10 at 100 · how much of any material still looks new · **SETTING** overrides every style's own shares
- `:273` · 2 · doubles the chance that what can fall has fallen by 100 · **SETTING** quietly changes the styles' own numbers (35% becomes 58%)
- `:274-290`, `:344` · rewrites wear rows of every style · **PACK** the style can't opt out; `:278` skips rows that start empty or glow
- `:296` · 6 and 4 at 50; 24 and 18 at 100 · bare earth and holes in roads · **SETTING** same everywhere
- `:306` · coarse_dirt · what bare earth is · **PACK** same in every style (only the hole block, HOLES, is the style's)
- `:311` · 4 at 50, 15 at 100 · stones missing from gates · **SETTING**
- `:312` · 15 at 50, 45 at 100 · curb missing · **SETTING**
- `:315` · patch at most 2 · gates and curbs · **PACK** overrides the style
- `:319` · gate, carved stone, bracket (not glass, lamp, iron...) · which gate parts break, by English name · **PACK** should be a mark on the row
- `:321-326` · a paving label with one block and no rows gets wear anyway · **STAY** fills a gap
- `:328` · rows ending in moss or leaves, mossy wall and DIMS are left alone · **STAY** they are growth themselves
- `:331` · the label "curb" · **PACK** by name
- `:333-345` · stops if anything still shines at 100 · **UNSURE** makes "everything dark at 100" a law for every style
- `:337` · name made from the file name · **STAY** default, MORE can override
- `:355` · often 1 when not said · **STAY** default
- `:199-213` · stops for blocks outside the plot · **STAY** check

## backs.py (turns detailed fronts into plainer sides and backs)

- `:8` · own list of part-blocks · **STAY** facts; differs from write.py:16 (campfire, candle, torch, grate), should be one list
- `:10` · "wall color" fills gaps · **STAY** default, `fill` overrides (`:166`)
- `:11` · 4 · widest glass that counts as one window on a plain side · **PACK** same for every style
- `:12` · 4 · how far round the corner the front's look goes on · **PACK** same for every style
- `:53-54` · middle 1 or 2 wide, middle 2 high · size of a back window · **PACK** same for every style with `small`
- `:118` · more than two thirds · a row that is mostly one thing counts as a line · **STAY** detection
- `:133` · north is the back · **STAY** drawings face south
- `:141-143` · 3 either side · trim near a top window stays · **PACK** look
- `:130-132` · `front`/`above` rule · **STAY** comes from the style; only neon uses it

## common.py

- `:16-23` · "medieval" and its nine letters · one style has its own list of scripts in the shared runner · **PACK** exactly the "one style special-cased in shared code" you asked not to have; the list should be in the style's folder
- `:30` · pack.py · every other style · **STAY** default
- `:36` · openjdk@25 · **STAY** build tool
- `:44` · last 800/1500 letters of an error · **STAY** tool output
- `:67` · block list from the game's jar · **STAY** facts

## roads.py (road pictures for review)

- `:11` · seven piece names · **STAY** review tool
- `:12` · 0, 50, 100 · **STAY** same three ages as packs
- `:13-17`, `:98` · picture sizes and colors · **STAY** review tool
- `:20-46` · copies the game's own dice in Python · **UNSURE** will be wrong the day the game's changes; a review picture that lies
- `:64` · what lies on top · **STAY** review tool

## flat.py (flat picture of a front)

- `:12-15` · sizes, colors, shapes · **STAY** review tool
- `:100`, `:116-118`, `:173`, `:183`, `:187` · leaf green, missing = red, shading · **STAY** review tool
- `:149` · cobweb, light, moss carpet hidden · **UNSURE** review pictures leave out cobwebs and moss
- `:163-165` · shows the most common new block, wall as cyan · **STAY** review tool

## corner.py

- `:8`, `:18-20`, `:37` · 4, .62, .8, .6 · drawing and shading · **STAY** review tool
- `:9` · third list of glowing blocks · **STAY** review tool; differs from write.py:11

## lobby.py (the observatory you arrive in, its garden, rocks and the way back; all drawn in code)

No setting and no editor control exists for any of this. One place, not a building pack.

- `:16` · seed and name · **STAY** keeps it the same
- `:19-35` · room 10 half-wide, walls 12/5/9, door 2, dome, star 6, seat 5, garden 26, rocks 62, whole area 80 × 34 × 80 · **UNSURE** a drawing, but the only one not in a pack
- `:30-35` · cushion .25, atlas 2, stage 5, cases 4, nook 6 · **UNSURE** same
- `:76-91` · two black cats, purple collars · always the same cats · **UNSURE** you may want to choose
- `:98-100` · wall, floor and trim blocks · **PACK** should be a pack or palette
- `:102-106` · 9 woods, each with a cushion color · benches, used in the cities too · **PACK** city benches are the same in every era
- `:114-119` · floor pattern · **PACK** as above
- `:122-129` · pink and other petals in concrete powder, copied from the medieval city's arrival place · **PACK** one style's ground copied into shared code
- `:137-186` · how worn each part is · **PACK** own wear numbers beside the wear settings
- `:189-197` · .5 · half the shelves are full · **STAY** decoration
- `:200-217` · things on show · **STAY** decoration
- `:232-266` · tower · **STAY** drawing
- `:269-278` · hanging vines · **STAY** drawing
- `:281-297` · light 12 · **UNSURE** brightness of the room
- `:300-306` · copper telescope parts · **STAY** drawing
- `:316-359` · dome and its stars · **STAY** drawing
- `:372-390` · entrance · **STAY** drawing
- `:393-418` · atlas stand · **STAY** drawing
- `:421-448` · light 15 on the stage, enchanting table · **STAY** drawing
- `:459-462` · three cobwebs · **STAY** drawing; not tied to any age
- `:465-486` · seats · **STAY** drawing
- `:494-520` · nook · **STAY** drawing
- `:523-537` · light 13 and 15, 24 candles · **UNSURE** brightness
- `:549-566` · light 11 · **UNSURE** brightness
- `:590`, `:595-599` · .45 of the spots planted · **STAY** decoration
- `:602-650` · path and flower beds · **STAY** drawing
- `:653-663` · bench shape · **PACK** same bench in every era's city
- `:675-678` · garden lamps · **STAY** drawing
- `:681-708` · rocks under the garden · **UNSURE** the cities' islands follow the UNDERSIDE settings, these do not
- `:711-735` · seed 8, 5 small islands · **UNSURE** same
- `:738-805` · the gate back from a city · **PACK** one look for every era, where cities' other gates follow the era

## sparkles.py

- `:14-51` · four shapes · the sparkle icons round an allay · **UNSURE** you see them in the game; not in a pack
- `:52-53` · 8 pixels, 110 of 255 see-through · **UNSURE** same

## markers.py

- `:6-76` · pixel drawings of the map cursor and the signs on the locator bar · **UNSURE** you see them in the game; fixed drawings

## symbols.py

- `:18-21` · 12 landmark names · hand-kept list of which landmarks get a sign · **SETTING** a new landmark is forgotten; should be read from the LANDMARKS settings
- `:22`, `:24`, `:79` · 24, 2, half covered · drawing size · **STAY** picture size

## gates.py

- `:9` · 24 · rows shown · **STAY** review tool
- `:14` · lane, street, main street, high street, avenue · every style must have exactly these five · **PACK** a style can't have three or seven street kinds

## games.py

- `:7` · three test games · **STAY** tool
- `:53` · 600 apart · **STAY** tool
- `:68` · time 3500 · all day photos at the same hour · **STAY** tool

## look.py

- `:19` · distance 30, up 8, aim 6 · **STAY** camera
- `:29` · 18000 night, 3500 day; zoom 31-90 · **STAY** camera
- `:38` · 2700 tries · waiting time · **STAY** tool

## grow.py

- `:15` · lowest priority · **STAY** keeps your computer quick

## plain.py

- `:8` · doors, buttons, lamps, flowers... · fourth list of small blocks · **STAY** review tool

## sheet.py

- `:11` · 660 wide · **STAY** tool

## pack.py, loose.py, standing.py, street.py, views.py, nbt.py

nothing that changes the look (packing, checks for floating blocks, photos, file format) · **STAY** tools

---

# 3. Shared style code (studio/styles/shared)

## kit.py

- `:3` · order of late details · **STAY** drawing order

## packing.py

- `:6` · 11 colors · **STAY** the file colors you chose; repeated in core and the editor
- `:9-15` · red and others to terracotta; cyan to prismarine, light blue to packed ice, blue to lapis, purple to amethyst, magenta to purpur · what each file color's wall wears into · **PACK** identical in all five styles
- `:34-35` · 68/32 at 50; 22/38/40 at 100 · usual stone wear · **STAY** a helper styles choose to call, then write.py:274 changes it
- `:40-46` · 70/30 at 50; 28/66 and 6 gone at 100 · wall wear; write.py:272-273 then turns it into 45 new at 50 and 10 new, 12 gone at 100 · **PACK** all styles, no override
- `:47` · 14% gone at 100, nothing said at 50 · broken windows · **PACK** all styles; written by hand nowhere else
- `:54` · 3, 1 · patch size and how often, for every palette · **PACK** default is silent
- `:59` · 75-100, 10-90, 0-25 · early, middle and late parts of an era · **UNSURE** shared by all, a style can give its own (neon does)
- `:94-99` · repeats and frequency · **STAY** helper

## streets.py

- `:7` · grass_block · **STAY** the plains' ground
- `:15-21` · often 1, one row below · **STAY** defaults
- `:48-59` · 6 of 11 spots leaves, 5 moss; edge 1 wide · where growth lies on a street · **PACK** pattern and the blocks leaf_litter and moss_carpet are the same in every style
- `:70` · plants are marked · **STAY** helper
- `:96` · curb 1 wide · **PACK** same everywhere
- `:161-180` · how a street gets longer and wider · **STAY** must fit any length
- `:193` · lanterns, chains, leaves... · what may hang loose · **STAY** check
- `:201` · 16 · rows between lamps · **SETTING** every style; no setting for lamp spacing (LAMP_ROOM only clears them)
- `:207-208` · 2 + 16 + entrance · **STAY** follows :201
- `:223-230` · 9 × 9 · crossing size · **PACK** same everywhere
- `:233-234` · 25 × 28, gate at row 0, middle at row 12 · arrival place as drawn · **SETTING** hand copy of PLAZA WIDTH and DEPTH
- `:256` · rows 4, 20 and 4, 22 repeat · **STAY** follows the drawing
- `:260`, `:274` · brightness 15, every 3rd spot · hidden light on the arrival place · **SETTING**
- `:279` · pink, orange, yellow, lime, cyan, light blue, blue, magenta · colors under the gem · **SETTING** should follow the GEM colors, which can be changed
- `:283` · sea_lantern · light inside the gem · **PACK** same everywhere
- `:294` · glass clouds 15% at 50, 40% at 100 · **PACK** all styles
- `:295` · floor fades 20% at 50, 65% at 100 · **PACK** all styles
- `:296` · light 15, 11, 4 · only light in the city that is not out at 100 · **UNSURE** the gem never goes dark, while write.py:335 makes a special exception for it
- `:304-349`, `:344`, `:352-367` · gate layout and name plate · **PACK** shared helper all five use
- `:370-381` · 5 × 3 · doorway size · **PACK** same everywhere
- `:384-390` · 9 × 9 · plot piece · **STAY** it is repeated to fit
- `:393-422` · 13 × 13 · empty plot · **STAY** it is repeated to fit
- `:425-427` · 50: 30% lit, 45% soul, 25% gone; 100: all gone · lanterns · **PACK** one table for every style
- `:430-433` · 50: 25 new, 30, 20, 25 dark; 100: dark copper bulb · other lamps · **PACK** every lamp becomes a copper bulb, also in medieval and neon
- `:436-439` · 50: 30/35/35 dark · billboard frame · **PACK** same
- `:442` · often 1 · **STAY** default
- `:452-466`, `:469` · dead ends and things · **STAY** helper
- `:483-509` · road moss 20 at 50, 50 at 100; edge 35/70; leaves 16/45/75 and 40/75/92; plot ground 25/60 covered (`:503-507`, not scaled by the style) · street overgrowth · **SETTING** each style only scales it (1, .8, .7, .6); note leaves are already 16% and 40% on a NEW street, which write.py:244 then cuts to .45 of that
- `:512-523` · moss blocks 10% at 50, 30% at 100, patch 3 · in every road · **SETTING** as above
- `:526-539` · which labels it covers · **STAY** helper

---

# 4. Test games (studio/grow, studio/night, studio/photo)

## grow/GrowPlots.java

- `:46` · 4096, 64, 4096 · where plots are grown · **STAY** test
- `:57` · 0, 50, 100 · ages checked · **STAY** same as packs, but the blends in between are never looked at
- `:68` · 7 · dice number when none is given · **STAY** test
- `:106` · file number modulo 101 · place in the era · **STAY** test
- `:116`, `:152` · "yellow" · only yellow files are checked · **UNSURE** a fault in another color's wall or window would be missed
- `:128-131` · sizes going up 2% at a time, images too · **STAY** test
- `:140` · plain file, no author · **STAY** test

## grow/Check.java

- `:46`, `:100` · doors are looked at twice, known harmless spots left out · **STAY** check

## grow/build.gradle, grow/fabric.mod.json

nothing

## photo/Photo.java

- `:10`, `:19`, `:20`, `:26`, `:37` · ground height, waits of 24 and 140 ticks, 1100 × 895, view 16 · **STAY** camera
- `:29` · time 3000, no weather or mobs · **STAY** photos; always the same hour, not the city's own day
- `:39` · fences, walls, panes, bars, stairs are placed twice · **STAY** so they join; the editor's list (Workshop.java:309) leaves out panes and bars

## photo/photo.gradle, photo/fabric.mod.json

nothing

## night/data/minecraft/dimension_type/overworld.json

- whole file · ambient .5 #b0aca8, fog #0f0821, sky #010005, sky light #7a7aff × .24, stars .5 · the night that reviews are judged in · **SETTING** a hand copy of the city's NIGHT settings; changing those does not change review photos

## night/shaders/core/sky.fsh

- `:13` · sky color 1, 0, 5 · **SETTING** copy of the city's sky setting
- `:14` · 0.044 · northern lights · **SETTING** same
- `:15` · 0.0075 · number of stars · **SETTING** same
- `:17-20` · .15, 1.2, .5, 1 · star size, brightness, twinkle speed and depth · **SETTING** same
- `:22` · 20 minutes · time starts over · **STAY** the game's clock
- `:67-95` · northern lights' colors and shape · **SETTING** same copy
- `:97`, `:112` · 160, .08 to .6 · star grid and brightness spread · **STAY** if it copies the web app exactly

## night/shaders/core/sky.vsh, stars.vsh, night/build.gradle, night/fabric.mod.json

nothing (the game's own stars are switched off)

---

# 5. Style scripts (studio/styles)

What a building looks like is pack content: **STAY** and summed up per file. Rules for wear, moss, windows, lights and size limits are each listed.

## Rules repeated or contradicting between styles

- medieval/street.py:633-634, victorian/street.py:578-579, deco/street.py:508-509, tech/street.py:414-415, neon/street.py:353-354 · 50/50 amethyst and tuff at 100; buds from 50 · gate crystals' wear, same text five times · **PACK** one shared row
- medieval/street.py:610, victorian/street.py:550, deco/street.py:475, tech/street.py:398, neon/street.py:327 · 65/35 at 50; 20/30/50 at 100 · empty plot's ground, same text five times · **PACK** one shared row
- medieval/street.py:188,227,276,315,357; victorian/street.py:117,140,189,226,271; deco/street.py:45,74,127,175,216; tech/street.py:45,59,79,105,156; neon/street.py:52,65,82,96,133 · rows 5 and 13 · street lamps stand there in all 25 streets · **SETTING** lamp spacing typed 25 times and tied to LAMPS = 16
- medieval/boards.py:40, victorian/boards.py:27 · 20% and 12% gone at 100; the others lose nothing · billboard frames · **PACK** differs without a reason
- medieval/medieval.py:42, victorian/victorian.py:50, deco/deco.py:39, tech/tech.py:37-38, neon/neon.py:46 · bars missing at 50 / 100: medieval 0/25, victorian and deco 18/25, tech 20/25 and grille 15/30, neon 15/25-28 · **PACK** medieval loses none by 50, the rest do
- medieval/medieval.py:27, victorian/victorian.py:82, victorian/victorian.py:127, deco/deco.py:46, deco/deco.py:49, deco/deco.py:63, tech/tech.py:33, neon/neon.py:35 · roof or panel holes at 100: medieval 35%, all others 5 to 8%; then write.py:273 nearly doubles them · **PACK** medieval ruins are far more broken than any other
- deco/street.py:513 (.8), tech/street.py:425 (.7), neon/street.py:356 (.6), medieval and victorian 1 · share of street overgrowth · **PACK** fine as a style choice, but no editor control and multiplied again by write.py:244
- tech/street.py:404 (.8), neon/street.py:336 (.6), others 1 · moss in the road · **PACK** deco uses .8 for leaves but 1 for moss
- medieval/street.py:637, victorian/street.py:580, neon/street.py:355 · glowing vines: patch 3, 2, 1; 60%, 65%, 100% lit when new; 35%, 30%, 40% at 50 · **PACK** the same plant ages in three ways
- shared/streets.py:427-439, neon/neon.py:30-33, tech/tech.py:40, tech/tech.py:58, medieval/street.py:631, tech/boards.py:18, neon/boards.py:23 · lit at 50: lanterns 30% + 45% blue, bulbs 75% some light, billboard lamps 65%, neon 48-50%, tech garden 60%, gate windows 50%, screens 55% · **PACK** seven speeds of going dark, no common setting
- deco/dkit.py:7-8, tech/tkit.py:7-8 · both read victorian/vkit.py · **PACK** one style's file used as the shared kit; changing victorian changes deco and modern
- medieval/street.py:111, :638, :650 · only medieval gates get climbing leaves, lichen and mushrooms · **PACK** others can't age that way
- tech/street.py:417 · 55% at 50, 90% at 100 · only tech has green end walls · **STAY** style's choice
- medieval/arch2.py:51-68 with write.py:95-115 · medieval buildings get weeds and bushes twice: once by hand, once by the shared tool · **PACK** contradicts "one rule"
- victorian/vkit.py:57-61, deco/dkit.py:96-98 and every other kit · 4 blocks · height of a floor in all five styles · **UNSURE** each drawing repeats in fours, never stated as one number
- all five street.py · 5, 7, 9, 11, 15 · the widths of the five streets and gates · **PACK** fixed sizes; a width between uses the nearest drawing stretched

## medieval/pack.py

- `:5` · list of houses too small for some rules · **PACK** hand-kept special list
- `:8` · 4 · lowest rows count as damp · **PACK** own damp rule beside write.py:163
- `:13` · wall block found by counting · **STAY** helper
- `:20-21` · which parts come extra and which fall · **PACK** list by label name
- `:22-62`, `:43` · nothing may be left hanging when a roof goes; parts over 12 blocks are held · **UNSURE** only medieval is protected like this
- `:56` · hay goes with its floor · **STAY** drawing
- `:58` · the second of two doors falls · **STAY** drawing
- `:69-73` · labels changed for small houses · **STAY** drawing
- `:78-86` · weeds, fallen stones and moss on the outside, no boarded windows · **PACK** see arch2.py
- `:88` · backs filled · **STAY** drawing

## medieval/medieval.py

- `:5-8` · most floors: hut 3, townhouse 6, hall 5, tall tower 14, manor 7, bothy 3, loft 3, inn 12; cottage, tower, great tower, slim house, turret house no limit · **STAY** pack, editable in the editor; all equally common (no frequencies, unlike victorian, deco and neon)
- `:11` · cobblestone_slab · rubble in road holes · **PACK** not in the editor
- `:14-20` · era 1, "beside" 4, light #ffab52, air, music, sounds · **STAY** in the editor
- `:22`, `:92` · patch 4; Timber 2 · **STAY** in the editor; 3 elsewhere
- `:27` · 35% of the roof gone at 100 · **PACK** see above
- `:29` · loose trim all gone at 100 · **STAY** pack
- `:38-41` · plants 28% gone at 50, 65% at 100 · **STAY** pack; same as victorian
- `:42` · bars 25% gone at 100 · **PACK** see above
- `:44-45` · shutters 35% gone at 100; loose ones all gone by 50 · **STAY** pack
- `:46` · chimney fire out by 50 · **STAY** pack; same in victorian, smoke in neon
- `:48` · hay 40% gone at 50, all at 100 · **STAY** pack
- `:49` · pond turns to mud · **STAY** pack
- `:59` · second door gone at 100 · **STAY** pack
- `:93` · 10-100 · part of the era · **STAY** in the editor
- `:99-112` · order of blocks is sorted so a spot never gets newer again · **PACK** every style needs this, only medieval has it
- `:117-120` · what comes off the plain back and sides · **PACK** not in the editor

## medieval/arch.py

- `:37-41` · .5, .3 · mix of stones in rubble walls · **STAY** drawing

## medieval/arch2.py

- `:10-31` · light by every window · **STAY** drawing; small.py:5 switches it off for small houses only
- `:45` · every third rafter stays · **PACK** own ruin rule
- `:51-68` · weeds on 40%, stones on 15%, none within 3 of a door, up to 6 high · **PACK** own ruin rule, duplicates write.py
- `:75-76` · wet valleys go mossy first · **STAY** drawing
- `:97-100` · .32 andesite · **STAY** drawing
- `:101-111` · smoke from chimneys · **STAY** drawing

## medieval/skin.py

- `:3-10` · skin per letter, some letters no longer exist · **STAY** left-over, review pictures only
- `:35` · bars only below row 4 · **STAY** review pictures
- `:49`, `:57-95` · .5 .6 .3 .35 .34 .07 .4 · its own version of how things age · **PACK** second wear rule; review pictures differ from the real pack

## medieval/grow.py

- `:44` · a post where a wall is wider than 7 · **STAY** drawing

## medieval/small.py

- `:5` · window light off for small houses · **STAY** drawing
- `:20` · chimney without a collar at the plot's edge · **STAY** drawing

## medieval/roofs3.py

Roof shapes; valleys marked wet so they moss first. **STAY** drawing

## medieval/g.py, h.py, k.py, l.py, o.py, s.py, t.py, w.py

Cottage, townhouse, hall, manor, hut, tall house (upper part 12 high), tower, great tower. Fixed in the drawing: size, repeats, hand-placed spots for moss, leaves, lost shutters (`old`), cobwebs (`webs`) and wet roof. **PACK** the hand-placed cobweb and moss spots add to write.py's automatic ones (:82, :123), so these get more than other styles

## medieval/gable.py, inn.py, loft.py, turret.py, bothy.py

Slim house, inn, loft, turret house, bothy. Sizes, repeats and a few `old` spots. **STAY** drawing

## medieval/u.py, v.py

Three lines each: sizes of the tall tower and its sibling. **STAY** drawing

## medieval/street.py

- `:94-99` · plants by the way · **STAY** drawing
- `:207-208` · which rows repeat, where lamps stand · **SETTING** see lamp rows above
- `:607-609` · potted poppy to fern to dead bush · **STAY** pack
- `:611-615` · site stones, steps, posts, goods: 40% at 50, 60-80% at 100 · **STAY** pack
- `:616-617` · lanterns · **PACK** shared table
- `:622` · curb 20% gone at 100 · **PACK** write.py:312 then takes 45%
- `:631` · gate windows 50% dark at 50 · **PACK** see lights
- `:639` · mushrooms on 65%, never change · **PACK** the only thing that does not age
- `:643-645` · flowers to ferns · **STAY** pack
- `:647-649` · wild crystals on 40%, shrink with age · **STAY** pack
- `:651-654` · climbing leaves, patch 5, on 33%, 36%, 41% · **STAY** pack
- `:657`, `:659-660` · flowers; barrels 25% gone, hay 20% gone at 100 · **STAY** pack; not the same as hay on houses (all gone)
- `:663-667` · Early and Late looks · **STAY** pack

## medieval/boards.py

- `:36-42` · shelf 20% gone at 100, rest turns darker · **PACK** see frames above

## victorian/pack.py

Calls the shared kit. nothing

## victorian/victorian.py

- `:17` · era settings, "beside" 5 · **STAY** in the editor
- `:47-52` · bricks, chimney pots 70% gone at 100, fire out by 50, rails 18/25% gone, porch, path · **STAY** pack
- `:64-65` · planting 28% gone, then 65% · **STAY** pack
- `:77-86` · slate, copper (6% gone), rods, brick · **STAY** pack
- `:98`, `:105-107`, `:118`, `:127-128` · wear of palettes' own parts · **STAY** pack
- `:131` · most floors: terrace 8, porch house 6, bay house 6 and 1, kiosk 2, shops 3, glasshouses 2, cottages 5 and 1, works 12; corner block, flats, bay tower, galleries no limit · **STAY** in the editor
- `:134` · big ones 6, kiosk 1, others 2 · how common · **STAY** in the editor; deco and neon use 3, medieval and tech none
- `:138` · mud_brick_slab · **PACK** not in the editor
- `:145` · plain back rules · **PACK** not in the editor

## victorian/vkit.py

- `:57-61` · every 4th row stained with a sea lantern behind · window look · **STAY** drawing, but shared by deco and tech
- `:187` · a room of crystals behind glass · **STAY** drawing

## victorian/flats.py

- `:17-20` · changes every 12 floors · **STAY** drawing

## victorian/shapes.py, tiny.py, middle.py, house.py, slim.py, terrace.py, block.py, villa.py

Sizes, repeats and details of each building. No wear, moss or light rule of their own. **STAY** drawing

## victorian/street.py

- `:547-577` · wear of road, curb, posts, pots, lamps · **STAY** pack; lamps use the shared table
- `:580` · tame vines · **PACK** see vines
- `:584-587` · flower bed 25% bare at 50, 20% at 100 · **UNSURE** gets fuller with age
- `:590-598` · gate glass clouds 25% at 50, never breaks · **STAY** pack

## victorian/boards.py

- `:27` · frame 12% gone at 100 · **PACK** see frames above

## deco/pack.py

Calls the shared kit. nothing

## deco/deco.py

- `:18` · era settings, "beside" 3 · **STAY** in the editor
- `:35-49`, `:63-64`, `:70` · steel, rails, hedge 25/65% gone, green copper 8% gone, bronze 8% gone · **STAY** pack
- `:75` · most floors: corner house 1 and 4, stepped house 7, court 12; office and tower no limit · **STAY** in the editor
- `:78-79` · 3 · the six big ones are three times as common · **STAY** in the editor
- `:82` · sandstone_slab · **PACK** not in the editor
- `:89-92` · plain back rules · **PACK** not in the editor

## deco/dkit.py

- `:7-8` · reads victorian's kit · **PACK** see above
- `:64` · a lamp every 4 by 5 · ceiling lights · **STAY** drawing
- `:96-98` · window look · **STAY** drawing
- `:158` · lamps left without a holder are removed · **STAY** drawing

## deco/small.py

- `:233-240` · most floors: pavilion 1, sun shop 3, zigzag house 6, terrace house 8; bow house, balcony house and others no limit · **STAY** in the editor

## deco/shapes.py, court.py, stepped.py, tower.py, corner.py, slab.py

Sizes, repeats and details. No wear or light rule of their own. **STAY** drawing

## deco/rough.py

Plain outlines for comparing shapes, not part of the pack. **STAY** tool

## deco/street.py

- `:474-501` · wear of site, road, curb, door and gate parts · **STAY** pack
- `:486`, `:489`, `:507` · bulbs for street and doors, lanterns for gates · **PACK** two speeds of going dark in one street
- `:510` · jars 50% gone at 100 · **STAY** pack
- `:511` · "brass" row that no piece seems to use · **UNSURE** left-over
- `:513` · .8 · **PACK** see above
- `:517-523` · Early and Late · **STAY** pack

## deco/boards.py

Frame and picture wear; lamps from the shared table. **STAY** pack

## tech/pack.py

Calls the shared kit. nothing

## tech/tech.py

- `:16` · "Modern", "beside" 5 · **STAY** in the editor
- `:31-41` · panel 8% gone, slats, rail 20/25%, grille 15/30% gone; garden light 60% lit at 50 · **PACK** lights, see above; rest STAY
- `:49`, `:58`, `:64-65` · wear of palettes' own parts; Late light 50% at 50 · **STAY** pack
- `:69` · most floors: glass house 1 and 5, vaults 1 and 4, mast hall 6, served 16, drums 24, capsule 1, workshop 3, gallery 12; crossed, lift house, stair house, rounded no limit · **STAY** in the editor; no frequencies
- `:74` · andesite_slab · **PACK** not in the editor
- `:81-84` · plain back rules · **PACK** not in the editor

## tech/tkit.py

- `:7-8` · reads victorian's kit · **PACK** see above
- `:41-45` · a ceiling light every 3 · **STAY** drawing

## tech/little.py, tall.py, small.py, middle.py, shapes.py

Capsule, workshop, lift house, stair house; served, drums, crossed; glass house, vaults, mast hall; and the rest. Posts every 6 or 12, floors of 4, lamps behind glass every 4th row (`tall.py:28-30`). No wear or moss rule of their own. **STAY** drawing

## tech/rough.py

Plain outlines for comparing shapes, not part of the pack. **STAY** tool

## tech/street.py

- `:35-36` · a seam every 8 · **STAY** drawing
- `:398-421` · wear of site, road, curb, doors · **STAY** pack; `:404` moss .8
- `:402` · site rope is an end rod, half dark at 50 · **STAY** pack
- `:407-419`, `:431-436` · bulbs in the era's color · **PACK** shared table
- `:417` · green walls · **STAY** pack
- "gate glass" row seems unused · **UNSURE** left-over

## tech/boards.py

- `:18` · picture 55% lit at 50 · **PACK** see lights

## neon/pack.py

Calls the kit for every building. nothing

## neon/neon.py

- `:4-9` · "Aetherpunk", night, "beside" 4 · **STAY** in the editor
- `:29-51` · shade 25/65% gone, crate 35% gone, smoke out by 50, plants dead by 50 · **STAY** pack
- `:30-33` · white light 50% at 50, warm, green and pink 48% · **PACK** own dimming speed
- `:58-64` · most floors: glow garden 2, crystal works 8, tall works 14, stacks 9, even stacks 8, sky bridges 14, vine wall 20, pod 3, glass slope 3, hanging garden 12, fin hall 4; towers, slim towers, round top, blade no limit · **STAY** in the editor
- `:60` · 3 · the big ones are three times as common · **STAY** in the editor
- `:65`, `:72` · patch 3; part 0-90 · **STAY** in the editor
- `:78` · cobbled_deepslate_slab · **PACK** not in the editor
- `:83-87` · plain back rules, and the only style with a rule for its front above row 6 · **PACK** not in the editor

## neon/nkit.py

- `:122-138` · hidden light of brightness 15 on every third block next to anything lit · **PACK** only neon has it, so neon buildings light the street and others do not; invisible blocks you can't see in the editor

## neon/p4.py

- `:12-13` · lights every 5 · **STAY** drawing
- `:15-22` · one room in 7 is dark · **PACK** the only style where a new building has dark windows

## neon/b5.py, br4.py, c4.py, m4.py, s4.py, t4.py, small.py, shapes.py

Sizes, repeats and details. No wear or moss rule of their own. Some labels say "copper" and are drawn in smooth stone or gray concrete. **STAY** drawing

## neon/street.py

- `:41` · kerb light every 8 · **STAY** drawing
- `:325-355` · wear of site, road, holograms, lamps, vines · **STAY** pack; lamps use the shared table
- `:328` · site stones are lights, 45% lit at 50 · **PACK** another dimming speed
- `:356` · .6 · **PACK** see above
- `:358-371` · Early and Late · **STAY** pack
- `:374-375` · gates keep every part: what would fall is turned back to solid, plus 5% · **PACK** neon undoes the style's own holes, then write.py:311 knocks out 15% again

## neon/boards.py

- `:23` · picture 55% lit at 50 · **PACK** see lights

---

# Files fully read

- editor/src/main: all 20 Java files (19 and the mixin) and all 4 JSON files
- studio/tools: all 22 .py files
- studio/styles/shared: kit.py, packing.py, streets.py
- studio/grow: build.gradle, GrowPlots.java, Check.java, fabric.mod.json
- studio/night: build.gradle, overworld.json, sky.fsh, sky.vsh, stars.vsh, fabric.mod.json
- studio/photo: photo.gradle, Photo.java, fabric.mod.json
- studio/styles: medieval 25, victorian 14, deco 13, tech 11, neon 14

# Not fully read, or not certain

- No file in the assigned folders was skipped.
- Outside my part and not audited: studio/judge, studio/symbols, studio/README.md. studio/day and studio/day2 were only looked at.
- Core and mod files were opened only to check a claim (PackDraft.java, the settings list).
- "Seems unused" rows were judged by reading, not by running anything. Style and editor behaviour was read, not tried in the game.
