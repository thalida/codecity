# Build system rules

What Thalida has decided about how the Minecraft mod makes buildings, and how work on it is done.
Newer decisions replace older ones, so change this file when one does. Check every step against the
list at the end.

## The goal

A build system that fully works for any pack. The medieval pack is its test.

## Set by CodeCity

A file's color, size and height come from CodeCity. The ranges behind them are the mod's own settings,
so change those when buildings need wider plots or other lowest and highest floors, instead of
squeezing a design to fit. The web app's settings stay as they are. Everything else may change.

- **Size:** a file's plot is square, 9 to 40 blocks wide. Buildings stay inside it. The same size
  of file is as big in every city (Thalida): 2 KB and 40 lines are the small end, 512 KB and 5,000
  lines the big one. Most plots are 9 to 26 wide.
- **Floors:** a file has 1 to 32 floors, most of them 1 to 6. Every one is real; the roof isn't counted.
- **Color:** one of 11 hues, on the walls: red, orange, yellow, green, lime, cyan, light blue, blue,
  purple, magenta, pink. Never white, black, brown or gray.
- **Edits:** how many weeks the file was worked on decides which pack is used, by the
  packs' order (**Era**) and **Weeks to the last era**. All commits of one week count once. How close it is to the next pack then decides which palettes it can get,
  by each palette's **Part of the era**.
- **Work weeks:** the weeks it was edited in decide how weathered the building is. Quiet years wear it, an
  edit repairs part of that, and reaching a new era builds it anew.
- **The front**, with its one main door, faces the street.

## The code

1. No look in the code: no sizes, scores, block names, limits or special cases for a style. Those
   live in the pack.
2. Every change must work for a pack that doesn't exist yet. If only medieval needs it, it belongs in
   the medieval pack.
3. Keep it simple. Fewer ideas beat more. The system below may be replaced by anything better.
4. No checks written for one past mistake.
5. A percent or frequency of 0 means never. Leaving something out means no restriction.
6. A block without a label never changes.

## How a pack works

A pack is whole buildings, labels and palettes.

1. **A building** is built with real blocks, as one piece. Marks on it say which columns and rows may
   repeat, and where each floor starts.
2. **To grow it**, CodeCity repeats marked parts, whole, as often as the file needs, or leaves them
   out for a small one. Not every building can grow both ways, and it doesn't have to. Marked parts
   right next to each other are versions of one another: CodeCity mixes them, a different mix for
   every file and never the same one twice in a row. So build a few versions of a floor or a stretch
   of wall instead of one. Parts marked apart, like a left and a right wing, grow together and get
   the same versions, so a building stays as even as it was built. Any room left over is behind the building:
   its front always stands right at the street.
3. **To pick one**, CodeCity takes the buildings that can have exactly the file's floors and fill its
   plot from side to side, by their frequency. The pack says how many blocks may stay empty beside a
   building. If nothing fills the plot, it takes what comes closest. A building may also say the
   most floors it still looks right with. Its fewest are what is left without the repeats. Every size a file can have needs at least one building, so
   check them all with `just mc-pack-check`, which goes through every size a file can have.
4. **There are no yards** (Thalida, 2026-12-27): buildings stand next to each other along the street,
   with plain grass around them. A building can bring its own ground, like a path to its door. What is
   built below the street replaces the ground there: a path, a flower bed or a basement, and the room
   above it is dug out. A basement only counts as a floor if you say a floor starts there. The last
   version with yards is commit `03962ee2`.
5. **A label** says a block may change. **A palette** says what each label becomes at ages 0, 50 and 100. The new block keeps the old one's form: stairs stay stairs, facing the same way. If the new block has
   no such form, the old one stays (walls, fences and bars can swap, as all are slim posts), so give stairs, slabs and walls a label of their own when a mix holds
   blocks without them. The patch
   size says how many blocks change together, so wear gathers instead of being sprinkled about.
   A label can have its own patch size: 1 for lights and cobwebs, which come and go one by one,
   3 for windows, where all of a small one goes dark together,
   or 0 for what is alike in the whole building and goes through its blocks in turn with age.
   A label can have blocks for any other age too, as window lights do. Everything between is CodeCity's
   blending, and always the same one. A label with nothing for an age keeps what it had at the age before.
   List a label's blocks from newest to oldest at every age: a spot keeps its place in the list, so any
   other order lets it look newer again. Something two blocks tall, like a door, changes whole.
   When age takes away what held a piece up, that piece goes too. A thin mast, post or
   chain needs a core that never becomes nothing either, or everything above it goes with one gap.
   A label can also have its first one in sight of the street, as soon as the turn of any of its
   spots has come. Cobwebs do, so small worn buildings aren't left without.
