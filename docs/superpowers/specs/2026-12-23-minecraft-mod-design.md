# CodeCity for Minecraft: design

**Status:** reviewed, waiting for Thalida's approval
**Date:** 2026-12-23

Items marked **(call)** are choices Claude made. Everything else came from Thalida or from how CodeCity already works.

## 1. What this is and why

A Minecraft mod that turns any git repo into a city you can walk around in. You build a portal, give it a repo URL, and step through into that repo's CodeCity: the same streets and the same buildings in the same places as the web app, built from Minecraft blocks.

It is for **wandering and exploring, with a basic understanding of the code**. You should come away knowing which folders are big, which files are huge, what is fresh and what is neglected. It is not a code reader.

### Goals

- The city is recognisably *the same city* as codecity.io shows for that repo.
- CodeCity's existing rules and settings decide how things look. The mod adds Minecraft richness on top; it does not replace those rules.
- It has the feel of a real, polished city: older files in Victorian buildings, newer ones in modern buildings.
- Portals take you from the normal world to a repo, from repo to repo, and reliably home.
- Cities refresh when the repo changes, including with several players inside.
- It runs from the Modrinth App on Windows, Mac and Linux, and friends can join without installing it.
- It is safe to add to an existing world and alongside other mods.

### Not in the first version

- Reading or editing file contents in the game.
- The timeline (scrubbing through history).
- Real images on image-file buildings, and byte-pattern art on binary files.
- Building inside cities (section 8 explains why).
- Phones and consoles.

### What would make this a failure

- Getting stranded in a city, or losing anything in your normal world.
- A city that looks like a generic Minecraft town instead of CodeCity, or like plain coloured boxes instead of a real city.
- The game freezing while a city loads or refreshes.

## 2. Approaches considered

| | Approach | Trade-off |
|---|---|---|
| **A (chosen)** | The mod asks a CodeCity server for the repo scan, then does the layout itself | Layout rules exist in TypeScript and Java, so shared tests must keep them matching |
| B | The CodeCity server also does the layout | One set of rules, but the live service needs new code first |
| C | The mod clones and scans repos itself | Doesn't need codecity.io, but duplicates the scanner too |

Thalida chose A. It needs no change to the live site.

## 3. The whole experience

### 3.1 Making a portal

1. Craft a **CodeCity Gem**: one ender pearl surrounded by eight amethyst shards **(call)**.
2. Build an upright amethyst-block frame, 4 wide and 5 tall, with a 2 × 3 opening **(call)**. Corners are optional, as with Nether portals.
3. Right-click the frame with the gem. The gem is used up, the frame wakes with a soft glow, and the input form opens.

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

**Changing it:** right-click the lit frame again. The form also shows the current repo, when it was last updated, and a **Refresh** button. Only the player who lit the portal, or a server operator, can change where it goes **(call)**. Anyone can walk through.

**Closing it:** break any frame block. The portal closes and drops the gem.

### 3.3 Arriving

You step in and appear on the **plaza** at the start of the repo's main street, facing down it, beneath the floating CodeCity gem and the repo's name. The portals sit along the plaza edge:

```
          ◆ thalida/codecity ◆
   [ Home ]   [ Back ]   [ New ]   ▤ update board
  ═══════════ main street ═══════════►
```

| Portal | Goes to | When it shows |
|---|---|---|
| **Home** | The exact spot where you left the normal world | Always |
| **Back** | The city you came from | Only if you came from another city |
| **New** | Any repo: right-click it to open the form | Always |

Each player sees their own Home, Back and New destinations, even when standing side by side. One player choosing a repo on New never redirects anyone else. New goes blank again after you use it or leave.

### 3.4 Exploring

