# Second reading of 16 files

Each line: group, file:line, what it decides and what you see, CITY.md, the part it should go through. Plains.java is read on wip/mc-land.

## core/city/CityFactory.java

1. **Decided twice** `core/city/CityFactory.java:103` A street's `files` counts only the files right in the folder, and the Biggest folder landmark goes by it, while the street's width goes by everything inside. The pin can stand on a narrow street and not on the widest one. CITY.md: one fact, one meaning. -> Facts: one 'how much is in it'
2. **Hidden decision** `core/city/CityFactory.java:127-132` 'Lately' adds up the weeks of work in the last 30 days (FRESH_DAYS) over the files right in the folder. So the Freshest folder is a busy one with many files, not one of fresh files, and with no edit in 30 days that landmark is missing. Not on CITY.md. -> Facts
3. **Decided twice** `core/city/CityFactory.java:127-132` Freshest folder goes by a count of the folder's own files, Stalest folder by the newest date of everything inside (Discoveries.java:51-58). The two are not each other's opposite. -> Facts
4. **Contradicts CITY.md** `core/city/CityFactory.java:71, 83, 155-165` Wear is worked out at the date of the scan, and is frozen in the saved city. CITY.md: time runs 'from today to 10 years'. A city nobody picks again never wears any further. -> say so on CITY.md, or work wear out when shown
5. **Decided twice** `core/city/CityFactory.java:71, 156-165` Cards count 'no edits for' from the real today (FileFacts.today, FileCard.java:374), wear from the scan date. An old city says '3 years' beside the wear of 2. -> one 'now' in Facts
6. **Hidden decision** `core/city/CityFactory.java:159-164` Without a scan date, the newest edit counts as today, so the newest file is as new as can be, however old the repo is. Without any date it is 1970. Nobody is told. Not on CITY.md. -> Facts
7. **Hidden decision** `core/city/CityFactory.java:51-54, 66-68` The city is laid out twice: the gate each street got in the first one pushes the first building of the second farther in. So a style's gate decides where buildings stand. CITY.md says place comes only from what is in the folder. -> Place
8. **Hidden decision** `core/city/CityFactory.java:67` The main street and side streets keep a different free stretch before the first building (ROOT_END_PAD against PARENT_JOIN_PAD). Not on CITY.md. -> Place
9. **Hidden decision** `core/city/CityFactory.java:98, 109` The main street and the letters over the gem say owner/repo, and the whole path on other hosts. CITY.md says the repo's name. Small. -> say so on CITY.md
10. **Scenery or behavior rule** `core/city/CityFactory.java:69, 134-140` The plaza is the same 25 by 28 blocks for a repo of 3 files and of 30,000. Not on CITY.md. -> Look or scenery

## core/layout/Occupancy.java

No findings: only how the layout looks up what is in the way, and rounding (EPS).

## core/render/Plains.java (wip/mc-land)

11. **Contradicts CITY.md** `core/render/Plains.java:80-82` The land starts at the full slope and then evens out with a bend of its own, so it takes twice as far to reach its own height. CITY.md on that branch: 'rises or falls one block in four until it is at its own height'. You see one in four only at the start, one in eight on average. (The CITY.md of the main tree only says 'one gentle slope'.) -> one wording
12. **Scenery or behavior rule** `core/render/Plains.java:78-82` That easing is a curve beside the one formula (Scale). -> Amount, or call it scenery
13. **Decided twice** `core/render/Plains.java:26, 81` How far the slope reaches is worked out twice, as 2 x height / slope in reach() and as most >= 2 x own in height(). Change one and there is a step in the land at the edge of a chunk. -> one function
14. **Decided twice** `core/render/Plains.java:86-90` The distance to the nearest thing built is the same loop as in WildPlants.java:75-76. -> Place: one 'how far from anything built'
15. **Scenery or behavior rule** `core/render/Plains.java:12, 78` A level border of LEVEL blocks (2, in the lobby 1) lies around everything built before the slope starts. CITY.md says only 'level by streets and buildings', not that it goes past them. -> say so on CITY.md

