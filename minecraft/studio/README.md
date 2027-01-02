# The pack studio

Tools for drawing building packs, checking them, and looking at them in the real
game. None of it ships with the mod. [CITY.md](../CITY.md) says what
every style keeps to; this says how to draw one and how to run things.

You need JDK 25, Python 3 and ffmpeg. Everything the tools write goes in
`studio/build`, which git ignores.

## Drawing a pack

```sh
just mc-pack-draw aetherpunk      # draw styles/aetherpunk and write its pack into the mod
just mc-pack-check aetherpunk     # grow every size a file can have, new and ruined
just mc-pack-check aetherpunk new # the same for new buildings only, which is quicker
just mc-pack-check-all      # new buildings of all five packs at once
just mc-pack-changes        # which drawings differ from the last commit, and in which blocks
```

`styles/<style>/` draws the buildings as blocks and labels, and
`<style>.py` there holds the palettes. Drawing replaces the whole pack, so bring
changes made in the editor back into the style first, or they are lost.
`styles/shared/` holds what every style can use: labels, ageing rows and writing the files. A new style brings only its own blocks and shapes.

The check looks for blocks that touch nothing, a building
with no door, and sizes that no building fits. It can't say whether a building
looks good. Check one pack at a time: two at once trip over each other.

## How a pack works

- **A building** is drawn in real blocks, as one piece. Marks say which columns, rows and floors may repeat, or be left out.
  Marked parts right next to each other are versions of one another and get mixed. Parts marked apart grow together.
- **To pick one**, the mod takes the buildings that can have the file's floors and fill its plot, by their `frequency`. 0 is
  never. Every size a file can have needs at least one.
- **A label** says a block may change. **A palette** says what it is made of when `new`, when `worn`, and what is left when it is
  `gone`. Without worn blocks it never looks worn, and without gone ones it never falls, as with what holds a building up.
  `all` is for what goes completely, such as windows: none of it is left on a ruin. Where all blocks of a label shine, it is a lamp: it gets darker from one to the next, down to what a ruin keeps, and their percent doesn't count. What comes with age is air when new. Moss and cobwebs are written as `grown`, what a block is with something over it. **The mod says when and how much**, never the pack.
- A block keeps its form: stairs stay stairs. Give stairs, slabs and walls a label of their own if a mix has blocks without them.
- `patch` says how many blocks change together: 1 is each alone.
- `PALETTES["Next"] = onward({...})` is what parts turn into on the way to the next style, in this order. To look at it, write
  how far a plot is after its palette: `just mc-pack-grow medieval a=cottage,2,22,0,red,Slate@60`.
- `wall color` and `window` are filled in by the file's color, so every building needs some of both.
- **Streets** are drawn the same way, with the front to the south. Their front is the gate, and only what is before it
  repeats. `r.up` marks the rows of a gate's legs it can go without.
- **A gate** tells its era by its outline alone, low or high, so put all five beside each other. Every width also has a low one
  (`tall_gate`) whose legs stretch up to where the tall one starts, with 3 blocks of room to walk at its lowest. If the tall one
  has towers, so does the low one (`tower`), or the last step is a jump. An arch goes
  straight up, bends, and is nearly flat on top. Two flights of stairs leaning on each other are not an arch.
- **A billboard** is drawn standing up. The picture goes on the blocks labeled `picture`, which need a column and a row that
  repeat alone.

## Drawing a good one

For every building in every style. Ask it about the building's own era, next to real builds of it, on full-size pictures of
all sides, new, worn and ruined, in every palette and a few file colors.

- [ ] **Shape:** one that era would build at this size, good without color or detail. Compare rough shapes first. No other
      building has the same one, and it isn't a barn or a silo by accident.
- [ ] **References:** pictures of real builds of this very kind, and a note of what they share, before the first block. A skyscraper
      is no reference for a magic tower.
- [ ] **Tall ones run upward:** ribs from the ground to the head with no floor line across them, and the glass set back between
      them in tall fields. Bands stacked between two posts look like a rack of machines.
- [ ] **Roof:** that era's kind, with a character of its own and finished edges.
- [ ] **Windows:** that era's, lined up, with some wall left plain. Always whole at any number of floors: what repeats is a
      plain stretch of glass, or a point and a new foot together. A point of an odd width ends in a slab or a stair,
      level with the steps beside it, and a bar in the middle runs from the sill right up into it.
- [ ] **Floors:** think from the inside out. However tall a window is, you see the edge of every floor in it.
- [ ] **Depth and base:** walls step in and out, what sticks out is held up, and it meets the ground like that era did.
- [ ] **Door and stairs:** you find the door at once. Every stair leads somewhere, and every rail guards somewhere to stand.
- [ ] **Colors:** big trim and roofs stay neutral, or they clash with some walls. Strong color is for small accents. A worn
      block stays close to the new one's color, and a wall only wears into its own hue.
- [ ] **Repeats:** repeat a whole bay with its pier. Every roof step and canopy is wholly inside or outside what repeats.
- [ ] **An everyday building:** stand four side by side. A city repeats them all.
- [ ] **Real blocks,** placed as the game allows, and every name one the game has.
- [ ] **A mast, post or chain** has a core that never falls, or all above it goes with one gap.

## Windows