- **Street signs** at each junction name the folder. CodeCity's road labels also appear as large text lying on the road.
- **Building signs** by each door show the file name, language and line count.
- **Right-click a building sign** for details: full path, lines, size, created, last changed.
- **Right-click a street sign** for the folder's file count, total size and most common languages.
- **Right-click a tree trunk** for that commit's message, authors and date.
- **Jump to a folder.** Large cities are too long to walk, so a street sign's details include buttons for its parent folder and largest subfolders. `/codecity goto <path>` jumps to any folder or file **(call)**.
- **Go inside** ordinary buildings. Every floor is a real floor, joined by ladders.
- Nothing can hurt you in a city: no monsters, hunger, fall damage or fighting between players **(call)**. Falling off the island puts you back on the plaza. If something still kills you, such as a command, you keep your items and return to the plaza with Home intact.

### 3.5 Hopping between repos

Using New or Back takes you to the other city's plaza. Back works like a browser's back button: each use goes one city further back, and it disappears at the first city.

### 3.6 Getting home

- Home returns you to the exact place and facing from which you last entered CodeCity from any other dimension.
- If that spot is now blocked or dangerous, you land at the nearest safe place. If there is none, you go to your normal respawn point.
- Leaving by any route clears the Back trail, so the next trip starts fresh.
- `/codecity home` always works while you are in a city.
- If you log out in a city you log back in there, with Home still remembered.

## 4. How a city looks

### 4.1 Rule: CodeCity decides, Minecraft decorates

All sizes, positions, colours and ages come from CodeCity's settings. The defaults are exported from the TypeScript source into a file the mod reads, so nobody copies numbers by hand.

Players change these settings **in the game**, through menus (section 10). A CodeCity setting with no Minecraft equivalent, such as bloom or outline thickness, isn't shown.

### 4.2 Scale

**1 block = 4 CodeCity units.** With default settings:

| Thing | CodeCity | Minecraft |
|---|---|---|
| One floor | 16 | 4 blocks |
| Tallest building (64 floors) | 1024 | 256 blocks |
| Building width | 16–128 | 4–32 blocks |
| Street width | 32–128 | 8–32 blocks |
| Gap between buildings | 8 | 2 blocks |
| Commit tree height | 32–128 | 8–32 blocks |

Measured on real repos: codecity is 772 buildings over about 1,660 × 1,410 blocks, and its tallest tower is 200 blocks. A 13-file repo is about 150 × 155 blocks.

Rounding is applied to each shape's *edges*, never to its size, so shapes that don't overlap in CodeCity can't overlap in Minecraft.

### 4.3 What maps directly

| CodeCity rule | In Minecraft |
|---|---|
| Folder → street, wider with more descendants | Same position and width; dark asphalt with lighter sidewalks |
| Lines → floors, bytes → width | Same |
| Extension → hue | Hue family, see 4.4 |
| Last edited → vivid to dim (90-day half-life) | Vivid, muted or faded block, see 4.4 |
| Last edited → more missing windows | Same fractions (25%, up to 75%) |
| Last edited → fewer lit windows (exponent 2) | Same fraction, using light-giving blocks behind glass |
| Creation date → lit windows turn amber | Cool light for newer files, amber light for older |
| Creation date → vertical grime streaks from the roof (up to 55% of bands) | Same coverage, using darker blocks that thin out going down |
| Floor-slab lines, roof border, dark door facing the street | Same |
| Empty file → flat slab | One thin slab |
| Binary file → sealed, windowless block | Same; you can't go in |
| Image or video → building shaped by its aspect ratio | Same shape, with a blank framed screen |
| Dark footprint around the city | Dark border blocks |
| Floating island: grass top, rock underside | Same outline; depth is reduced, see 4.7 |
| Commit → tree; oldest nearest the gem | Same |
| Older commit → taller tree (30-day half-life) | Same |
| More files changed → wider canopy | Same |
| Busy day → dark green; solo day → brown | Matching leaf colours |
| Author → firefly circling their commit's tree; size grows with commits | A drifting light near the trunk, see 4.7 |
| Gem floating over the main street, turning and bobbing | Same |
| Holographic repo name with a light beam | Large floating text and a beam |

