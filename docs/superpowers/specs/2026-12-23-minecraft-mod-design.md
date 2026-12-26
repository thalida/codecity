# CodeCity for Minecraft: design

**Status:** approved by Thalida on 2026-12-23. The first build plan is `docs/superpowers/plans/2026-12-23-minecraft-mod-1-walkable-city.md`
**Date:** 2026-12-23

Items marked **(call)** are choices Claude made. Everything else came from Thalida or from how CodeCity already works.

## 1. What this is and why

A Minecraft mod that turns any git repo into a city you can walk around in. You build a portal, give it a repo URL, and step through into that repo's CodeCity: the same streets and the same buildings in the same places as the web app, built from Minecraft blocks.

It is for **wandering and exploring, with a basic understanding of the code**. You should come away knowing which folders are big, which files are huge, what is fresh and what is neglected. It is not a code reader.

### Goals

- The city is recognisably _the same city_ as codecity.io shows for that repo.
- CodeCity's existing rules and settings decide how things look. The mod adds Minecraft richness on top; it does not replace those rules.
- It has the feel of a real, polished city: older files in Victorian buildings, newer ones in modern buildings.
- Portals take you from the normal world to a repo and reliably home, and you can hop from repo to repo while you're there.
- Cities refresh when the repo changes, including with several players inside.
- It runs from the Modrinth App on Windows, Mac and Linux, and friends can join without installing it.
- It is safe to add to an existing world and alongside other mods.

### Not in the first version

- Reading or editing file contents in the game.
- The timeline (scrubbing through history).
- Playing videos or sound files. A video shows a poster, as on the web.
- Building inside cities (section 8 explains why).
- Phones and consoles.

### What would make this a failure

- Getting stranded in a city, or losing anything in your normal world.
- A city that looks like a generic Minecraft town instead of CodeCity, or like plain coloured boxes instead of a real city.
- The game freezing while a city loads or refreshes.

## 2. Approaches considered

|                | Approach                                                                      | Trade-off                                                                          |
| -------------- | ----------------------------------------------------------------------------- | ---------------------------------------------------------------------------------- |
| **A (chosen)** | The mod asks a CodeCity server for the repo scan, then does the layout itself | Layout rules exist in TypeScript and Java, so shared tests must keep them matching |
| B              | The CodeCity server also does the layout                                      | One set of rules, but the live service needs new code first                        |
| C              | The mod clones and scans repos itself                                         | Doesn't need codecity.io, but duplicates the scanner too                           |

Thalida chose A. It needs no change to the live site.

## 3. The whole experience

### 3.1 Making a portal

1. Craft a **CodeCity Gem**: one ender pearl surrounded by eight amethyst shards **(call)**.
2. Build an upright rectangular frame of amethyst blocks, **any size a Nether portal can be**. The smallest is 4 wide and 5 tall, with a 2 × 3 opening. The largest is 23 × 23, with a 21 × 21 opening.
3. Right-click the frame with the gem. The gem is used up, the frame wakes with a soft glow, and the input form opens.

**Frame rules, the same as a Nether portal's (Thalida's decision):**

- The opening can be 2 to 21 blocks wide and 3 to 21 tall, in any combination. It must be a rectangle.
- It stands upright, facing north–south or east–west. It can't lie flat.
- Corners are optional.
- The opening must be empty when you light it.
- Portals side by side can share frame blocks. Clicking a shared block acts on the opening nearest the click.
- In Survival you stand in the portal for about 4 seconds before you travel; in Creative it is immediate. The server's own Nether portal delay settings apply here too.

If the frame isn't valid, the gem isn't used up and a message says what is wrong, such as `The opening needs to be at least 2 wide and 3 tall`.

An amethyst frame that was never lit with a gem is only decoration.

### 3.2 Choosing a repo

```
┌──────────── CodeCity portal ────────────┐
│  Where should this portal go?           │
│  [ https://github.com/owner/repo      ] │
│  Branch (blank for the default)         │
│  [                                    ] │
│                                         │
│        [ Open city ]   [ Cancel ]       │
└─────────────────────────────────────────┘
```

- It accepts `https://` git URLs, `owner/repo` as shorthand for GitHub, and `git@host:owner/repo`, which is turned into its `https://` form. Other kinds of address are refused (section 9).
- Branches work as they do on the web **(call)**. Each repo and branch pair is its own city. Different spellings of the same address, such as with or without `.git`, count as the same repo.
- After you submit, text above the portal shows progress: `Cloning… 42%`, `Scanning… 310 files`, `Laying out streets…`
- The portal can't be entered until the city is ready. You can walk away; it keeps working.
- When it is ready the opening fills with shimmering light and the label reads `→ thalida/codecity`.
- If the city already exists in this world, the portal is ready straight away.

**Changing it:** right-click the lit frame again. The form also shows the current repo, when it was last updated, and a **Refresh** button. Only the player who lit the portal, or a server operator, can change where it goes (confirmed by Thalida). Anyone can walk through.

**Closing it:** break any frame block except a corner, or put a block in the opening. The portal closes and drops the gem.

### 3.3 Arriving

You step in, wait the usual moment, and appear on the **plaza**, a forecourt behind the start of the repo's main street. You face the floating CodeCity gem, with the main street and skyline beyond it. Right behind you is **one portal, which takes you home**, with the **guidebook stand** beside it. Nothing else is on the plaza (Thalida's decision).

```
   ┌────────────────────┐
   │                    │
 Home ► you             ◆  ═════ main street ═════►
 books                  │
   └────────────────────┘
```

**Size.** The plaza is one fixed build, the same in every city: an open paved area behind the gem, **48 blocks wide and 56 deep**, with no gardens. Players can't change its size (Thalida's decision). That size was chosen for the view:

- **Width:** the widest main street is 32 blocks, which leaves 8 open on each side so it doesn't feel closed in.
- **Depth:** in the largest cities the gem is 32 blocks across and its top is 48 blocks up. From 56 blocks back you see all of it when you arrive, without looking up.