6. "wall color" and "window" are filled in by the file's color. Every file gets one of the 11 hues,
   and walls a pack says nothing about get that hue's own concrete and wool, and what those wear into. So every
   building needs some blocks labeled "wall color".
7. Every other block stays as it was built.

It replaced tiles and layouts, where a building was put together from many small pieces that each had
rules about their neighbors. Whole buildings keep what makes a design look designed.

## The editor

1. It is for developing CodeCity only. It never ships with the mod.
2. It can do everything needed to make a pack, from empty to saved. A pack is plain files, so code may
   write them too, and then it is opened and checked in the editor like any other.
3. Building happens with real blocks in a real Minecraft world. Everything saves inside the build.
4. Project files change only on Save. The button is on every screen.
5. No modes and no secret keys. Clicking picks, clicking again lets go. Deleting asks first.
6. Short, plain words. Nothing on a screen is specific to one style.
7. Only add what the next build needs. The drawn design is a starting point, not a contract.
8. A pack says whether real builds of its era are mostly shown by day or at night, and is compared with
   them in that light. A city has both, so every pack is checked in both. Preview has both.
9. Two tabs on top: Settings and Packs. In Packs, a list at the top left opens another pack, and under
   it are the open one's parts. Save saves everything that changed.
10. CodeCity's own settings, such as the sky and the sizes of buildings and streets, have their own
    screen. Every setting that changes something in Minecraft is on it.

## Billboards

1. A **billboard** is a frame for a picture. It is drawn standing up with its front to the south, and
   the picture is painted on the blocks labelled `picture`.
2. Have a column and a row of the picture that repeat alone, so it fits a picture of any shape. The
   size it has without them is the smallest one it can be.
3. It hangs on the building's front only, clear of the door (Thalida). Where the front has little
   room it gets smaller.
4. Its back goes into the wall and the rest comes out, as far as the plot has room.
5. It has its building's color, palette and age. The picture itself stays whole: its
   blocks only say how much light comes through it.

## Streets

1. A pack also holds pieces of street. Each says what it is used for: a **street**, the paved square
   of a **crossing**, a **doorway**, which is the way from a front door onto the road, or a **plot**, the
   ground a building leaves free. An **empty** piece is the whole plot of a file with nothing in it. A
   building that can't be made gets the same barriers in every style, as that has to work without a
   pack.
2. They are drawn and repeat like buildings, with the front to the south. A street's front is its
   entrance, and only what comes before the entrance repeats, so it is always whole.
   A street's arch is as high as its buildings call for (`STREET_LOOK.ARCH_LOW`, `ARCH_GROWS`): a
   drawing says with `r.up` which rows of its legs it can go without, and where that isn't low
   enough there is a low gate of its own (`low_gate`). The city's main gate always stays whole.
3. A street gets the widest drawing that fits its width, so the narrowest width a drawing can have is
   where it starts being used. The folder size for each width is a CodeCity setting. Big buildings
   also ask for a wider street (Thalida): `STREET_SPACE.FOR_BUILDINGS` is how much of their width it
   takes. The wider of the two wins, and no side street is wider than the street it comes off.
4. Have a column and a row that repeat alone, so any width and length is covered.
5. What stands on a street is left out where a side street or a door needs the room.
6. A street is never in the way: you can walk in through the middle of every entrance, and up to
   every door. A test walks all of them. Nothing in a city opens, as there is only black behind it.
7. Streets, entrances and door paths have no file or folder color (Thalida). Color belongs to the
   buildings, so a street only has its style's own materials.