### 4.4 Colours

Matching each colour to the numerically nearest block was tested and **does not work**. A Python building goes yellow, then green, then black as it ages, and most old files end up black.

Instead, each hue belongs to a colour family with three hand-picked steps that keep the hue recognisable:

| CodeCity recency | Roughly | Step |
|---|---|---|
| 0.6 and up | edited within 60 days | Vivid, such as concrete |
| 0.25–0.6 | 60 to 270 days | Muted, such as a darker or softer block of the same hue |
| below 0.25 | older | Faded, such as terracotta |

There are twelve families, one per 30° of hue **(call)**. Languages with similar hues, such as Python (52°) and JavaScript (45°), can look alike; the signs settle it. The mapping lives in one data file so it can be tuned by eye without changing code.

### 4.5 Architecture: a city built over time

Thalida wants a real, polished city where older buildings look older. CodeCity already places every file on a straight timeline from the repo's oldest file (age 1) to its newest (age 0), and uses it for grime and amber windows. Style uses the same timeline, divided into **eras** at the repo's real quiet periods.

| Era | Style | Signature details |
|---|---|---|
| Oldest | **Victorian** | Steep or mansard roofs, bay windows, cornices, corner stonework, ironwork, chimneys; a clock tower on the tallest |
| In between, average age 0.5 or more | **Brick and art deco** | Stepped setbacks, strong vertical lines, decorated entrances, crowns and spires, rooftop water tanks |
| In between, average age under 0.5 | **Mid-century** | Clean grids, horizontal bands, concrete frames, flat roofs, ground floors set back under canopies |
| Newest | **Contemporary** | Large glass areas, thin frames, slim fins, roof gardens and terraces |

**How eras are found (call).** File creation days are grouped so that files made close together stay together and the breaks fall between bursts of work. The mod uses as few groups as describe the history well, from one to four: natural-breaks grouping, each day weighted by the square root of its file count, stopping at 90% goodness of fit. With four eras, the two middle ones are always art deco then mid-century. With one era, everything is contemporary.

Tested on real repos:

| Repo | Result |
|---|---|
| codecity, 138 days | 267 Victorian (days 0–62), a 7-day gap, 68 mid-century (days 69–98), a 14-day gap, 437 contemporary (days 112–138) |
| A ten-year-old repo | 6 Victorian, a five-year gap, 752 contemporary |
| A repo with one long break | 135 Victorian, a 64-day gap, 21 contemporary |

Rejected: four equal slices of time leaves codecity with 5 Victorians and can cut through a burst of work. Four equal groups of files hides gaps completely; in codecity every cut fell between consecutive days.

A project with few eras shows few styles. That is honest: a repo written in two bursts should look like two eras.

**When eras change.** Era dates are saved with the city, and new files join the newest era. If new files arrive after a quiet period at least as long as the shortest gap between the current eras, the next update finds the eras again. That can restyle existing buildings, so the update form says so first: `A new era has begun. 437 buildings will change style.` Pressing Update is still the player's choice.

Grime still uses CodeCity's own age value, unchanged.

**What style may not change.** Position, footprint, total height, floor count, colour family, door side, and the window and grime fractions all still come from CodeCity. Roofs and spires fit *inside* the building's height. Setbacks only cut into the footprint, and trim sticks out by at most 1 block, because buildings can be 2 blocks apart. A missing window becomes a bricked-up one in the right style.

**Colour and style together.** The main wall uses the file type's colour. Roof, trim, frames and doors use the style's own small set of neutral materials, so a yellow Python Victorian and a yellow Python glass tower look related but clearly different.

**A kit of parts.** Thalida wants buildings to be modular, so each one feels unique. No building is designed whole. Each is put together from separate layers, and each layer is driven by a different fact about the file:

