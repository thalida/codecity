# Build system rules

What Thalida has decided about how the Minecraft mod makes buildings, and how work on it is done.
Newer decisions replace older ones, so change this file when one does. Check every step against the
list at the end.

## The goal

A build system that fully works for any pack. The medieval pack is its test.

## Fixed: what CodeCity decides

Everything else may change.

- **Size:** a file's plot is square, 18 to 48 blocks wide. Buildings stay inside it.
- **Floors:** a file has a number of floors, from 1. Every one is real; the roof isn't counted.
- **Color:** one of 11 hues, on the walls: red, orange, yellow, green, lime, cyan, light blue, blue,
  purple, magenta, pink. Never white, black, brown or gray.
- **Age:** decides which pack is used (medieval is the oldest) and how weathered the building is.
- **The front**, with its one main door, faces the street.

## The code

1. No look in the code: no sizes, scores, block names, limits or special cases for a style. Those
   live in the pack.
2. Every change must work for a pack that doesn't exist yet. If only medieval needs it, it belongs in
   the medieval pack.
3. Keep it simple. Fewer ideas beat more. The current system (tiles, layouts, palettes, labels) may
   be replaced by anything better.
4. No checks written for one past mistake.
5. A percent or frequency of 0 means never. Leaving something out means no restriction.
6. A block without a label never changes.

## The editor

1. It is for developing CodeCity only. It never ships with the mod.
2. It can do everything needed to make a pack, from empty to saved. Packs aren't made by scripts that
   write their files.
3. Building happens with real blocks in a real Minecraft world. Everything saves inside the build.
4. Project files change only on Save pack. The button is on every screen.
5. No modes and no secret keys. Clicking picks, clicking again lets go. Deleting asks first.
6. Short, plain words. Nothing on a screen is specific to one style.
7. Only add what the next build needs. The drawn design is a starting point, not a contract.

## Buildings

1. Only blocks from the plain game, placed the way the game allows. No floating parts, no accidental
   gaps, nothing that falls or grows.
2. Insides stay empty and lit, with nowhere for monsters to appear.
3. Weathering is gradual and follows the last edit. Buildings don't collapse.
4. Original designs, never copies of someone's build.

## Medieval

1. It starts over: an empty pack and new research. The earlier medieval builds aren't opened, copied
   or adjusted.
2. Order: research, build whole buildings, score, turn them into something CodeCity can repeat, score
   again, fix, repeat.

## Judging

1. Only real in-game pictures, without shaders, are shown or scored.
2. Buildings are hidden among many different real builds and scored by fresh reviewers. Each round
   ends with a heat map.
3. A style passes when reviewers pick mine no more often than real builds, my average is within 5
   points of the real average, and there are at least 6 new reviewers a sheet. The mark is never made
   easier.
4. Never held against a building: the file's color, its height or width alone, the square plot.
5. Real scores are reported, bad ones too. Nothing is called good before it has passed.
6. Thalida sees finished buildings after they pass, and approves everything before it goes in the mod.

## Check at every step

- [ ] Would a neon pack use this change as it is?
- [ ] Is there a new number, name or special case in the code that describes a look?
- [ ] Is this the simplest way, and does the next build need it?
- [ ] Did I use the real game and real blocks?
- [ ] Did I test it, and look at the whole result?
- [ ] Did I leave the old medieval builds alone?
- [ ] Have I said plainly what changed, what isn't done and what I couldn't check?