8. Overgrowth has levels (Thalida): moss blocks take the place of some paving, level with it, and moss
   carpet lies over and around them. Fallen leaves gather everywhere, a few on new streets and a lot
   on old ones, thicker along the edges than in the middle.
   The path under it all stays easy to see and to walk (Thalida): `STREET_GROWTH` in
   `tools/write.py` is how much of it every style gets, at every age.
9. A curb edges every street, open where a door or another street meets it (Thalida).
10. **Every structure stands for something in the code** (Thalida): a gate is a folder, a wall across a
    street is where that folder ends, a billboard is a picture file. Only lights and minor decor are
    free: one block of ground and at most two high, like a barrel or a pot, used as `thing`. Nothing
    two blocks tall grows in a street.
11. You can tell the era from the street alone, next to the other four (Thalida). Medieval is rough,
    uneven stone and mud, with nothing polished. Compare all five side by side before one is done.
12. Every path has a gate or arch, small on a lane and grand on an avenue (Thalida). Follow real builds
    of the same width, and put yours next to them. Each width is one even step up in height from the
    last. Leave out what sticks out for no reason, such as lone stairs under a window (Thalida).
13. Every path has lamps. They dim as the road gets old, and never disappear (Thalida).
14. No two gates are alike (Thalida). Draw every spot where something may grow, under a label whose
    choices include `air`, and the palette rolls it anew for each street. A patch size makes it grow
    in clumps, and labels with the same patch size and shares come and go together, like a crystal and
    the stone it grows from. A style can also hold several gates of one width; the city mixes them by
    their frequency.
15. The city has one story (Thalida): it began magical and grew into a glowing future. Every era's gates
    and paths have some of that magic in its own form, from wild crystals and glow berries to neon.
    By the neon era the crystals and glowing plants have grown into its lights and holograms.
16. A street is closed at its far end by a piece used as `end` (Thalida): a wall in the look of the
    gate at its other end, low on a lane. It stands on the last row of the street, and what its second row
    has stands in front of it.
17. Nothing marks where plots end (Thalida).
18. No code symbols anywhere (Thalida): no editor windows, brackets, server racks or loading bars. The whole
    city already is the code.

## Buildings

1. Only blocks from the plain game, placed the way the game allows. Nothing floats by accident, no accidental
   gaps, nothing that falls or grows.
2. **You never see inside.** Every window in every style is glass in the file's color, at every age,
   (glass with a label of its own, such as a hologram, keeps its own color), with a white glowing block right behind it. Everything else inside is solid black, so a hole
   in an old wall shows black too. Windows go gray and then black one after
   another as the file ages, the first as soon as there is any wear. All of them are dark well before 100 (the middle age of `window light`).
   `tools/write.py` does this for every style, and each palette says which blocks are behind the glass at each
   age. Monsters can't appear in a city, lit or not.