| Layer | Decided by | Examples |
|---|---|---|
| Height: how many floor pieces are stacked | Line count | 3 floors or 50 floors |
| Width: how many wall sections each floor has | File size in bytes | A narrow townhouse or a full block |
| Style: which set of pieces is used | Creation date | Victorian through contemporary |
| Variant: which piece from that style's set | Picked from the file's path, so it looks random but never changes | Two Victorians: one with bay windows and a gable roof, one with flat windows and a mansard roof |
| Colour | File type and last edit | Yellow for Python, vivid or faded |
| Condition: pristine, lived-in, worn, abandoned | Last edit, plus grime from creation date | Clean trim and lit windows, up to cracks, bricked-up windows, moss and vines |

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

The layers are independent, so any style can appear at any size and in any condition: a tall, run-down Victorian next to a tall, freshly restored one. Condition is applied over the finished building, so no part has to be designed twice for "clean" and "ruined".

- Parts share standard connection sizes, so every floor in a style stacks on every other. A test builds each combination of style, height, width and condition and checks for gaps, floating blocks and blocked doors.
- The same file always gets the same parts. When it is edited, its size, colour and condition can change, but it stays recognisably the same building.
- Parts are data files, separate from the code that assembles them. New parts and whole new styles can be added without touching that code.
- Walls have depth: recessed windows, sills, pilasters and ledges instead of flat faces.
- The narrowest buildings (4–6 blocks) use their own small parts, because full ornament doesn't fit.
- Very tall buildings vary by section so 50 floors don't look copied and pasted.
- Streets use the same approach: kerbs, crossings, lamps and planting, scaled to street width.

Empty files, binary files and media keep their CodeCity shapes and get trim only. If every file was created at the same time, the whole city is contemporary.

**How the quality gets there.** The buildings are designed in code from standard blocks, not downloaded models. Polish takes rounds of looking at them in the game, so a **sample street** comes early (section 13): every style as a small, medium and tall building, each in pristine and abandoned condition, plus a few neighbours of the same style and size to check they look different. Whole cities aren't dressed until Thalida likes that street.

### 4.6 Minecraft extras

These are additions, not CodeCity rules. Each follows data CodeCity already has, so they still mean something:

| Extra | Follows |
|---|---|
| Cracked and mossy blocks mixed into the walls | Old **and** long untouched. An old file still being edited looks like a restored Victorian; an abandoned one looks abandoned |
| Vines hanging from roofs and ledges | Long untouched (recency below 0.25) |
| Lamps, benches, planters | Street width; bigger streets get more |
| Flowers, tall grass, bushes on the island | Decoration only |
| Furniture and lighting inside buildings: desks, bookshelves | More bookshelves for more lines |
| A few villagers strolling the main street | Decoration only **(call)**; they can't trade |

One switch in the settings menu turns all extras off for a pure CodeCity look.

### 4.7 Where Minecraft has to differ

- **Island depth.** CodeCity's island is deeper than its radius, which would be over 1,000 blocks for the codecity repo. The underside keeps its shape but is squashed to at most 96 blocks **(call)**.
- **Trees.** Placement follows the same rules (nearest the gem is oldest, same spacing and density) but not the same exact spots. At most 5,000 trees per city **(call)**, sampled evenly across history with the first and last commits kept, as CodeCity does at its own cap.
- **Fireflies.** Shown only for trees near a player, to keep the game fast.
- **Sky.** Fixed at dusk so lit windows read as they do on the web **(call)**.

## 5. Refreshing

### 5.1 Only when someone asks