**The city never overlaps it (Thalida's request).** The space is reserved before anything is placed, so streets and buildings are laid out around it, using the same check that already stops buildings overlapping each other. The plaza is therefore always its full size and never moves.

CodeCity's layout code has an optional **reserved start area** for this: `layoutCity` takes a `startArea` with a width and depth. It is built and tested on this branch (`app/tests/city/layout/startArea.test.ts`). The mod always asks for it. The website doesn't, so cities there don't change. It isn't a setting anyone sees.

An early trial on 72 test cities, before it was built, showed what it does to them:

|                                            | Without it | With it |
| ------------------------------------------ | ---------- | ------- |
| Cities with something in the plaza         | 31         | 0       |
| Buildings overlapping a building or street | 0          | 0       |

33 cities, including both real repos, came out exactly the same. In the other 39 some buildings sit further along the main street, which typically grew by about 4%, and by 35% at most. Those cities differ a little from the web.

CodeCity's gem size, street width and halo width settings still change the space around the gem as they do on the web.

**The Home portal** takes each player to the exact spot where they left the normal world, even when several players step in together. It is always there and can't be changed or closed. Visiting another repo is done from the guidebook or the menu (section 3.5).

### 3.4 Exploring

- **Signs** name every street, building and commit tree, and right-clicking one opens its details. Section 4.8 lists what each says.
- **Jump to a folder.** Large cities are too long to walk, so a street sign's details include buttons for its parent folder and largest subfolders. The guidebook (section 3.7) reaches every folder and file, and `/codecity goto <path>` does the same (confirmed by Thalida).
- **Go inside** any building, including binary files (section 4.10). Empty files are vacant lots you can walk onto.
- Nothing can hurt you in a city: no monsters, hunger, fall damage or fighting between players, unless an operator turns them on (confirmed by Thalida). Falling off the island puts you back on the plaza. If something still kills you, such as a command, you keep your items and return to the plaza with Home intact.

### 3.5 Hopping between repos

You don't need a portal to go from one city to another. The guidebook's contents page and the CodeCity menu both have:

- **Visit another repo:** opens the same form as a portal (section 3.2). Progress shows above your hotbar while you keep exploring. When the city is ready you get a message with a **Go** button, so you are never moved without asking **(call)**.
- **Back to** the city you came from, by name, such as `Back to react`. It works like a browser's back button: each use goes one city further back, and it disappears at the first city.

Both take you to the other city's plaza, and only you, never the players around you.

**How it is remembered:** the world's save keeps an ordered list of the cities each player came through. Visiting another repo adds the city you are leaving, Back takes the last one off, and going home clears the list. It survives logging out and restarting, is separate for every player, and is never sent to CodeCity. A city that has since been deleted is skipped. Home is saved separately (section 3.6).

### 3.6 Getting home

- Home returns you to the exact place and facing from which you last entered CodeCity from any other dimension.
- If that spot is now blocked or dangerous, you land at the nearest safe place. If there is none, you go to your normal respawn point.
- Leaving by any route clears the Back trail, so the next trip starts fresh.
- `/codecity home` always works while you are in a city.
- If you log out in a city you log back in there, with Home still remembered.

### 3.7 The guidebook and map

When you arrive in a city you get two items: a **guidebook** about that repo and a **map** of its city (Thalida's idea). The book is for reading and jumping around; the map is for seeing where things are.

**The guidebook** is a Minecraft book with clickable text:

```
┌──────────────────────┐  ┌──────────────────────┐
│   thalida/codecity   │  │  Landmarks           │
│   branch: main       │  │                      │
│                      │  │  Tallest building    │
│  772 buildings       │  │  › manifest.generat… │
│  202 streets         │  │    1,224 lines       │
│  279 trees           │  │  Oldest building     │
│                      │  │  › LICENSE           │
│  › Find a file       │  │    Apr 18, 2026      │
│  › Folders           │  │  Deepest street      │
│  › Landmarks         │  │  › ReadmeTab         │
│  › How to read this  │  │    8 levels down     │
│  › Update this city  │  │                      │
│  › Visit another repo│  │                      │
│  › Back to react     │  │                      │
│  › Go to the plaza   │  │                      │
│  › Go home           │  │  ‹ Contents          │
└──────────────────────┘  └──────────────────────┘
```

| Chapter                   | What it has                                                                                              | Clicking does                                                                                             |
| ------------------------- | -------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| **Contents**              | The repo, branch, size and last update                                                                   | Opens any chapter; checks for updates (section 5.1); visits another repo; goes back, to the plaza or home |
| **How to read this city** | What height, width, colour, grime, trees and fireflies mean, using the wording of CodeCity's own Legend  | Nothing, it's for reading                                                                                 |
| **Folders**               | The top-level folders, with how many files each holds                                                    | Opens that folder: its subfolders, its files, **Go there** and **Show on map**                            |
| **Landmarks**             | CodeCity's own almanac: tallest and shortest, oldest and newest, widest street, biggest commit and so on | Takes you there                                                                                           |
| **History**               | A timeline of the eras and the quiet gaps between them (section 4.11)                                    | Shows an era's dates, then takes you to its oldest building                                               |
| **People**                | The authors with the most commits, each in their firefly colour                                          | Takes you to their latest commit's tree                                                                   |

- **Find a file** opens a form with a text box. Type part of a name and pick from the matches. This and the folder pages are forms rather than book pages, because a book holds at most 100 pages and a large repo wouldn't fit.
- **Jumping** puts you on the street in front of the building's door, facing it, or beside a tree. The book then offers **Return to where I was (call)**.

**The map** shows the city from above, north up, drawn from the layout. All of it is visible straight away, with no need to explore first.

- Streets are dark, buildings use their file-type colour, trees are green, and the island's edge is visible.
- Markers show you and the way you face, the plaza, other players in the city, and the last thing you chose with **Show on map**, with its name.
- **Right-click switches between two views (call):** the area around you, about 500 blocks across, which follows you as you walk; and the whole city. An ordinary Minecraft map covers at most 2,048 blocks, but the mod draws its own, so the whole-city view fits any size. In very large cities that view shows only main streets and districts, because a map is just 128 × 128 dots.
- Minecraft can't tell where on a held map you point, so jumping is done from the book.

**You keep the map when you leave (Thalida's decision).** Carry it, hang it in an item frame, store it or give it away, like any Minecraft map.

- **It stays live.** When anyone updates that city, every map of it changes too, wherever it is in that world. It never changes on its own, because cities don't.
- Outside the city it always shows the whole city, named after the repo, without player markers.
- **Copies are fine (Thalida's decision).** Every map you're given is yours to keep. You get one each time you arrive, unless you're already carrying a map of that city **(call)**, and the guidebook stand gives you more.
- If the city is deleted, its maps keep their last picture. If the mod is removed, they go blank.

**Looking after them (call):**

- You have one book. In another city it changes to that city, and it disappears when you leave.
- They go only into empty slots and never move or replace your things. With no room, a message tells you where to get them later.
- **The guidebook stand** on the plaza is a lectern: right-click it to get the book and map if you had no room, lost them or turned them off. **Get book and map** in the CodeCity menu does the same from anywhere in the city.
- The book can't be dropped or put in chests. Maps can.
- After the city updates, both show the new version the next time you open them.
- Anyone can turn either one off for themselves, and change what the map shows, in **My settings** (section 10.1).

## 4. How a city looks

### 4.1 Rule: CodeCity decides, Minecraft decorates

All sizes, positions, colours and ages come from CodeCity's settings. The defaults are exported from the TypeScript source into a file the mod reads, so nobody copies numbers by hand.

Players change these settings **in the game**, through menus (section 10). A CodeCity setting with no Minecraft equivalent, such as bloom or outline thickness, isn't shown. The mod's own features have settings too (section 10.1). Section 15 lists every CodeCity setting and what happens to it.

### 4.2 Scale

**1 block = 4 CodeCity units.** With default settings:

| Thing                        | CodeCity | Minecraft   |
| ---------------------------- | -------- | ----------- |
| One floor                    | 16       | 4 blocks    |
| Tallest building (64 floors) | 1024     | 256 blocks  |
| Building width               | 16–128   | 4–32 blocks |
| Street width                 | 32–128   | 8–32 blocks |
| Gap between buildings        | 8        | none        |
| Commit tree height           | 32–128   | 8–32 blocks |

Measured on real repos: codecity is 772 buildings over about 1,660 × 1,410 blocks, and its tallest tower is 200 blocks. A 13-file repo is about 150 × 155 blocks.

Rounding is applied to each shape's _edges_, never to its size, so shapes that don't overlap in CodeCity can't overlap in Minecraft.

### 4.3 What maps directly

| CodeCity rule                                                                       | In Minecraft                                                                                                         |
| ----------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------- |
| Folder → street, wider with more descendants                                        | Same position and width (section 4.6)                                                                                |
| Lines → floors, bytes → width                                                       | Same                                                                                                                 |
| Extension → hue                                                                     | Hue family (section 4.4)                                                                                             |
| Last edited → vivid to dim (90-day half-life)                                       | Vivid, muted or faded blocks (section 4.4)                                                                           |
| Last edited → more missing windows                                                  | Same fractions (25%, up to 75%)                                                                                      |
| Last edited → fewer lit windows (exponent 2)                                        | Same fraction, using light-giving blocks behind glass                                                                |
| Lit windows glow in the building's own colour, turning amber as the file gets older | Same: light behind glass tinted in the building's hue, amber for older files                                         |
| Creation date → vertical grime streaks from the roof (up to 55% of bands)           | More worn stone and timber the older the file. Not streaks on the wall, whose blocks show the last edit              |
| Floor lines, windows, door                                                          | Same rules (section 4.16)                                                                                            |
| Roof border in the colour before ageing                                             | Roof edges are trimmed in roof block, wood or stone, picked per building from the style. They don't carry the color  |
| Slight lean on old buildings                                                        | Left out (Thalida's decision): blocks can't lean                                                                     |
| File-type icon on the roof                                                          | The same icon on a painting by the door                                                                              |
| Empty file → flat slab                                                              | A vacant lot with a sign, no building (section 4.9)                                                                  |
| Binary file → sealed block wearing its own bytes                                    | Same outside, plus a door so you can go in (section 4.9)                                                             |
| Image or video → building shaped by its aspect ratio, picture on all four sides     | Same (section 4.9)                                                                                                   |
| Near-black ground slab reaching 24 units past every building and street             | Dark paving 6 blocks out, with rounded outer corners. The ground between buildings is paving; grass starts beyond it |
| Commit → tree; author → firefly                                                     | Section 4.7                                                                                                          |
| Floating island                                                                     | Section 4.15                                                                                                         |
| Gem, repo name, sky, haze                                                           | Section 4.11                                                                                                         |
| Rainbow line and outline on what you selected                                       | Left out: you walk up to things instead of selecting them                                                            |

### 4.4 Colours

Matching each colour to the numerically nearest block was tested and **does not work**. A Python building goes yellow, then green, then black as it ages, and most old files end up black.

Instead, each hue belongs to a colour family with three hand-picked steps that keep the hue recognisable: concrete, then wool, then terracotta. A building moves through them gradually as its file goes unedited. There are no fixed steps and no jump to an "abandoned" version, so files edited a day apart always look alike.

A file type CodeCity has no colour for gets one worked out from its name, by CodeCity's own formula, so it matches the web. A file with no creation date counts as half-aged for grime and amber light, as on the web, and joins the city's most common era.

**Each hue goes to the closest Minecraft dye** (Thalida, 2026-12-24), as the eye sees it: 11 of the 16 dyes, since white, black, brown and the two grays have no strong hue of their own. Walls use only that dye's concrete, wool and terracotta, never another block. Cyan terracotta is almost gray, so the oldest cyan files look the most faded. Languages with similar hues, such as Python (52°) and JavaScript (45°), can look alike; the signs settle it. The mapping lives in `colour-families.json`, so it can be tuned without changing code.

**Everything weathers gradually, by one system** (Thalida, 2026-12-24). Walls, roofs, stone, wood, windows, flowers, lanterns and cobwebs all follow one `weathering` list in the style's files (section 4.5). An abandoned building is simply the far end: no lit windows, all terracotta, the most cracks, moss and cobwebs, boarded and broken windows, small gaps in the walls. Nothing collapses.

### 4.5 Architecture: a city built over time

Thalida wants a real, polished city where older buildings look older. CodeCity already places every file on a straight timeline from the repo's oldest file (age 1) to its newest (age 0), and uses it for grime and amber windows. Style uses the same timeline, divided into **eras** at the repo's real quiet periods.

| Era                                 | Style         | Signature details                                                                            |
| ----------------------------------- | ------------- | -------------------------------------------------------------------------------------------- |
| Oldest                              | **Medieval**  | Timber frames, stone, steep roofs, upper floors that stick out; stone towers when tall       |
| In between, average age 2/3 or more | **Victorian** | Brick, stone window frames, bay windows, heavy roof ledges, steep or mansard roofs           |
| In between, average age 1/3 to 2/3  | **Art deco**  | Bold vertical lines, decorated entrances; stepped towers when tall, hotels and cinemas small |
| In between, average age under 1/3   | **High-tech** | Glass walls, steel frames on the outside, pipes, stairs and lifts in plain view              |
| Newest                              | **Neon**      | The near future: sleek walls with glowing edges and signs in the file type's colour          |

**Thalida chose five eras on 2026-12-23**, replacing Victorian, art deco, mid-century and contemporary. On 2026-12-26 high-tech took the place of contemporary, whose jump to neon was too big; where this file still says contemporary, read high-tech. Each must look clearly newer than the one before. Age alone picks the era and file size alone picks the height, so every era needs short, medium and tall designs. The road, lot, media and binary tables below still name the first four eras; each is redone with its own research round.

**How eras are found (call).** File creation days are grouped so that files made close together stay together and the breaks fall between bursts of work. The mod uses as few groups as describe the history well, from one to five: natural-breaks grouping, each day weighted by the square root of its file count, stopping at 90% goodness of fit. Two eras never share a style, and styles always run in the order above. With one era, everything is neon.

Tested on real repos, with the first four styles and at most four groups, so the style names and some breaks will change:

| Repo                       | Result                                                                                                             |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| codecity, 138 days         | 267 Victorian (days 0–62), a 7-day gap, 68 mid-century (days 69–98), a 14-day gap, 437 contemporary (days 112–138) |
| A ten-year-old repo        | 6 Victorian, a five-year gap, 752 contemporary                                                                     |
| A repo with one long break | 135 Victorian, a 64-day gap, 21 contemporary                                                                       |

Rejected: four equal slices of time leaves codecity with 5 Victorians and can cut through a burst of work. Four equal groups of files hides gaps completely; in codecity every cut fell between consecutive days.

A project with few eras shows few styles. That is honest: a repo written in two bursts should look like two eras.

**When eras change.** Era dates are saved with the city, and new files join the newest era. If new files arrive after a quiet period at least as long as the shortest gap between the current eras, the next update finds the eras again. That can restyle existing buildings, so the update form says so first: `A new era has begun. 437 buildings will change style.` Pressing Update is still the player's choice.

**What style may not change.** Position, footprint, total height, floor count, colour family, door side, and the window and grime fractions all still come from CodeCity. Roofs and spires fit _inside_ the building's height. Setbacks only cut into the footprint, and trim sticks out by at most 1 block, because buildings can be 2 blocks apart. A missing window becomes a bricked-up one in the right style.

**Colour and style together.** The main wall uses the file type's colour. Roof edges are trimmed to match the roof, or in wood or stone; each style lists its choices **(Thalida's decision)**. The rest of the roof, trim, frames and doors use the style's own small set of neutral materials, so a yellow Python Victorian and a yellow Python glass tower look related but clearly different.

**A kit of parts.** Thalida wants buildings to be modular, so each one feels unique. No building is designed whole. Each is put together from separate layers, and each layer is driven by a different fact about the file:

| Layer                                        | Decided by                                                        | Examples                                                                                        |
| -------------------------------------------- | ----------------------------------------------------------------- | ----------------------------------------------------------------------------------------------- |
| Height: how many floor pieces are stacked    | Line count                                                        | 3 floors or 50 floors                                                                           |
| Width: how many wall sections each floor has | File size in bytes                                                | A narrow townhouse or a full block                                                              |
| Style: which set of pieces is used           | Creation date                                                     | Victorian through contemporary                                                                  |
| Variant: which piece from that style's set   | Picked from the file's path, so it looks random but never changes | Two Victorians: one with bay windows and a gable roof, one with flat windows and a mansard roof |
| Colour                                       | File type and last edit                                           | Yellow for Python, vivid or faded                                                               |
| Weathering: a smooth scale, new to abandoned | Last edit, plus creation date for cracked stone                   | Clean trim and lit windows, up to cracks, boarded windows, moss and cobwebs                     |

**Buildings are stacked from modular floors.** Every style has its own set of pieces:

```
   roof / crown       one of several per style
   top floor          one of several per style
   middle floor  ┐
   middle floor  ├    repeated to reach the file's floor count,
   middle floor  ┘    mixing a few variants, with a ledge or setback now and then
   ground floor       door, sign, entrance
```

Each floor is 4 blocks tall and is itself made of corner, wall and window sections, so the same floor design fits any width. The ground floor, top floor and roof count towards the file's floors and height; nothing is added on top. One- and two-floor buildings use combined pieces.

The layers are independent, so any style can appear at any size and at any age: a tall, run-down Victorian next to a tall, freshly restored one. Weathering is applied over the finished building, so no part has to be designed twice for "clean" and "ruined".

- Parts share standard connection sizes, so every floor in a style stacks on every other. A test builds each combination of style, height, width and age and checks for gaps, floating blocks and blocked doors.
- The same file always gets the same parts. When it is edited, its size, colour and weathering can change, but it stays recognisably the same building.
- Tiles are data files. The code that stacks them knows nothing about any style; see "Tiles and their labels" below.
- Walls have depth: recessed windows, sills, pilasters and ledges instead of flat faces.
- The narrowest buildings (4–6 blocks) use their own small parts, because full ornament doesn't fit.
- Very tall buildings vary by section so 50 floors don't look copied and pasted.
- Streets, lamps, signs and plaza furniture come from the same kit, one set per style.

**Tiles and their pieces.** The kit is the only place that says what a building can have. Every visible part belongs to a tile: windows, doors, corner piers, ledges, brackets, roof edges, dormers, chimneys, flower boxes, bushes. Nothing is added on afterwards. The code filters the kit by labels ("ground floors that fit this width"), picks from what matches using the file's path, and stacks the result. It has no rule for any one style.

A tile is one floor, made of small **saved pieces**. A piece is an ordinary Minecraft structure file, the same kind the game's villages and bastions are made of, so it can be built in the game and saved with a structure block.

| Piece     | What it is                                                               |
| --------- | ------------------------------------------------------------------------ |
| `section` | The part between two posts, usually a window. Saved at a few widths      |
| `between` | A second kind of section that takes turns with the first (optional)      |
| `door`    | The section with the front door. Ground floors only                      |
| `wall`    | One plain column. It fills any space left beside a section               |
| `post`    | One post                                                                 |
| `corner`  | The end of a wall, when it differs from a post (optional)                |
| `street`  | One column of what stands in front, such as bushes or barrels (optional) |

Nothing is ever stretched. On a wider plot the stacker repeats sections and posts and fills what is left with `wall`; on a narrower one it uses fewer, down to one.

- A piece is saved facing south, 4 blocks tall for each floor. From front to back it is 4 deep: what sticks out, the wall, the glass, and the block behind the glass.
- As in the game's own files, **structure void** means "leave this alone" and **air** means "clear this".
- **White concrete** becomes the file's wall and **white stained glass** its glass, so every piece works in all colors and all three wall materials.
- Random swaps, such as some stone bricks being cracked, use the game's own `processor_list` format.
- Roofs change shape with width, so a roof tile gives its slope and its blocks. Everything on a roof is a saved piece listed under `attach`.

**What the code may decide.** Only what is true for any style: which tiles match, which piece fits a gap, what stands on what, and nothing floating. How a building looks, down to the numbers, is the kit's. If a rule would make sense for one style and not another, it belongs in the kit.

A roof tile also gives:

| Field       | Says                                                                                                                                  |
| ----------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| `sides`     | 2 for a gable, 4 for a point or a flat top                                                                                            |
| `rise`      | Rows gained for each step inward, spread over any width                                                                               |
| `stretch`   | How many extra rows it may take, so a building reaches its file's exact height                                                        |
| `split`     | When a wide roof becomes several side by side                                                                                         |
| `end_posts` | Where posts stand in the end wall, from 0 to 1                                                                                        |
| `attach`    | Pieces it carries: `end` (a window in the end wall), `slope` (dormers in a row), `ridge` or `side` (a stack that climbs past the top) |

The style file holds what isn't one tile's business: building shapes, features and how often they appear, how many panels the door wall has, `skins` (sets of roof, timber and stone blocks, one of each per building), `weathering`, and `lot` (edges, paths, plants, how much stands on it).

**Weathering is one list.** Each entry says what changes, what it becomes, which date drives it and how much of it a new and an old file get. The code knows only these four general steps, and any style can use them:

| Entry     | Does                                                                                                   | Medieval uses it for                                                                                  |
| --------- | ------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------- |
| `blocks`  | Swaps blocks for similar ones                                                                          | Wall fade, mixed bricks, cracks, moss, wood, dead bushes, lanterns from yellow to blue to bare chains |
| `windows` | Changes the look of some dark or closed windows                                                        | Broken panes, boards                                                                                  |
| `open`    | Opens or boards a small bit of the outer `wall` or the `roof`, with something dark and solid behind it | Boards with gaps, small holes in walls and roof                                                       |
| `hang`    | Hangs blocks under eaves and in corners                                                                | Cobwebs, lanterns on chains                                                                           |

- `by` is `last_edit` for everything except cracked stone, which uses `created`, as CodeCity's grime does. An entry without `by` stays the same at every age.
- `share` is the part changed on a new and on an old file. Below 0 it starts later; above 1 it finishes early.
- `spread` is the size of a patch, so blocks change in groups and not as single specks. `up_to` keeps an entry near the ground, such as moss.
- Openings never show the lit inside, never sit on a roof's ridge or edge, and never let their dark backing show around a corner.
- Vacant lots use the same `blocks` entries. Each fence section, bed, stall or well also has an old version, and turns to it at a moment of its own, so a plot goes bit by bit. It keeps the same things in the same places at every age.
- Boarded windows are CodeCity's closed ones and broken windows its dark ones, so its counts stay exact.

**Windows show how active a file is.** Tiles decide where windows are, how many there are and their shape. CodeCity decides what each one shows, from the file's last edit, with its own fractions: closed 25% rising to 75%, and lit falling away quickly. The style file's `windows` gives the blocks for `lit`, `dark` and `closed`; medieval uses amber glass over a light, dark glass, and shut wooden shutters. One window always stays unshut, because a building without any would read as a binary file.

**The file's icon floats above its building** (Thalida, 2026-12-25). You have to be able to tell a Python file from any other yellow one: in every style, new or old, from the street and from above. Color can't do that alone, so it is only the first hint from far away. The mod draws CodeCity's own icons, always facing you, and fades them out in the distance. How big they are is a setting. Nothing is stored in the world: the server tells each player's game where the icons go.

**Any age can have any style.** The code only knows ages, oldest to newest. `codecity/eras.json` lists which style fills each one, so medieval is just the set in the oldest place. A pack can:

- replace `eras.json` to put another style in any place;
- add tiles to a style from another pack, by using that style's folder name;
- add a whole style. It needs only a name, a floor block and a lamp block, one ground tile, one middle tile and one roof. Everything else is optional.

A tile that differs from another only in where it may go is a variant of that tile, not a copy.

Tiles in every style use the same labels. Only `floor` is required; one left out means "fits anywhere". Windows and doors are counted from the pieces, so there is no label to get wrong:

| Label      | Says                                                                                           |
| ---------- | ---------------------------------------------------------------------------------------------- |
| `floor`    | `ground`, `middle` or `roof`                                                                   |
| `height`   | How many floors it takes up                                                                    |
| `width`    | Narrowest and widest wall it fits                                                              |
| `every`    | The usual distance from post to post                                                           |
| `building` | Fewest and most floors a building may have to use it                                           |
| `span`     | How far up a building it may sit, from 0 (street) to 1 (roof), such as stone in the lowest 0.3 |
| `body`     | Which parts of a building it suits: `main`, `wing`, `tower`, `upper`                           |
| `base`     | What it must stand on                                                                          |
| `top`      | What it offers the next tile. A tile stacks only where its `base` matches the `top` below      |
| `features` | Chimney, dormer, flower boxes, planting and so on                                              |
| `weight`   | How often it is picked compared with the others                                                |

`base` and `top` do the job of the names on the game's jigsaw blocks. Bastions stack their floors the same way, with names like `stage_1_bottom`. We don't use the game's own jigsaw builder because it can't aim for an exact width and height, and CodeCity sets both.

The building decides its features first, then asks for tiles that have them. If nothing matches, it falls back to a plain tile that every style must provide, so no building is left with a gap. CodeCity still decides size, floors, style and color.

**Adding tiles.** A set of tiles is a Minecraft data pack. The mod's own styles ship in the same format, so they double as examples:

```
data/<pack name>/
  structure/<style>/<tile>/*.nbt         the saved pieces, such as section_3.nbt
  codecity/tile/<style>/<tile>.json      the tile's labels
  codecity/style/<style>.json            building shapes, features, roof colors
  worldgen/processor_list/<style>.json   random block swaps, such as kinds of flower
```

- A pack can add tiles to an existing style, replace one, or bring a whole new set for one of the five eras.
- Only the server or the world's owner needs the pack, as long as its tiles use standard blocks. Tiles that name any other block are skipped.
- Loading a tile only checks that it isn't **broken**: its files can be read, its pieces are the height and depth the stacker needs, and the few it can't build without are there. How a tile looks is up to whoever made it. A broken tile is skipped, with a message naming the file and the problem, which is how the game treats a broken recipe or loot table. It never stops a city from building.
- A tile can't change a building's size, color or position, or run commands. Creatures and commands saved in a piece are ignored.

Binary files and media keep their CodeCity shapes, and empty files are vacant lots; section 4.9 covers them. If every file was created at the same time, the whole city is contemporary.

**How the quality gets there.** The buildings are designed in code from standard blocks, not downloaded models. Polish takes rounds of looking at them in the game, so a **sample street** comes early (section 13): every style as a small, medium and tall building, each new and abandoned, plus a few neighbours of the same style and size to check they look different. Whole cities aren't dressed until Thalida likes that street.

### 4.6 Streets

**How the city is laid out, from CodeCity:**

- The repo's top folder is the main street. Each subfolder is a side street that branches off at a right angle, and its own subfolders branch off that.
- Files and subfolders run along the street in alphabetical order, starting from the gem. Each takes whichever side of the road has space sooner, so names run A to Z down both sides.
- Every building faces its street, 2 blocks back from the sidewalk.
- The road past the gem stays empty for one gem-width before the first building, so the gem and plaza always have open space.

**How a street looks, from CodeCity:** a flat end where it joins its parent and a rounded open end (the main street is rounded at both), a road surface that takes 60% of the width, and two colours, dark blue-grey road and lighter sidewalk.

| Street width | Sidewalk, road, sidewalk |
| ------------ | ------------------------ |
| 8 blocks     | 2 + 4 + 2                |
| 12           | 2 + 8 + 2                |
| 20           | 4 + 12 + 4               |
| 24           | 5 + 14 + 5               |
| 32           | 6 + 20 + 6               |

**Added for Minecraft (call):** raised kerbs, crossings at junctions, a path from the sidewalk to each door, and street furniture that grows with width. An 8-block lane gets a few lamps. A 32-block avenue gets lamps, benches, planters and a row of small street planting.

**Natural gaps:** a street wears the style of the era most of its files came from, counting files in its subfolders. Ties go to the older era.

| Era          | Lamps and furniture                 | Sidewalk detail             |
| ------------ | ----------------------------------- | --------------------------- |
| Victorian    | Iron gas-style lamps, iron benches  | Cobble gutters, stone kerbs |
| Art deco     | Tall tiered lamps, stone planters   | Geometric inlays            |
| Mid-century  | Plain globe lamps, concrete benches | Plain slabs in a grid       |
| Contemporary | Slim light strips, timber benches   | Smooth paving, flush kerbs  |

The road and sidewalk keep CodeCity's colours in every era; only the detail changes. Street trees are knee-high planting, never full trees, because in CodeCity a tree always means a commit.

### 4.7 Trees and fireflies

One tree is one commit.

| What you see                                              | What it means                                                                 | Whose rule |
| --------------------------------------------------------- | ----------------------------------------------------------------------------- | ---------- |
| Distance from the gem                                     | Order in history; the first commits are nearest                               | CodeCity   |
| Height, 8–32 blocks                                       | Age; it reaches half height at 30 days                                        | CodeCity   |
| Canopy width, up to 20–40 blocks, narrower on young trees | How many files changed                                                        | CodeCity   |
| Leaf colour, brown to dark green                          | A quiet day to a busy day                                                     | CodeCity   |
| Growth stage, sapling to ancient                          | Age, following the tree's height                                              | Mod        |
| Fireflies round the canopy                                | One per author, in that author's colour, bigger for authors with more commits | CodeCity   |

**One species, at different ages (Thalida's decision).** Every tree in the city is the same kind, an oak-like tree with a dark trunk. What changes is how grown it is:

| Stage       | Commit age             | Height      | Looks like                                                                                  |
| ----------- | ---------------------- | ----------- | ------------------------------------------------------------------------------------------- |
| **Sapling** | Up to about a week     | 8–13 blocks | Thin trunk, a few light branches, small sparse crown                                        |
| **Young**   | A week to a month      | 14–19       | Slim trunk, fuller crown                                                                    |
| **Mature**  | One to four months     | 20–27       | Thick trunk, strong branches, full round crown                                              |
| **Ancient** | Older than four months | 28–32       | Massive gnarled trunk, roots above ground, heavy spreading branches, moss and hanging vines |

The heights are CodeCity's own, from its 30-day half-life. The stages are only a way to describe them: trunk, branches, crown and moss all build up gradually with height, so two commits made a day apart never look like different stages. That also means trees need no natural-gap grouping.

Because the oldest commits stand nearest the gem, ancient trees surround the city and saplings grow towards the island's rim. **A sapling always means a recent commit (Thalida's decision).** Age is counted from the day of the scan, as CodeCity does, never compared with the repo's other commits. A city nobody has touched for a long time has no saplings, only mature and ancient trees. When work starts again, the next update adds saplings.

**No two look identical (call).** Each commit's ID varies its branches, lean and crown a little. A tree keeps its own character as it grows.

CodeCity draws every tree with the same smooth round crown. The mod keeps its position, height, width and leaf colour, and gives it a natural shape. With architecture turned off, trees go back to the plain round shape.

**Fireflies** are small glowing orbs, ¼ to ¾ of a block across **(call)**, larger for authors with more commits. CodeCity's size would convert to 1 to 2½ blocks, which suits a view from above but is far too big up close. The final size is tuned on the sample street. They circle just outside the canopy at tilted angles, bobbing, pulsing and flickering as on the web. Right-clicking a trunk shows the commit and lights up each author's orbit ring.

**Placement** follows CodeCity's rules: a clearing around the city, thicker near the city and thinner outward, a margin at the island's edge.

### 4.8 Signs

What signs say follows CodeCity's hover text, so the two always agree. Long paths lose their middle, never the file name.

| Sign                                                         | Shows                                                                             | Right-click for                                                                                                    |
| ------------------------------------------------------------ | --------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| **Road name**, large and flat on the road, repeated along it | Folder name, half as tall as the street is wide. Shrinks to fit, then ends in "…" | –                                                                                                                  |
| **Street sign** at each junction                             | Folder name and file count                                                        | Path, files and folders inside, total size, main languages, era. Buttons: jump to the parent or largest subfolders |
| **Building plaque** by the door, with the file-type icon     | File name, language, line count (pixel size for pictures)                         | Full path, size, created, last changed, era, how weathered                                                         |
| **Commit marker** at each trunk                              | Start of the commit message                                                       | Full message, short ID, authors, date, files changed                                                               |
| **Era plaque** on the oldest building of each era            | Era dates, such as `Begun March 2024`                                             | How many buildings, and how long the quiet spell before it was                                                     |

Sign shapes match the building or street they belong to: painted boards, brass deco lettering, plain enamel, backlit panels. Text is drawn as floating text on the sign, because a normal Minecraft sign is too narrow for many file names. Road names turn to face whichever way you're walking, as they do on the web, and only streets near you show theirs.

### 4.9 Media and binary buildings

**Images and videos.** CodeCity gives these buildings the picture's proportions and hangs the picture on all four sides, one floor up so it clears the door. The mod does the same, and the era decides the kind of building:

| Era          | Media building                         | Binary building                   |
| ------------ | -------------------------------------- | --------------------------------- |
| Victorian    | Theatre or gallery with a gilded frame | Brick warehouse with blind arches |
| Art deco     | Cinema with a marquee                  | Bank vault with stepped stone     |
| Mid-century  | Drive-in style billboard hall          | Concrete substation               |
| Contemporary | Glass gallery with a big screen        | Data centre with metal fins       |

The picture has two versions **(call)**:

1. **From a distance**, it is built from coloured blocks, one per pixel. This is part of the city, so everyone sees it.
2. **Within 48 blocks**, map images replace it on the wall you're facing, at 128 pixels per block. Minecraft's map colours are limited, so expect a good poster, not a photograph.

- Pictures are fetched when someone first comes near. Until then, or if fetching fails, the frame shows CodeCity's dark blue placeholder (`#29293d`). A picture that can never be shown gets CodeCity's dark red one (`#3a1d1d`).
- PNG, JPEG, GIF and WebP are shown; animated ones show their first frame. SVG and video need tools the mod won't carry, so they show the blue placeholder with the file name, plus CodeCity's ▶ for video. The web app shows real frames for both.
- Files over 10 MB or 40 megapixels keep the placeholder **(call)**, so a huge file can't stall the game.
- Operators can switch pictures off, because a repo's images are shown to everyone in the city.

**Binary files** are windowless, 0.7 times as tall as they are wide, and wear a pattern over the whole of every side in white on the file type's colour, over faint warehouse seams at each floor. CodeCity gives them no door; the mod adds one on the street side, sized by the usual rule (section 4.16), so you can go in (Thalida's decision). CodeCity's server already draws the byte pattern, so the mod asks for that and shows it in the same two versions. A font shows a lowercase "a" in its own lettering (TTF and OTF), and a sound file shows its waveform (WAV). Other font and sound formats show the byte pattern, which differs from the web.

**Empty files are vacant lots, not buildings (Thalida's decision).** The lot covers the same ground CodeCity gives the file and has no walls or roof, so nothing else on the street moves. A sign shows the file's name and says it is empty. When someone adds content to the file, the next update puts up a building there.

| Era          | Vacant lot                                           |
| ------------ | ---------------------------------------------------- |
| Victorian    | Low iron railings round rough grass                  |
| Art deco     | Low stone border round clipped grass                 |
| Mid-century  | Chain fence round gravel                             |
| Contemporary | Clean kerb round a bare plot marked out for building |

Weeds grow taller the longer the file has gone unedited, following the same weathering as buildings.

### 4.10 Inside buildings

**Buildings are empty inside (Thalida's decision, 2026-12-23).** There is no furniture, no room layouts and no lifts.

- Each CodeCity floor is a real floor, 4 blocks from one to the next, with bare walls.
- The inside is never dark. Ceiling lamps light every floor to at least level 11 of 15 wherever you can stand, including in old and binary buildings, so you can always see the bare inside. The lights are plain ceiling lamps, one kind per era.
- One plain staircase reaches every floor **(call)**, and is never blocked.
- Interior lamps don't decide how windows look from the street. CodeCity's lit-window rule still does.

### 4.11 Gem, repo name and sky

| Thing         | From CodeCity                                                                                                                                                                                                                                                                                                | In Minecraft                                                                                                                                                                 |
| ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Gem**       | Eight differently coloured faces, white edges, see-through, half as wide in radius as the main street; turns, bobs, and its glow cycles through the colours every 10 seconds                                                                                                                                 | Same size, colours and motion, up to 32 blocks tall. Its lowest point is 2 to 8 blocks above the ground. It isn't solid                                                      |
| **Repo name** | The name of whichever repo this city shows, without its owner (`facebook/react` shows `react`), in white 48 blocks tall, 218 blocks up with default settings, turned to face you. Long names shrink to fit. A lavender beam widens up from the gem, with a pulse of light travelling up it every few seconds | Same size, place and pulse. The font is Minecraft's, and the shimmering scan lines and glitches are left out                                                                 |
| **Sky**       | Near-black with twinkling stars and a very faint aurora                                                                                                                                                                                                                                                      | The same sky, stars and aurora, drawn by the mod all the way round, with the aurora twice as strong (Thalida, 2026-12-25). Players without the mod see Minecraft's own stars |
| **Haze**      | Dark purple mist round the lower half of buildings                                                                                                                                                                                                                                                           | Purple fog in the distance; Minecraft can't fog each building separately                                                                                                     |
| **Light**     | Everything stays readable despite the dark sky, and a building's sides differ slightly in brightness                                                                                                                                                                                                         | Minecraft already shades each side differently. The dimension's base light is raised so wall colours read clearly, and lit windows and lamps still stand out                 |

An earlier draft said permanent dusk. CodeCity's sky is night, so the city follows that.

**The plaza** wears the newest era's style, because it is where the project is now **(call)**. Its Home portal is an amethyst frame too, always the smallest size **(call)**.

**The guidebook's History chapter** shows the natural gaps as one timeline **(call)**:

```
┌──────────────────────┐
│  History             │
│                      │
│  › Victorian         │
│    ██████ 267        │
│   · 7 quiet days ·   │
│  › Mid-century       │
│    ██ 68             │
│   · 14 quiet days ·  │
│  › Contemporary      │
│    ██████████ 437    │
└──────────────────────┘
```

Clicking an era shows its dates and a link to that era's oldest building. The number is how many buildings date from it.

### 4.12 Where natural gaps apply

There is one set of era dates per city, from file creation, and one set of edit groups, from last edits.

| Uses the eras                          | Uses the edit groups              | Smooth, so no cut-off   | No date involved                             |
| -------------------------------------- | --------------------------------- | ----------------------- | -------------------------------------------- |
| Building style                         | Colour step                       | Missing and lit windows | Positions and sizes of buildings and streets |
| Media and binary building style        | Weathering: cracks, moss, cobwebs | Amber light and grime   | File-type colour family                      |
| Street furniture, paving detail, signs |                                   |                         | Tree order                                   |
| Plaza, era plaques, History chapter    |                                   | Tree height and growth  | Leaf colour (commits that day)               |
|                                        |                                   |                         | Fireflies                                    |

### 4.13 Minecraft extras

These are additions, not CodeCity rules. Each follows data CodeCity already has, so they still mean something:

| Extra                                                  | Follows                                                                                  |
| ------------------------------------------------------ | ---------------------------------------------------------------------------------------- |
| Cracked and mixed blocks, dead lamps                   | Weathering (section 4.5)                                                                 |
| Cobwebs, tarnished copper, dead bushes                 | Weathering (section 4.5)                                                                 |
| Moss on stone, strongest near the ground               | Weathering, by last edit. An old file still being edited looks like a restored Victorian |
| Lamps, benches, planters                               | Street width and era                                                                     |
| Island plants, boulders, crystals, waterfalls, lookout | Decoration only                                                                          |
| Ceiling lamps inside buildings                         | Era                                                                                      |

Each extra has its own switch (section 10.1). Turning off extras, weathering and architecture gives a pure CodeCity look.

### 4.14 Where Minecraft has to differ

- **Colours** come in steps instead of a smooth range (section 4.4).
- **Island depth.** CodeCity's island is deeper than its radius, about 1,000 blocks for the codecity repo. The underside is squashed to at most 96 blocks **(call)**; section 4.15 explains.
- **Trees** have a natural shape that grows with age, instead of one smooth round crown (section 4.7). Placement follows the same rules but not the same exact spots. At most 5,000 trees per city **(call)**, sampled evenly across history with the first and last commits kept, as CodeCity does at its own cap.
- **Fireflies** are about a quarter of CodeCity's size (section 4.7). They and floating text are shown only near a player, to keep the game fast.
- **Pictures** are less sharp, and SVG and video show a placeholder.
- **Empty files** are vacant lots instead of thin slabs, and **binary files** have a door and an inside (section 4.9).
- **Selecting** doesn't exist here, so there is no rainbow line, no outline, and no fading of the rest of the city. You walk up to a building and read its sign, or jump to it.

### 4.15 The island

The whole city stands on one floating island with open night sky all around and below it.

**From CodeCity**

- **Outline:** 32 uneven sides, stretched to match the city's own length and width, and always big enough to hold every building.
- **Top:** flat, dark green (`#18341f`), with soft lighter and darker patches about 64 blocks across.
- **Edge:** a band of slightly lighter green round the rim, then rock.
- **Underside:** blue-grey rock narrowing in five uneven, angled steps to a single point.

| Repo     | City             | Island top          |
| -------- | ---------------- | ------------------- |
| 13 files | 150 × 155 blocks | About 230 × 235     |
| codecity | 1,660 × 1,410    | About 2,500 × 2,100 |

**Walking outward** from the city, you cross dark paving, a grassy clearing, thick forest that thins as you go, and then the open rim.

**Added for Minecraft (call)**

- Grass, flowers, bushes, ferns and mossy boulders between the trees. The forest floor is mossier under ancient trees and more open among saplings.
- Hanging roots and vines under the rim, and glowing crystals in the rock in the gem's eight colours, so the underside looks good at night.
- A few thin waterfalls off the edge.
- A railed lookout on the rim at the far end of the main street, for seeing the edge and the sky. Jump to a folder lists it.
- The top stays flat. Hills would put buildings and streets at the wrong heights.

**Falling off** puts you back on the plaza, unhurt.

**Depth.** An island keeps CodeCity's full depth if that is 96 blocks or less, which covers cities up to about 160 blocks across. Bigger ones are flattened underneath. You can't see most of a large island's underside in Minecraft anyway, because of how far the game draws.

**When the city changes size,** the island grows or shrinks with it at the next update. Its outline is recalculated, so rim, trees and waterfalls can move. Anyone standing where the ground disappears is moved to safety first.

**Natural gaps** don't change the island's shape. The city on top of it shows them.

### 4.16 Walls, windows, doors and roofs

These CodeCity rules apply to every ordinary and media building, whatever its style. The style's tiles decide how many windows there are and their shape; CodeCity decides which are lit, dark or closed (section 4.5). Binary buildings follow only the door and roof rules, and vacant lots none of them.

| Part                | CodeCity's rule                                                                                                                              | In Minecraft                                                                                     |
| ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| **Windows across**  | One per 12 units of wall, from 1 to 8 a side, with a small margin at each corner                                                             | One per 3 blocks, from 1 to 8 a side                                                             |
| **Windows up**      | One row per floor; none on the ground floor of the door side                                                                                 | Same                                                                                             |
| **Window size**     | Half its bay wide, not quite half a floor tall                                                                                               | 1–2 blocks wide and 2 tall                                                                       |
| **Missing windows** | Scattered, 25% rising to 75% the longer a file goes unedited                                                                                 | Bricked or boarded up to suit the style                                                          |
| **Lit windows**     | Scattered; nearly all when just edited, falling away quickly                                                                                 | Light behind clear or coloured glass                                                             |
| **Unlit windows**   | Slightly darker than the wall                                                                                                                | Dark glass                                                                                       |
| **Pattern**         | Different on each side and for each file, but never changes by itself                                                                        | Same, picked from the file's path                                                                |
| **Grime**           | Streaks from the top, darkest there, fading downward, over the wall but not the windows                                                      | Same                                                                                             |
| **Floor line**      | A thin, darker strip at the top of each floor                                                                                                | A ledge or band in the building's style                                                          |
| **Door**            | A fifth of the building's width and three-quarters of a floor tall, in a very dark version of the building's colour, on the street side only | 1–6 blocks wide and 3 tall. Wide ones are grand entrances with a door you can open in the middle |
| **Roof**            | The file-type icon, moved to a painting by the door                                                                                          | Shaped by style, with no coloured edge                                                           |

### 4.17 Building materials

Thalida asked for the best of Minecraft's blocks, not just a few. These were chosen from the full list for 26.4.1 **(call)**, and the sample street (section 13) is where they get adjusted by eye.

**The file type's colour still covers most of every wall.** These blocks are for everything else: trim, frames, roofs, doors and wear.

**Outside, by style**

| Part              | Victorian                                                | Art deco                                               | Mid-century                                          | Contemporary                                                  |
| ----------------- | -------------------------------------------------------- | ------------------------------------------------------ | ---------------------------------------------------- | ------------------------------------------------------------- |
| Trim and frames   | Stone bricks, Chiseled stone bricks, Polished granite    | Polished calcite, Quartz pillar, Chiseled quartz block | Smooth stone, Polished andesite, Light gray concrete | White concrete, Smooth quartz, Iron block                     |
| Base of the wall  | Cobblestone, Bricks                                      | Polished blackstone, Polished deepslate                | Stone bricks, Tuff bricks                            | Polished tuff, Polished basalt                                |
| Roof              | Deepslate tiles, Dark oak stairs, Cut copper             | Cut copper, Polished blackstone bricks, Gold block     | Smooth stone slab, Gravel                            | Gray concrete, Grass block, Daylight detector as solar panels |
| Metalwork         | Iron bars, Iron chain, Lightning rod                     | Copper grate, Copper bars, Lightning rod               | Iron bars, Iron trapdoor                             | Copper grate, Iron chain, End rod                             |
| Doors             | Dark oak door, Spruce door                               | Copper door                                            | Birch door, Poplar door                              | Pale oak door, Copper door                                    |
| Lights            | Lantern                                                  | Copper bulb, Copper lantern                            | Redstone lamp, Ochre froglight                       | Sea lantern, End rod, Pearlescent froglight                   |
| Finishing touches | Flower pot, Bell in the clock tower, smoke from chimneys | Barrel and Scaffolding as water tanks, Chiseled copper | Awnings from wool slabs, Barrel                      | Azalea, Flowering azalea and Moss block on roof gardens       |

Coloured stairs and slabs now exist for concrete and wool, so ledges, sills and awnings can carry the file type's colour too.

**Weathering, on every style.** Each style's list follows the same idea: similar blocks fold into the walls, roof, stone and wood a few at a time, with cracks and moss last. Copper goes from bright to oxidized. Fresh flowers become dead bushes, lights go out, and cobwebs grow under eaves and in broken windows. No vines, because they keep growing.

**Rules for using them**

- **One small set per building.** Each building picks two or three trim blocks from its style, by the file's path. Using everything at once would look messy, not rich.
- **Nothing changes by itself.** Copper is always the waxed kind, so it only tarnishes when an update says so. Only plants that don't grow or spread are used, and leaves are kept from decaying.
- **Nothing gets in the way.** Cobwebs slow players down, so they never go in doorways or on stairs.
- **Nothing harmful or slow.** No lava, magma, falling spikes or wither roses. Blocks that cost the game more, such as decorated pots, shelves and bells, are limited to a few per building.
- Streets, lamps and vacant lots use the same sets, so each block of the city matches.

## 5. Refreshing

### 5.1 Only when someone asks

Cities **never update on their own** (Thalida's decision). A city stays exactly as it was until a player updates it.

Updating is done from the **guidebook** (Thalida's decision), so you can do it from anywhere in the city and the plaza needs no update board. The contents page says how old the city is:

```
┌──────────────────────┐
│   thalida/codecity   │
│  Updated 3 days ago  │
│  › Update this city  │
└──────────────────────┘
```

1. Click **Update this city**. The mod asks CodeCity whether the repo has changed.
2. If not, it says `Already up to date`.
3. If so, a form shows what changed, such as `3 new, 12 edited, 1 deleted`, with **Update city** and **Not now**.

Any player can do this. A city can be checked at most once a minute, because each check of a remote repo costs the CodeCity server a git fetch. The Refresh buttons in the menu and on the portal form do exactly the same thing, so nobody needs the book to update. The mod never contacts CodeCity about an existing city unless a player asks.

### 5.2 What happens during an update

1. The new scan and layout are prepared in the background. The old city stays exactly as it is.
2. Everyone inside sees: `Alex is updating thalida/codecity: 3 new, 12 edited, 1 deleted`
3. The mod works out which blocks differ and changes **only those**, a few at a time. New buildings rise floor by floor, deleted ones come down, and edited ones change height or brighten.
4. Areas nobody is near are not touched. They are marked out of date and redrawn before anyone sees them.

Time passing also dims buildings, as on the web. That catches up at the next update; if nothing else changed, the same form offers it as `Only ages have changed`.

Adding a file can shift its neighbours along the street, exactly as on the web, so a small commit can move many buildings. The gem never moves, because every layout is anchored to it, and the plaza's space is reserved, so both stay where they are.

### 5.3 With several players

- **There is one shared version of each city.** Everyone in it sees the same thing at the same time.
- **One refresh at a time per city.** If two people press Refresh, the second joins the first.
- **Nobody gets stuck in a wall.** Before blocks change around a player, they are moved to the nearest clear bit of street and told why. The same applies if the floor they are on disappears.
- **Two portals to the same repo lead to the same city**, so friends always meet there.
- **Players arriving mid-refresh** wait at the portal for a moment only if the plaza itself is changing.
- **If the server stops mid-refresh**, it carries on when it restarts. Each area remembers which version it was drawn from.

### 5.4 If a refresh fails

The current city stays. Whoever asked sees why. Nothing is ever half-replaced by a failed download, because blocks only start changing once the complete new city is ready.

## 6. When things go wrong

| Situation                                             | What the player sees                                                                                      |
| ----------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| Not a URL, or a repo that doesn't exist or is private | The form reopens with what they typed and a plain reason                                                  |
| codecity.io is unreachable or too slow                | Existing cities still work. New ones say `Can't reach CodeCity` with a Retry button                       |
| Repo has no files                                     | `This repo is empty, so there's no city to build`                                                         |
| Not enough memory for a very large repo               | Told so, and you stay where you are                                                                       |
| No empty slot for the book and map                    | A message says to use the plaza's guidebook stand, or **Get book and map** in the menu, once there's room |
| A book link points to a file an update removed        | `That file is no longer in this city`, and the book is brought up to date                                 |
| The Back city was deleted                             | Back goes to the city before it, or disappears if there is none; Home still works                         |
| The home portal was destroyed                         | Home still works, because it goes to a place, not to a portal                                             |
| The player disconnects while a portal loads           | The city finishes; the portal is ready when they return                                                   |
| Many players request cities at once                   | One load per player, two at a time per server; the rest see their place in line **(call)**                |

## 7. Playing nicely with other worlds and mods

- Everything is named under `codecity:`.
- Every city is its own world, separate from yours and from every other city. The mod never changes how other worlds generate, and outside its cities it never places or removes blocks.
- It doesn't use Nether portal blocks or change Nether portals.
- The gem is a standard item with a custom look, and the portal's glow, light and labels are sent to players rather than saved in the world. Removing the mod therefore leaves plain amethyst frames, ordinary items and blank city maps behind.
- To remove it safely, players leave the cities first, then remove CodeCity **but keep Fabric API installed**. Fabric API is what lets a world open when one of its dimensions is missing; without it the world can fail to load. The README and Modrinth page will say so.
- What happens to a player who logged out inside a city when the mod is removed is unconfirmed. A test covers it, and the README will report the result.
- Only players pass through portals. Animals, carts and dropped items don't, unless a setting allows them **(call)**. This is the one deliberate difference from how a Nether portal carries things.

## 8. Rules inside cities

Cities are **look, don't touch**: players can't break or place blocks there unless an operator allows it **(call)**. A refresh rewrites buildings, so anything a player built would be destroyed without warning. The normal world is unaffected.

Doors, signs, the Home portal and the guidebook stand still work. Your game mode never changes. The only change to your inventory is the guidebook and map, which use empty slots. The book is taken back when you leave, and the maps are yours to keep.

## 9. Privacy and safety

- The repo URL is sent to the configured CodeCity server, `https://codecity.io` by default. Nothing about players or the world is sent.
- **Private repos:** run CodeCity on your own computer and set its address in the CodeCity menu. Folder paths are then accepted, but only from server operators and only when that address is on the same machine, so a guest can't browse the host's files.
- The mod never handles git passwords or tokens. An `https://` URL containing a username or password is refused before being sent.
- `file://`, `ssh://`, `http://` and every other address type are refused. This matters because CodeCity itself currently accepts `file://`, which would let a guest get around the operators-only rule for local folders.
- An operator can limit cities to an approved list of hosts or owners.
- Text from repos (file names, commit messages) is shown as plain text, never run as commands or links.

## 10. Menus and settings

Thalida wants everything possible to be done through UI. Nobody should need to edit a file or learn a command.

**Opening the menu:** from a CodeCity button on the pause screen, or by right-clicking with a CodeCity Gem in hand away from a portal frame.

```
┌─────────────── CodeCity ───────────────┐
│  You're in: thalida/codecity           │
│  [ Go home ]        [ Refresh city ]   │
│  [ Visit another repo ]                │
│  [ Back to react ]                     │
│  [ Find a file or folder… ]            │
│  [ Get book and map ]                  │
│  [ Cities ]         [ Settings ]       │
└────────────────────────────────────────┘

┌─────────── Settings: Buildings ────────┐
│  Tallest building   ──────●──  64      │
│  Fades after        ───●─────  90 days │
│  Grime              [ On ]             │
│  Cracks and vines   [ On ]             │
│  [ Apply ]  [ Reset to CodeCity ]      │
└────────────────────────────────────────┘
```

**Just about everything is a setting (Thalida's decision),** as in CodeCity. There are two kinds:

- **My settings** affect only you, and anyone can change them.
- **World settings** affect everyone, because all players share the same blocks. Operators change them.

| Page                | What's there                                                                         | Kind  |
| ------------------- | ------------------------------------------------------------------------------------ | ----- |
| Main                | Home, visit another repo, Back, refresh, find a file or folder, get the book and map | –     |
| Cities              | Every city with its size and last update; visit or delete (operators)                | –     |
| **My settings**     | Book, map, floating text, fireflies, pictures (section 10.1)                         | Mine  |
| Buildings           | Heights, ageing, windows, grime, pictures and binary patterns                        | World |
| Colours             | The colour family for each file type                                                 | World |
| Streets             | Widths, spacing, road names, ground slab                                             | World |
| Trees and fireflies | Sizes, growth, colours, density, motion                                              | World |
| Island              | Shape, size, grass                                                                   | World |
| Gem, name and sky   | Gem shape, colours and motion; repo name and beam; sky and haze                      | World |
| City style          | Architecture, eras, weathering and every extra (section 10.1)                        | World |
| Portals and travel  | Section 10.1                                                                         | World |
| City rules          | Section 10.1                                                                         | World |
| Server              | Section 10.1                                                                         | World |

The Buildings to Gem pages hold every CodeCity setting marked **Same** or **Adapted** in section 15 that still has something to change. Settings marked **Built in** have one fixed value that good-looking buildings depend on, so players and operators never see them (Thalida's decision).

- In a single-player world you are the operator, so everything is available.
- World settings apply to every city in that world **(call)**. Each world keeps its own. My settings are remembered per player in each world.
- For CodeCity's settings, the names, ranges, defaults and explanations come from CodeCity itself, so sliders match the web app. The mod's own settings are declared the same way. Hovering over any setting shows its tip.
- Changed settings are marked, and each page can be reset on its own.
- Nothing changes until **Apply**. My settings and rules then take effect at once. When a setting changes blocks, cities re-render the way a refresh does, with the plaza as the first place you see it. Cities nobody is in update when next visited.
- The menu warns before a change that would rebuild whole cities. **Reset to CodeCity** restores CodeCity's defaults, and on the mod's own pages the button is **Reset**.
- Sliders move in whole blocks, so every choice can actually be built. Floors stay 4 blocks tall, buildings are 18 to 48 blocks wide, and the smallest building has 2 floors so there is room for a roof. The kit of parts relies on all three, so none has a slider. Heights go up to 200 floors, which the dimension is tall enough for.
- Colours are picked from the available block families, shown by name and in their colour, because a free colour picker would offer colours Minecraft doesn't have.

**Commands** exist only as a backup for each menu action, for server consoles and for getting unstuck: `/codecity` opens the menu, and `/codecity home`, `goto`, `refresh`, `list`, `visit` and `delete` do the same as their buttons.

### 10.1 The mod's own settings

Defaults are the behaviour described in the rest of this document **(call)**.

| Page                   | Setting                                                                                 | Default                 |
| ---------------------- | --------------------------------------------------------------------------------------- | ----------------------- |
| **My settings**        | Get the guidebook on arrival                                                            | On                      |
|                        | Get a map on arrival                                                                    | On                      |
|                        | Map opens on: around me, or the whole city                                              | Around me               |
|                        | Map distance: how far the around-me view reaches                                        | 500 blocks              |
|                        | Map shows: me, other players, plaza, chosen place                                       | All on                  |
|                        | Show me on other players' maps                                                          | On                      |
|                        | See fireflies, street and building names, the floating repo name, close-up pictures     | All on                  |
|                        | How near I must be to see names, fireflies and pictures                                 | Tuned for speed         |
| **City style**         | Architecture                                                                            | On                      |
|                        | Most eras to look for                                                                   | 4                       |
|                        | Which style each era uses                                                               | Oldest to newest        |
|                        | Weathering: cracks, moss, cobwebs, tarnished copper, dead lamps, each on or off         | All on                  |
|                        | Extras: street furniture, crossings, island plants, waterfalls, lookout, each on or off | All on                  |
|                        | Tree shapes: natural or CodeCity's plain round                                          | Natural                 |
|                        | Deepest island underside                                                                | 96 blocks               |
|                        | Most trees in a city                                                                    | 5,000                   |
| **Portals and travel** | Who can light portals: everyone or operators                                            | Everyone                |
|                        | Who can change a portal: its owner and operators, or everyone                           | Its owner and operators |
|                        | Wait before travelling                                                                  | Same as Nether portals  |
|                        | Animals, carts and items can go through                                                 | Off                     |
|                        | Give the gem back when a portal closes                                                  | On                      |
|                        | Jumping from the book, signs and menu                                                   | On                      |
| **City rules**         | Players can build and break                                                             | Off                     |
|                        | Monsters, hunger, fall damage, fighting between players, each on or off                 | All off                 |
|                        | Keep items if you die                                                                   | On                      |
|                        | Who can update a city: everyone or operators                                            | Everyone                |
| **Server**             | Guidebooks and maps allowed at all                                                      | On                      |
|                        | CodeCity address                                                                        | `https://codecity.io`   |
|                        | Approved hosts and owners                                                               | Any                     |
|                        | Cities loading at once                                                                  | 2                       |
|                        | Largest picture file                                                                    | 10 MB                   |

- A world setting always wins: if an operator turns fireflies off, nobody sees them, whatever their own settings say.
- Turning on **Players can build and break** shows a warning first: updating the city rewrites its buildings and destroys what players made there.
- With monsters on, they appear only in dark places outdoors, never on the plaza. It is always night in a city, so this makes unlit streets dangerous.

**What stays fixed, and why:**

| Fixed                                                 | Why                                                                                 |
| ----------------------------------------------------- | ----------------------------------------------------------------------------------- |
| 1 block = 4 CodeCity units, and 4-block floors        | Every building part is made for that size. Building sizes themselves are adjustable |
| Portal frame sizes                                    | They follow the Nether portal rules                                                 |
| Refused address types, and the rule for local folders | Turning these off would put the host's files at risk                                |
| No automatic updates                                  | Thalida's decision (section 5.1)                                                    |
| The height of a city's world                          | Changing them would break cities that already exist                                 |
| The plaza                                             | It is one fixed build, sized so everything fits (section 3.3)                       |
| Left-out CodeCity settings                            | They control things Minecraft doesn't have, such as bloom                           |

## 11. How it is built

### 11.1 Platform

- Fabric, for Minecraft Java 26.4.x, one downloadable file **(call)**. NeoForge for this version is still in beta.
- **Everyone who enters a city has the mod**, on shared servers too (Thalida, 2026-12-25). The host decides what is in a city, and each player's game draws the sky and the file icons. So the mod may bring its own pictures and drawing. Notes below about players without the mod are from before this decision and no longer hold anything back.
- It lives in the CodeCity repo under `minecraft/`, because it shares the layout rules, defaults and test data **(call)**. It has its own version number and its own CI job, which runs only when it or the shared rules change. It uses the repo's licence, AGPL-3.0.

**Constraints confirmed from Fabric, Mojang and wiki sources (26.4.1):**

- **Nothing new in synced registries.** A new block, item, entity type, sound, command argument type or game rule would disconnect players without the mod. Settings are therefore stored by the mod itself rather than as game rules, commands use vanilla argument types, and the gem is a vanilla item with a custom name, an existing vanilla model and a hidden `custom_data` tag.
- **The forms and menus are vanilla dialogs**, which offer text boxes, switches, choice buttons and sliders. The pause-screen button uses the vanilla tag for adding dialogs there. Input is returned through a `dynamic/custom` click. Fabric API has no event for this yet, so it needs one small mixin on `ServerCommonPacketListenerImpl.handleCustomClickAction`. The text box must raise its default 32-character limit; the mod allows 512. All input is untrusted and checked on the server. Vanilla shows a small warning icon on every server-sent form, which can't be removed.
- **Per-player labels, portals and close-up pictures** use packet-only entities. Polymer Virtual Entity is the established library for this and can be bundled if it supports the target version.
- **The guidebook** is a vanilla written book. Its links use the same `custom` click as the forms, or fall back to the `/codecity` commands; which one works best inside a book is tried early. Repo text in it is always plain text, and only the mod creates links.
- **The city map** is a vanilla map item whose picture and markers the mod sends itself, separately to each player. It uses its own range of map numbers so it never touches a world's real maps. It relies on the same technique as the close-up pictures, so the same early test covers it.
- **Biomes are data**, so players without the mod receive the city's own grass, leaf, sky and fog colours. How well leaf colour can vary from tree to tree must be tried early; if it blends badly, trees use fixed leaf blocks instead.
- **Close-up pictures** are map images in packet-only item frames. This is unproven here, so a small test comes before the feature. If it fails, buildings keep the block version of each picture.
- **The dimension is taller than normal**, 1,024 blocks with the ground 128 above the bottom. Minecraft allows up to 4,064.
- **Each city's world is made while the game runs.** Minecraft has no public way to do this, so two small accessors reach the server's list of worlds, and the mod builds a city's world the way Minecraft builds its own extra dimensions. The look of the sky and the biome ship as data files inside the mod. The custom chunk generator is something players' games never need to know about.
- **Tools:** Java 25, Fabric Loom, Mojang names. Exact versions are pinned when work starts.

### 11.2 Parts

Each part has one job and can be tested alone. The first three don't depend on Minecraft.

| Part                   | Job                                                                                                                    |
| ---------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| **CodeCity client**    | Turns a repo URL into a scan: progress, errors, timeouts, fingerprint checks                                           |
| **Layout**             | Scan + settings → streets and buildings. A Java version of `app/src/city/layout/`                                      |
| **City model**         | Layout + scan → everything drawn: ages, colour family, windows, grime, trees, signs                                    |
| **Architecture**       | The kit of parts, the assembler that joins them, and the weathering applied on top                                     |
| **Block renderer**     | For any chunk of a city, says exactly which blocks belong there. Same input, same answer, every time                   |
| **City store**         | Saves each city's scan, layout, version and location with the world                                                    |
| **City worlds**        | Opens a world for each city and gives its new chunks their blocks from the renderer; empty sky elsewhere               |
| **Refresher**          | Checks for changes, compares old and new blocks, applies differences gradually                                         |
| **Portals**            | Frames, gem, labels, who can change what                                                                               |
| **Menus and settings** | Every form and menu, built from one list of settings: CodeCity's exported ones plus the mod's own; permissions; saving |
| **Travel**             | Home, Back trail, safe landing, per player                                                                             |
| **City life**          | Signs' details, gem, fireflies, decorations, protection                                                                |
| **Pictures**           | Fetches images and binary patterns, makes the block and map versions, sends maps to nearby players                     |

The block renderer being a pure function is what makes the rest simple. New areas, refreshes and out-of-date areas all ask the same question, "what should be here?", so they can't disagree. It also means a city costs nothing until someone walks into it.

### 11.3 Where cities go

**Each city is its own world (Thalida's decision),** named `codecity:city/<number>`, with the gem at its centre. Nothing is next door, so a city can grow as much as it needs.

**There is no size limit (Thalida's decision).** Only two things can stop a city: the edge of a Minecraft world, about 30 million blocks from the gem, and the computer's memory. A test repo with 40,000 files all in one folder, the worst shape there is, reaches about 120,000 blocks.

A city's world is made on its first visit and opened again whenever the server starts, so a player who logged out in a city comes back to it. A deleted city's number is not reused.

### 11.4 Saved data

- Per save: the list of cities and their numbers, and the settings.
- Per city: repo and branch, the trimmed scan, the finished layout, the era and edit-group dates, the block version of each picture, and a version number. The layout is saved rather than recalculated, so updating the mod can't leave a half-explored city mismatched.
- Per chunk: the city version it was drawn from. A mod update that changes how blocks are drawn counts as a new version and redraws the same way.
- Per portal: position, direction, opening size, destination repo and branch, owner.
- Per city, also: its whole-city map picture, kept even if the city is deleted.
- Per player: home place, Back trail, and My settings.

## 12. How we'll know it works

- **Same city as the web app.** The TypeScript layout produces test files for several repo shapes, including the existing 2,000, 10,000 and 30,000-file cases. The Java layout must match every position to 0.0001 units, with and without the reserved start area. Without it, the web app's existing layout tests must not change. With it, nothing may touch the reserved space. If someone changes the TypeScript rules without updating the mod, CI fails.
- **Every setting accounted for.** CI fails if CodeCity gains or loses a setting that section 15's list, kept as a data file in the mod, doesn't cover.
- **Pictures.** Damaged, huge, wrongly named and unsupported files show the placeholder, and never stall or crash the game.
- **Eras and edit groups.** Fixed test histories cover steady work, one burst, two bursts, a many-year gap, and new files after a long silence.
- **Real blocks.** Every block named in the kit exists in the Minecraft version being built for, copper is always waxed, and no cobweb blocks a door, stair or path.
- **Same looks.** Window, lit-window and grime amounts match CodeCity's fractions within a small tolerance.
- **Name order.** Files with accents, capitals, numbers and symbols sort the same in both, because sort order decides position.
- **In-game automated tests** for: lighting and breaking portals at the smallest, largest and uneven sizes, without corners, sharing a frame, and just outside the size limits; Home from another dimension; Home after five hops; blocked home; Back with and without a trail, after a restart, and past a deleted city; two players going home to different places through the same portal; a new city becoming ready without moving the player until they press Go; refreshing with someone inside a changing building; restarting mid-refresh; city protection; the book and map arriving, switching city, surviving death and a restart, and a full inventory staying untouched; the book being taken back, and maps kept, by every way of leaving; a map in an item frame at home changing after an update.
- **Adding and removing the mod** on a copy of an existing world, confirming other dimensions are unchanged.
- **Offline**, with a fake CodeCity server that is slow, down, or returns errors.
- **Settings.** An automated test fails if any setting is missing from the menus, has no tip, or changes nothing. My settings never affect another player, and world settings always win.
- **Menus.** Every page opens and saves on a game without the mod, and players who aren't operators can't change settings even by faking a menu reply.
- **By eye.** The sample street first, then side-by-side screenshots of the codecity repo on the web and in Minecraft, reviewed with Thalida.
- **Speed**, on this Mac with the codecity repo: the portal is ready within 15 seconds of the scan arriving, and the game keeps 20 ticks per second while walking and refreshing.

## 13. Order of work

**Thalida approves everything first.** Anything a player sees or uses is made as a small sample to try in Modrinth, changed until Thalida says yes, and only then built into the full mod. This covers buildings, trees, signs, the gem, the island, the sky and light, portals, the guidebook, the map and the menus. Behind-the-scenes work, such as saving and bug fixes, doesn't wait.

**Research comes before each sample (Thalida's request).** For buildings, roads, trees and everything else a player sees, first study good builds and tutorials: how they are constructed and which blocks they use. Thalida approves the examples, rules and blocks, and only then is the sample built. Designs take inspiration and never copy. Building outsides come first ([research](../research/2026-12-23-minecraft-buildings/README.md)), the road is next.

1. The reserved start area in CodeCity's layout (done). Then the scan client, the Java layout and matching tests. No Minecraft yet.
2. City worlds and one plain city: streets, sized and coloured buildings.
3. **Sample street** in the four styles, with its lamps, paving, signs, trees from sapling to ancient with their fireflies, a media building, a binary building and a vacant lot, reviewed with Thalida and adjusted until it feels right.
4. Portals, the form, the Home portal, and the guidebook with its jumps, visiting another repo and Back.
5. Full city look: architecture everywhere, windows, grime, trees, island, gem, signs, pictures, the History chapter and the city map. The map-image and leaf-colour tests come first.
6. Refresh, including several players, and the settings menus.
7. Extras: moss, vines, cobwebs, street furniture, fireflies.
8. Hardening, README, and a file ready for Modrinth.

Publishing on Modrinth is Thalida's decision and happens separately.

## 14. Left to the builder

Small details the builder picks a first version of. Anything a player sees or uses still goes to Thalida as a sample before it's built into the full mod (section 13).

- **Exact shades:** which block stands for each step of a file type's colour, such as which yellow. Section 4.17 sets the other materials.
- **Menu wording:** the exact words on buttons and messages.
- **Saving:** how a city is stored on disk.
- **Building speed:** how many blocks to place at a time, so the game doesn't lag.
- **Code structure:** how the mod's code is organised inside.

## 15. Every CodeCity setting, accounted for

Checked against every file in `app/src/state/settings/fields/`. **Same** means the rule carries over at Minecraft's block size. **Adapted** means the idea is kept but shown differently. **Built in** means the mod fixes the value and the menu doesn't offer it. **Left out** means it has no effect in the mod.

| Group                       | Same                                                                                                                                                                                                                  | Adapted                                                                                                                                                                                                                                                              | Left out                                                                                                                                                                                                                        |
| --------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Building size**           | `MAX_FLOORS`, `FULL_HEIGHT_LINES`, `FULL_WIDTH_KB`, `DISTANCE_FROM_ROAD`, `DATA_HEIGHT_RATIO`                                                                                                                         | **Built in:** `MIN_WIDTH` 12 blocks, `MAX_WIDTH` 32 blocks, `MIN_FLOORS` 2, `FLOOR_HEIGHT` 4 blocks; `EMPTY_SLAB_FLOORS` has no effect, because empty files are lots                                                                                                 | –                                                                                                                                                                                                                               |
| **Building colour**         | `HALF_LIFE_DAYS`, `HUE_EXT_MAP`                                                                                                                                                                                       | `SATURATION_MIN`, `SATURATION_MAX`, `LIGHTNESS_MIN`, `LIGHTNESS_MAX` become the three colour steps                                                                                                                                                                   | –                                                                                                                                                                                                                               |
| **Walls and windows**       | `GAP_BASE_THRESHOLD`, `GAP_AGE_BONUS`, `LIT_FRESHNESS_EXPONENT`, `GRIME_ENABLED`, `GRIME_INTENSITY`, `GRIME_COVERAGE`, `WINDOW_COLS_MAX`, `WIDTH_PER_WINDOW_COL`                                                      | Drawn by the kit of parts: `WINDOW_WIDTH_FRAC`, `WINDOW_HEIGHT_FRAC`, `WINDOW_MARGIN_FRAC`, `DOOR_HEIGHT_FRAC`, `DOOR_WIDTH_FRAC`, `SLAB_HEIGHT_FRAC`, `ROOF_BORDER_FRAC`, `SLAB_LIGHTNESS_DELTA`, `DOOR_LIGHTNESS_DELTA`, `UNLIT_LIGHTNESS_DELTA`, `DIM_GLOW_COLOR` | `WINDOW_EMISSION`                                                                                                                                                                                                               |
| **Pictures and patterns**   | `MEDIA_ENABLED`, `MEDIA_SIDE_MARGIN_FRAC`, `MEDIA_BOTTOM_OFFSET_FLOORS`, `DATA_ENABLED`                                                                                                                               | `MEDIA_PLACEHOLDER_COLOR`, `DATA_COLOR` use the nearest block                                                                                                                                                                                                        | `MEDIA_EMISSION`, `DATA_EMISSION`                                                                                                                                                                                               |
| **Hover and selection**     | –                                                                                                                                                                                                                     | `BUILDING_TRANSITION_MS`: buildings rise floor by floor                                                                                                                                                                                                              | `OUTLINE_WIDTH`, `OUTLINE_HOVER_COLOR`, `OUTLINE_HOVER_OPACITY`, `OUTLINE_SELECTED_OPACITY`, and the fading of distant buildings: `DETAIL`, `OUTLINE`, `BODY_OPACITY` and `OUTLINE_OPACITY` for `DEFAULT` and `LEVEL1`–`LEVEL4` |
| **Streets**                 | `TIERS`, `BUILDING_GAP`, `STREET_GAP`, `ROOT_END_PAD`, `PARENT_JOIN_PAD`, `LABEL_HEIGHT_FRAC`, `LABEL_FILL`                                                                                                           | `ASPHALT_COLOR`, `SIDEWALK_DEFAULT` use the nearest block; `LABEL_STROKE` is a dark shadow                                                                                                                                                                           | `SIDEWALK_HOVER`, `SIDEWALK_SELECTED`, `LABEL_STROKE_WIDTH_FRAC`, `PATH_LINEWIDTH_PCT`, `PATH_OPACITY`, `HOVER_PATH_COLOR`, `HOVER_PATH_OPACITY`                                                                                |
| **Trees**                   | `ENABLED`, `CITY_CLEARANCE_PERCENT`, `CITY_CLEARANCE_LIMITS`, `DENSITY_FALLOFF`, `EDGE_INSET_PERCENT`, `EDGE_INSET_LIMITS`, `MIN_HEIGHT`, `MAX_HEIGHT`, `HALF_LIFE_DAYS`, `MIN_WIDTH`, `MAX_WIDTH`, `WIDTH_AGE_FLOOR` | `COLOR_BUSY_DAY`, `COLOR_SOLO_DAY` tint the leaves in steps; `TRUNK_COLOR`, `TRUNK_RADIUS_FRAC`, `TRUNK_HEIGHT_FRAC`, `CANOPY_TRUNK_OVERLAP_FRAC` follow the growth stage                                                                                            | `SHADING_STRENGTH`, `OUTLINE_WIDTH`, `OUTLINE_HOVER_COLOR`, `OUTLINE_HOVER_OPACITY`, `OUTLINE_SELECTED_OPACITY`                                                                                                                 |
| **Fireflies**               | `ENABLED`, `ORBIT_SPEED`, `BOB_AMPLITUDE`, `BOB_SPEED`, `PULSE_AMPLITUDE`, `PULSE_SPEED`, `FLICKER_AMOUNT`                                                                                                            | `SCALE_MIN`, `SCALE_MAX` are shrunk to about a quarter; `ORBIT_RING_ENABLED`, `ORBIT_RING_THICKNESS`: rings show when you right-click the tree                                                                                                                       | `EMISSION_STRENGTH`                                                                                                                                                                                                             |
| **Island**                  | `SIDES`, `IRREGULARITY`, `TIERS`, `ROUNDNESS`, `GRASS_THICKNESS`, `GROUND_BUFFER_PERCENT`, `GRASS_COLOR`                                                                                                              | `ENABLED` stays on, because players need ground; `DEPTH` is squashed; `GRASS_SIDE_COLOR`, `ROCK_COLOR`, `GRASS_TEXTURE`, `GRASS_PATCH_SIZE`, `ROCK_TEXTURE`, `ROCK_PATCH_SIZE` choose and mix blocks                                                                 | `HEMI_SKY_COLOR`, `HEMI_GROUND_COLOR`                                                                                                                                                                                           |
| **Ground slab**             | `ENABLED`, `HALO_WIDTH`, `CORNER_RADIUS`                                                                                                                                                                              | `COLOR` uses the nearest block                                                                                                                                                                                                                                       | –                                                                                                                                                                                                                               |
| **Gem**                     | `SIDES`, `FACE_1`–`FACE_8`, `RADIUS_AS_STREET_FRAC`, `MIN_RADIUS`, `ROTATION_SPEED`, `BOB_FREQUENCY`, `BOB_AMPLITUDE_FRAC`, `GLOW_ENABLED`, `GLOW_ANIMATE_COLORS`, `GLOW_CYCLE_PERIOD_SECONDS`                        | `BODY_OPACITY`, `EDGE_COLOR` use glass and white edging; `GLOW_INNER_SCALE`, `GLOW_INNER_OPACITY`, `GLOW_OUTER_SCALE`, `GLOW_OUTER_OPACITY` become one soft glow                                                                                                     | `GLOW_EMISSION`, `HOVER_SCALE`, `SCALE_LERP_SPEED`                                                                                                                                                                              |
| **Repo name**               | `ENABLED`, `HEIGHT_PCT`, `FONT_SIZE`, `OPACITY`, `TEXT_COLOR`, `BEAM_COLOR`                                                                                                                                           | –                                                                                                                                                                                                                                                                    | `ANIMATION_SPEED`                                                                                                                                                                                                               |
| **Sky and haze**            | `SKY_COLOR`, `STARS_ENABLED`, `STARS_DENSITY`, `AURORA_ENABLED`, `AURORA_INTENSITY`, `FOG_ENABLED`, `FOG_COLOR`                                                                                                       | `FOG_INTENSITY` sets how near the haze begins                                                                                                                                                                                                                        | `FOG_HEIGHT_FRAC`                                                                                                                                                                                                               |
| **Effects**                 | –                                                                                                                                                                                                                     | –                                                                                                                                                                                                                                                                    | Selection rainbow: `SPEED`, `SATURATION`, `LIGHTNESS`. Bloom: `ENABLED`, `STRENGTH`, `RADIUS`, `THRESHOLD`                                                                                                                      |
| **Live updates**            | –                                                                                                                                                                                                                     | `ENABLED` and `POLL_SECONDS` are replaced by **Update this city** in the guidebook                                                                                                                                                                                   | –                                                                                                                                                                                                                               |
| **Timeline**                | –                                                                                                                                                                                                                     | –                                                                                                                                                                                                                                                                    | `INDEX_WEIGHT`, and deleted-file ruins: `ENABLED`, `BUILDING_OPACITY`, `STUB_HEIGHT`, `DESATURATION`, `X_ENABLED`, `X_COLOR`, `X_WIDTH`, `ROAD_COLOR`, `SIDEWALK_COLOR`                                                         |
| **Camera and landing page** | –                                                                                                                                                                                                                     | –                                                                                                                                                                                                                                                                    | `ELEVATION`, `AZIMUTH`, `DISTANCE`, `ROTATE_SPEED`; you are the camera                                                                                                                                                          |

The syntax and colour themes only affect the web app's panels, so they don't apply.

## 16. Every part of CodeCity's rendering code, accounted for

Checked against every folder in `app/src/city/`, including what no setting controls.

| Folder                                 | What it draws or does                                                                                                | Where it is here                                                                        |
| -------------------------------------- | -------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| `components/buildings`                 | Walls, windows, doors, roofs, icons, colours, ageing, pictures, binary patterns, growing in, hover ghost and outline | 4.3–4.5, 4.9, 4.16; growing in is 5.2; hover effects left out                           |
| `components/streets`                   | Sidewalks, roads, rounded ends, road names, hover tints                                                              | 4.6, 4.8; hover tints left out                                                          |
| `components/trees`                     | Trees and where they stand, hover outline                                                                            | 4.7; outline left out                                                                   |
| `components/fireflies`                 | Orbs, orbits, rings, author colours                                                                                  | 4.7                                                                                     |
| `components/gem`                       | Gem, white edges, two halos, spin, bob, colour cycle                                                                 | 4.11                                                                                    |
| `components/repoLabel`                 | Floating name, beam, pulse, scan lines                                                                               | 4.11; scan lines left out                                                               |
| `components/island`                    | Outline, grass, rim, rock, patches                                                                                   | 4.15                                                                                    |
| `components/footprint`                 | Dark ground round everything                                                                                         | 4.3                                                                                     |
| `components/sky`                       | Night, stars, aurora                                                                                                 | 4.11                                                                                    |
| `components/pathLine`                  | Rainbow line to a selection                                                                                          | Left out, 4.14                                                                          |
| `layout`                               | Where everything goes and how big it is                                                                              | 4.2, 4.6, 11.2                                                                          |
| `interaction`                          | Hovering, clicking, hover text                                                                                       | Signs, 4.8                                                                              |
| `render`                               | Camera, glow pass, frame timing                                                                                      | Your own eyes; glow left out                                                            |
| `timeline`                             | Replaying history, ruins of deleted files, unmeasured files                                                          | Not in the first version, section 1. An unmeasured file would get an ordinary empty lot |
| `utils`, `constants`, `state`, `types` | Haze, sunlight, ageing curve and shared plumbing                                                                     | 4.4, 4.11, 11.2                                                                         |
| `capture`                              | Screenshots for the README                                                                                           | Doesn't apply                                                                           |
