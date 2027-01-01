# What the city is

This page says what the city shows and why. Nothing else decides that. Whatever the code does that isn't here gets
removed, or is asked about first. It is a **first draft**: it says how things are today, not how they have to stay.

- **Yours**: Thalida decided it.
- **Mine**: Claude decided it. It stays only if Thalida says so.
- **Website**: it works this way in CodeCity.
- **Not checked**: written from the notes, not yet traced in the code.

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

| What we know               | What you see                                | How                                                      | Who decided           |
| -------------------------- | ------------------------------------------- | -------------------------------------------------------- | --------------------- |
| Its type                   | the building's color and the icon over it   | 11 colors, 96 icons                                      | Yours and the website |
| Its bytes                  | how wide it is, 9 to 40 blocks              | each doubling adds as much                               | Website               |
|                            | where that starts and ends                  | everything under 2 KB is as narrow, over 512 KB as wide  | Mine                  |
| Its lines                  | how many floors, 1 to 32                    | by the square root, so the first lines add the most      | Website               |
|                            | where that starts and ends                  | everything under 40 lines has 1 floor, over 5,000 has 32 | Mine                  |
| A picture's shape          | how tall its building is for its width      | as the picture, within limits                            | Website               |
| Another file without lines | how tall it is                              | 0.7 of its width                                         | Website               |
| Nothing in it              | a roped-off plot                            |                                                          | Yours                 |
| Weeks it was worked on     | the style                                   | from 1, 2, 3, 6 and 12 weeks                             | Yours                 |
|                            | an early, usual or late look of the style   | by how close the next style is                           | Mine                  |
| When it was worked on      | how worn it is, in percent                  | fast at first, half at 2 years, all at 10                | Yours                 |
|                            | how much an edit repairs                    | 4 in a row undo a ruin, the first the most               | Yours                 |
|                            | it is new again when it reaches a new style |                                                          | Mine                  |
| No date                    | 50% worn                                    |                                                          | Mine                  |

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

| What we know       | What you see                                                 | How                                                                                         | Who decided           |
| ------------------ | ------------------------------------------------------------ | ------------------------------------------------------------------------------------------- | --------------------- |
| What is in it      | where its street is and what stands on it                    |                                                                                             | Website               |
| How big that is    | one of five widths                                           | Not checked: the code has two ways, by how much is inside and by how wide its buildings are | Five widths are yours |
| The styles in it   | the style of the street                                      | the most common one                                                                         | Yours                 |
|                    | styles next to it count for a third too                      |                                                                                             | Mine                  |
| The wear in it     | how worn the street is                                       | the average, without the quarter at each end                                                | Yours                 |
| How many buildings | how high its gate is                                         | 2 blocks more for each doubling                                                             | Mine                  |
| No files in it     | the style of the street it leaves                            |                                                                                             | Mine                  |
| It is the root     | the main street, its fixed gate, the gem and the repo's name |                                                                                             | Yours                 |

## A commit is a tree

| What we know    | What you see                              | How                                                                 | Who decided                |
| --------------- | ----------------------------------------- | ------------------------------------------------------------------- | -------------------------- |
| Its folder      | which street it stands by, newest closest | none: the main street. Gone: an old grove                           | Yours                      |
| Its month       | its leaves                                |                                                                     | Yours                      |
| Its season      | one of three woods                        |                                                                     | Yours                      |
| Its age         | how tall it is                            | full grown after 2 years, the same after that                       | Yours                      |
| Its files       | how wide it is                            | next to the repo's other commits, where buildings go by fixed sizes | Mine, and it breaks rule 1 |
| Its number (ID) | small differences in shape                |                                                                     | Yours                      |

## A person is an allay

| What we know     | What you see                     | How                           | Who decided                            |
| ---------------- | -------------------------------- | ----------------------------- | -------------------------------------- |
| Who it is        | one allay, its color and sparkle | color and shape from the name | Yours, the way they are picked is mine |
| How many commits | its size and how many sparkles   | next to whoever has the most  | Website and mine                       |
| Which commits    | which trees it flies between     |                               | Yours                                  |

## Decoration

It means nothing about the code. It is the same each time for a repo.

Land, hills, lakes, waterfalls, plants, boulders, logs, benches, lamps, carts and barrels, front door lamps, the island's underside, the
sky, day and night, weather, music, arrival sounds and light, and the lobby. What each has was decided with Thalida. How much of it,
how big and where is mostly mine. **Not checked** one by one here yet.

## What isn't shown, or only partly

| What                                        | How                                                                                | Who decided                     |
| ------------------------------------------- | ---------------------------------------------------------------------------------- | ------------------------------- |
| Names, icons, pictures, trees with sparkles | only the nearest ones, up to a set number                                          | Mine                            |
| Most of the 796 values                      | 63 can be changed in the editor, with what follows them. The rest only in the file | 63 is yours, which ones is mine |
| Weeks worked on                             | a file's last 50 days of work are known, so very busy files lack their oldest      | Website                         |

## Not on this page yet

Cards, maps, pins, the bar over the hotbar, the lobby, getting in and out, and what can happen to you. They show what is above or
help you get around. They still have to be written down here the same way.
