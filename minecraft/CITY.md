# What the city is

This page says what the city shows and why. Nothing else decides that, and [SYSTEM.md](SYSTEM.md) only says how to get there. Whatever the code does that isn't here gets
removed, or is asked about first. It is a **first draft**: it says how things are today, not how they have to stay.

- **Yours**: Thalida decided it.
- **Mine**: Claude decided it. It stays only if Thalida says so.
- **Website**: it works this way in CodeCity.

## The rules everything should follow

Proposed. Today the code breaks each of them somewhere.

1. **One fact, one meaning.** Something you see comes from one fact about the repo, and the same fact always looks the same.
2. **One number for one thing.** How worn a file is, is one number, and everything that shows wear follows that number the
   same way: blocks, windows, holes, fog, sounds, the map.
3. **A little more in, a little more out.** No stalls, no jumps and no hidden starting points. Steps only where they are
   wanted, such as the five styles.
4. **The style says what it looks like, never how much.**
5. **Decoration is called decoration.** What means nothing about the code is on its own list.

## A file is a building

| What we know                     | What you see                                                                | How                                                                                                           | Who decided           |
| -------------------------------- | --------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------- | --------------------- |
| Its type                         | the building's color and the icon over it                                   | 11 colors, 96 icons                                                                                           | Yours and the website |
| Its bytes                        | how wide it is, 9 to 40 blocks                                              | each doubling adds as much                                                                                    | Website               |
|                                  | where that starts and ends                                                  | everything under 2 KB is as narrow, over 512 KB as wide                                                       | Mine                  |
| Its lines                        | how many floors, 1 to 32                                                    | by the square root, so the first lines add the most                                                           | Website               |
|                                  | where that starts and ends                                                  | everything under 40 lines has 1 floor, over 5,000 has 32                                                      | Mine                  |
| A picture's shape                | how tall its building is for its width                                      | as the picture, within limits                                                                                 | Website               |
| Another file without lines       | how tall it is                                                              | 0.7 of its width                                                                                              | Website               |
| Nothing in it                    | a roped-off plot                                                            |                                                                                                               | Yours                 |
| Its path                         | which design of the style it gets                                           | any that fits its size, picked by chance from the path, so always the same one. Moving the file can change it | Mine                  |
|                                  | which color set of the style                                                | by chance from the path, among those for how far it is in its style                                           | Mine                  |
| A picture, a font, or other data | on its front: the picture, a letter in that font, or a pattern of its bytes | SVGs show nothing, as the game can't draw them                                                                | Website               |
| Weeks it was worked on           | the style                                                                   | from 1, 2, 3, 6 and 12 weeks                                                                                  | Yours                 |
|                                  | an early, usual or late look of the style                                   | by how close the next style is                                                                                | Mine                  |
| When it was worked on            | how worn it is, in percent                                                  | fast at first, half at 2 years, all at 10                                                                     | Yours                 |
|                                  | how much an edit repairs                                                    | 4 in a row undo a ruin, the first the most                                                                    | Yours                 |
|                                  | it is new again when it reaches a new style                                 |                                                                                                               | Mine                  |
| No date                          | 50% worn                                                                    |                                                                                                               | Mine                  |
| No list of when it was worked on | wear goes by the date of the file instead                                   |                                                                                                               | Mine                  |

### From percent worn to what you see

| What you see                                           | How                                                                                 | Who decided                        |
| ------------------------------------------------------ | ----------------------------------------------------------------------------------- | ---------------------------------- |
| Blocks wear                                            | not evenly: at 50% worn about 10% of a dry wall has changed                         | Mine                               |
|                                                        | damp spots go first, by their shape                                                 | Mine                               |
|                                                        | through a half-worn look on the way to a ruin, which makes wear stall               | Mine                               |
|                                                        | the one steady run that replaces this                                               | Yours, not finished                |
| Holes                                                  | start at 33% worn and follow a curve of their own                                   | The start is yours, the curve mine |
| How much is gone from a ruin                           | roofs 28%, walls 16%, windows 35%, trim 15%, fittings 45%, garden plants 85%        | Mine, toned down by you            |
| Windows go dark                                        | one after another, by the same number as the blocks                                 | Yours                              |
| Cobwebs and moss                                       | more with wear, the first one in sight                                              | Yours                              |
| Bats                                                   | the likelier the more worn                                                          | Mine                               |
| Pictures get darker                                    | as the blocks wear, and keep 35% of their light                                     | Mine                               |
| Fog, hum, creaks, specks in the air, colors on the map | straight by percent, so at 50% they are halfway while the walls have hardly changed | Mine, and it breaks rule 2         |
| The word on the card                                   | Fresh, A little worn from 10%, Worn from 33%, Very worn from 67%                    | Yours                              |

