# What the city is

This page says what the city shows and why. Nothing else decides that, and [SYSTEM.md](SYSTEM.md) only says how to get there.
Whatever the code does that isn't here gets removed, or is asked about first.

- **Yours**: Thalida decided it. The ones from going through this page together are marked **Yours, 2027-01-02**.
- **Mine**: Claude decided it. It stays only if Thalida says so.
- **Website**: it works this way in CodeCity.
- **To build**: decided, and not in the game yet. The mark goes once it is.

**Built, but not in the game yet** (2027-01-02): how lamps dim and fall, that damp spots lose more only at the cost of dry ones,
sounds and specks by wear, sparkles at trees by commits, moss by one setting, how color sets give way to each other, and how
high buildings stand on the map, which streets are on the bar, and how close trees stand to streets, which also moves the lakes, and how styles blend.

## The rules everything follows

1. **One fact, one meaning.** Something you see comes from one fact about the repo, and looks the same all over a city.
2. **One number for one thing.** How worn something is, is one number. Everything that shows wear follows it the same way.
3. **A little more in, a little more out.** No stalls, jumps or hidden starting points. Steps only where they are wanted, such
   as the five styles.
4. **The style says what it looks like, never how much.**
5. **Decoration is called decoration**, and there is as much of it as there is land for.
6. **Inside means everything inside.** How much is in a folder always counts what is in its folders too, for its street and its
   card (Mine). The biggest and the freshest folder don't, or the one at the top
   would always win.
7. **Not known is never shown as small, old or empty.** It gets something plain and in the middle, and its card says it isn't
   known. Where a row below says what it gets, that counts (Mine).
8. **One today.** The whole city goes by the day its repo was last read, not by anyone's clock (Mine).
9. **Same repo, same city.** Nothing goes by the Minecraft world it is in (Mine, To build for wild plants).

## The one formula

A number goes in, and something slides between a low end and a high end. Everything that scales uses it, with the same bend.
So each thing has only three choices: the number it follows, its low end and its high end.

| What goes in | Its ends                                      | Why                                           |
| ------------ | --------------------------------------------- | --------------------------------------------- |
| **Time**     | from today to 10 years, in every repo         | so a young repo is new all over, and grows up |
| **Amounts**  | from the smallest to the biggest in this repo | so no difference is cut off                   |
| **Wear**     | from 0 to 100%                                |                                               |

| What slides                       | It follows                           | From                    | To                 |
| --------------------------------- | ------------------------------------ | ----------------------- | ------------------ |
| A building's width                | bytes                                | the narrowest           | the widest         |
| A building's height               | lines                                | 1 floor                 | the most floors    |
| A street's width                  | how much is in the folder            | the narrowest of five   | the widest of five |
| A gate's height                   | how many buildings are on the street | the lowest of the style | its highest        |
| A tree's height                   | time                                 | a young tree            | full grown         |
| A tree's width                    | files the commit changed             | the narrowest           | the widest         |
| An allay's size and sparkles      | the person's commits                 | the smallest            | the biggest        |
| Wear                              | time                                 | 0%                      | 100%               |
| Everything under "What wear does" | wear                                 | new                     | a full ruin        |

All of this is **yours, 2027-01-02**. How strong the bend is comes from the repo itself: its most usual file ends up where it belongs between the smallest and the biggest (Mine).

## A file is a building

