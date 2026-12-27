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

- **Size:** a file's plot is square, 28 to 48 blocks wide. Buildings stay inside it.
- **Floors:** a file has 1 to 32 floors. Every one is real; the roof isn't counted.
- **Color:** one of 11 hues, on the walls: red, orange, yellow, green, lime, cyan, light blue, blue,
  purple, magenta, pink. Never white, black, brown or gray.
- **Created:** decides which pack is used, by the **File ages** set in each pack.
- **Last edit:** decides how weathered the building is.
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
   the same versions, so a building stays as even as it was built. Ground left over is yard.
3. **To pick one**, CodeCity takes the buildings that can have exactly the file's floors and fill its
   plot from side to side, by their frequency. The pack says how many blocks may stay empty beside a
   building. If nothing fills the plot, it takes what comes closest. It also says how many blocks stay
   free on each side, so a fence or a hedge can go all the way around. A building may also say the
   most floors it still looks right with. Its fewest are what is left without the repeats. Every size a file can have needs at least one building, so
   check them all: 28 to 48 blocks and 1 to 32 floors.
4. **A yard** shows how big the plot is. It is built like a building and marked "Yard": a fence, a
   gate, a path, whatever suits the style. It grows to cover the whole plot, the middle of its gateway
   lines up with the building's front door, and it stays out of wherever the building stands. A bed
   or a woodpile the building would cut into is left out whole, so keep things in it small and apart.
   The ground next to it carries on there, and on under the building, though never what the fence
   stands on. Whatever hung on a piece that is
   left out goes with it. A building can bring its own ground, like a path to its door, and nothing
   from the yard stands on that. A yard should fill every plot
   exactly, so give it a repeat that is one block wide. Anything there should be only one of, like a
   gate and its roof, goes on columns and rows that don't repeat.
   The way in is found by its door and by the yard's fence gates. If either is something else, like an
   arch or a hatch, mark those blocks "This is the way in".
   Mark everything that belongs together as one piece: a bench, or a whole scene of a bench, a lamp
   and a flower bed. The building goes down first, and a piece is only placed where all of it fits.
   Anywhere else stays plain ground. The ground, the paths and the fence belong to no piece. Keep a
   piece inside one stretch that repeats, and put the best ones along the street and in the corners,
   where a building seldom reaches.
   The ground may rise and sink: a bank, a terrace or a hollow stays wherever there is room. Make a
   hollow or a pond one piece, so a building never ends up over half of it. The building always
   starts at the street, with its own basement or stilts if it has any. It doesn't follow the yard.
   You build in empty space, up and down from a floor that only shows where the street is. Nothing is
   filled in for you: a yard has every block of its plot in it, grass and soil too. What is built below
   the street is a path, a garden bed, a pond or a basement, and the room above it is dug out. A
   basement only counts as a floor if you say a floor starts there.
5. **A label** says a block may change. **A palette** says what each label becomes at ages 0, 50 and 100. The new block keeps the old one's form: stairs stay stairs, facing the same way. If the new block has
   no such form, the old one stays, so give stairs, slabs and walls a label of their own when a mix holds
   blocks without them. The patch
   size says how many blocks change together, so wear gathers instead of being sprinkled about.
   A pack only ever describes those three ages. Everything between them is CodeCity's blending. A
   label with nothing for an age keeps what it had at the age before.
   List a label's blocks from newest to oldest at every age: a spot keeps its place in the list, so any
   other order lets it look newer again. Something two blocks tall, like a door, changes whole.
   When age takes away what held a piece up, that piece goes too. Give paving a label of its own that
   never becomes nothing, or old yards get holes with things standing over them. A thin mast, post or
   chain needs a core that never becomes nothing either, or everything above it goes with one gap. The way
   in still leads to the front door's place after age has taken the door.
6. "wall color" and "window" are filled in by the file's color. Every file gets one of the 11 hues,
   and walls a pack says nothing about get that hue's own concrete, wool and terracotta. So every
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
   them in that light. A city is always at night, so every pack is checked there too. Preview has both.
9. Two tabs on top: Settings and Packs. In Packs, a list at the top left opens another pack, and under
   it are the open one's parts. Save saves everything that changed.
10. CodeCity's own settings, such as the sky and the sizes of buildings and streets, have their own
    screen. Every setting that changes something in Minecraft is on it.

## Buildings

1. Only blocks from the plain game, placed the way the game allows. Nothing floats by accident, no accidental
   gaps, nothing that falls or grows.
2. Insides stay empty and lit, with nowhere for monsters to appear.
   Every style lights them with copper bulbs, which dim as the building ages but never go out. Glowing
   blocks behind a window are bulbs too, so windows dim with it. A building named in its style's
   `OWN_LIGHT` keeps exactly the light it was drawn with.
3. Weathering is gradual and follows the last edit, for the building and its yard alike. 50 is
   clearly worn. 100 is the extreme: holes in the roof and walls, rotten timber, a dead and barren
   yard. That leaves room for the ages between. Even a ruin stands: nothing floats, and it still
   shows its file's color.
4. Original designs, never copies of someone's build.
5. **You can always tell a file's type.** The mod floats the file's icon above every
   building, whatever its style, so a pack never has to draw one. The file color on
   the walls is the first hint from far away: keep it easy to see, new and old. Leave
   the air above the roof free.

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
- [ ] **Ground at 100:** a label that also paves a yard never turns into nothing.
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
3. Fresh reviewers move around whole plots in the real game, at a spread of the sizes files really
   have. They compare every part with the same part on three real houses and three real yards: worse,
   as good or better. "Worse" must name a difference in the blocks. A few plots have planted faults,
   and a reviewer who misses them isn't counted. A part needs work when half or more of the counted
   reviewers find it worse than at least two of the three. Before anything is changed, look at it in
   the game: would a real builder do that? Results are shown as one color grid, plots by parts.
   `docs/superpowers/specs/2026-12-25-building-scoring.md` has the whole method. Each style also ends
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
- [ ] Do the windows show a room, not a row of lamps? Look at the middle floors, up close.
- [ ] Is there a lamp in every floor, in the parts that always stay too? Otherwise small versions are
      dark inside.
- [ ] Did I judge the whole plot: path, gate, fence, garden and the ground around it?
- [ ] Did I study real builds of this part before designing it?
- [ ] Does anything in a yard already mean something in CodeCity? A tree is a commit, so no trees.
- [ ] Did I leave the old medieval builds alone?
- [ ] Have I said plainly what changed, what isn't done and what I couldn't check?