## core/render/Shortened.java

16. **Hidden decision** `core/render/Shortened.java:17-28` A name that is too long loses its middle, which also happens over doors in the city (FloatingLabel.shortened). Two files can then read the same. If not even one letter fits, only the dots are left. Not on CITY.md, which only says names have rules for room. -> Show
17. **Decided twice** `core/render/Shortened.java:17-28` Here names lose their middle and end in one dots sign, while Ui.java:159-165 cuts the end and writes three dots. -> one way
18. **Hidden decision** `core/render/Shortened.java:51-59, 93-95` Lists of names stop when there is no room and say 'and N more', so some of a commit's authors are not named. Text in a card, noted once. Three more choices of text layout are in this file (path, lines, start).

## core/settings/LayoutSettings.java

19. **Hidden decision** `core/settings/LayoutSettings.java:67-73` Where everything in a repo is as big, or there is only one folder, Scale gives the middle. So a repo of one folder has a main street of the third of five widths, and equal files get buildings half way to the widest. Not on CITY.md. -> Amount: say so there
20. **Hidden decision** `core/settings/LayoutSettings.java:68` Files of unknown size are left out of the scale, and Dimensions.java:79 then draws them as 1 byte, the narrowest. Unknown looks like tiny, and nobody is told. Not on CITY.md. -> Facts
21. **Contradicts CITY.md** `core/settings/LayoutSettings.java:69-71` Files with an unknown number of lines are left out, and a text file like that gets 1 floor (Dimensions.java:62). CITY.md: 'Another file without lines: 0.7 of its width'. -> the same row for both
22. **Hidden decision** `core/settings/LayoutSettings.java:72` How much is in a folder is the server's count of everything inside, or if that is 0 only its direct children (DirNode.widthCount). A street can be far too narrow without a word. Not on CITY.md. -> Facts
23. **Decided twice** `core/settings/LayoutSettings.java:72` This 'inside' counts folders too, while cards say how many files there are and the gate goes by buildings. Three ways to say how big a folder is. -> Facts
24. **Decided twice** `core/settings/LayoutSettings.java:42-43` 'Folders holding at least this many items get a street this wide' is not how it works in the game: with a repo's own scale only the widths count (Dimensions.java:39-42). The counts 0, 4, 8, 16 and 32 in settings.json do nothing, and the editor's tip still speaks of descendant counts. -> remove the counts
25. **Decided twice** `core/settings/LayoutSettings.java:16, 22, 28` `repo` null, FULL_HEIGHT_LINES and FULL_WIDTH_KB are a second formula for sizes, the web app's. Only tests use it, as CityFactory.java:49 always sets the repo's own scale. -> delete
26. **Decided twice** `core/settings/LayoutSettings.java:24` EMPTY_SLAB_FLOORS only sets PlacedBuilding.h, which nothing in the game reads. Dead setting. -> delete
27. **Hidden decision** `core/settings/LayoutSettings.java:38-39` The gem is a share of the main street's width, but never under a least size, and that keeps the start of the main street free. So a small repo gets a relatively bigger gem. CITY.md gives the gem no size. -> Amount, and a row on CITY.md
28. **Scenery or behavior rule** `core/settings/LayoutSettings.java:32-36` The room between buildings (8), between streets (32) and around side streets (8 blocks) is fixed for every repo, the two for streets through a 'whichever is more' (LayoutEngine.java:142). Two settings for one gap. Not on CITY.md. -> Place

## core/store/CityStore.java