## A folder is a street

| What we know       | What you see                                                 | How                                                                                                                       | Who decided                                                         |
| ------------------ | ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| What is in it      | where its street is and what stands on it                    |                                                                                                                           | Website                                                             |
| How big that is    | one of five widths                                           | the widest of three answers: how much is in it, about a third of how wide its buildings are, and any street coming off it | Five widths are yours, the three answers are mine and the website's |
| The styles in it   | the style of the street                                      | the most common one                                                                                                       | Yours                                                               |
|                    | styles next to it count for a third too                      |                                                                                                                           | Mine                                                                |
| The wear in it     | how worn the street is                                       | the average, without the quarter at each end                                                                              | Yours                                                               |
| How many buildings | how high its gate is                                         | 2 blocks more for each doubling                                                                                           | Mine                                                                |
| No files in it     | the style of the street it leaves                            |                                                                                                                           | Mine                                                                |
| It is the root     | the main street, its fixed gate, the gem and the repo's name |                                                                                                                           | Yours                                                               |

## A commit is a tree

| What we know    | What you see                                                             | How                                                                 | Who decided                |
| --------------- | ------------------------------------------------------------------------ | ------------------------------------------------------------------- | -------------------------- |
| Its folder      | which street it stands by, newest closest                                | none: the main street. Gone: an old grove                           | Yours                      |
| Its month       | its leaves                                                               |                                                                     | Yours                      |
| Its season      | one of three woods                                                       |                                                                     | Yours                      |
| Its age         | how tall it is                                                           | full grown after 2 years, the same after that                       | Yours                      |
| Its files       | how wide it is                                                           | next to the repo's other commits, where buildings go by fixed sizes | Mine, and it breaks rule 1 |
| Its number (ID) | small differences in shape                                               |                                                                     | Yours                      |
| Its season      | what lies on the ground under it: snow, petals, flowers or fallen leaves | by its date                                                         | Yours                      |
| Nothing         | a soft light around every tree at night                                  | unseen lights 4 blocks apart around its leaves                      | Mine                       |
| No date         | no tree                                                                  |                                                                     | Mine                       |

## A person is an allay

| What we know     | What you see                     | How                           | Who decided                            |
| ---------------- | -------------------------------- | ----------------------------- | -------------------------------------- |
| Who it is        | one allay, its color and sparkle | color and shape from the name | Yours, the way they are picked is mine |
| How many commits | its size and how many sparkles   | next to whoever has the most  | Website and mine                       |
| Which commits    | which trees it flies between     |                               | Yours                                  |

## The repo as a whole

| What we know                         | What you see                                                   | How                                 | Who decided |
| ------------------------------------ | -------------------------------------------------------------- | ----------------------------------- | ----------- |
| Its name                             | the letters over the gem, the main street's name               |                                     | Yours       |
| Everything in it                     | how big the island is                                          | 5% wider than the city              | Yours       |
| The most and the least of each thing | 11 landmarks with pins, such as Oldest file and Biggest commit |                                     | Yours       |
|                                      | which one it is when several tie                               | the one closest to where you arrive | Mine        |

## Decoration

It means nothing about the code. It is the same each time for the same repo.

