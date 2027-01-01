# Every fixed rule in the Minecraft mod

What the code, the packs and the tools decide on their own: every fixed number, color, word and rule, and every
setting that holds something back. Taken on 2027-01-01. If something is missing from it, that is a mistake in the audit.

## Not covered

- **CodeCity's website and API.** Only what the mod takes from them is here.
- **The 29 pictures** (icons, particles, the atlas). Their size was checked, not their colors or shapes.
- **The 18 symbols** of the map's pins are listed by name only.
- **Each block of the buildings' drawings.** A script read all of them for their sizes, limits and repeats. What each
  style's own drawing scripts decide is summed up per file, not number by number.
- **Long lines in some test files** were cut off when read.
- **The order of things.** What comes before what is listed only where it changes what you see.
- **What changed during the audit** was read again by hand, and is under "Changed since". Line numbers in the lists can
  be a few lines off because of it.

Every other file was read by hand or opened by a script. `audit/packs-tests-and-files.md`, part 24, says which for each
one, and a script compared that with the real files: none was left out.

## The full lists

Each rule has its place, its value, what it does, and a verdict. **SETTING**: should be a setting. **PACK**: should be
said by the pack. **STAY**: can stay fixed, with the reason, so anyone can disagree. **UNSURE**: could go either way.

| List                                                     | What is in it                                                                         | Should be a setting | Should be in the pack | Can stay | Unsure |
| -------------------------------------------------------- | ------------------------------------------------------------------------------------- | ------------------: | --------------------: | -------: | -----: |
| [City and packs](audit/city-and-packs.md)                | wear, eras, streets, trees, how packs are read                                        |                 107 |                    12 |      244 |     51 |
| [Land and streets](audit/land-and-streets.md)            | island, water, plants, layout, map colors                                             |                 279 |                    33 |      312 |     18 |
| [Places and sky](audit/places-and-sky.md)                | lobby, atlas, portal, gem, cards, allays, bats, day and weather                       |                 192 |                     8 |      359 |        |
| [Map and names](audit/map-and-names.md)                  | map, labels, icons, pictures, sky colors, wild plant files                            |                 562 |                     9 |      424 |        |
| [Pack tools and editor](audit/pack-tools-and-editor.md)  | what every style is made with, and the editor                                         |                  46 |                   113 |      290 |     36 |
| [Packs, tests and files](audit/packs-tests-and-files.md) | every pack row, drawing, file type and plant, and the tests that hold a look in place |                 720 |                   991 |      835 |    150 |
| [Settings](audit/settings.md)                            | all 794 settings, and the 284 that hold something back                                |                     |                       |          |        |

Another 54 in the first list already come from a setting. Many rows repeat for five styles or a hundred plants, so
there are far fewer separate rules than these numbers say.

## Changed because of it

| Rule                                      | Was                                                        | Now                                                            |
| ----------------------------------------- | ---------------------------------------------------------- | -------------------------------------------------------------- |
| Looks new until                           | nothing showed under 10%                                   | gone, any wear at all shows                                    |
| Walls that stay dry                       | started at 39%                                             | start at once too, with less of it at first                    |
| Creaks and drips on streets               | started at 50%                                             | come with the first wear, more and more often                  |
| The hum of a street                       | gone at 50%                                                | gets quieter all the way to 100%                               |
| Medieval climbing weeds and fallen stones | started at 71%                                             | some by then, all at the end                                   |
| Medieval wild crystals                    | all shrank after 71%                                       | shrink one after another                                       |
| Gray stone in overgrown walls             | up to a third of some walls                                | mostly moss, so the file's color shows                         |
| Day and night off                         | the time was always midnight                               | starts at midnight, and `/time` changes it                     |
| Chimney fires                             | open at some sides in three styles                         | closed at every side, in every size                            |
| A file with no date                       | counted as 50% worn                                        | the same, and a setting                                        |
| Lakes that find no room                   | left out after 24 tries                                    | the same, and a setting                                        |
| Ground colors                             | none under 55% of a reason                                 | the same, and a setting                                        |
| Gems and crystals below                   | from 30% and 65% of the full depth                         | the same, and settings                                         |
| Fresh                                     | only the day of an edit                                    | up to 10%, and a setting. Only the word, not the wear          |
| A street's wear                           | the average of only the most common word, so it could jump | the average of the middle half of its buildings, and a setting |
| Typing in the editor                      | could crash it when a field was gone                       | fixed                                                          |
| Two tips                                  | said something wrong (arch notes, bats)                    | say what happens                                               |

## What still holds something back

The ones most like the old 10% rule come first. All but the marked ones can be changed in the editor.