29. **Contradicts CITY.md** `core/store/CityStore.java:63-66, 245-259, 265` After a change of FORMAT, or when a file is damaged, a city is built again from its old scan as soon as anything reads it. CITY.md: 'when you pick it in the atlas and nobody is there'. Someone can find it looking different. -> add it to that row
30. **Decided twice** `core/store/CityStore.java:280-294` The settings a city is built with are gathered here and again in CityLoader, where layout and colors are read once at the start and here each time. After a setting changed, a rebuilt city can differ from a fresh one. -> one way to build
31. **Hidden decision** `core/store/CityStore.java:60, 180-195, 207` The atlas lists cities by who was visited last. The order is not on CITY.md. -> a word in 'Getting in'
32. **Hidden decision** `core/store/CityStore.java:111-126` If the list is damaged, it is made again in the order of the numbers, and cities that can't be read are left out. They vanish from the atlas, only the log says so. Not on CITY.md. -> say it in the atlas
33. **Hidden decision** `core/store/CityStore.java:230-233, 256-258` A city that can't be read or rebuilt just isn't there. Only the log says to visit its repo again. CITY.md has this only for parts of the mod. -> tell whoever picks it
34. **Hidden decision** `core/store/CityStore.java:53-57, 170-171` Another branch is another city, but its name leaves the branch out, and the atlas only gets the name (Atlas.java:188-192). Two branches of one repo would have the same name there, over the gem and on the main street. Not on CITY.md. -> Facts: the name
35. **Decided twice** `core/store/CityStore.java:247` Older saves get their street names filled in here by a rule of their own (City.withStreetNames), beside CityFactory.java:98. Only for saves from before. -> raise FORMAT and delete

## editor/Look.java

36. **Look numbers** `editor/Look.java:22-36` 15 colors of the editor's menus are in the code. Only the editor shows them.
37. **Look numbers** `editor/Look.java:44-49` The colors for the three ways a building grows, and for floors, are in the code. Editor only.
38. **Look numbers** `editor/Look.java:54-62` Labels get their color by their place in the list, with a fixed step, strength and brightness. So one label changes color when another is added. Editor only.
39. **Look numbers** `editor/Look.java:77-84, 97-119, 133-134, 170` Widths, gaps and see-through of outlines and of the ruler around a building. Editor only.
40. **Decided twice** `editor/Look.java:87-90` blocks() only passes on to BlockGrid.edge. Two names for one thing. -> delete

## editor/Pictures.java

41. **Hidden decision** `editor/Pictures.java:30, 34-35` The file's wall color is always shown as cyan concrete, next to the words 'The file's wall color'. CITY.md: 11 colors by type. The small picture looks like a choice of cyan. Editor only. -> show the file color chosen in the preview
42. **Hidden decision** `editor/Pictures.java:65-71, 88-95` The small picture of a building uses each block's particle picture, not its front. Doors, logs and glass can look different from the real building. Editor only. -> the real model
43. **Hidden decision** `editor/Pictures.java:68-70` Only leaves and grass blocks are tinted, with the game's map color. Other tinted plants, such as vines or ferns, show gray, and leaves not in their real color. Editor only.
44. **Hidden decision** `editor/Pictures.java:60-62` Blocks that are in no inventory are drawn in another way than the rest. Editor only, small.
45. **Look numbers** `editor/Pictures.java:57, 61, 80` Sizes of the outline and sprite, and the sky color behind a building. Editor only.

## editor/Ui.java

46. **Hidden decision** `editor/Ui.java:366-372` A number below 0 that someone types quietly becomes 0, without the message other mistakes get. Editor only. -> refuse it
47. **Decided twice** `editor/Ui.java:366-380` Whole numbers are kept from going below 0 and may have a %, decimals allow less than 0, NaN and Infinity, and no %. Two rules for typing a number. -> one reader
48. **Look numbers** `editor/Ui.java:27-31` Button colors are in the code.
49. **Decided twice** `editor/Ui.java:27-31` Two of them are already in Look.java under other names: 454D59 is ROW_ON and FFD84A is YELLOW. -> use Look
50. **Hidden decision** `editor/Ui.java:214` A typed text is cut off at 200 letters without saying so. Editor only, small.
51. **Decided twice** `editor/Ui.java:285-286, 349-351` How long the scroll bar is, and its least of 12, is worked out twice. -> one function
52. **Look numbers** `editor/Ui.java:24, 127, 175-176, 185, 287-288, 313, 360` Button height, line height, dimming, and the width and speed of scrolling are in the code. Editor only.

