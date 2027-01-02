# One system that builds a city

**[CITY.md](CITY.md) says what the city shows and why. This file says how it is built.** Where they differ, that page wins.

Any repo goes in, and one system builds its city. There are five parts, and each exists once. Everything in the city is a
row in one table. A row has no logic of its own.

## The five parts

| Part          | Its one job                                                                                                               | What nothing else may do                                      |
| ------------- | ------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| **1. Facts**  | Works out once what is known about each file, folder, commit, person and the repo: size, lines, edits, dates, wear, style | count, compare, average, rank or break a tie                  |
| **2. Amount** | Turns any fact into how much, from 0 to 1, with one formula                                                               | have a bend, a threshold, a cap or an "at least" of its own   |
| **3. Look**   | Slides between what a style or setting says for 0 and for 1: a size, blocks, a color, light, a sound                      | name a block, a color or a number for how something looks     |
| **4. Place**  | Decides where things stand, how much room each gets and how many fit                                                      | search for a spot, keep a distance or try a number of times   |
| **5. Show**   | Knows once where you are and what you look at, and decides what appears, what fades, and which of two things wins         | ask which street this is, pick the nearest, or fade by itself |

A fact goes through them in this order, and never back: **fact → amount → look → place → show.**

## The one table

Each thing says only this: which fact, what it looks like at 0 and at 1, how it is placed, and when it shows.

| Thing                                                    | Facts                                                    | From 0 to 1                                      | Placed                                    | Shown                        |
| -------------------------------------------------------- | -------------------------------------------------------- | ------------------------------------------------ | ----------------------------------------- | ---------------------------- |
| Building                                                 | bytes, lines, wear, style, type, path, a picture's shape | narrow to wide, low to high, new to worn to gone | on its plot                               | always                       |
| Windows                                                  | wear                                                     | lit, dim, dark                                   | with its building                         | always                       |
| Cobwebs and moss                                         | wear                                                     | none to everywhere they can be                   | on buildings, streets and gates           | always                       |
| Picture, letter, billboard                               | type, wear                                               | all its light to what a ruin keeps               | on its building                           | nearest in view              |
| Bats                                                     | wear                                                     | none to as many as a setting says                | around their building                     | nearest first                |
| Street                                                   | how much is inside it, wear, style                       | narrow to wide, new to worn to gone              | by the layout                             | always                       |
| Gate                                                     | buildings right on its street, wear, style               | low to high, new to worn to gone                 | at its street's start                     | always                       |
| Lamps, carts, barrels                                    | none: decoration, but they wear with the street          |                                                  | along streets, as busy as a setting says  | always                       |
| Fog, creaks, old specks                                  | wear of the street you are on                            | none to the most                                 |                                           | where you are                |
| Hum, new specks                                          | wear of the street you are on                            | the most to none                                 |                                           | where you are                |
| Lamp light, music, arrival sound                         | wear and style of the street you are on                  | all of it to what a ruin keeps                   |                                           | where you are                |
| Tree and what lies under it                              | date, files changed, folder, month, season, ID           | small to big, narrow to wide                     | by its street, around the city            | always                       |
| Allay                                                    | commits, name                                            | small to big, few to many sparkles               | at its person's trees                     | nearest in view              |
| Gem, city name                                           | the repo                                                 |                                                  | over the plaza                            | always                       |
| Island                                                   | how much room the city takes                             |                                                  | under the city                            | always                       |
| Landmark                                                 | the one with the most or least of one fact               |                                                  | on what it is about                       | nearest, pinned              |
| Name, icon                                               | name, type                                               |                                                  | on what it is about                       | nearest in view              |
| Card                                                     | the facts its thing uses, in the table's order           |                                                  |                                           | what you look at             |
| Glow                                                     |                                                          |                                                  | on the thing                              | what you look at             |
| Maps                                                     | the same rows, seen from above                           | the same colors, as a row says                   | where the thing is                        | the map's view               |
| Bar over the hotbar                                      | how much is inside each street, where it is              |                                                  | over the hotbar                           | nearest, bigger from farther |
| Land, its ground, lakes, benches, plants, boulders, logs | none: decoration                                         |                                                  | on the land, as much as there is room for | always                       |
| Underside, crystals, chimes                              | none: decoration                                         |                                                  | on the island                             | always                       |
| Sky                                                      | the time of day                                          | night to day                                     |                                           | always                       |
| Lobby, portals, the wall around the island               | none: how you get in, out and stay                       |                                                  | the same for every city                   | always                       |

**How you can tell a row is right:** take away its line and the thing is gone, everywhere. Change its fact and the building, its
card, its pin and both maps change with it.

## When something doesn't fit

1. It is the same as another row with small differences: **make it one row.** The city may change a little.
2. One of the five parts can't do what it needs: **extend that part**, for everything.
3. Neither: **it goes.** It never gets a rule of its own.

Each time something moves to its row, the code, settings, tests and notes it used before go in the same step.

## What exists today

| Part       | There is                                                                                                                                                                            | Still missing                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| ---------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Facts**  | `Facts`, kept with its city: every file, folder, commit, person and landmark, the smallest, usual and biggest of each amount, and today. `Says` words them                          |                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| **Amount** | `Scale` for sizes, trees, allays, widths, gates, and the hills and lakes of the land. Wear is one straight line, and each edit takes off the same share (`Aging`). Bats follow wear | the map, the bar over the hotbar and how trees crowd still have curves of their own. Each width of gate has its own lowest and highest, so a quiet wide street can have a higher gate than a busy lane. Street lamps, and letters and patterns on buildings, wear twice. Damp spots lose more than a full ruin should and dry ones less. Everyone's trees get the same sparkles. The arrival sound of one style never gets lower or slower. How far a file is to its next style only picks one of three fixed sets of materials |
| **Look**   | new, worn and gone in every style (`Palette`), what a ruin keeps, one look for both maps. Hardly any look numbers left for the land                                                 | the island's underside, the sky and the map still have their looks in the code, and how much moss and how many cobwebs there are is in the drawing tools                                                                                                                                                                                                                                                                                                                                                                        |
| **Place**  | `Held` and `Exposed` for blocks. Lakes, benches and lamps fill up to one setting each                                                                                               | one placer. Lakes, benches, plants, lamps, crystals and groves still search on their own                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| **Show**   | `Nearest` for icons, names, pictures and trees, and one setting for how many show at once                                                                                           | one answer to "where am I" and "what do I look at", one fade, one order for who wins. Bats and landmarks pick the nearest on their own                                                                                                                                                                                                                                                                                                                                                                                          |

## Order

Each step ends with the tests green, a look in the game, and the old code gone.

- [x] **Audit**: every file read against CITY.md, in [audit/](audit/). It is how this table is checked, not a list of fixes. A blind second
      read found that the first missed about a third, so each part is read again before it is built. What a part covers goes from
      there in the same step, and the folder goes with the last one
- [x] **Facts**, and cards, landmarks and maps read them
- [ ] **Amount**: one bend, from a date or a count all the way to what you see
- [ ] **The blend between styles** (Thalida, 2027-01-02): one amount for how far a file is to its next style, used by buildings,
      streets and gates. The fixed Early and Late sets of materials go. Right after Amount
- [ ] **The packs' files and folders get the names the game shows**: `medieval`, `victorian`, `art_deco`, `modern`, `aetherpunk`
      (Thalida, 2027-01-02). Right after the blend, as both change the same files
- [ ] **Show**: where you are, what you look at, what appears, fades and wins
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