| Rule                                               | What it does                                                                                   | My pick                                                           |
| -------------------------------------------------- | ---------------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| Wear starts slowly (2)                             | At 10% worn 1% of the wear shows, at 33% 11%, at 50% 25%                                       | Keep: it is what makes "A little worn" look cared for             |
| Worn from (33)                                     | No holes before it, and the word on the card changes there                                     | Keep together, so the word and the look agree                     |
| The look for 100 (**fixed**)                       | A pack only says 0, 50 and 100. What it says for 100 starts at about 71% worn                  | Let packs add ages in between                                     |
| Single pieces that fall off late (**in the pack**) | Medieval hanging flowers and loose trim, neon cloth and red lights go after 71%                | Keep: a missing piece is for Very worn                            |
| Color half-life (730 days)                         | Half worn after 2 years. The website uses 90 days                                              | Keep                                                              |
| A new era (**fixed**)                              | Takes all wear away                                                                            | Keep: the building is new then                                    |
| Cobwebs (**in the tools**)                         | One on every front for sure from 15%                                                           | Keep: at least one on old buildings was asked for, the 15 was not |
| Bats from age (45)                                 | None before                                                                                    | Make it gradual                                                   |
| Icons at once (40)                                 | Only the closest 40 buildings show their file type, and those behind you count too (**fixed**) | Leave out what is behind you, then raise it                       |
| Smallest sizes (2 KB, 40 lines)                    | Files under them all look equally small                                                        | Your call                                                         |
| Pictures at once (24)                              | Farther billboards stay empty                                                                  | Raise it if it stays fast                                         |
| Glades at 0 (**fixed**)                            | Also takes away all marshes                                                                    | Take them apart                                                   |
| Main gate (**fixed**)                              | Never grows with the repo                                                                      | Stays, decided by Thalida                                         |
| No card while the city's name shows (**fixed**)    | What you look at then has none until you look at something else                                | Keep, as agreed                                                   |
| One error in a part of the mod (**fixed**)         | Turns that part off until the game restarts                                                    | Keep: it keeps the game running                                   |

## Fixed rules that should move

In the order I would do them. Each is a job of its own, and none was started.

1. **How styles age, into the packs.** `studio/tools/write.py` gives all five styles the same share of worn walls, moss,
   cobwebs, road holes, missing curbs and dark windows, and even the same stones, also modern and neon. A new pack can't
   choose. `WearTest` enforces it.
2. **Lamps that age alike.** Street and door lamps go missing in medieval and Victorian, never in the other three. Nobody decided that.
3. **Parts of styles that differ for no reason.** Medieval gets weeds and cobwebs twice and loses 35% of a roof where others
   lose 5 to 8%. Its beams and carved stone never age. Only neon has hidden lights.
4. **File colors and types, into the editor.** 11 colors, 96 types and their icons can only be changed in files.
5. **Sizes in the land.** Floors are 4 blocks high, streets have five widths, a tree has about 30 rules for its shape.
6. **The wild plants' mix, the sky's look in shader code, and colors of water and light.**
7. **The lobby**, which has no controls in the editor at all.
8. **Words in the game** that are written in code.
9. **What the editor itself fixes:** its previews, and the size of the game's menus, which it changes and doesn't put back.

## Just how it should be

Rules I would not have mentioned, because they seemed obvious. They are choices too.

| Rule                                                                                       | Why it is there                              |
| ------------------------------------------------------------------------------------------ | -------------------------------------------- |
| One file is one building, one folder one street, one commit one tree, one person one allay | What the city means                          |
| A file's era never goes back, and all edits in a week count once                           | So a city only gets newer by being worked on |
| A building's front faces its street, with a door                                           | Asked for                                    |
| The glass has the file's color at every age, and it is black inside                        | Asked for                                    |
| Nothing glows at 100% worn                                                                 | Asked for                                    |
| Nobody gets hurt or hungry, and no monsters come                                           | Asked for, and commands win over it          |
| Nothing of a city shows or sounds outside of it                                            | Asked for                                    |
| Everyone in a city sees the same weather and time                                          | Minecraft has one of each for a world        |
| Winter starts in December, and days and nights are as long as each other                   | Simple. Neither knows where you live         |
| Names only, never emails                                                                   | Private                                      |
| The closest things win when there are too many                                             | So the game stays fast                       |
| One city loads at a time                                                                   | So the game stays fast                       |
| Names too long lose their middle                                                           | The start and end say the most               |
| "12+ weeks" is the most a card says                                                        | CodeCity doesn't count further               |
| The gem has 8 colors                                                                       | The website's has                            |

## Found on the way

- `settings-coverage.json` says "same" for 17 settings the mod never reads, and "left out" for 3 it reads.
- Picture brightness over 1 does nothing, though its slider goes to 5.
- The night sky in `studio/night` is a copy made by hand.
- `SettingsLoaderTest` has to be changed whenever a default is.

## Changed since

Numbers and rules added after the lists were made:

| Where                           | Rule                                                                                                                            |
| ------------------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| `WearWords`                     | The card says Fresh under 10% (setting "A little worn from"). The wear itself starts at once                                    |
| `StreetSounds`                  | A street hums as much as it isn't worn, and creaks as often as it is                                                            |
| `Allays`                        | An allay that isn't on your screen is at once at its person's closest tree in front of you, if there is one                     |
| `WorldRules`, `CityGuests`      | Each of CodeCity's rules is set once, and again only when its setting changes. Adventure mode is only for someone's first visit |
| `CityWorlds`                    | A day has 24 000 ticks, as in Minecraft                                                                                         |
| `timeline/city.json`            | Day is at 1000, noon 6000, night 13 000 and midnight 18 000, as in Minecraft                                                    |
| `studio/tools/write.py`         | Overgrown walls: 16% not wall at 50, 34% at 100                                                                                 |
| `medieval.py`, `street.py`      | A quarter of weeds and stones at 50. Half of the wild crystals are small by then                                                |
| `victorian`, `neon`, `medieval` | Trapdoors or blocks around every chimney fire, and they wear into another wood                                                  |