## mod/CityBuildings.java

53. **Contradicts CITY.md** `mod/CityBuildings.java:147-152` Designs whose door, or its mirror image, leads clear of the street's gate go first, and only if there is none does any other get a chance. CITY.md: 'any that fits its size, picked by chance from the path'. Files near a gate get fewer designs. -> say so on CITY.md, or solve it in Place
54. **Contradicts CITY.md** `mod/CityBuildings.java:147 (BuildingPack.java:82-88)` Of the designs that fit, only those that leave little of the plot empty beside them are picked from, and how little comes from a rule of its own. CITY.md: 'any that fits'. Some designs never come up at some sizes. -> name it on CITY.md
55. **Hidden decision** `mod/CityBuildings.java:159-162, 274` A building is mirrored when that keeps its door farther from the gate. So two files with the same design can look left-right swapped. Not on CITY.md. -> Place
56. **Decided twice** `mod/CityBuildings.java:47` The room in front of a door is 3 blocks here, and a setting with another meaning in STREET_LOOK.DOOR_ROOM (1 to each side and 2 deep, CityStreets.java:321-323). -> one setting
57. **Hidden decision** `mod/CityBuildings.java:118, 140, 205` A file nobody counted the weeks of gets the oldest style, in its usual look (Eras.style and part). You can't tell it from a file of one week. CITY.md only has such a fallback for wear. -> Facts, and a row on CITY.md
58. **Hidden decision** `mod/CityBuildings.java:95-101, 137, 198-200` If no design fits, or making one fails, the file gets a plain box without style, wear or badge, and only the log says so. Not on CITY.md. -> a pack must fit every size, checked by a test
59. **Contradicts CITY.md** `mod/CityBuildings.java:115-130` If the pack has no drawing for an empty file, its plot stays bare ground. CITY.md: 'Nothing in it: a roped-off plot'. -> checked by a test
60. **Contradicts CITY.md** `mod/CityBuildings.java:116, 266-272 (FileNode.java:36-40)` A file also counts as empty when it has bytes but 0 lines. CITY.md: 'Nothing in it'. A file of a few bytes can get a roped-off plot. -> Facts: 0 bytes only
61. **Contradicts CITY.md** `mod/CityBuildings.java:276-277 (Billboards.java:57-72)` A picture, letter or pattern is left out when no frame finds room on the front wall. CITY.md: 'on its front'. Some picture files have no picture, and nothing says why. -> Place, or a word on CITY.md
62. **Hidden decision** `mod/CityBuildings.java:209-215` The icon hangs over the middle of the upper third of the building (BuildingPack.UPPER), one over a plain box one block higher than its roof. Not on CITY.md. Small. -> Show

## mod/CityPicture.java

63. **Hidden decision** `mod/CityPicture.java:30-33, 40-43` While a city has no map yet, or an older one that can't be read, its page in the atlas is empty and looks like a city with nothing in it. Nobody is told. Not on CITY.md. -> say 'no map yet'
64. **Decided twice** `mod/CityPicture.java:32, 37-38, 89-91` The small map in the atlas and the big map go through the same drawing with a `big` switch: other labels, and a title only on the big one (MapDrawer.java:151-168). CITY.md names only hand and night differences. -> Show: one rule by size

## mod/MapRoom.java