| What we know                     | What you see                                                                | How                                                                                                                                                                                                                                                                                                                                                                              | Who decided                                                                                                                                                                        |
| -------------------------------- | --------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Its type                         | the building's color and the icon over it                                   | 11 colors, about 90 icons                                                                                                                                                                                                                                                                                                                                                        | Yours and the website                                                                                                                                                              |
|                                  | whatever goes by its type: color, icon, picture, font, height               | capitals in the ending don't matter at all. The website's colors still go by them, and that stays                                                                                                                                                                                                                                                                                | Yours, 2027-01-02                                                                                                                                                                  |
| Its bytes                        | how wide it is                                                              | the formula                                                                                                                                                                                                                                                                                                                                                                      | Yours, 2027-01-02                                                                                                                                                                  |
| Its lines                        | how many floors                                                             | the formula                                                                                                                                                                                                                                                                                                                                                                      | Yours, 2027-01-02                                                                                                                                                                  |
| A picture's shape                | how tall its building is for its width                                      | as the picture, within limits                                                                                                                                                                                                                                                                                                                                                    | Website                                                                                                                                                                            |
| Another file without lines       | how tall it is                                                              | 0.7 of its width                                                                                                                                                                                                                                                                                                                                                                 | Website                                                                                                                                                                            |
| Nothing in it                    | a roped-off plot                                                            | 0 bytes, or a text with 0 lines                                                                                                                                                                                                                                                                                                                                                  | Yours, the 0 lines are the website's                                                                                                                                               |
| Its path                         | which design of the style it gets                                           | any that fits its size, picked by chance from the path, so always the same one. Moving the file can change it                                                                                                                                                                                                                                                                    | Mine                                                                                                                                                                               |
|                                  | which color set of the style                                                | by chance from the path. What is made as in the next style comes on top                                                                                                                                                                                                                                                                                                          | Mine                                                                                                                                                                               |
| A picture, a font, or other data | on its front: the picture, a letter in that font, or a pattern of its bytes |                                                                                                                                                                                                                                                                                                                                                                                  | Website                                                                                                                                                                            |
| An SVG                           | the picture too                                                             | the website draws it, and WebP, AVIF and ICO too, up to 4 MB. Larger ones show their bytes                                                                                                                                                                                                                                                                                       | Yours, 2027-01-02                                                                                                                                                                  |
| Weeks it was worked on           | the style                                                                   | Medieval from 1 week, Victorian 2, Art deco 3, Modern 6 and Aetherpunk 12, any weeks and not only ones in a row. After 17 years of work about one building in four is Aetherpunk                                                                                                                                                                                                 | Yours, 2027-01-02                                                                                                                                                                  |
|                                  | what a week is                                                              | 7 days from the first work after the last one, so a weekend does not make two                                                                                                                                                                                                                                                                                                    | Mine                                                                                                                                                                               |
| No list of weeks                 | the style and the blend of its folder                                       | if nobody knows them for any file, all of it is the middle one of the five                                                                                                                                                                                                                                                                                                       | Mine                                                                                                                                                                               |
|                                  | how far it is to the next style                                             | the exact number decides how many of its building's parts are made as in the next style: curbs and lamps first, then the foot and the road, and what its style is known by last. Always a whole part, never single blocks, and its walls keep the file's color and its shape stays its own. Changed parts wear as much as any other. Each style has a list of its own (To build) | Yours, 2027-01-02, which parts and in which order is mine. Mine too: it also counts how many days into its last week a file was worked on, so Medieval and Victorian blend as well |
| When it was worked on            | how worn it is, in percent                                                  | as much every year, a full ruin at 10                                                                                                                                                                                                                                                                                                                                            | Yours                                                                                                                                                                              |
|                                  | how much an edit repairs                                                    | 4 in a row make a ruin fresh. Each takes off the same share of what is left                                                                                                                                                                                                                                                                                                      | Yours                                                                                                                                                                              |
|                                  | it is new again when it reaches a new style                                 |                                                                                                                                                                                                                                                                                                                                                                                  | Yours                                                                                                                                                                              |
| No date                          | 25% worn                                                                    |                                                                                                                                                                                                                                                                                                                                                                                  | Yours, 2027-01-02                                                                                                                                                                  |
| No list of when it was worked on | its wear goes by the date of the file instead                               |                                                                                                                                                                                                                                                                                                                                                                                  | Mine                                                                                                                                                                               |

## What wear does

Every block goes **new, then worn, then gone**. How worn the thing is says how far along its blocks are.

- **Rain and damp go first**, by the shape of the building. So roofs and edges lose theirs before sheltered walls do, and how much is gone in all is still what the setting says (Mine). A road, its gate and what stands along it each lose that much by themselves (Mine). How much sooner is one number in the settings file, with no control in the editor (Mine).
- **A block looks worn before it falls.** So nothing falls until something counts as "Worn", and then bit by bit up to the full ruin.
- **Nothing floats.** What holds something up stays.
- **One setting** says how much is gone from a full ruin. Another says how much light, color and sound it keeps: 35%.
- **A style says** which blocks are new, which are worn and what is left when one is gone.

