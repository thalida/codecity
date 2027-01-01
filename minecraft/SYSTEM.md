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

## The packs and the editor

- A pack also says its floor height, its lamps, its sounds and what sparkles.
- File colors, the 96 file types and the materials table get controls in the editor, and so does the lobby.
- The editor reads the mod's own settings and wear instead of copies. It puts the size of Minecraft's menus back.
- Opening a list of settings is slow because each row reads the whole pack again. It will be read once.
- `settings-coverage.json` is made from what the code really reads.
- Tests read a look from the pack or setting, so changing a default doesn't break them.

## Order

Each part is finished before the next begins: the tests pass, I have looked at it in the game, it is saved and pushed.

- [ ] **Wear**, with the before and after check first
- [ ] **Packs:** materials, shared rows, lamps
- [ ] **Too many at once**
- [ ] **File colors and types** in the editor
- [ ] **Placing, patches, ground and plants,** then streets and trees
- [ ] **Sky, light and the lobby**
- [ ] **Names, coming and going, who wins, words and colors**
- [ ] **The editor's own fixed parts**
- [ ] **Every rule listed by name,** with the count

## Left open

- The smallest file sizes (2 KB and 40 lines) stay as they are. Nobody has asked for them to change.
- The light map shows less than the night map: no hills, trees or wear. Making them the same is an idea, and not part of this.
