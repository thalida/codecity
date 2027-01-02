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

| Thing                    | Facts                                          | From 0 to 1                              | Placed                | Shown            |
| ------------------------ | ---------------------------------------------- | ---------------------------------------- | --------------------- | ---------------- |
| Building                 | bytes, lines, wear, style, kind of file        | narrow to wide, low to high, new to gone | on its plot           | always           |
| Windows                  | wear                                           | lit, dim, dark                           | with its building     | always           |
| Picture, billboard       | wear                                           | bright to dim                            | on its building       | nearest in view  |
| Bat                      | wear                                           | none to one                              | around its building   | nearest in view  |
| Street                   | how much is in it, wear, style                 | narrow to wide, new to gone              | by the layout         | always           |
| Gate                     | buildings right on it, wear, style             | low to high, new to gone                 | at its street's start | always           |
| Lamps, carts, barrels    | none: decoration                               |                                          | along streets         | always           |
| Fog, hum, creaks, specks | wear of the street you are on                  | none to the most, or the other way       |                       | where you are    |
| Lamp light, music, notes | wear and style of the street you are on        | all of it to what a ruin keeps           |                       | where you are    |
| Tree                     | date, files changed, folder, season            | small to big, narrow to wide             | around the city       | always           |
| Allay                    | commits                                        | small to big, few to many sparkles       | at its person's trees | nearest in view  |
| Gem, city name           | the repo                                       |                                          | over the plaza        | always           |
| Landmark                 | the one with the most or least of one fact     |                                          | on what it is about   | nearest, pinned  |
| Name, icon               | name, kind                                     |                                          | on what it is about   | nearest in view  |
| Card                     | the facts its thing uses, in the table's order |                                          |                       | what you look at |
| Maps                     | the same rows, seen from above                 | the same colors, as a row says           | where the thing is    | the map's view   |
| Lakes, benches, plants   | none: decoration                               |                                          | on the land           | always           |

**How you can tell a row is right:** take away its line and the thing is gone, everywhere. Change its fact and the building, its
card, its pin and both maps change with it.

## When something doesn't fit

1. It is the same as another row with small differences: **make it one row.** The city may change a little.
2. One of the five parts can't do what it needs: **extend that part**, for everything.
3. Neither: **it goes.** It never gets a rule of its own.

Each time something moves to its row, the code, settings, tests and notes it used before go in the same step.

## What exists today

| Part       | There is                                                                                | Still missing                                                                              |
| ---------- | --------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| **Facts**  | `FileFacts`, `Wear`, `Eras`, `Discoveries`, `CityIcons`, each with a part of them       | one place with all of them. Today cards, pins, maps and trees each work some out again     |
| **Amount** | `Scale` for sizes, trees, allays, widths and gates. Wear is one straight line (`Aging`) | gates, the map, the bar over the hotbar and how trees crowd still have curves of their own |
| **Look**   | new, worn and gone in every style (`Palette`), what a ruin keeps                        | the land, island, sky and map still have their looks in the code                           |
| **Place**  | `Held` and `Exposed` for blocks                                                         | one placer. Lakes, benches, plants, lamps, crystals and groves each search on their own    |
| **Show**   | `Nearest` for icons, names, pictures and trees                                          | one answer to "where am I" and "what do I look at", one fade, one order for who wins       |

## Order

Each step ends with the tests green, a look in the game, and the old code gone.

- [x] **Audit**: every file read against CITY.md, in [audit/](audit/). It is how this table is checked, not a list of fixes. A blind second
      read found that the first missed about a third, so each part is read again before it is built. What a part covers goes from
      there in the same step, and the folder goes with the last one
- [ ] **Facts**, and cards, landmarks and maps read them
- [ ] **Amount**: one bend, from a date or a count all the way to what you see
- [ ] **Show**: where you are, what you look at, what appears, fades and wins
- [ ] **Place**: lakes, benches, plants, lamps, crystals, groves, the island
- [ ] **Look**: what is still in the code goes to a style or a setting
- [ ] **Nothing left outside**: a second reader checks a random part of the code again, and says how much was missed

## The settings

All of them are in one file, `core/src/main/resources/codecity/settings.json`. Nothing else lists them, this page included.

- **`values`** has every value once. What isn't there is as on the website.
- **`editor`** has what there is to choose, and the editor draws itself from it.
- **`with`** makes one setting move others that are about the same thing.

A setting is the low or the high end of a row, or a real choice about all cities. Before adding one, ask whether the city itself
can say it, or whether one that exists can move it.