`tools/write.py` makes all glass the file's color, puts a white glowing
block right behind it, and fills everything else inside with black, the same way in every
style. Where a thin pane has nothing to join on one side it would cover only half of that light, so
the tool makes it a full block of glass. Where the black would end up in the open, as where
a smaller plot leaves out a part, it is more of the nearest block instead, and `grow.py` finds any that is left. The light turns gray and then black as the file ages. Where so much falls
that it would show, as beside half a pane, the mod turns it black right away, so nobody sees the light itself. It also adds
cobwebs, moss and creeping bushes for old age. Its labels are
`window light`, `cobweb`,
`creeping bush`, `bush tips`, and a `mossy` twin of each label that moss grows on. Each palette says which blocks those are, and the editor can change them. Where
it can grow is in `styles/shared/ruins.py`, the same for every style, and how many of those places have some on a ruin is a setting of the mod
(**Moss and cobwebs at a ruin**). A label can have its own patch size there too: 1 lets every light fade on its own.

Which light is brightest depends on the glass in front of it, so each file color has its own row
under `lights` in a palette, and `LIT` in `styles/shared/ruins.py` says which froglight goes with which. A color
without a row uses the `window light` label's blocks.

## New streets

A street that was just worked on has whole paving with nothing lying on it. `swept` in
`tools/write.py` takes mud, gravel, moss and leaves out of what every road is made of when new, so they only
come with wear, and a new street never looks older than its card says.

## Sparkles

`tools/sparkles.py` holds the shapes of the allays' sparkles. There are few on purpose, as many
different ones look messy, so authors share them. Change them there and run `just mc-sparkles`: the mod counts how many the picture has.

## Symbols on the map

The pins on the big map have symbols from [Pixelarticons](https://pixelarticons.com) (MIT license,
`symbols/LICENSE`). To add one, put its SVG file in `symbols/` and run `just mc-symbols`: it fills in
its shape, draws the picture for the mod and adds it to the choices in the editor. Pick ones that are easy to read when tiny.

## The lobby

`tools/lobby.py` draws the observatory a CodeCity world starts in, the paths, flower beds and small islands around it (the land itself is the same as a city's), the moon gate that leads back to it from every city, and the bench that stands wherever a city has a good view.
The atlas stands in its middle: an enchanting table named "Atlas", which the mod goes by, with shelves placed so the game's letters fly to it.
The observatory's floor is the gem laid out like a medieval city's landing area. Its outside is green and bare copper, dark stone and wood, with warm windows on all eight sides.
Change them there and run `just mc-lobby`. They show in new worlds, and in a city once it is built again.

## Backs and sides

`tools/backs.py` makes a building's back plain and its sides a little plainer, so you can tell
where the front is. The front stays as drawn. Each style says how in `PLAIN` in its `<style>.py`:
`off` is trim to leave out, `flat` turns into plain wall, `posts` does too except in level lines and at
the corners, `lines` does except at the corners and in level lines along most of the wall, so a back still
shows its era, and `small` shrinks the windows, closing
what is left with one of `fill`. A balcony with a `flat` floor goes completely, with all that stands on
it. Holograms and the lights behind them stay. A style without `PLAIN` keeps its walls as drawn.

## Billboards

Each style's `boards.py` draws the frames pictures hang in, with `billboard` from
`styles/shared/streets.py`: one layer at a time, as you would see it.

### Before you call one checked

1. In the game, one picture at a time and full size: front, right, back, left, the street up close, and the roof. Several
   buildings on one sheet only show outlines. Never judge details from it.
2. For each picture, write down what a good builder would say is wrong. Nothing to say about a side means look again.
3. Hold it next to a reference of the same kind, then next to the other buildings of its style and the eras before and after.
4. Fix it, and start again at 1, for a small, a big and a worn one. Say which sides and sizes you saw, and which you didn't.

## Looking at it without the game

```sh
just mc-pack-flat build/flat.png aetherpunk/plant victorian/avenue
just mc-pack-corner build/corner.png aetherpunk/pod aetherpunk/blade
just mc-pack-roads build/roads.png art_deco aetherpunk:Glacier # every road from above, new and all worn, and how busy it is
```

This draws shipped drawings as flat pictures in seconds: all four sides of a building,
or the entrance and ground of a street. The second one shows a building from its front right and
back left corners, which tells you more about its shape. They are good for shapes and plain or busy walls. Judge how a
building looks only in the game.

## Looking at it in the game

```sh
# NAME=building,floors,plot,age,color,palette
just mc-pack-grow aetherpunk a=crates,5,36,0,orange,Chrome b=crates,5,36,100,orange,Chrome
just mc-photo-open night new=a ruined=b     # or day; wait for "night ready"
just mc-photo-look new turn=30 far=36 up=10 aim=9 night=yes
just mc-photo-sheet build/pair.png 2 "new:turn=30 night=yes" "ruined:turn=30 night=yes"
just mc-photo-close
```

`python3 minecraft/studio/tools/look.py` with nothing after it explains the views.
Day and night can be open together, and so can `day` and `day2`, to share a lot of plots by
day (put `add` last to leave the open one alone). Pictures land in `studio/build/walk/pic`, which
is emptied by the next open without `add`, so copy out any worth keeping.

`python3 minecraft/studio/tools/gates.py medieval` stands a style's five gates in plots `gate-1` to
`gate-5`, straight from its `street.py`, with everything that may grow on them. To see what the pack
makes of them, `just mc-look thalida/codecity gates-0` takes pictures by day of four streets of each width,
new, worn and old, for the first era.

Before drawing details, put a new style's shapes beside the other styles' in one plain
material. `just mc-photo-plain new ruined` makes `new-plain` and `ruined-plain` to open
the same way.

`tools/loose.py` and `tools/standing.py` say more about one grown plot: pieces
touching nothing, and how much of a building still stands when it is ruined.

## Reviewing

`judge/` has the sheets that reviewers follow. Real builds to compare with are
other people's work: keep them in `studio/build` and never commit them.