| What                                                     | From new                     | To a full ruin                                                                                                                                                                                 | Who decided                                                                                                                                                               |
| -------------------------------------------------------- | ---------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Walls, roofs, roads, gates                               | whole                        | as much gone as the setting says                                                                                                                                                               | Yours, 2027-01-02                                                                                                                                                         |
| Windows                                                  | lit, then dim                | dark, all of them. Where a pane falls out, the light behind it goes out too, and so does one that would show beside half a pane or a hole (To build)                                           | Yours, 2027-01-02. A hole right beside the light is mine                                                                                                                  |
| Street lamps                                             | bright, in the style's color | 35% of the light and color, and some are missing, as with walls and roads. Modern's turn one after another to dark copper, so many keep their color for long, which is mostly white (To build) | Yours, 2027-01-02, Modern's too. That each lamp goes by its own street, and no longer brightens as you walk by, is mine, and that some end as candles or copper bulbs too |
| Cobwebs and moss                                         | none                         | everywhere they can be. One setting says in how many of those places, now 9 in 10                                                                                                              | Yours, 2027-01-02. The setting and the 9 in 10 are mine, and come to as much as before                                                                                    |
| Bats                                                     | none                         | as many as a setting says, now five                                                                                                                                                            | Yours, 2027-01-02                                                                                                                                                         |
| Pictures and billboards                                  | all their light              | 35% of it                                                                                                                                                                                      | Yours, 2027-01-02                                                                                                                                                         |
| Street fog, worn sounds (creaks), worn specks in the air | none                         | the most there is                                                                                                                                                                              | Yours, 2027-01-02                                                                                                                                                         |
| New sounds (the hum), shiny specks in the air            | the most there is            | none                                                                                                                                                                                           | Yours, 2027-01-02                                                                                                                                                         |
| Sound when you walk in                                   | clear, all its notes         | 35% as loud, and slower, down to the lowest the game can play. It takes twice as long there, in every style                                                                                    | Yours, 2027-01-02, the twice is mine                                                                                                                                      |
| Music                                                    | as loud as usual             | 35% as loud                                                                                                                                                                                    | Yours, 2027-01-02                                                                                                                                                         |
| Colors on the map                                        | the file's own               | duller and darker                                                                                                                                                                              | Yours, 2027-01-02                                                                                                                                                         |
| The word on the card                                     | Fresh                        | A little worn from 10%, Worn from 33%, Very worn from 67%                                                                                                                                      | Yours                                                                                                                                                                     |

## A folder is a street

| What we know       | What you see                                                 | How                                                                                                                                                                                               | Who decided                            |
| ------------------ | ------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------- |
| What is in it      | where its street is and what stands on it                    |                                                                                                                                                                                                   | Website                                |
| How much is in it  | one of five widths                                           | the formula. A folder holds more than any in it, so its street is never narrower                                                                                                                  | Yours, 2027-01-02                      |
| The styles in it   | the style of the street                                      | the most common one. In a tie, the newer                                                                                                                                                          | Yours, 2027-01-02                      |
|                    | how far it is to the next style                              | its road and gate blend as its buildings do, by the average of its files in its own style (To build)                                                                                              | Yours, 2027-01-02, the average is mine |
| The wear in it     | how worn the street is                                       | the average, without the quarter that is least worn and the quarter that is most worn                                                                                                             | Yours                                  |
| How many buildings | how high its gate is                                         | the formula. Every width of street in a style starts low, just high enough to walk through (5 to 9 blocks), and wide streets get higher ones than lanes. Today each width has a lowest of its own | Yours, 2027-01-02                      |
| No files in it     | the style, the wear and the blend of the street it leaves    | its card says they are unknown                                                                                                                                                                    | Mine                                   |
| It is the root     | the main street, its fixed gate, the gem and the repo's name |                                                                                                                                                                                                   | Yours                                  |

## A commit is a tree