65. **Scenery or behavior rule** `mod/MapRoom.java:94-107` Which kind of bench stands somewhere is picked by chance from its spot, each kind as often. Not on CITY.md. Decoration.
66. **Decided twice** `mod/MapRoom.java:41, 86-90` The room a bench takes is worked out from its seat here, and with numbers of its own in Benches.java (SIDE 2, BEHIND 1, BEFORE 1). A wider drawing would stick into trees or streets. -> read it from the drawing, in Place
67. **Hidden decision** `mod/MapRoom.java:157-168` Nobody can take anything from the shelves in the lobby. Not on CITY.md. -> add it to 'what can happen to you'
68. **Scenery or behavior rule** `mod/MapRoom.java:171-177` The portal back stands at the south edge of the plaza in its middle, one block higher than the room in the lobby. CITY.md says 'by the gem'. -> Place
69. **Decided twice** `mod/MapRoom.java:191` The name over the portal is 'Lobby', its pin and card say 'Lobby portal' (CityIcons.java:326). -> one name
70. **Hidden decision** `mod/MapRoom.java:186-199` How big a name is goes by a made-up street width: the portal's own width, and for the atlas the table and one block to each side. CITY.md says names have rules of their own (Mine), not these. -> Show
71. **Scenery or behavior rule** `mod/MapRoom.java:58-70` Only garden blocks exactly at floor height keep the land level. The rest of the garden has land of any height under it. Decoration.
72. **Look numbers** `mod/MapRoom.java:41-45` Seat and floor positions are numbers in the code.

## mod/Mist.java

73. **Scenery or behavior rule** `mod/Mist.java:23-24, 47-52` Waterfalls end in a cloud of mist below the island. CITY.md's row for lakes and waterfalls has no mist. -> a word in that row
74. **Scenery or behavior rule** `mod/Mist.java:26-27, 71` It can be seen from 220 blocks, a number of its own beside 'Seen from' and Nearest. Farther away it is suddenly gone. -> Show
75. **Scenery or behavior rule** `mod/Mist.java:65-71` How much there is goes by how wide the water is, with no limit, and isn't among the things of which only so many show at once. -> Show (Nearest)
76. **Decided twice** `mod/Mist.java:74-80` Mist goes around the game's own setting for fewer particles, and the atlas letters follow it (PlaceName.java:39). With particles at the least, mist stays. -> one way to send particles
77. **Look numbers** `mod/Mist.java:28-41, 73, 80-84` How often, how far, how long, how big and which blue, and the campfire smoke it is made of, are in the code. Only the amount is a setting. -> settings

## mod/PlaceName.java

78. **Hidden decision** `mod/PlaceName.java:60` The names of the atlas and of the portal go away with the switch 'Street names'. Nothing in the editor says so. Not on CITY.md. -> Show
79. **Decided twice** `mod/PlaceName.java:62-69` The size, room and screen limit of a street's name are worked out here again, and in StreetNameRenderer.java. -> one name on one part
80. **Decided twice** `mod/PlaceName.java:75` It fades as street names do, but looking at it doesn't bring it back (the 0), and it doesn't make way for someone right under it. CITY.md has separate rules for names as 'Mine'. -> Show
81. **Decided twice** `mod/PlaceName.java:58-75` It isn't counted among the nearest 100 and is drawn from any distance, never fainter than 60%. Street names are counted. -> Show (Nearest)
82. **Scenery or behavior rule** `mod/PlaceName.java:70-74` In the lobby the name has colors of its own, in cities those of streets. CITY.md: only 'rules of their own'. -> Look
83. **Scenery or behavior rule** `mod/PlaceName.java:34-56` Letters in the gem's colors fly into the atlas, 12 a second. They stop only at the lowest particle setting, not at 'decreased'. Not on CITY.md. -> a word in the row for the lobby
84. **Look numbers** `mod/PlaceName.java:45-51` From how far and how high the letters come is in the code.

## mod/StreetSounds.java

