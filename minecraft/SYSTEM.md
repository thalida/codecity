# One system that builds a city

**[CITY.md](CITY.md) says what the city shows and why. This file says how it is built.** Where they differ, that page wins.

Any repo goes in, and one system builds its city. There are five parts, and each exists once. Everything in the city is a
row in one table. A row has no logic of its own, but for what makes
a spot good for it.

## The five parts

| Part          | Its one job                                                                                                               | What nothing else may do                                                                                |
| ------------- | ------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| **1. Facts**  | Works out once what is known about each file, folder, commit, person and the repo: size, lines, edits, dates, wear, style | count, compare, average, rank or break a tie                                                            |
| **2. Amount** | Turns any fact into how much, from 0 to 1, with one formula                                                               | have a bend, a threshold, a cap or an "at least" of its own                                             |
| **3. Look**   | Slides between what a style or setting says for 0 and for 1: a size, blocks, a color, light, a sound                      | name a block, a color or a number for how something looks                                               |
| **4. Place**  | Decides where things stand, how much room each gets and how many fit                                                      | work out on its own how far something is or what stands where. What makes a spot good is up to each row |
| **5. Show**   | Knows once where you are and what you look at, and decides what appears, what fades, and which of two things wins         | ask which street this is, pick the nearest, or fade by itself                                           |

A fact goes through them in this order, and never back: **fact → amount → look → place → show.**

## The one table

Each thing says only this: which fact, what it looks like at 0 and at 1, how it is placed, and when it shows.

| Thing                                                    | Facts                                                    | From 0 to 1                                                                          | Placed                                    | Shown                                                 |
| -------------------------------------------------------- | -------------------------------------------------------- | ------------------------------------------------------------------------------------ | ----------------------------------------- | ----------------------------------------------------- |
| Building                                                 | bytes, lines, wear, style, type, path, a picture's shape | narrow to wide, low to high, new to worn to gone, its own style to parts of the next | on its plot                               | always                                                |
| Windows                                                  | wear                                                     | lit, dim, dark, and out where it would show                                          | with its building                         | always                                                |
| Cobwebs and moss                                         | wear                                                     | none to everywhere they can be                                                       | on buildings, streets and gates           | always                                                |
| Picture, letter, billboard                               | type, wear                                               | all its light to what a ruin keeps                                                   | on its building                           | nearest in view                                       |
| Bats                                                     | wear                                                     | none to as many as a setting says                                                    | around their building                     | nearest first                                         |
| Street                                                   | how much is inside it, wear, style                       | narrow to wide, new to worn to gone, its own style to parts of the next              | by the layout                             | always                                                |
| Gate                                                     | buildings right on its street, wear, style               | low to high, new to worn to gone, its own style to parts of the next                 | at its street's start                     | always                                                |
| Lamps, barrels, pots and the like                        | none: decoration, but they wear with the street          |                                                                                      | along streets, as busy as a setting says  | always                                                |
| Fog, creaks, old specks                                  | wear of the street you are on                            | none to the most                                                                     |                                           | where you are                                         |
| Hum, new specks                                          | wear of the street you are on                            | the most to none                                                                     |                                           | where you are                                         |
| Lamp light, music, arrival sound                         | wear and style of the street you are on                  | all of it to what a ruin keeps                                                       |                                           | where you are                                         |
| Tree and what lies under it                              | date, files changed, folder, month, season, ID           | small to big, narrow to wide                                                         | by its street, around the city            | always                                                |
| Allay                                                    | commits, name                                            | small to big, few to many sparkles                                                   | at its person's trees                     | nearest in view                                       |
| Gem, city name                                           | the repo                                                 |                                                                                      | over the plaza                            | always                                                |
| Title and light on arrival                               | the repo                                                 |                                                                                      | on the screen                             | as you arrive                                         |
| Island                                                   | how much room the city takes                             |                                                                                      | under the city                            | always                                                |
| Landmark                                                 | the one with the most or least of one fact               |                                                                                      | on what it is about                       | nearest, pinned                                       |
| Name, icon                                               | name, type                                               |                                                                                      | on what it is about                       | nearest in view                                       |
| Card                                                     | the facts its thing uses, in the table's order           |                                                                                      |                                           | what you look at                                      |
| Glow                                                     |                                                          |                                                                                      | on the thing                              | what you look at                                      |
| Maps                                                     | the same rows, seen from above                           | the same colors, as a row says                                                       | where the thing is                        | the map's view                                        |
| Bar over the hotbar                                      | how much is inside each street, where it is              |                                                                                      | over the hotbar                           | nearest, bigger from farther                          |
| Land, its ground, lakes, benches, plants, boulders, logs | none: decoration                                         |                                                                                      | on the land, as much as there is room for | always                                                |
| Underside, crystals, chimes, mist of waterfalls          | none: decoration                                         |                                                                                      | on the island                             | always, chimes close by and mist until your view ends |
| Sky                                                      | the time of day                                          | night to day                                                                         |                                           | always                                                |
| Lobby, portals, the wall around the island               | none: how you get in, out and stay                       |                                                                                      | the same for every city                   | always                                                |