| What we know    | What you see                                                                       | How                                                                                    | Who decided                  |
| --------------- | ---------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------- | ---------------------------- |
| Its folder      | which street it stands by, newest closest                                          | none: the main street. Gone: an old grove, also if the folder around it is still there | Yours. The last part is mine |
| Its month       | its leaves                                                                         |                                                                                        | Yours                        |
| Its season      | one of three woods, and what lies under it: snow, petals, flowers or fallen leaves |                                                                                        | Yours                        |
| Its age         | how tall it is                                                                     | the formula, on the same clock as wear                                                 | Yours, 2027-01-02            |
| Its files       | how wide it is                                                                     | the formula                                                                            | Yours, 2027-01-02            |
| Its number (ID) | small differences in shape                                                         |                                                                                        | Yours                        |
| No date         | no tree                                                                            |                                                                                        | Mine                         |

Trees have no light of their own at night (Yours, 2027-01-02).

## A person is an allay

| What we know     | What you see                     | How                           | Who decided                                                                 |
| ---------------- | -------------------------------- | ----------------------------- | --------------------------------------------------------------------------- |
| Who it is        | one allay, its color and sparkle | color and shape from the name | Yours, the way they are picked is mine                                      |
| How many commits | its size and how many sparkles   | the formula                   | Yours, 2027-01-02. On trees from 24, what everyone had before, to 48 (Mine) |
| Which commits    | which trees it flies between     |                               | Yours                                                                       |

## The repo as a whole

| What we know                         | What you see                                                   | How                                                                                                             | Who decided       |
| ------------------------------------ | -------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- | ----------------- |
| Its name                             | the letters over the gem, the main street's name               |                                                                                                                 | Yours             |
| Everything in it                     | how big the island is                                          | 5% wider than the city                                                                                          | Yours             |
| The most and the least of each thing | 11 landmarks with pins, such as Oldest file and Biggest commit |                                                                                                                 | Yours             |
|                                      | the biggest and the freshest folder                            | by the files right in them, so the top of the repo doesn't always win. The repo's own folder can win too        | Yours, 2027-01-02 |
|                                      | the stalest folder                                             | by the newest edit of anything inside it, so a folder with new work further down is not stale                   | Yours             |
|                                      | the most edited file                                           | by weeks it was worked on, as the styles                                                                        | Yours             |
|                                      | which one it is in a tie                                       | the old ones: what was left alone the longest. All others: what was edited last. Still a tie: the first by name | Yours, 2027-01-02 |

## Decoration

It means nothing about the code. It is the same each time for the same repo. There is as much as there is land for, with one
amount for each kind.

| What                                         | How                                                                                                                                                                                       | Who decided                                      |
| -------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------ |
| Land                                         | Minecraft's own plains, level by streets and buildings. From there it rises or falls gently until it is at its own height, and down to lakes the same way                                 | Yours, 2027-01-02                                |
| Ground                                       | grass, moss under trees, violet on hills, teal in dips and by water, marshes in the deepest dips                                                                                          | Yours                                            |
| Plants, boulders, logs                       | the same everywhere but on streets and plots                                                                                                                                              | Yours, 2027-01-02                                |
|                                              | some plants only grow near streets of some styles                                                                                                                                         | Mine                                             |
| Lakes and waterfalls                         | one setting for how much of the land outside the city is water. Lakes from as wide as a street to as wide as there is room for are added until it is, and spill where they reach the edge | Yours, 2027-01-02                                |
| Benches                                      | wherever there is a good view and no other bench is close. One setting for how close                                                                                                      | Yours, 2027-01-02                                |
| The island's underside                       | earth over stone, gardens at the rim, ores deep down, crystals deepest                                                                                                                    | Yours                                            |
| Lamps, carts and barrels                     | one setting for how busy streets are: so many on every 100 blocks. The spots are tried in an order that never changes, until there are enough or no room is left                          | Yours, 2027-01-02, the way it fills is mine      |
| Sky                                          | night, violet dawn, day, pink sunset, in 20 minutes                                                                                                                                       | Yours, its numbers mine                          |
| Rain, the sun and the moon                   | Minecraft's own                                                                                                                                                                           | Yours                                            |
| Light of lamps, music, arrival sound, specks | the style says which, the street's wear how much. How loud and how many is the same in all five styles                                                                                    | Yours, 2027-01-02, how loud and how many is mine |
| Chimes                                       | crystals ring when you walk by, at most 3 at once, more quietly the more worn the street is                                                                                               | Yours, at most 3 and how quiet are mine          |
| The lobby                                    | the observatory, its room, garden and portal. Its small island has twice a city's share of water                                                                                          | Yours, its ponds 2027-01-02, the twice is mine   |