3. Weathering is gradual and follows the last edit. 50 is
   clearly worn, halfway to a ruin. 100 is the extreme: holes in the roof and walls, rotten timber.
   Wear starts with the first fraction of a percent, never at some number, and only ever adds to it (Thalida). No part
   waits: what comes with age comes one piece after another.
   What something looks like always agrees with the word on its card (Thalida): nothing is missing while it
   is only "A little worn". Holes start small at "Worn" and have their full size at "Very worn", whatever a
   palette says for 50. `WearWords` is the one place those steps are, and `WearTest` checks every style.
   Fresh, worn and very worn have to be easy to tell apart at a glance, on buildings, roads, gates and
   everything else (Thalida). Between 50 and 100 a spot is only part of the way there, so a mild 50 makes
   a very worn street look new: `harsher` in `tools/write.py` takes care of it for every style. It gives every
   material the same share that still looks new at 50 and at 100 (`NEW`), so no style, wall or file color looks
   younger than another with the same wear. How much of a part is gone comes from its kind (`KINDS` and `GONE`), never from
   the style: roof, wall, window, trim, fitting or garden plant. What holds a building up stays. Only a quarter of that is
   gone by 50 (`SOON`), so it goes ever faster. `just mc-wear` lists whatever styles don't agree on, so run it after changing
   any of this. Wool looks like new concrete, so no wall wears into it. Check it
   from every side.
   Even a ruin stands: nothing floats, and it still shows its file's color.
   - **Lights go out** (Thalida). Nothing glows at 100, and `lit` in `tools/write.py` stops the drawing if
     something does. Only a lantern that lights a street stays, blue and low, so no lamp post is ever empty.
   - **Old roads have holes** (Thalida): bare earth, and rubble half a block down that anyone can walk over
     (`crumbled`, `BARE`, `MOSSY`, and `HOLES` in the style). Pieces of curb are gone too (`CURBS`).
   - **Old gates have gaps** (Thalida) you can see through (`chipped`, `CHIPS`), but keep their shape. The mod
     puts back any stone that something else still rests on (`Held.keep`).
     A worn block stays close to the new one's color: sandstone wears to end stone bricks, never to
     gray stone, and a wall only to blocks of its own hue (`WORN` in `styles/shared/packing.py`).
     Cobwebs come in bunches anywhere outside but a doorway, more with every age, and a bigger
     building gets more (`WEBS` in `tools/write.py`). Bushes creep down from the roof and up from
     the ground, clear of windows and doors, and stone, brick and wood right around them turn
     mossy. Moss also spreads over the walls (`GREEN`, `BAND` and `FAR`), but only from damp places: up from the
     ground, and down from ledges and roof edges. Every side and height gets the same share, so a building looks
     equally old from everywhere. Where a wall falls apart, moss doesn't hold it together. Most walls stay clear, so the file color still shows
     (Thalida). Only a little of all of it by 50, then more and more. Windows are never boarded over
     (Thalida). The mod leaves out anything that came with age and has nothing to hold on
     to.
   - **A chimney's fire is never seen**, only its smoke. It is sunk into the chimney, with trapdoors on every open
     side. They have a label of their own (`chimney collar`), as the plainer sides leave out shutters. Keep the fire and
     its trapdoors inside or outside a stretch that repeats together. `just mc-look repo chimneys` checks every size.
4. Original designs, never copies of someone's build.
5. **You can always tell a file's type.** The mod floats the file's icon above every
   building, whatever its style, so a pack never has to draw one. The file color on
   the walls is the first hint from far away: keep it easy to see, new and old. Leave
   the air above the roof free.
6. **You can always tell which side the front is.** The back is plain wall with small windows and the
   sides are a little plainer than the front (`PLAIN` in the style, `tools/backs.py`).

## Medieval

1. It starts over: an empty pack and new research. The earlier medieval builds aren't opened, copied
   or adjusted.
2. Order: research, build whole buildings, score, turn them into something CodeCity can repeat, score
   again, fix, repeat.

## Building checklist

The same list for every building in every style. Each line is about the building's own era:
not "is this a good roof" but "is this a good roof for that era", next to real builds of it. Go through
it on full-size pictures of all sides, new, halfway and fully weathered, in every palette and in a few
file colors. Fix what fails before anyone
scores it.

- [ ] **Shape:** the outline is one that era would build at this size, and is interesting without any
      color or detail.
- [ ] **Roof:** it is that era's kind of roof, has a character of its own, and its edges are finished.
- [ ] **Windows:** they are that era's windows, line up with what is above and below, and leave some
      wall plain.
- [ ] **Depth:** walls step in and out the way that era built, and whatever sticks out is held up.
- [ ] **Base:** it meets the ground the way that era did, and the ground floor is a real floor.
- [ ] **Door:** you find it at once, and it is an entrance of that era.
- [ ] **Stairs, ledges and rails:** every stair leads to a door or a deck, every rail guards somewhere
      to stand, and a ledge runs whole past whatever crosses it.
- [ ] **Palette:** count the blocks of the real builds and put both side by side. Every block either
      has a label or is meant to be the same in every palette. A post or rail in one palette must not
      be left in the stone of another.
- [ ] **Every file color:** grow one plot per palette in all 11 file colors and look at them side by
      side. Big trim, roofs and edges stay neutral (white, cream, gray, black, wood, slate), because a
      colorful one clashes with some walls. Strong color belongs in small accents.
- [ ] **Detail:** it suits the era, one main feature stands out, and calm parts stay calm.
- [ ] **File type:** among mixed files, icon and color tell you its type from the street and from
      above, new and fully weathered.