| What                                        | How                                                                                              | Who decided                                  |
| ------------------------------------------- | ------------------------------------------------------------------------------------------------ | -------------------------------------------- |
| Land                                        | hills about 10 high, flat by the streets, back to its own height over 60 blocks                  | That it is there is yours, the numbers mine  |
| Ground                                      | grass, moss under trees, violet on hills, teal in dips and by water, marshes in the deepest dips | Yours                                        |
| Plants, boulders, logs                      | the closer to the city the fewer                                                                 | The kinds are yours, how many and where mine |
|                                             | some plants only grow near streets of some styles                                                | Mine                                         |
| Lakes and waterfalls                        | 3 with land around, 3 over the edge, fewer on small islands                                      | Yours, fewer on small ones mine              |
| Benches                                     | about 8 on a middling island, a third each at water, the edge and facing the city                | Benches are yours, the thirds mine           |
| The island's underside                      | earth over stone, gardens at the rim, ores deep down, crystals deepest                           | Yours                                        |
| Lamps, carts and barrels                    | every 8 or 9 blocks, where there is room to walk                                                 | Mine                                         |
| Sky                                         | night, violet dawn, day, pink sunset, in 20 minutes                                              | Yours, its numbers mine                      |
| Rain, the sun and the moon                  | Minecraft's own                                                                                  | Yours                                        |
| Light of street lamps, music, arrival sound | from the style of the street                                                                     | Mine, seen and kept by you                   |
| Chimes                                      | crystals ring when you walk by, at most 3 at once                                                | Mine                                         |
| The lobby                                   | the observatory, its room, garden and portal                                                     | Yours                                        |

## Finding your way

| What                                             | How                                                                                                                   | Who decided                    |
| ------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------- | ------------------------------ |
| Two cards                                        | what it is in the code, then why it looks that way                                                                    | Yours                          |
| When a card shows                                | from 48 blocks on foot, 128 flying, after 0.4 seconds                                                                 | Yours                          |
| Which thing gets the card when several are there | the order is fixed in the code                                                                                        | Mine                           |
| Map in your hand                                 | 300 blocks across, more the higher you fly                                                                            | Yours                          |
| Big map                                          | opens at 600, centered on you. A click takes you there                                                                | Yours                          |
| What a map shows                                 | the same places by day and night, but hills, trees, glow and the styles of streets only at night                      | Mine, and it breaks rule 1     |
| Names and icons                                  | a street's, a door's, the ground's, the city's and the atlas's each have rules of their own for size, fading and room | Mine                           |
| The bar over the hotbar                          | up to 8 streets, bigger folders from farther away                                                                     | The bar is yours, how far mine |
| Lights up what you look at                       | an outline and a bit brighter                                                                                         | Yours                          |

## Getting in, and what can happen to you

| What                                                                           | How                                                                    | Who decided                                    |
| ------------------------------------------------------------------------------ | ---------------------------------------------------------------------- | ---------------------------------------------- |
| Getting in                                                                     | from the atlas in the lobby. The portal by the gem leads back          | Yours                                          |
| When a city is built again                                                     | when you pick it in the atlas and nobody is there                      | Yours                                          |
| Nothing hurts you, no hunger                                                   | unless a setting or a command says so                                  | Yours                                          |
| You get wings, a rocket and a map                                              |                                                                        | Yours                                          |
| You keep your things, no fire or vines spread, no phantoms, patrols or traders |                                                                        | The first three are yours, the last three mine |
| The edge                                                                       | an invisible wall 48 blocks out. Falling takes you to the lobby unhurt | Yours                                          |
| When a part of the mod breaks                                                  | it stays off until Minecraft restarts, and nobody is told              | Mine                                           |

## What isn't all there

| What                                     | How                                                                                  | Who decided                     |
| ---------------------------------------- | ------------------------------------------------------------------------------------ | ------------------------------- |
| File icons, names by doors, street names | the nearest 40, 60 and 500. Icons behind you count too                               | Mine                            |
| Pictures, trees with sparkles            | the nearest 24 and 300                                                               | Mine                            |
| Bats                                     | the nearest 6                                                                        | Mine                            |
| Settings                                 | 63 in the editor, with 63 more following them. The other values are only in the file | 63 is yours, which ones is mine |
| Very busy files                          | only their last 50 days of work are known                                            | Website                         |