## What every style keeps to

These are yours, from before this page or from 2027-01-02, but for what is marked as mine.

**The story**

- **The styles tell one story:** how magic grew in the repo's world, from a medieval town to a glowing future. Each style has
  that magic in a form of its own, and builds on the one before. To build: the step from Modern to Aetherpunk, by blending.
- **Aetherpunk is magic, not computers.** It is dark, but never plain gray, and has nothing like a server rack.
- **Everything built stands for something in the code.** Only lights and small things beside a street are free.
- **Only Minecraft's own blocks.**

**Buildings**

- **Each feels like a good Minecraft build,** from all four sides. It follows real ones, matches its era, fits next to the other
  buildings, and has an outline no other has.
- **It makes sense from the inside out.** Every floor shows on the outside, by a line or a gap, and balconies line up with the
  floors. A floor stands for some of the file's lines, so you can count them. To build: checked only in Aetherpunk's redrawn ones.
- **You never see inside.** Behind the glass is light and then black, and windows are never boarded up. Full glass instead of a pane wherever a
  pane would cover only half its light, as at a corner (Yours, 2027-01-02; to build). No bare black in the open
  where a smaller plot leaves out a part, as beside a step in a roof (Yours, 2027-01-02; to build).
- **The file's color** is on its walls and glass, one of 11, easy to see new and worn.
- **You can tell the front:** the back is plain, and the sides are a little plainer than the front.
- **A chimney shows its smoke** and never its fire.
- **No yards and no sidewalks.** Buildings stand right at the street, with plain grass around them and nothing that marks a plot.

**Streets and gates**

- **You can tell the style from a street alone.** Streets have no file or folder color.
- **Every street has** a curb, lamps that dim and can go missing, a gate, and a wall at its far end.
- **Every street can be walked,** through its gate and up to every door, however worn and overgrown. No trees in it or on plots.
- **A gate's outline alone shows its era.** An arch is a proper round one at any height, never angular.
- **A gate gets as high as its street is busy,** step by step up to a great one, and is grander on a wide street. The great ones
  have the same heft in every style.

**Ruins**

- **Even a ruin stands:** it has gaps and holes, nothing floats, and it still shows its file's color.

All gates and Aetherpunk's `towers`, `towers_slim`, `blade` and `vine_wall` are approved as they are (Yours, 2027-01-02).

## Finding your way

| What                                             | How                                                                                                                                                                         | Who decided                              |
| ------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------- |
| Two cards                                        | what it is in the code, then why it looks that way                                                                                                                          | Yours                                    |
| When a card shows                                | from 48 blocks on foot, 128 flying, after 0.4 seconds                                                                                                                       | Yours                                    |
| Which thing gets the card when several are there | the order is fixed in the code                                                                                                                                              | Mine                                     |
| Map in your hand                                 | 300 blocks across, more the higher you fly                                                                                                                                  | Yours                                    |
| Big map                                          | opens at 600, centered on you. A click takes you there                                                                                                                      | Yours                                    |
| What a map shows                                 | the same things in your hand and on the big map: buildings, streets, trees, hills, water, and wear. A building stands up by its height alone, and hills come in three tones | Yours, the height and the tones are mine |
| Names and icons                                  | a street's, a door's, the ground's, the city's and the atlas's each have rules of their own for size, fading and room                                                       | Mine                                     |
| The bar over the hotbar                          | up to 8 streets, bigger folders from farther away, by the formula: the biggest counts as many times nearer as usual streets fit along the city                              | The bar is yours, how far mine           |
| Lights up what you look at                       | an outline and a bit brighter                                                                                                                                               | Yours                                    |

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

## What the city leaves out

- **So the game stays fast**, only so many icons, names, pictures, trees with sparkles and bats show at once. One setting says how
  many of each, now 100. The nearest come first, and what is behind you doesn't count (Yours, 2027-01-02, the 100 is mine).
- **Streets stay walkable**: 3 blocks of their width stay free, or all of it on narrower ones (Yours).