85. **Contradicts CITY.md** `mod/StreetSounds.java:61 in CityLife.java, 83-84` Hum and creaks follow the wear after it was bent a second time (WearWords.shows). CITY.md: everything that scales uses the one formula 'with the same bend'. A street at 50% wear creaks at 25% of the most. -> Amount: one bend
86. **Decided twice** `mod/StreetSounds.java:80-86` You hear the loudest hum of all streets within 16 blocks, while fog, music and notes go by the one street you are on (CityLife.java:156-160, 178-182). A fresh street hums into a ruined one beside it. -> Show: 'where am I' once
87. **Decided twice** `mod/StreetSounds.java:80-84` Every street within 16 blocks creaks by itself, as often from afar as right here. So at a crossing of worn streets there are several times more creaks, and a fresh street creaks when a worn one is near. CITY.md: none on a new one. -> only the street you are on
88. **Decided twice** `mod/StreetSounds.java:26-27, 82-83, 113-114` It is heard from 16 blocks, a fixed number, while fog, music and light have the setting STREET_LIFE.REACH, now 16 too. Change that and sounds stay behind. -> one reach
89. **Scenery or behavior rule** `mod/StreetSounds.java:83` The hum gets louder in a straight line as you come closer. Creaks don't, and music doesn't either. A fade of its own. -> Show
90. **Look numbers** `mod/StreetSounds.java:84, 102-104, 113` Creaks come from within 8 blocks along the street, at a random pitch from 0.8 to 1.1. In the code.

## mod/WildPlants.java

91. **Contradicts CITY.md** `mod/WildPlants.java:76-79` Plants get fewer toward anything built, down to a quarter right beside it, over 24 blocks (WildLook.near). CITY.md: 'the same everywhere but on streets and plots' (To build). You see thin land around the city. -> drop near()
92. **Contradicts CITY.md** `mod/WildPlants.java:77` Each kind also stays 1 to 9 blocks off anything built, logs 9, boulders 5. CITY.md: everywhere but on streets and plots. You see an empty strip around every building. -> 0 for all, or Place
93. **Contradicts CITY.md** `mod/WildPlants.java:83-94` Kinds tied to a style also grow where no street is near: from 48 blocks away all of them are at their fullest, and in between more and more. CITY.md: 'some plants only grow near streets of some styles'. Far out you see all of them mixed. -> say it the right way around
94. **Hidden decision** `mod/WildPlants.java:84-93` Only the one nearest street decides, and the change from one to the next is a hard line halfway between two streets of different styles. Not on CITY.md. -> Show or Place
95. **Contradicts CITY.md** `mod/WildPlants.java:32-34, 61-62, 78` How much there is of a kind comes from four numbers: a setting, count, share and drift, the last three in the 26 plant files outside the settings. CITY.md: 'with one amount for each kind'. -> one amount
96. **Scenery or behavior rule** `mod/WildPlants.java:60 (CityChunkGenerator.java:85-87)` The lobby has twice as many plants, and they grow full 3 blocks from anything, not 24. A special case for one place. Not on CITY.md. -> the same everywhere
97. **Scenery or behavior rule** `mod/WildPlants.java:74` Some kinds, reeds and shore plants, only grow up to 1.5 to 13 blocks from a pond. CITY.md: 'the same everywhere'. Likely wanted. -> say so on CITY.md
98. **Scenery or behavior rule** `mod/WildPlants.java:64, 78` Where a patch is comes only from the kind's name and numbers, so every city has its patches at the same places, and changing an amount moves them all. CITY.md: 'the same each time for the same repo'. -> use the city's own number
99. **Scenery or behavior rule** `mod/WildPlants.java:78-79` Plants stand in patches with bare land between, by noise with numbers of its own (Drifts). CITY.md doesn't mention patches. -> scenery, a word on CITY.md

## Findings per file

- core/city/CityFactory.java: 10
- core/layout/Occupancy.java: 0
- core/render/Plains.java (wip/mc-land): 5
- core/render/Shortened.java: 3
- core/settings/LayoutSettings.java: 10
- core/store/CityStore.java: 7
- editor/Look.java: 5
- editor/Pictures.java: 5
- editor/Ui.java: 7
- mod/CityBuildings.java: 10
- mod/CityPicture.java: 2
- mod/MapRoom.java: 8
- mod/Mist.java: 5
- mod/PlaceName.java: 7
- mod/StreetSounds.java: 6
- mod/WildPlants.java: 9

Total: 99. Contradicts CITY.md 14, Hidden decision 30, Decided twice 27, Scenery or behavior rule 17, Look numbers 11.

All 16 files were read in full.