- [ ] **Weathering:** it gathers where wear would, and never looks scattered.
- [ ] **Does it fit:** hidden among real builds of its era, it belongs and isn't the odd one out.
- [ ] **Its own building:** it doesn't share an outline or main feature with another one in this pack
      or in another era's pack. Put them side by side to check.
      Do it with the rough shapes, all in one plain material, before drawing any detail. Ask what
      each outline says on its own: it must not be a barn, a silo or anything else you did not mean.

## Judging

1. Only real in-game pictures, without shaders, are shown or scored.
2. Buildings go through the checklist first. Reviewers are the last blind test, never the design check.
   The first review is my own: open every picture full size, one at a time, from every side, never
   shrunk onto a sheet. Look at every part, not only what just changed: roof edges, undersides, peaks,
   corners, walls, windows, door, base, colors. For each part ask whether a real builder would put it
   there, and why. Write down everything wrong before changing anything. Colors are compared with
   the real builds in the research, on every building, before they are used.
   Before scoring, run `just mc-pack-loose` on the grown plots and look at whatever it lists: a machine
   half a block over a slab roof is easy to miss in a picture. Then stand four of each building side
   by side (`just mc-photo-street`). A city repeats them all, so each has to be an everyday building,
   not a landmark there would only be one of.
3. Fresh reviewers move around buildings in the real game, at a spread of the sizes files really
   have. They compare every part with the same part on three real houses: worse,
   as good or better. "Worse" must name a difference in the blocks. A few plots have planted faults,
   and a reviewer who misses them isn't counted. A part needs work when half or more of the counted
   reviewers find it worse than at least two of the three. Before anything is changed, look at it in
   the game: would a real builder do that? Results are shown as one color grid, plots by parts.
   Each style also ends
   with a blind sheet: the buildings hidden among many real ones.
4. Never fix only the top complaint. Read every section for every building, find what one cause does
   to several sections at once, and pick the change that helps most of them. Before making it, name what
   scored well and must stay. After it, check that no other section got worse.
5. A style passes when reviewers pick mine no more often than real builds, my average is within 5
   points of the real average, and there are at least 6 new reviewers a sheet. The mark is never made
   easier.
6. Never held against a building: the file's color, its height or width alone, the square plot.
7. Real scores are reported, bad ones too. Nothing is called good before it has passed.
8. Thalida sees finished buildings after they pass, and approves everything before it goes in the mod.

## When to stop

Keep fixing and scoring until a style's grid has no reds and at most one yellow. Yellow is a part one of
three reviewers finds worse than most real houses; red is two or more.

1. **Done** when the grid meets that bar, nobody finds anything broken or glaringly wrong, every size has
   a building, and what is left on the list is tiny. Reviewers must have scored the version that ships.
2. After any fix that changes how a building looks, new reviewers score it again. Someone who has seen
   an earlier version doesn't.
3. Each round, look at every complaint in the game first. Fix the ones a skilled builder would, as one
   weighed set, and say why the others stay.
4. Only touches too small to change a score, such as one block, may follow the last round.
5. Then send the finished set with its last grid and start the next style. The blind sheet comes once,
   when all the styles are built.

## Check at every step

- [ ] Would a neon pack use this change as it is?
- [ ] Is there a new number, name or special case in the code that describes a look?
- [ ] Is this the simplest way, and does the next build need it?
- [ ] Is this style already done? Then stop and start the next one.
- [ ] Did I use the real game and real blocks?
- [ ] Is every block name in the buildings and palettes one the game has? A made-up one leaves a gap.
- [ ] Did I test it, and look at the whole result, on the plots and floors files really have?
- [ ] Have I seen every small part close up in the game, from both sides, and every place where a
      repeated part joins?
- [ ] Does every roof step, canopy and parapet lie wholly inside or wholly outside a part that
      repeats? One that ends halfway through gets sliced into fins.
- [ ] When it is wide, are the piers and windows still evenly spaced? Repeat a whole bay with its pier,
      never a part of one.
- [ ] Did I judge how it meets the street and the buildings next to it?
- [ ] Did I study real builds of this part before designing it?
- [ ] Does anything on the building already mean something in CodeCity? A tree is a commit, so no trees.
- [ ] Did I leave the old medieval builds alone?
- [ ] Have I said plainly what changed, what isn't done and what I couldn't check?