Cities **never update on their own** (Thalida's decision). A city stays exactly as it was until a player updates it.

Every plaza has an **update board** beside the portals:

```
┌──────────────────────┐
│   thalida/codecity   │
│  Updated 3 days ago  │
│  ▶ Check for changes │
└──────────────────────┘
```

1. Right-click the board. The mod asks CodeCity whether the repo has changed.
2. If not, it says `Already up to date`.
3. If so, a form shows what changed, such as `3 new, 12 edited, 1 deleted`, with **Update city** and **Not now**.

Any player can use the board. A city can be checked at most once a minute, because each check of a remote repo costs the CodeCity server a git fetch. The Refresh buttons in the menu and on the portal form do exactly the same thing. The mod never contacts CodeCity about an existing city unless a player asks.

### 5.2 What happens during an update

1. The new scan and layout are prepared in the background. The old city stays exactly as it is.
2. Everyone inside sees: `Alex is updating thalida/codecity: 3 new, 12 edited, 1 deleted`
3. The mod works out which blocks differ and changes **only those**, a few at a time. New buildings rise floor by floor, deleted ones come down, and edited ones change height or brighten.
4. Areas nobody is near are not touched. They are marked out of date and redrawn before anyone sees them.

Time passing also dims buildings, as on the web. That catches up at the next update; if nothing else changed, the board offers it as `Only ages have changed`.

Adding a file can shift its neighbours along the street, exactly as on the web, so a small commit can move many buildings. The gem and plaza never move: every layout is anchored to the gem.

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

| Situation | What the player sees |
|---|---|
| Not a URL, or a repo that doesn't exist or is private | The form reopens with what they typed and a plain reason |
| codecity.io is unreachable or too slow | Existing cities still work. New ones say `Can't reach CodeCity` with a Retry button |
| Repo has no files | `This repo is empty, so there's no city to build` |
| Repo is too large (over 20,000 files by default **(call)**) | Told the size and the limit; an operator can raise it |
| The Back city was deleted | Back disappears; Home still works |
| The home portal was destroyed | Home still works, because it goes to a place, not to a portal |
| The player disconnects while a portal loads | The city finishes; the portal is ready when they return |
| Many players request cities at once | One load per player, two at a time per server; the rest see their place in line **(call)** |

## 7. Playing nicely with other worlds and mods

- Everything is named under `codecity:`.
- Cities exist only in the mod's own dimension. The mod never changes how other worlds generate, and outside its dimension it never places or removes blocks.
- It doesn't use Nether portal blocks or change Nether portals.
- The gem is a standard item with a custom look, and the portal's glow, light and labels are sent to players rather than saved in the world. Removing the mod therefore leaves plain amethyst frames and an ordinary item behind.
- To remove it safely, players leave the cities first, then remove CodeCity **but keep Fabric API installed**. Fabric API is what lets a world open when one of its dimensions is missing; without it the world can fail to load. The README and Modrinth page will say so.
- What happens to a player who logged out inside a city when the mod is removed is unconfirmed. A test covers it, and the README will report the result.
- Only players pass through portals. Animals, carts and dropped items don't **(call)**.

## 8. Rules inside cities

Cities are **look, don't touch**: players can't break or place blocks there **(call)**. A refresh rewrites buildings, so anything a player built would be destroyed without warning. The normal world is unaffected.

Doors, signs and the plaza portals still work. Your game mode and inventory never change.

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
│  [ Jump to a folder… ]                 │
│  [ Cities ]         [ Settings ]       │
└────────────────────────────────────────┘

┌─────────── Settings: Buildings ────────┐
│  Tallest building   ──────●──  64      │
│  Floor for smallest ●────────   1      │
│  Fades after        ───●─────  90 days │
│  Grime              [ On ]             │
│  Cracks and vines   [ On ]             │
│  [ Apply ]  [ Reset to CodeCity ]      │
└────────────────────────────────────────┘
```

| Page | What's there | Who can use it |
|---|---|---|
| Main | Home, refresh, jump to a folder | Everyone; only the options that make sense where you are |
| Cities | Every city with its size and last update; visit or delete | Everyone can look; operators can visit and delete |
| Buildings | Heights, widths, ageing, windows, grime | Operators |
| Colours | The colour family for each file type | Operators |
| Streets | Widths and spacing | Operators |
| Trees and island | Trees on or off, heights, canopy, density, island shape | Operators |
| City style | Architecture on or off, how many eras to look for (up to four), extras, fireflies, sky | Operators |
| Server | CodeCity address, approved hosts, city limits | Operators |

- In a single-player world you are the operator, so everything is available.
- Settings apply to every city in that world, because everyone shares the same blocks **(call)**. Each world keeps its own.
- Names, ranges, defaults and explanations come from CodeCity's own settings, so sliders match the web app. Hovering shows the same tip text.
- Nothing changes until **Apply**. Cities then re-render the way a refresh does, with the plaza as the first place you see it. Cities nobody is in update when next visited.
- The menu warns before a change that would rebuild whole cities, and **Reset to CodeCity** restores the defaults.
- Sliders move in whole blocks, so every choice can actually be built. Floors stay 4 blocks tall and buildings at least 4 blocks wide **(call)**; the kit of parts relies on both. Heights go up to 200 floors, which the dimension is tall enough for.
- Colours are picked from the available block families, shown by name and in their colour, because a free colour picker would offer colours Minecraft doesn't have.

**Commands** exist only as a backup for each menu action, for server consoles and for getting unstuck: `/codecity` opens the menu, and `/codecity home`, `goto`, `refresh`, `list`, `visit` and `delete` do the same as their buttons.

## 11. How it is built

### 11.1 Platform

- Fabric, for Minecraft Java 26.4.x, one downloadable file **(call)**. NeoForge for this version is still in beta.
- All logic runs on the server or world host. Only vanilla blocks, items, entities and forms are used, so players joining don't need the mod. The person hosting does.
- It lives in the CodeCity repo under `minecraft/`, because it shares the layout rules, defaults and test data **(call)**. It has its own version number and its own CI job, which runs only when it or the shared rules change. It uses the repo's licence, AGPL-3.0.

**Constraints confirmed from Fabric, Mojang and wiki sources (26.4.1):**

- **Nothing new in synced registries.** A new block, item, entity type, sound, command argument type or game rule would disconnect players without the mod. Settings are therefore stored by the mod itself rather than as game rules, commands use vanilla argument types, and the gem is a vanilla item with a custom name, an existing vanilla model and a hidden `custom_data` tag.
- **The forms and menus are vanilla dialogs**, which offer text boxes, switches, choice buttons and sliders. The pause-screen button uses the vanilla tag for adding dialogs there. Input is returned through a `dynamic/custom` click. Fabric API has no event for this yet, so it needs one small mixin on `ServerCommonPacketListenerImpl.handleCustomClickAction`. The text box must raise its default 32-character limit; the mod allows 512. All input is untrusted and checked on the server. Vanilla shows a small warning icon on every server-sent form, which can't be removed.
- **Per-player labels and portals** use packet-only entities. Polymer Virtual Entity is the established library for this and can be bundled if it supports the target version.
- **The dimension is taller than normal**, 1,024 blocks with the ground 128 above the bottom. Minecraft allows up to 4,064.
- **The dimension** ships as data files inside the mod with a custom chunk generator, which players' games never need to know about. An existing world picks it up the next time it is opened.
- **Tools:** Java 25, Fabric Loom, Mojang names. Exact versions are pinned when work starts.

### 11.2 Parts

Each part has one job and can be tested alone. The first three don't depend on Minecraft.

| Part | Job |
|---|---|
| **CodeCity client** | Turns a repo URL into a scan: progress, errors, timeouts, fingerprint checks |
| **Layout** | Scan + settings → streets and buildings. A Java version of `app/src/city/layout/` |
| **City model** | Layout + scan → everything drawn: ages, colour family, windows, grime, trees, signs |
| **Architecture** | The kit of parts, the assembler that joins them, and the condition layer applied on top |
| **Block renderer** | For any chunk of a city, says exactly which blocks belong there. Same input, same answer, every time |
| **City store** | Saves each city's scan, layout, version and location with the world |
| **Dimension** | Gives new chunks their blocks from the renderer; empty sky elsewhere |
| **Refresher** | Checks for changes, compares old and new blocks, applies differences gradually |
| **Portals** | Frames, gem, labels, who can change what |
| **Menus and settings** | Every form and menu, built from the exported CodeCity settings; permissions; saving |
| **Travel** | Home, Back trail, safe landing, per player |
| **City life** | Signs' details, gem, fireflies, decorations, protection |

The block renderer being a pure function is what makes the rest simple. New areas, refreshes and out-of-date areas all ask the same question, "what should be here?", so they can't disagree. It also means a city costs nothing until someone walks into it.

### 11.3 Where cities go

Each city gets its own square plot in the CodeCity dimension, 32,768 blocks across, with the gem at a fixed point **(call)**. CodeCity's own 20,000-file test shape measures about 13,000 × 15,200 blocks, reaching 8,300 blocks from the gem. With the island around it, that still fits, so cities can grow without colliding. A layout that would still not fit is refused with the "too large" message.

A deleted city's plot is not reused.

### 11.4 Saved data

- Per world: the list of cities and their plots, and the settings.
- Per city: repo and branch, the trimmed scan, the finished layout, the era dates, and a version number. The layout is saved rather than recalculated, so updating the mod can't leave a half-explored city mismatched.
- Per chunk: the city version it was drawn from. A mod update that changes how blocks are drawn counts as a new version and redraws the same way.
- Per portal: position, destination repo and branch, owner.
- Per player: home place, Back trail.

## 12. How we'll know it works

- **Same city as the web app.** The TypeScript layout produces test files for several repo shapes, including the existing 2,000, 10,000 and 30,000-file cases. The Java layout must match every position to 0.0001 units. If someone changes the TypeScript rules without updating the mod, CI fails.
- **Eras.** Fixed test histories cover steady work, one burst, two bursts, a many-year gap, and new files after a long silence.
- **Same looks.** Window, lit-window and grime amounts match CodeCity's fractions within a small tolerance.
- **Name order.** Files with accents, capitals, numbers and symbols sort the same in both, because sort order decides position.
- **In-game automated tests** for: lighting and breaking portals; Home from another dimension; Home after five hops; blocked home; Back with and without a trail; two players with different destinations; refreshing with someone inside a changing building; restarting mid-refresh; city protection.
- **Joining without the mod**, by hand, using an unmodified game against a server that has it. Automated client tests load the mod's own test setup, so they can't prove this.
- **Adding and removing the mod** on a copy of an existing world, confirming other dimensions are unchanged.
- **Offline**, with a fake CodeCity server that is slow, down, or returns errors.
- **Menus.** Every page opens and saves on a game without the mod, and players who aren't operators can't change settings even by faking a menu reply.
- **By eye.** The sample street first, then side-by-side screenshots of the codecity repo on the web and in Minecraft, reviewed with Thalida.
- **Speed**, on this Mac with the codecity repo: the portal is ready within 15 seconds of the scan arriving, and the game keeps 20 ticks per second while walking and refreshing.

## 13. Order of work

1. Scan client, layout and matching tests. No Minecraft yet.
2. The dimension and one plain city: streets, sized and coloured buildings.
3. **Sample street** in the four styles, reviewed with Thalida and adjusted until it feels right.
4. Portals, form, Home, Back, New.
5. Full city look: architecture everywhere, windows, grime, trees, island, gem, signs.
6. Refresh, including several players, and the settings menus.
7. Extras: moss, vines, street furniture, interiors, fireflies.
8. Hardening, README, and a file ready for Modrinth.

After step 4 there is something playable to try. Publishing on Modrinth is Thalida's decision and happens separately.

## 14. Left to the builder

Exact block choices within each colour family, interior layouts, tree shapes, form wording, save-file format, chunk-change budgets per tick, and internal code structure.