**How you can tell a row is right:** take away its line and the thing is gone, everywhere. Change its fact and the building, its
card, its pin and both maps change with it.

## When something doesn't fit

1. It is the same as another row with small differences: **make it one row.** The city may change a little.
2. One of the five parts can't do what it needs: **extend that part**, for everything.
3. Neither: **it goes.** It never gets a rule of its own.

Each time something moves to its row, the code, settings, tests and notes it used before go in the same step.

## What exists today

| Part       | There is                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Still missing                                                                                                                                                                                                                                                                                                                                   |
| ---------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Facts**  | `Facts`, kept with its city: every file, folder, commit, person and landmark, the smallest, usual and biggest of each amount, and today. `Says` words them                                                                                                                                                                                                                                                                                                                                                                                                                                               |                                                                                                                                                                                                                                                                                                                                                 |
| **Amount** | `core/amount`: `Scale` is the bend, `Aging` the straight line of wear, `Amount` what comes out of both, and `Turns` says who goes first when only some do. `Amounts` is the one place that says which fact sets what. How far something is to its next style (`Work.part`, by the day) says how many of its parts are made as in that one (`Palette`, from the list `Next` in each pack). Those wear, fall and get mossy by the same amount as before, which `WearTest` checks. Sizes, trees, allays and their sparkles, widths, gates, hills, the map, the bar and everything that wears go by them     | each width of gate has its own highest and lowest. nothing else known                                                                                                                                                                                                                                                                           |
| **Look**   | new, worn and gone in every style (`Palette`), what a ruin keeps, one look for both maps. Hardly any look numbers left for the land                                                                                                                                                                                                                                                                                                                                                                                                                                                                      | the island's underside, the sky and the map still have their looks in the code. How much of worn paving is moss and bare earth is in the drawing tools                                                                                                                                                                                          |
| **Place**  | `Held` and `Exposed` for blocks. `BlockRect.away` is how far anything built is, and `just mc-places` says whether anything moved. Lakes, benches and lamps fill up to one setting each                                                                                                                                                                                                                                                                                                                                                                                                                   | each still works out by itself whether a spot is free. They keep a search of their own, as all they share is trying spots until there is enough, while a bench needs a view, a lake level ground and a lamp room to walk (Mine, 2027-01-02)                                                                                                     |
| **Show**   | `Nearest` for icons, names, pictures and trees, and one setting for how many show at once. `Street.nearest` is the street you are on, its plaza included, for everything that asks, and `Street.near` how much you are on it, for its fog, light, specks, music, hum and creaks. `Looking` is what you look at, for its card, its outline, its allays and the bar. `Fade` is the one way things come, go or follow over time (the outline, the bar, names, marks on the map, and the fog, light and hum of streets) and get less with distance (icons, names, pictures, sparkles and the air of streets) | nothing known. The big map finds what is under the mouse itself, in the same order. Cards, the title and the light on arrival come in, stay and go on a schedule of their own, as nothing else does. Bats are real animals with a home, and the bar counts how much is in a street too, so both sort for themselves, by the same limit for bats |

## Order

Each step ends with the tests green, a look in the game, the old code gone, and no note left for it in [audit/](audit/). Only then
it is ticked, and only then the next one starts (Mine, 2027-01-02).

- [x] **Audit**: every file read against CITY.md, in [audit/](audit/). It is how this table is checked, not a list of fixes. A blind second
      read found that the first missed about a third, so each part is read again before it is built. What a part covers goes from
      there in the same step, and the folder goes with the last one
- [ ] **Facts**, and cards, landmarks and maps read them. Ticked too early: what a street is, is still worked out three times,
      and a file's color and icon come from two lists that don't agree
- [ ] **Amount**: one bend, from a date or a count all the way to what you see
- [x] **The blend between styles** (Thalida, 2027-01-02): one amount for how far a file is to its next style, used by buildings,
      streets and gates. The fixed Early and Late sets of materials go. Right after Amount
- [x] **The packs' files and folders get the names the game shows**: `medieval`, `victorian`, `art_deco`, `modern`, `aetherpunk`
      (Thalida, 2027-01-02). Right after the blend, as both change the same files
- [ ] **Show**: where you are, what you look at, what appears, fades and wins. Ticked too early: how big a name is, is still one
      rule written five times
- [ ] **Place**: lakes, benches, plants, lamps, crystals, groves, the island
- [ ] **Look**: what is still in the code goes to a style or a setting
- [ ] **Nothing left outside**: a second reader checks a random part of the code again, and says how much was missed

## The settings

All of them are in one file, `core/src/main/resources/codecity/settings.json`. Nothing else lists them, this page included.

- **`values`** has every value once. What isn't there is as on the website.
- **`editor`** has what there is to choose, and the editor draws itself from it.
- **`with`** makes one setting move others that are about the same thing.

A number that decides how something looks, sounds or behaves is in the settings or in a style, and never in the code or the
drawing tools. First try to need none: work it out from the city itself, with the one formula. What is left is the low or the
high end of a row, or a real choice about all cities. It gets a control in the editor, unless one that exists can move it.
