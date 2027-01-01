# Audit: core (render, layout, client, scan, store) and mod pack + mixin

Every fixed rule has a line, also the ones that look normal. Line numbers are of the frozen copy.
Verdicts: **SETTING** (make it a setting), **PACK** (belongs in a building pack), **STAY** (with the reason), **UNSURE** (your call).
"Copies the web app" means the same constant or rule is in `app/src/city/layout/`, which I compared.
"Setting value, fixed rule" means the amount is already a setting, but the way it holds something back is fixed.

# core/render

## render/Waters.java (ponds and waterfalls)

- `Waters.java:58` · 24 · tries to find room for each pond; after that the pond is silently left out, so you can get fewer than "Ponds" asks for · **SETTING** hidden cap on a setting
- `Waters.java:60` (used :216) · 0.7 · each try is narrower, down to 30% of the wanted width, so crowded islands get small ponds · **SETTING**
- `Waters.java:66` (used :154) · 100 · islands with less than 100 blocks from middle to edge get fewer ponds and falls, by the square root of their size · **SETTING** silently overrides "Ponds"/"Spilling" for small repos
- `Waters.java:68` (used :155) · 6 · a pond aims for at least 6 blocks from middle to side, whatever "Width" says · **SETTING**
- `Waters.java:70` · 0.7 · how far a spilling pond's middle is from the edge, as a share of its reach · **SETTING**
- `Waters.java:72` · 2 · narrowest strip of land between a pond and the edge · **SETTING**
- `Waters.java:73` · 5 · widest such strip · **SETTING**
- `Waters.java:75` · 0.5 · how much of the edge side of a pond has gaps · **SETTING**
- `Waters.java:77` · 9 · shortest bank sloping to the water · **SETTING**
- `Waters.java:78` · 24 · longest bank · **SETTING**
- `Waters.java:80` · 2 · blocks of bank per block down (steepness) · **SETTING**
- `Waters.java:82` (used :311) · 2 · extra height difference allowed; on steeper ground no pond at all · **SETTING**
- `Waters.java:83` · 3 · every pond may get at least 3 deep · **SETTING**
- `Waters.java:85` · 15 · no pond is ever deeper than 15 · **STAY** as far as light reaches in Minecraft's water; still a visible cap
- `Waters.java:87` · 4 · distance at which it looks which way the edge is · **STAY** only measures a direction
- `Waters.java:89` · 0.6 · a waterfall's sides are up to 60% shorter than its middle · **SETTING**
- `Waters.java:90` · 0.45 · any part of a waterfall can be up to 45% shorter by chance · **SETTING**
- `Waters.java:93` · 1.35 · how much farther than round a shore may reach, for room · **SETTING** goes with :291
- `Waters.java:94`, `:95` · 12, 11 · which noise the shores and rims use · **STAY** only seeds
- `Waters.java:61`, `:62-64` · 4 and 8 neighbours · which blocks count as beside water · **STAY** how blocks touch
- `Waters.java:135` · 2 · in a gap's distance, the answer when a pond has no gaps · **STAY** only means "not in a gap"
- `Waters.java:129` · 1 and OFF · the gap is open only on the edge side of the pond · **STAY** follows from :70
- `Waters.java:152` · no island · land that never ends has no ponds or falls at all, even when ponds are on · **UNSURE** ponds would work there
- `Waters.java:153` · seed from the city's name · the same repo always has ponds in the same places · **STAY** every player must see the same world
- `Waters.java:168` · lower only · land is only ever lowered to water, never raised · **STAY** keeps water held
- `Waters.java:172-173` · 1 block · ground within one block of water counts as shore (moss, see CityRenderer:321) · **SETTING**
- `Waters.java:209-213` · evenly in a circle · each pond gets its own slice of the island, starting at a random angle · **SETTING** "spread" rule
- `Waters.java:225-230` · from outside in · ponds are always placed by distance from the edge, never in the middle of the city · **UNSURE**
- `Waters.java:238` · half of the free land, minus 1 · the most room an inner pond may take · **SETTING**
- `Waters.java:239`, `:249` · 0.75 to 1.25 · random size of each pond around "Width" · **SETTING**
- `Waters.java:240`, `:250` · 2 · a pond that could only reach under 2 blocks is left out · **SETTING**
- `Waters.java:241` · 0 to 2 times the spare room · where between edge and city an inner pond lies · **SETTING**
- `Waters.java:253` · 0.25 to 0.75 · where in its part of the shore each gap is · **SETTING**
- `Waters.java:254` · 0.6 to 1.4, at least 1 · random width of each gap around "Gap width", never under 1 block to each side · **SETTING**
- `Waters.java:273` · east · direction used when the edge is the same all around · **STAY** never seen in practice
- `Waters.java:278` · at most 3 · distance from the parts that have to stay dry is "Away" but never more than 3; only the lobby's garden uses this · **SETTING** quietly caps the setting
- `Waters.java:283` · reach / 3 · depth of a pond from its width · **SETTING**
- `Waters.java:286` · 1.4 · how far out it looks for a pond's blocks · **STAY** only has to cover :291
- `Waters.java:290` · past the edge · no water where there is no land · **STAY** nothing would hold it
- `Waters.java:291` · 0.35 and 1.6 · how wavy a shore is, and how wide its waves are · **SETTING**
- `Waters.java:293` · waves as wide as the pond · how the strip at the edge varies · **SETTING**
- `Waters.java:295` · whole pond refused · one block too close to the city cancels the try · **STAY** keeps "Away" true
- `Waters.java:296` · 0.8 · how steep the pond's floor goes down · **SETTING**
- `Waters.java:298` · never touching · two ponds can't join or come within a bank (+2) of each other, see :357, :366 · **SETTING** spacing rule
- `Waters.java:312` · lowest shore · the water level is the lowest ground around it · **STAY** or water would flow out
- `Waters.java:316`, `:329-335` · 1 to what the rock holds (+2 allowance at :334) · thin islands get shallower ponds · **STAY** or it would leak out below
- `Waters.java:357` · bank + 2, 1.5 × "Shore" · how far around a pond anything of it is worked out · **STAY** limit of work; the 2 also spaces ponds
- `Waters.java:368` · more than 1 block off the city · no bank is cut next to a building or street · **STAY** the city's ground stays level
- `Waters.java:369` · one down per SLOPE · rounding of the bank · **STAY** rounding
- `Waters.java:383` · squared · how quickly a fall gets shorter to its sides · **SETTING** with :89
- `Waters.java:385` · at least 2 · a fall is never shorter than 2 blocks, even at "Fall" 0 · **SETTING** 0 should mean none
- `Waters.java:385` · Island.LOWEST · a fall ends at the lowest height used · **STAY** the world's depth
- `Waters.java:387-391` · below and 4 sides · where unseen blocks hold the end of a fall · **STAY** Minecraft's water would flow on

## render/Island.java (the floating island)

- `Island.java:15` · amethyst_block · what the big crystals under the island are · **SETTING** block name
- `Island.java:16` · amethyst_cluster facing down · the tip of each crystal · **SETTING**
- `Island.java:17`, `:19-22` · glow lichen twice, hanging roots, pale hanging moss, spore blossom · the full list of what hangs in gardens, and lichen is twice as common · **SETTING** list and how often
- `Island.java:24`, `:25` · cave_vines_plant, cave_vines at age 25 with berries · the vine, its tip always has a berry and never grows · **SETTING** for the block, age 25 is **Minecraft's own** way to stop it growing
- `Island.java:26` · 0.3 · 30% of vine blocks have glowing berries · **SETTING**
- `Island.java:27`, `:28` · iron_chain, lantern · what the hanging lights are · **SETTING**
- `Island.java:30-34` · moss three times, azalea leaves, flowering azalea leaves · what a garden is made of and how common each is · **SETTING**
- `Island.java:35` (used :293) · 4 · a lantern's chain is 0 to 3 long · **SETTING**
- `Island.java:37` · minecraft:light · invisible light that lights the underside · **STAY** the only invisible light Minecraft has
- `Island.java:39` · -376 · lowest height anything reaches, so a giant repo's island gets flatter · **STAY** bottom of this world
- `Island.java:40` · 2 · finest grid the island's outline is measured on · **STAY** speed
- `Island.java:42` · 1,000,000 squares · bigger islands get a coarser outline · **STAY** speed, but visible as rounder edges on giant repos
- `Island.java:44-52` · 1 to 9 · noise numbers · **STAY** only seeds
- `Island.java:54` · 14 · width of a crag, and of chips, soil and rock patches, and coves (×3, :228) · **SETTING**
- `Island.java:56` · 8 · deepest cove in the edge · **SETTING**
- `Island.java:57` · 2 · biggest chip in the edge · **SETTING**
- `Island.java:59` · 10 · only the lowest 10 blocks of rock get the mixed blocks; above that plain dirt and stone · **SETTING** visible from inside when digging or flying through a cut
- `Island.java:61` · 0.7 · on very wide islands, how much of the depth is only in hanging mountains · **SETTING**
- `Island.java:63` · 17 · most blocks the underside is uneven, which caps "Waves" · **SETTING** hidden cap
- `Island.java:65` (used :245) · 4 · at least 4 blocks of rock per block of earth, which caps "Grass thickness" · **SETTING** hidden cap
- `Island.java:68` · 5 · one hidden light in every 5 by 5 blocks under the island · **SETTING** how evenly the underside is lit
- `Island.java:69` · 32 · at most one group of crystals in every 32 by 32 blocks · **SETTING**
- `Island.java:71` (used :438) · 7 · a group has 3 to 6 small crystals around a tall one · **SETTING**
- `Island.java:72` (used :442) · 6, 0.5 to 1 · how far apart crystals in a group are · **SETTING**
- `Island.java:73` · 5 · shortest crystal · **SETTING**
- `Island.java:74` · 15 · longest crystal on normal islands · **SETTING**
- `Island.java:76` · 24 · longest crystal on the deepest island, also room kept at the bottom · **SETTING**
- `Island.java:78` · 4.5 · how slim crystals are · **SETTING**
- `Island.java:80`, `:81` · 0.65, 0.95 · crystals only where the island is at least 65% of its deepest, all of them from 95% · **SETTING** holds "Crystals" back
- `Island.java:83` · 15 · at most one group of gems in every 15 by 15 blocks · **SETTING**
- `Island.java:84` · 0.3 · no gems where the island is under 30% of its depth · **SETTING** holds "Gems" back
- `Island.java:85`, `:86` · 2.5, 4.6 · smallest and biggest group of gems · **SETTING**
- `Island.java:88` · 26 · a thin seam at least every 26 blocks of a layer · **SETTING**
- `Island.java:89` · 0.2 · how thick a seam is · **SETTING**
- `Island.java:91` · 36 · width of a hanging garden and the rock between · **SETTING**
- `Island.java:93` · 0.4 · gardens are mostly on the outer 40% · **SETTING**
- `Island.java:94` · 0.2 · how gradually a garden thins out · **SETTING**
- `Island.java:96`, `:97` · 0.05, 0.02 · how wavy and clumpy the rock layers are · **SETTING**
- `Island.java:99` · 0.1 · how far the depth is smoothed · **SETTING**
- `Island.java:100`, `:101` · 2, 11 · shortest and longest vine · **SETTING**
- `Island.java:124-126` · buffer 0.3, depth 1 · island used only when none is given · **STAY** never in a real city
- `Island.java:141-144` · stone and dirt · rock and soil when no list is given · **STAY** fallback, the settings fill all lists
- `Island.java:172-176` · longest side · the island is as big as the city's longest side, so a long thin city gets a big round-ish island · **STAY** the web app's island rule
- `Island.java:179` · buffer + roughness · gaps between streets narrower than this don't become bays · **UNSURE** shapes the outline
- `Island.java:180`, `:183` · 8 × 2, 3 × step · margin for measuring · **STAY** not seen
- `Island.java:190`, `:188` · at least 1 · at least one block of earth, and a middle · **STAY** there has to be ground
- `Island.java:191` · depth capped at the world · big islands can't be as deep as "Depth" asks · **STAY** the world's depth
- `Island.java:192` · GIANT × share · crystals get longer on deeper islands · **SETTING** with :76
- `Island.java:224`, `:225` · all/3, all/10 · on small islands coves and chips take at most a third and a tenth of the roughness · **SETTING**
- `Island.java:227-230` · 0.6 × radius, 3 × CRAG, / 2 · size of the big bends in the outline, and only ever outward · **SETTING**
- `Island.java:241` · no garden on crystals · where a crystal is, nothing hangs · **STAY** they would overlap
- `Island.java:242` · square root · moss gets thin quickly at a garden's edge · **SETTING**
- `Island.java:243` · LOWEST · nothing under the world · **STAY** world limit
- `Island.java:258` · one tip · only a crystal's lowest block is a cluster · **STAY** how a crystal ends, goes with :16
- `Island.java:261-263` · first in the list only · things hang only from moss, never from the leaves · **SETTING** hidden meaning of the list's first entry
- `Island.java:265` · only where nothing hangs · a hidden light is left out where a vine or lantern hangs · **STAY** the spot is taken
- `Island.java:277-278` · fades over the depth · hills on top also lift the underside near the edge · **STAY** or cliffs at the edge
- `Island.java:278` · at least 1 thick · the island is at least one block of rock · **STAY** ground has to hold
- `Island.java:286` · longest in the middle of a garden · **SETTING** with :101
- `Island.java:287` · nothing hangs close to the bottom of the world · **STAY** world limit
- `Island.java:288-298` · vines first, then lanterns, then small things · when the three shares add up to over 1, growth is cut first · **SETTING** hidden order
- `Island.java:293-294` · chain of random length · **SETTING** with :35
- `Island.java:316`, `:326` · 0.8 and 0.6 · soil and rock patches are slanted · **SETTING**
- `Island.java:325` · 5 × CRAG · how wide the waves in the layers are · **SETTING**
- `Island.java:328` · all equally thick · every layer of rock has the same thickness · **SETTING**
- `Island.java:330-331` · a layer without its own seam gets none · **STAY** follows the lists
- `Island.java:345`, `:421`, `:428` · 29, -17, -7, 13, two big numbers · random seeds · **STAY** seeds
- `Island.java:348` · +1 · gem groups stay inside their square · **STAY** never cut off
- `Island.java:351` · 0.8 to 1.6 · how stretched a gem group is · **SETTING**
- `Island.java:353-355` · 1.3, 0.4 + 0.6 · the deeper, the rarer the gems; the power decides how common each is · **SETTING** how rare diamonds and emeralds are
- `Island.java:357-358` · size - away + 1 · how high a gem group goes up into the rock · **SETTING**
- `Island.java:359` · one light per group · **SETTING** with :68
- `Island.java:365` · 0.6 + 0.4 · gardens away from the edge are at 60% of "Gardens" · **SETTING**
- `Island.java:373-374` · 2 - 1.93 × roundness, 0.8 · curve from edge to lowest point · **STAY** copies the web app's island; I found the 1.93 there, the 0.8 only by what the code says
- `Island.java:379`, `:382` · 3 by 3 spots · smoothing · **STAY** maths
- `Island.java:391-392` · flat blend · islands too wide for the world go from a bowl to a plate with mountains · **STAY** world limit, though visible
- `Island.java:394-395` · 1.5 × deepest · width of hanging mountains on giant islands · **SETTING**
- `Island.java:396` · 2 × irregularity × depth · a second cap on "Waves" · **SETTING**
- `Island.java:397-400` · 2 × CRAG, deepest/3, /2, /3 · size and weight of the big, middle and small lumps below · **SETTING**
- `Island.java:401` · 2 × down · lumps fade out toward the edge · **SETTING**
- `Island.java:402` · 2 to the world's depth · the island is at least 2 deep · **STAY** has to hold
- `Island.java:407-408` · squared · lumps are round below and narrow between · **SETTING**
- `Island.java:431-435` · chance cut by depth · see :80 · **SETTING**
- `Island.java:436` · between the middle and the longest · the main crystal is always in the longer half · **SETTING**
- `Island.java:443` · 0.3 to 0.7 · the small ones are 30 to 70% as long · **SETTING**
- `Island.java:461-463` · never longer than the rock is deep · straight cone shape · **SETTING** for the shape, the cap keeps them attached

## render/Cover.java (what grows on the land)

- `Cover.java:9` · warped_nylium · ground in low and wet places · **SETTING** block name; every other ground block already is one
- `Cover.java:10` · mycelium · ground on hills · **SETTING**
- `Cover.java:11` · moss_block · ground by the forest, and right at every shore (CityRenderer:321) · **SETTING**
- `Cover.java:12` · mud · ground of marshes · **SETTING**
- `Cover.java:13` · podzol · dark ground in the forest · **SETTING**
- `Cover.java:27` · all 0 · look used when none is given · **STAY** no real city
- `Cover.java:31` · 16 · land this close to water is teal · **SETTING**
- `Cover.java:32` · 14 · land this close to a tree counts as forest · **SETTING**
- `Cover.java:34` · 6 · height over or under the streets that is fully a hill or a dip · **SETTING** "Hills" can be set lower than this, then violet fades away
- `Cover.java:35` · 4 · depth that is fully a marsh · **SETTING**
- `Cover.java:37` · 0.55 · no colored ground until the reason is this strong: a hold-back like the old 10% wear rule · **SETTING**
- `Cover.java:39` · 0.04 · how soft the change is per block of "Soft" · **SETTING**
- `Cover.java:40` · 60 · width of a colored area · **SETTING** "Drifts" multiplies it
- `Cover.java:42`, `:43` · 20, 9 · width of tongues and clumps where two grounds meet · **SETTING**
- `Cover.java:45`, `:46` · 45, 28 · width of a marsh and of a dark spot · **SETTING**
- `Cover.java:48-52` · 13, 14, 17, 19, 20 · noise numbers · **STAY** seeds
- `Cover.java:76`, `:77` · 0.4 · how much the grass's own color pulls teal or violet · **SETTING**
- `Cover.java:77` · minus wet · never violet by water · **SETTING**
- `Cover.java:79` · 0.6 + 0.6 · how patchy moss is · **SETTING**
- `Cover.java:80-92` · strongest wins, moss before teal before violet · order of the grounds when equal · **SETTING**
- `Cover.java:81` · "Calm" distance · setting value, fixed rule: colored ground is held back near anything built, in a straight line from 0 · **SETTING** already has its amount; the rule is listed
- `Cover.java:83` · grass · everything else is grass · **SETTING** the base ground's name (see CityRenderer:29)
- `Cover.java:84-86` · only inside moss · dark soil only appears where moss already is · **SETTING**
- `Cover.java:85`, `:90` · 0.5 + 0.7 · how patchy dark soil and marshes are · **SETTING**
- `Cover.java:88-91` · only inside teal · a marsh only appears where the land is already teal, so turning "Glades" to 0 also removes all marshes · **SETTING** hidden link between two settings
- `Cover.java:96` · soft at least 1 · "Soft" under 1 does nothing · **SETTING** hidden floor
- `Cover.java:100` · straight line · how nearness fades · **STAY** simplest fade; amounts are :31 and :32
- `Cover.java:105` · 0.6 and 0.4 · mix of tongues and clumps · **SETTING**

## render/CityRenderer.java (the ground, and buildings that can't be made)

- `CityRenderer.java:25` · gray_concrete · road where a pack draws none · **SETTING** works without a pack, but the block can be a setting
- `CityRenderer.java:26` · smooth_stone · plaza where a pack draws none · **SETTING**
- `CityRenderer.java:27` · coarse_dirt · an empty file's plot where a pack draws none · **SETTING**
- `CityRenderer.java:28` · black_concrete · the dark ground around everything ("Footprint", off in Minecraft) · **SETTING**
- `CityRenderer.java:29` · grass_block · the land · **SETTING**
- `CityRenderer.java:30`, `:31` · dirt, stone · hidden rock inside an island, and land that never ends · **SETTING** seen where something is dug out
- `CityRenderer.java:32`, `:54`, `:332` · bedrock at -64 · bottom of land that never ends · **STAY** Minecraft's own bottom
- `CityRenderer.java:34-36` · water, level 1, level 8 · still and falling water · **STAY** Minecraft's own water states
- `CityRenderer.java:38` · structure_void · unseen block that holds water back · **STAY** Minecraft's water would flow on
- `CityRenderer.java:40` · 0.25 · how patchy a pond's bed is · **SETTING**
- `CityRenderer.java:42` · 14 · width of a patch in the bed · **SETTING**
- `CityRenderer.java:41`, `:43`, `:81` · 15, 16, 18 · noise numbers · **STAY** seeds
- `CityRenderer.java:45` · 26 · width of a bend in wet ground · **SETTING**
- `CityRenderer.java:47` · 0.3 · how uneven wet ground ends · **SETTING**
- `CityRenderer.java:49`, `:50` · 0.4, 0.8 · where the shallow, middle and deep blocks of a pond start · **SETTING** the blocks are settings, the depths aren't
- `CityRenderer.java:52` · 3 · dirt under grass on land that never ends · **SETTING**
- `CityRenderer.java:57-60` · yellow, yellow, black, black concrete · barrier around a building that couldn't be made · **SETTING**
- `CityRenderer.java:62` · 2 · height of that barrier · **SETTING**
- `CityRenderer.java:63` · 3 · room between barrier and shape · **SETTING**
- `CityRenderer.java:434-446` · hollow box in the file's color · what stands for a building that can't be made, with a flat roof; on a plot of 6 or less nothing is left but the barrier · **SETTING** or keep, it is a rule
- `CityRenderer.java:443` · slanted · the stripes' direction · **STAY** decoration of a failure sign, goes with :57
- `CityRenderer.java:64` · 16 · blocks in a chunk · **STAY** Minecraft
- `CityRenderer.java:66`, `:135` · 1,000,000 squares, at least 2 · how finely forest, water and room are measured · **STAY** speed
- `CityRenderer.java:68` · marker number · "something is built here" · **STAY** not seen
- `CityRenderer.java:74` · 16 · no puddles this close to a pond · **SETTING**
- `CityRenderer.java:75` · 6 · none this close to anything built · **SETTING**
- `CityRenderer.java:76` · 6 · none this close to the island's edge · **SETTING**
- `CityRenderer.java:77` · 4 · none this close to a bench · **SETTING**
- `CityRenderer.java:79` · 9 · width of a puddle · **SETTING**
- `CityRenderer.java:80` · 0.2 · how much of a marsh stays without puddles · **SETTING**
- `CityRenderer.java:114` · only when shown · without the island: no ponds, falls or benches · **STAY** they need an edge; see Waters:152
- `CityRenderer.java:117`, `:120` · grown by the dark ground · **STAY** bookkeeping
- `CityRenderer.java:133`, `:149` · the city's name · seed of ponds and benches, so a renamed repo gets them elsewhere · **STAY** same for every player
- `CityRenderer.java:153-154` · square under a tree · a tree counts as a square as wide as its reach for the forest's ground · **STAY** approximation
- `CityRenderer.java:158-162` · trees count · the island grows to be under every tree · **STAY** trees would hang over the sky
- `CityRenderer.java:194-196` · longest side · map area without an island · **STAY** same rule as the island
- `CityRenderer.java:247` · empty files never get the shape · **STAY** they are ground
- `CityRenderer.java:286-293` · paving, plaza, streets, plots · which ground wins where two overlap · **STAY** later covers earlier
- `CityRenderer.java:304` · 0 · everything built is flat at height 0: streets and buildings never follow hills · **UNSURE** a big visible rule; packs are drawn for level ground
- `CityRenderer.java:320` · wet ground before grounds · around a pond the wet blocks always win · **SETTING** order
- `CityRenderer.java:321` · moss, 1 block · every shore block outside the wet ground is moss · **SETTING** ignores all pond blocks when "Shore" is 0
- `CityRenderer.java:331` · dirt then stone · **SETTING** with :52
- `CityRenderer.java:340-342` · which soil is under which ground: mud and wet = WET, moss and podzol = WOODS, the rest = MEADOW · **SETTING**
- `CityRenderer.java:360` · mud only · puddles only in marshes · **SETTING**
- `CityRenderer.java:367-370` · all four sides as high · a puddle only where nothing lets it out · **STAY** it would flow
- `CityRenderer.java:387` · 1.5 × "Shore" · beyond this there is no wet ground · **SETTING**
- `CityRenderer.java:389` · "Soft" / 2 · the setting for meadow edges also decides how mixed shores are · **SETTING** hidden link
- `CityRenderer.java:396` · 0.7 · each ring of wet ground is wider than the last · **SETTING**
- `CityRenderer.java:402-403` · first block level 1, the rest 8 · **STAY** Minecraft's settled water
- `CityRenderer.java:404-407` · UNDERSIDE glow, 2 under the end · the light under a waterfall uses the underside's setting · **SETTING** hidden link
- `CityRenderer.java:411-416` · never in wet blocks · **STAY** water tech
- `CityRenderer.java:420` · equal shares · every block in a list is equally common, in order · **SETTING** how often each comes up

## render/Benches.java

- `Benches.java:40` · 100 · "How many" is for an island of 100 blocks from middle to edge; others in proportion · **SETTING** small islands get almost none
- `Benches.java:41` · 400 · tries for each bench, then it is left out · **SETTING** hidden cap
- `Benches.java:43` · 2 · a bench takes 2 blocks to each side (5 wide) · **SETTING** has to match how a bench is drawn
- `Benches.java:44`, `:45` · 1, 1 · level ground needed behind and before · **SETTING**
- `Benches.java:47`, `:48` · 2, 6 · a bench is 2 to 5 blocks from the water or the edge · **SETTING**
- `Benches.java:50` · 12 · this many blocks of the view have to be open · **SETTING**
- `Benches.java:51` · 1 · how much higher the land in the view may be · **SETTING**
- `Benches.java:53` · 3 · a hill under 3 over the streets gets no city bench · **SETTING**
- `Benches.java:55` · 60 · a city bench is at most 60 from the city · **SETTING**
- `Benches.java:34-38`, `:85` · water, edge, city in turn · exactly a third of benches each · **SETTING** how many of each
- `Benches.java:86` · edge · without ponds the water benches go to the edge · **SETTING**
- `Benches.java:80` · no island, no benches · **UNSURE** city benches would work
- `Benches.java:96` · 4 directions · a bench never stands at an angle · **STAY** Minecraft's blocks
- `Benches.java:109` · edge benches start in the sky · **STAY** how it finds the edge
- `Benches.java:121` · "Apart" · setting value, fixed rule: benches closer than this are dropped · **SETTING** already
- `Benches.java:126` · one over the ground · **STAY** it stands on it
- `Benches.java:136` · more than 2 from built things and leaves · **SETTING** with :43
- `Benches.java:143` · all at one height · only on perfectly level ground · **SETTING**
- `Benches.java:152` · past the edge the view counts as open · **STAY** sky is open
- `Benches.java:153` · any building or tree in the view rules it out · **SETTING** even far fewer leaves would do
- `Benches.java:162` · half of 12 · it has to really look toward the city · **SETTING**

## render/Trees.java

- `Trees.java:22` · 2 · no light in the lowest 2 blocks over the ground · **SETTING**
- `Trees.java:25`, `:32` · 256, 0.75 · how many grown trees are remembered · **STAY** memory only
- `Trees.java:27` · 8 · layers of snow in a block · **STAY** Minecraft
- `Trees.java:76` · nothing over anything built · a tree never hangs over a street, plot or sky: its branches are cut off there · **SETTING** very visible on trees at the city's edge
- `Trees.java:77` · only over the ground · parts inside a hill are left out · **STAY** the hill is there
- `Trees.java:79-80` · wood before leaves · trunks win where two trees meet · **STAY** a trunk would have holes
- `Trees.java:83-85` · straight down · trunks and roots go on down to falling ground, sideways wood doesn't · **STAY** or they float
- `Trees.java:89-98` · lights last · a light is dropped where leaves are · **STAY** the spot is taken
- `Trees.java:104-113` · on open ground only · no petals, leaves or snow on streets and plots · **SETTING**
- `Trees.java:130` · wood, leaves, then below · which tree a click on a shared block means · **STAY** has to match what is drawn
- `Trees.java:127-128` · ground under a trunk counts as the tree · **STAY** same
- `Trees.java:142-156` · nothing below ground · outline of a tree without its roots · **SETTING** tiny
- `Trees.java:180` · level 0 is off · **STAY** 0 means never
- `Trees.java:188` · lights from height 2 in the drawing of one tree · the same rule as in the world, written a second time · **SETTING** with :22
- `Trees.java:207-209` · wood by the tree, leaves by its date · **STAY** what the blocks mean; names are settings
- `Trees.java:214` · minecraft:light · **STAY** the only invisible light
- `Trees.java:218` · axis y when none · **STAY** Minecraft's own
- `Trees.java:223` · persistent=true · leaves never fall off · **STAY** Minecraft would remove them

## render/Plains.java

- `Plains.java:18`, `:25-27`, `:78` · "Level", "Rise" · setting value, fixed rule: hills are held down for this far around everything built · **SETTING** already
- `Plains.java:78` · at least 1 · "Rise" 0 works as 1 · **STAY** or it divides by 0
- `Plains.java:79` · far² × (3 - 2 far) · the shape of the slope up to full hills: almost flat at first. With "Rise" 60 the land has only about 16% of its height 15 blocks out, and half at 30 · **SETTING** easing that holds hills back
- `Plains.java:33` · flat · land when no shape is given · **STAY** fallback
- `Plains.java:44-51` · 0 · no unevenness and one grass color when no shape is given · **STAY** fallback
- `Plains.java:84` · as far as reach · **STAY** saves work

## render/WallSpace.java (where a picture goes on a wall)

- `WallSpace.java:9` · 0.02 · how much being off the middle counts against a place · **SETTING**
- `WallSpace.java:11` · 0.01 · how much being high up counts · **SETTING**
- `WallSpace.java:12` · 0.05 · how much being set back counts · **SETTING**
- `WallSpace.java:36-42` · widest first · always the largest picture that fits, even if it is in a worse place · **SETTING**
- `WallSpace.java:38` · from "bottom" up · never lower than the setting, and left out if too tall · **STAY** setting decides
- `WallSpace.java:61` · needs something in front · never over a hole right through · **STAY** nothing to hang on
- `WallSpace.java:63` · "Uneven" · setting value, fixed rule: walls more uneven than this get no picture there · **SETTING** already
- `WallSpace.java:65-67` · half of "Uneven" · a wall that leans more than that counts as a roof and gets none · **SETTING** a half nobody can set
- `WallSpace.java:73` · first of equals · left and low wins ties · **STAY** has to be steady

## render/CityMap.java (the city as data, and the picture in the held map)

- `CityMap.java:26` · #7FB238 · grass on the vanilla-style map picture · **SETTING** the other map has GRASS as a setting, this one ignores it
- `CityMap.java:27` · #F7E9A3 · streets and plaza there · **SETTING**
- `CityMap.java:28` · #976D4D · empty files there · **SETTING**
- `CityMap.java:29` · #4040FF · water there · **SETTING**
- `CityMap.java:72` · half the width, at least 1 · a tree is at least 3 blocks wide on maps · **SETTING**
- `CityMap.java:78-84` · water, falls, gate, portal, bench · the only things besides files, folders and commits maps know · **UNSURE**
- `CityMap.java:93` · era 0 · things without an era · **STAY** not shown
- `CityMap.java:126` · at least 1, lots 0 · height of a building on the map · **STAY** 0 has the meaning "empty"
- `CityMap.java:135-137` · up to the road it leaves · side streets never lie over their parent · **STAY** or both are drawn twice
- `CityMap.java:142-145` · where a street along x touches the plaza · where the main street starts · **STAY** found, not fixed
- `CityMap.java:156-163` · land, water, plaza, streets, buildings · order on the picture; falls, gates, portal, benches and trees are never on it · **SETTING**
- `CityMap.java:169-172` · at least a dot · small things never vanish, so big cities look fuller than they are · **SETTING**

## render/MapView.java (the big map)

- `MapView.java:21` · middle, quarter, three quarters · the only places along a street its name can go · **SETTING**
- `MapView.java:31` · 0.8 · a name takes 80% of its street's width · **SETTING**
- `MapView.java:34` · 0.6 · an icon covers 60% of its roof · **SETTING**
- `MapView.java:46` · longest side · the whole map is square · **STAY** the map is square
- `MapView.java:55-56` · least to all · zoom stops at "Closest zoom" and at the whole city; you can't zoom out further · **STAY** nothing is out there; amount is a setting
- `MapView.java:69-73` · half the city · you can't slide past where the city's edge is in the middle · **SETTING**
- `MapView.java:78-82` · straight line · how the view slides to the middle when zooming out · **STAY** smooth
- `MapView.java:88` · logarithm · what changes with zoom does so evenly per step · **SETTING** easing, feels even
- `MapView.java:127-129` · from half its size to the edge · how things fade at the map's edge · **SETTING**
- `MapView.java:146` · size / 10 · search grid · **STAY** speed
- `MapView.java:147`, `:240-243` · widest street first, then longest · which names win when they collide · **SETTING**
- `MapView.java:151` · once per map width · how often a long street's name repeats · **SETTING**
- `MapView.java:154-156` · most, usual, least · setting values, fixed rule: a name that would be too small is left out · **SETTING** already
- `MapView.java:167` · never touching · a name without room is left out until you zoom in far enough · **SETTING** overlap rule
- `MapView.java:221` · widest icon · search grid · **STAY** speed
- `MapView.java:223-229` · biggest building first, names before icons · which icons win; the rest wait until you zoom in · **SETTING**
- `MapView.java:226` · height 0 · an empty file never has an icon on the map · **SETTING** special case for one kind of file
- `MapView.java:226` · "Icon from" · setting value, fixed rule: narrow buildings get none · **SETTING** already

## render/Relief.java (heights for maps)

- `Relief.java:16` · 4 · hills are measured every 4 blocks at best · **SETTING** detail of hills on maps
- `Relief.java:18` · 256 · at most 256 measures a side, so big cities' hills are coarser on maps · **STAY** size of one message
- `Relief.java:20` · marker number · no land here · **STAY** not seen
- `Relief.java:31` · doubles · 4, 8, 16 … blocks · **STAY** goes with :18
- `Relief.java:56` · -127 to 127 · higher land is cut off on maps · **STAY** one byte each; no land is that high
- `Relief.java:73-74` · 0.001 · stays inside the table · **STAY** maths
- `Relief.java:84-89` · average without level ground · what counts as a usual hill, to scale the map's shading · **SETTING**
- `Relief.java:111` · 0 · sky counts as level · **STAY** only at the edge

## render/Room.java (distance to the nearest thing)

- `Room.java:8` · 1e12 · "very far" · **STAY** maths
- `Room.java:22-23` · at least 1 square · **STAY** maths
- `Room.java:58` · 0 past the edge · outside the area counts as "right at something" · **STAY** never asked for a visible spot
- `Room.java:86`, `:90` · middle of the square · **STAY** rounding

## render/Shortened.java (names that don't fit)

- `Shortened.java:9` · … · what stands for the left-out part · **SETTING** text
- `Shortened.java:17-27` · middle left out · names lose their middle, start and end stay · **SETTING** rule
- `Shortened.java:37-43` · whole folders in the middle, down to 2 · paths lose folders first · **SETTING** rule
- `Shortened.java:52-58` · first name always stays · lists are cut from the end · **SETTING** rule
- `Shortened.java:53` · ", " · between names · **SETTING** text
- `Shortened.java:84-89` · first lines kept · longer text ends in … · **SETTING** rule
- `Shortened.java:94` · " and N more" · **SETTING** text, English only
- `Shortened.java:98-99` · the start gets the extra letter · **STAY** odd numbers have to go somewhere

## render/BlockGrid.java

- `BlockGrid.java:7` · 4 · web units in one block: every size from the web app is divided by it · **UNSURE** the whole city's scale; packs and settings are made for it
- `BlockGrid.java:8` · 4 · every floor is 4 blocks high. The setting "Floor height" (16 units) only happens to agree: changing it does not make floors higher, only changes how many floors pictures and data files get · **SETTING** or drop that setting for Minecraft; packs draw 4 high floors
- `BlockGrid.java:11` · 0.000001 · rounding of shared edges · **STAY** maths
- `BlockGrid.java:17` · nearest block · **STAY** whole blocks only

## render/BlockRect.java

- `BlockRect.java:25-38` · rows, then columns · how blocks are joined · **STAY** not seen
- `BlockRect.java:59-61` · straight distance · all "how many blocks from" settings use it, so corners are round · **STAY** maths
- `BlockRect.java:69-77` · the longer side stays · where one street crosses another on the map the longer half is kept · **STAY** only for streets that touch

## render/Heading.java

- `Heading.java:9` · 0 on the ground itself · the arrow points ahead when you are on the place · **STAY** there is no direction
- `Heading.java:10-11` · closest bit · arrows point to the nearest corner, not the middle or the door · **SETTING** rule a player notices on big folders
- `Heading.java:21-25` · game degrees · **STAY** Minecraft's directions

## render/Ahead.java

- `Ahead.java:20-27` · a perfectly straight line, no width · you have to look exactly at a place for it to be "ahead"; walls in between don't count · **SETTING** how wide "ahead" is
- `Ahead.java:10` · any height · flying over a place counts as on it · **SETTING**
- `Ahead.java:32` · 1e-9 · straight along an axis · **STAY** maths

## render/Grounds.java

- `Grounds.java:13-14` · the first part · is the main one · **STAY** the caller orders them
- `Grounds.java:18` · any height · as Ahead:10 · **SETTING**
- `Grounds.java:24`, `:33` · nearest part · which part an arrow goes to · **SETTING** with Heading:10

## render/Skin.java (the line around what you look at)

- `Skin.java:10` · 12 · numbers per side · **STAY** format
- `Skin.java:37-47` · rows up walls, across flats · how faces are joined · **STAY** not seen

## render/BlockSink.java

- `BlockSink.java:3` · not set is air · **STAY** what an empty spot is

# core/layout

## layout/Dimensions.java

- `Dimensions.java:16-33` · width from bytes, height from lines · what makes a building wide or tall; square plots always · **STAY** copies the web app
- `Dimensions.java:19-21` · 0 floors · an empty file is flat ground · **STAY** copies the web app
- `Dimensions.java:23-24` · width × picture's shape · a picture's height comes from its shape, not its lines · **STAY** copies the web app
- `Dimensions.java:25-26` · width × "Data height ratio" · a data file's height comes from its bytes · **STAY** copies the web app, amount is a setting
- `Dimensions.java:32` · whole blocks · plots are rounded to blocks · **STAY** Minecraft
- `Dimensions.java:33` · 10 · height rounded to a tenth · **STAY** copies the web app, not seen
- `Dimensions.java:37-43` · last tier whose count is met · street width from how much is in a folder · **STAY** copies the web app, tiers are settings
- `Dimensions.java:50-57` · average weighted by width, straight times "For buildings" · what buildings ask of their street · **UNSURE** Minecraft only, the weighting is fixed
- `Dimensions.java:58-61` · closest tier · a street is always exactly one of the tiers' widths; narrower wins ties · **STAY** street drawings go by tiers
- `Dimensions.java:66` · at least "Min floors" · setting value, fixed rule · **STAY** copies the web app
- `Dimensions.java:72` · 1.0 · a picture of unknown shape counts as square · **STAY** copies the web app
- `Dimensions.java:73` · 0.4 to 2.5 · very wide or tall pictures are cut to this shape, so their building is too low or too high for them · **STAY** copies the web app, but a player can see it
- `Dimensions.java:73`, with no "Max floors" · - · pictures and data files are not held to "Max floors": width 40 blocks × 2.5 is 25 floors now, more if the widths are raised · **STAY** copies the web app; worth knowing
- `Dimensions.java:77`, `:95` · 1 · unknown or 0 lines or bytes count as 1 · **STAY** copies the web app
- `Dimensions.java:78`, `:94` · smallest · when the range is empty everything is the smallest · **STAY** copies the web app
- `Dimensions.java:79-81` · square root · floors grow with the square root of lines: 4 times the lines is about twice the floors · **STAY** copies the web app, decides the whole skyline
- `Dimensions.java:84` · 2000 · used only if "Full height lines" is 0 · **STAY** copies the web app
- `Dimensions.java:85-87` · ceiling by the range's longest · short ranges stay low. In Minecraft the range is the settings', so it is always full · **STAY** copies the web app
- `Dimensions.java:96-100` · logarithm · width grows with the logarithm of bytes · **STAY** copies the web app, decides all widths
- `Dimensions.java:99` · 64 KB · used only if "Full width KB" is 0 · **STAY** copies the web app
- `Dimensions.java:105-106` · 0 to 1 · a file under "Smallest"/"Shortest" looks the same as one at it, and over the biggest too · **STAY** copies the web app, ends are settings

## layout/LayoutEngine.java

- `LayoutEngine.java:28` · 1.0 · empty room past the gem, in gem widths · **STAY** copies the web app ("Fixed, not user-tunable" there too)
- `LayoutEngine.java:30` · "." · name of the top folder · **STAY** the scan's format
- `LayoutEngine.java:47`, `:87-89` · by name, English rules · files and folders along a street are in alphabetical order, files and folders mixed · **STAY** copies the web app; very visible
- `LayoutEngine.java:61` · 0 · no extra room before the first thing · **STAY** the game gives its own
- `LayoutEngine.java:76-78` · behind the start, centered · the plaza's ground stays empty and is at the west end · **STAY** has to be where people arrive
- `LayoutEngine.java:83` · along x · the main street always runs west to east · **STAY** copies the web app
- `LayoutEngine.java:93-101` · half width plus pad; gem 0.5 + share · empty ends of streets · **STAY** copies the web app, amounts are settings
- `LayoutEngine.java:105-106` · all or nothing · "Street end buffer" off removes all of it · **STAY** the setting's meaning
- `LayoutEngine.java:110-124` · never narrower than a street off it · one deep busy folder makes every street above it wide · **SETTING** Minecraft only (asked for in BUILD-SYSTEM.md, the web app doesn't do it), can't be turned off
- `LayoutEngine.java:112` · 0 is off · **STAY** 0 means never
- `LayoutEngine.java:128-171` · estimate of a folder's size · **STAY** copies the web app, not seen
- `LayoutEngine.java:151-152` · the larger of "Street gap" and "Around" · the smaller of the two settings does nothing · **SETTING** hidden link
- `LayoutEngine.java:187` · +1 · rounding · **STAY** copies the web app
- `LayoutEngine.java:195` · only when over 0 · room a gate keeps before the first building · **STAY** amount comes from the packs and settings
- `LayoutEngine.java:204` · all in line · every building stands at the same distance from the street · **STAY** copies the web app
- `LayoutEngine.java:211` · facing the street · every door is on the street side · **STAY** decided in BUILD-SYSTEM.md
- `LayoutEngine.java:220` · other direction · streets only turn by 90 degrees · **STAY** copies the web app
- `LayoutEngine.java:234` · to its last thing · a street is exactly as long as it needs · **STAY** copies the web app
- `LayoutEngine.java:311-318` · the nearer end · which end of a street joins · **STAY** found, not fixed

## layout/StemSolver.java

- `StemSolver.java:13` · 1e-9 · rounding · **STAY** copies the web app
- `StemSolver.java:15` · 32 · rounds before it sorts · **STAY** copies the web app, speed only
- `StemSolver.java:39-52` · closest spot, then side 0, then not mirrored · which side of the street a thing goes to · **STAY** copies the web app; decides the city's shape
- `StemSolver.java:75` · 4 × · rounding · **STAY** maths
- `StemSolver.java:96` · never before the one before · things stay in alphabetical order on each side · **STAY** copies the web app
- `StemSolver.java:97-101` · clearTo · room behind a gate · **STAY** amount given by the caller
- `StemSolver.java:116-120` · margin stops at the parent's middle · two side streets may face each other across a street · **UNSURE** Minecraft only
- `StemSolver.java:122` · -1 · search margin · **STAY** not seen
- `StemSolver.java:129-136` · larger of two gaps · "Around" counts only next to side streets, "Building gap" between buildings · **SETTING** the amounts are; which wins is fixed
- `StemSolver.java:147-148` · 16 · starting size of a list · **STAY** memory

## layout/Occupancy.java

- `Occupancy.java:10` · 1e-9 · touching isn't overlapping · **STAY** copies the web app
- `Occupancy.java:12`, `:13` · 9, 4 · size of the search tree's branches · **STAY** speed

## layout/Axis.java

- `Axis.java:4-9` · x and y only · streets run only two ways · **STAY** copies the web app

## layout/Facing.java

- `Facing.java:4-16` · four sides · doors face only four ways · **STAY** copies the web app and Minecraft

## layout/Rect.java, StartArea.java, BuildingSize.java, CityLayout.java

- `Rect.java:4`, `StartArea.java:4`, `BuildingSize.java:4`, `CityLayout.java:6` · only hold values, no fixed rule of their own (BuildingSize's "0 floors is empty" is Dimensions:20) · **STAY** data

## layout/PlacedBuilding.java, PlacedStreet.java

- `PlacedBuilding.java:5-10` · 0 floors is an empty file · **STAY** copies the web app
- `PlacedStreet.java:17-20` · low, high or none · a street joins at one end only · **STAY** copies the web app

# core/scan

## scan/ManifestParser.java

- `ManifestParser.java:17` · 100,000 · how deep folders may nest · **STAY** reading limit
- `ManifestParser.java:18`, `:51-52`, `:170` · 1 to 1 · sizes when a scan has none · **STAY** copies the web app
- `ManifestParser.java:60-78`, `:106-113`, `:204-231` · names of fields · **STAY** CodeCity's format
- `ManifestParser.java:82` · text · "The scan has no files in it" · **STAY** only in the log and inside another error
- `ManifestParser.java:45`, `:194`, `:294`, `:308` · texts · "Not a CodeCity scan" and like it · **STAY** same
- `ManifestParser.java:96-101`, `:127-129`, `:253` · empty or 0 · what an unknown commit, author or file ending is; an author without a color gets hue 0, red · **UNSURE** the red is visible on an allay
- `ManifestParser.java:222-226` · "image", "video" · only these two hang a picture · **STAY** CodeCity's format
- `ManifestParser.java:246` (used :283) · 7 days · all edits within a week count as one. This decides the era of every building, and how worn it is · **SETTING** the strongest fixed number in these folders
- `ManifestParser.java:281-287` · from the first edit · a week starts with the first edit after the last one ended, not on a Monday · **SETTING** same rule
- `ManifestParser.java:272` · edits + 1 · without dates every single commit counts as a week, and being added counts as one · **SETTING** such a file gets a much later era than one with dates
- `ManifestParser.java:170` · both 0 · **STAY** copies the web app

## scan/FileNode.java

- `FileNode.java:29-31` · media is never data · **STAY** copies the web app
- `FileNode.java:39-42` · 0 bytes, or 0 lines and plain text · which files are an empty plot; unknown size is never empty · **STAY** copies the web app; visible

## scan/DirNode.java

- `DirNode.java:13-14` · everything inside, else direct children · what makes a street wide · **STAY** copies the web app
- `DirNode.java:18-30` · files only · how many files a folder has · **STAY** counting

## scan/Author.java

- `Author.java:7` · 0 to 359 · a person's color comes from the server · **STAY** CodeCity's own

## scan/Commit.java

- `Commit.java:10` · empty folder · a commit all over the repo has no folder · **STAY** CodeCity's own

## scan/MediaKind.java

- `MediaKind.java:3-5` · image and video · **STAY** CodeCity's format

## scan/Manifest.java, RangeStat.java, TreeNode.java, ManifestFormatException.java

- `Manifest.java:6`, `RangeStat.java:4`, `TreeNode.java:4`, `ManifestFormatException.java:4` · hold values only, no fixed rule · **STAY** data

# core/client

## client/CodeCityClient.java

- `CodeCityClient.java:29` · https://codecity.io · the server asked when none is set · **UNSURE** whether the caller lets it be changed is outside my folders
- `CodeCityClient.java:30`, `:94` text, `RepoSearch.java:32` · codecity-minecraft · how the mod names itself · **STAY** format
- `CodeCityClient.java:31`, `:201` · 200 letters · a longer reason from the server is cut off · **SETTING** text length on screen
- `CodeCityClient.java:32-33` · four event names · **STAY** format
- `CodeCityClient.java:51` · never follows a redirect · **STAY** safety
- `CodeCityClient.java:61` · 10 s · gives up connecting · **SETTING** waiting time
- `CodeCityClient.java:61` · 60 s · gives up when the server is quiet for this long · **SETTING** waiting time
- `CodeCityClient.java:61` · a quarter of the game's memory · a bigger repo is refused · **SETTING** decides which repos can be visited
- `CodeCityClient.java:76` · 200 and event stream · **STAY** format
- `CodeCityClient.java:81`, `:110`, `:114`, `:158`, `:196`, `:202`, `:207`, `:211` · all error texts, such as "Can't reach CodeCity" · **SETTING** text, in English in the code instead of the language file
- `CodeCityClient.java:94-100` · which picture each kind of file gets: image, letter, fingerprint · **STAY** server's format
- `CodeCityClient.java:108-109` · 202, 404 · "not ready yet" and "doesn't have it" · **STAY** format
- `CodeCityClient.java:137-139` · megabytes sent, else kept · what progress shows · **STAY** whichever is known
- `CodeCityClient.java:157-158` · 0 files · an empty repo gets no city · **UNSURE** it could be an empty plaza
- `CodeCityClient.java:200` · control signs and § taken out · **STAY** safety

## client/RepoSearch.java

- `RepoSearch.java:31` · api.github.com · search only finds repos on GitHub · **STAY** the only public search used
- `RepoSearch.java:33` · 4 MB · largest answer · **STAY** safety
- `RepoSearch.java:35` · 60 s · no suggestions for this long once GitHub refuses without saying how long · **SETTING**
- `RepoSearch.java:36` · 2 letters · no suggestions for fewer · **SETTING** next to LOBBY.SEARCH_WAIT
- `RepoSearch.java:37-38` · allowed letters · other text, such as a link, gets no suggestions · **STAY** GitHub's names
- `RepoSearch.java:64` · 10 s · gives up a search · **SETTING**
- `RepoSearch.java:73`, `:76` · in:name · only names are searched, never descriptions · **SETTING**
- `RepoSearch.java:79`, `:90` · GitHub's order, "most" · best matches first · **STAY** amount is a setting
- `RepoSearch.java:85`, `:106` · remembered until the game stops · **STAY** saves questions
- `RepoSearch.java:86` · silence while GitHub is quiet · the list is just empty, without saying why · **UNSURE**
- `RepoSearch.java:104`, `:113`, `:114`, `:119` · 200, 422, 403, 429 · **STAY** GitHub's format
- `RepoSearch.java:142` · repos that can't be visited are left out · **STAY** they wouldn't open
- `RepoSearch.java:151` · control signs and § taken out · **STAY** safety

## client/RepoAddress.java

- `RepoAddress.java:10` · 512 · longest address · **STAY** safety
- `RepoAddress.java:11`, `:32` · github.com · "name/repo" always means GitHub · **SETTING** people on GitLab can't use the short form
- `RepoAddress.java:12-18` · which ways of writing an address work · only https and git@, never http · **STAY** safety
- `RepoAddress.java:22`, `:42`, `:46-47` · end slashes, www., .git are dropped · **STAY** the same repo
- `RepoAddress.java:44` · 65535 · **STAY** highest port there is
- `RepoAddress.java:50`, `:60` · . and .. refused · **STAY** safety
- `RepoAddress.java:52` · exactly 2 parts on GitHub · a link to a file or folder of a repo is refused instead of opening its repo · **SETTING** people paste those
- `RepoAddress.java:53` · https · **STAY** safety
- `RepoAddress.java:62`, `:71` · error texts, with thalida/codecity as the example · **SETTING** text
- `RepoAddress.java:76` · lower case on GitHub only · **STAY** how GitHub works
- `RepoAddress.java:82` · without the site · a city's name never says where it is from · **UNSURE** two sites' repos can have the same name

## client/ReplyStream.java

- `ReplyStream.java:56`, `:116` · one batch at a time · **STAY** memory
- `ReplyStream.java:87` · the largest reply · **STAY** amount is CodeCityClient:61
- `ReplyStream.java:107` · text "The server went quiet" · **STAY** never shown, the player reads "Can't reach CodeCity"

## client/SseReader.java

- `SseReader.java:14` · 64 KB · reading buffer · **STAY** speed
- `SseReader.java:24-47` · how events are split · **STAY** the web's format

## client/ScanProgress.java

- `ScanProgress.java:9`, `:11` · copying and counting · the only two stages a player sees · **STAY** what the server tells

## client/LoadException.java

- `LoadException.java:5-14` · eight reasons · **STAY** names only

## client/ScanSource.java

- `ScanSource.java:8` · no fixed rule · **STAY** interface

# core/store

## store/CityStore.java

- `CityStore.java:54` · "#" · between address and branch · **STAY** format
- `CityStore.java:64`, `:265` · 3 · cities saved by an older format are built again from their saved scan · **STAY** format; you can notice a changed city after an update
- `CityStore.java:69`, `:70`, `:82`, `:161`, `:263`, `:284`, `:316` · file names · **STAY** format
- `CityStore.java:105-106`, `:122` · a damaged list is set aside and made again · **STAY** rescue
- `CityStore.java:119-120` · a later folder wins · **STAY** rescue
- `CityStore.java:139` · up to 9 digits · **STAY** format
- `CityStore.java:157-158` · same number for the same repo, one build more · a repo only ever has one city, a visit replaces the last one · **STAY** decided (rebuild on every visit)
- `CityStore.java:168` · its map is deleted on every rebuild · the atlas has no map of it until a new one is kept · **STAY** it would show the old city
- `CityStore.java:181-194`, `:208` · last visited first · order of the atlas · **SETTING** how cities are sorted
- `CityStore.java:280-294` · rebuilt with today's settings · **STAY** rescue
- `CityStore.java:181-185` · every city ever visited is kept and listed, with no most · **UNSURE** a missing rule, saves keep growing

## store/SafeFiles.java

- `SafeFiles.java:20`, `:34` · .tmp, .broken · file names · **STAY** format
- `SafeFiles.java:24` · written to the disk first · **STAY** safety

# mod/pack

## pack/Exposed.java (where wear starts)

- `Exposed.java:20` · one block up · a spot right under a damp one can be damp too, never two or more down · **SETTING** how far damp runs ("Runs" only sets how often)
- `Exposed.java:20`, `:28` · "Runs", "Puddles" · setting values, fixed rule · **SETTING** already
- `Exposed.java:19-24` · a road is wet only where nothing stands on it · **STAY** rain can't reach it
- `Exposed.java:27` · square puddles on a grid · wear on roads starts in squares · **SETTING** amount is, shape isn't
- `Exposed.java:29` · always beside anything standing · road edges always count as wet · **SETTING**
- `Exposed.java:38` · the lowest row · the foot of every wall wears first · **SETTING**
- `Exposed.java:39` · right under a window · wears first · **SETTING**
- `Exposed.java:40` · right under a ledge · wears first · **SETTING**
- `Exposed.java:41` · edges of roofs · wear first · **SETTING** these four places hold all other wear back (see WEAR.LEAD); none can be turned off or given to a pack
- `Exposed.java:33-35` · only walls with open air beside them · **STAY** the rest can't be seen
- `Exposed.java:45` · 31, 1,000,003, 8 · random seeds · **STAY** seeds

## pack/Builder.java (pack blocks to one file's building)

- `Builder.java:45-64` · the game's families, plus every slab, stair and wall · which forms belong together · **STAY** Minecraft's lists
- `Builder.java:84-88` · wear starts where Exposed says · **SETTING** see there
- `Builder.java:107-109` · one of each "at least one from age" label in sight of the street · **PACK** the pack already says which
- `Builder.java:114-147` · evenly one after another, the first at once · windows go dim in equal steps, so the share of dark windows is the wear; the very first at 1% · **SETTING** fixed rule (what you asked for)
- `Builder.java:132`, `:140`, `:144` · only the label "light" · only windows with that label follow this rule · **PACK** label name
- `Builder.java:133-137`, `:141` · only if it has no lights · a building without lights starts with one patch at 1%; one with lights is only sure of a dim window, and its first patch comes when its turn is · **SETTING** rule, makes early wear look different between buildings
- `Builder.java:153-161` · seen from the front, lowest, nearest the street, leftmost · where the one sure cobweb goes: always low at the front left · **SETTING**
- `Builder.java:156` · next to something full · **STAY** it has to hold on
- `Builder.java:170` · straight line to the front · what counts as in sight · **SETTING**
- `Builder.java:174-189` · what comes with age falls when its hold is gone; not in or under the ground · **SETTING** rule
- `Builder.java:195-210` · one of the drawing's lights behind every window that lost what was behind it · **PACK** the first light of the drawing is used for all
- `Builder.java:196` · first light, by height, then depth · **PACK**
- `Builder.java:212-233` · full blocks hide, windows don't · what counts as seen from outside · **STAY** how light and sight work
- `Builder.java:257` · any glowing block · what counts as a lamp, whatever its label · **PACK**
- `Builder.java:265-269` · touching and same label · lamps go out together · **PACK** rule
- `Builder.java:270` · 1 stays 1, else twice the patch · how big a lamp may be to go out as one; without its own patch size any size goes out as one · **SETTING** the "twice" is fixed
- `Builder.java:279-284` · the lower half decides · doors and tall plants change whole · **STAY** or half doors
- `Builder.java:293-302` · block[what=value] · how a pack names a block · **STAY** Minecraft's own way
- `Builder.java:296-299` · unknown words are skipped without a word · a typo in a pack does nothing · **UNSURE**
- `Builder.java:315` · air is air · **STAY** a hole
- `Builder.java:316`, `:329-331` · walls, fences and bars may replace each other · **SETTING** fixed list
- `Builder.java:317-318`, `:333-336` · _pane · panes only become panes, else stay · **STAY** Minecraft's names
- `Builder.java:320-326` · same form or unchanged · a stair stays as built if the new material has no stairs, so that spot never wears · **PACK** known rule; visible as clean stairs in a ruin
- `Builder.java:339-343` · name + form · finds forms the lists leave out · **STAY** Minecraft's names
- `Builder.java:347-350` · by what you bump into · **STAY** Minecraft

## pack/BuildingPack.java

- `BuildingPack.java:42` (used :147) · 3 · what floats over a building (name, icon) is over the middle of its top third · **SETTING**
- `BuildingPack.java:44` · 0.5 · a block up to half high is walked onto · **STAY** Minecraft steps up 0.6; this is a little under it
- `BuildingPack.java:49` · 0 to 100 · range of wear · **STAY** scale
- `BuildingPack.java:72` · left and right swapped · a building may be mirrored · **PACK** some designs (signs, clocks) may not want it; who decides is in CityBuildings
- `BuildingPack.java:78-88` · fills its plot, or comes closest · which buildings a file can get · **PACK** the most empty blocks is a pack setting; closest-wins is fixed
- `BuildingPack.java:85` · the whole plot · when a pack says nothing any gap is fine · **PACK** default
- `BuildingPack.java:104-108` · those that suit their place first · a less fitting one is only taken when none suits · **SETTING**
- `BuildingPack.java:97`, `:107-108`, `:172`, `:287`, `:302`, Billboards:86, Packs:98 · 1, 2, 3, 4 · seeds, so choices don't go together · **STAY** seeds
- `BuildingPack.java:112-125` · row nearest the street · **STAY** found, not fixed
- `BuildingPack.java:137`, `:188`, `:148` · middle of the plot · a narrower building stands in the middle · **PACK**
- `BuildingPack.java:149`, `:188` · right at the street · room left over is always behind it · **PACK** decided in BUILD-SYSTEM.md, fixed for every pack
- `BuildingPack.java:163` · its middle · if the top third is empty · **STAY** fallback
- `BuildingPack.java:172` · part of the era, by frequency · **PACK** already
- `BuildingPack.java:175-178` · plain color · a pack without palettes only gets the file's color · **PACK** default
- `BuildingPack.java:191` · what wears loose is taken away · **SETTING** rule
- `BuildingPack.java:224` · label "picture" · **PACK** label name
- `BuildingPack.java:257` · as high as it likes · when no height is given · **STAY** default
- `BuildingPack.java:272-287` · one of the widest that fits; of those nearest in height; frequency 0 never · which street drawing is used · **PACK** "widest wins" is fixed
- `BuildingPack.java:298` · no deeper than its room · things beside roads that don't fit are left out · **STAY** they would stand in the way
- `BuildingPack.java:317-322` · exactly the size · a picture's frame has to fit exactly · **STAY** or a gap around the picture
- `BuildingPack.java:336` · in the middle and at the front · where a street drawing lies · **PACK**
- `BuildingPack.java:334` · no file color · streets never have one · **STAY** decided (BUILD-SYSTEM.md)
- `BuildingPack.java:340` · holes in paving show plain ground, not a hole · **SETTING** rule
- `BuildingPack.java:342-345` · unbroken parts put back · a gate never wears so far that it would hang in the air · **SETTING** caps how ruined a gate gets
- `BuildingPack.java:353-366` · what comes with age and curbs stand alone; the rest joins · which things are left out together when a door needs the room · **SETTING**
- `BuildingPack.java:362` · row 0 and low · what counts as a curb · **PACK**
- `BuildingPack.java:371-380` · plants over a hole go away, other things fill the hole · **SETTING**
- `BuildingPack.java:374` · half slabs one below the street · the only thing that counts as a hole there · **PACK**
- `BuildingPack.java:383-386` · low · **STAY** see :44
- `BuildingPack.java:395-398` · own depth · **STAY** counted
- `BuildingPack.java:415-438` · only what isn't plants counts; the upper half decides how far it sticks out; the main gate by its middle column · where the gem and street names hang · **PACK**
- `BuildingPack.java:417` · the first palette, unworn · used to measure an entrance · **STAY** only tells plants apart
- `BuildingPack.java:428` · half the height · what counts as the upper part of a gate · **PACK**
- `BuildingPack.java:457-476` · what was drawn hanging may hang, unless it came with age or lost its last neighbor · **SETTING** rule

## pack/Building.java

- `Building.java:59`, `:61`, `:103-108` · label, picture, use, building, floors, frequency, most floors, marker · names inside a saved building · **STAY** format
- `Building.java:64-71` · across, back, up · the only ways a part repeats · **STAY** format
- `Building.java:75-97` · 11 uses · what a drawing can be for; a pack can't add one · **STAY** each needs code
- `Building.java:99` · first letter big · name in the editor · **STAY** editor only
- `Building.java:127-142` · joins, stair corners, leaf distance are dropped · **STAY** Minecraft works them out
- `Building.java:145`, `:150` · empty label · a block without a label never changes · **PACK** known rule
- `Building.java:171` · air and invisible light don't count · for the middle of a building · **STAY** can't be seen
- `Building.java:188-193` · the door nearest the street, then the lowest · which door is the front door · **PACK**
- `Building.java:209` · 1 · frequency when none is given · **PACK** default
- `Building.java:197`, `:201` · none · no floors or repeats when none are given · **PACK** default
- `Building.java:213-215` · after the last part that repeats · where a street's entrance begins · **PACK**
- `Building.java:218-239` · only rows that may repeat are left out · how low a gate gets · **PACK**
- `Building.java:245` · the road keeps its rows · lamps stay when a gate gets lower · **STAY** or lamps are cut
- `Building.java:262` · building · use when none is given · **PACK** default
- `Building.java:273` · none · no "most floors" when none is given · **PACK** default
- `Building.java:253-258`, `:314-355` · whatever is past the edges is cut off · **STAY** editor and format
- `Building.java:366-389` · "pos", "state", "entities", "blockPos", "nbt", "data", "codecity", "size" · **STAY** Minecraft's format
- `Building.java:386` · "Not a building" · **STAY** in the log only
- `Building.java:443` · .5 · middle of a block · **STAY** Minecraft's own

## pack/Billboards.java (pictures on walls)

- `Billboards.java:55` · its shape · height follows the picture · **STAY** or pictures would be stretched
- `Billboards.java:63` · one · a building gets at most one picture · **SETTING**
- `Billboards.java:64-69` · plants and lanterns whose hold the frame took are removed · **STAY** or they float
- `Billboards.java:76-92` · its own frame first, then the others · which frame · **PACK** by frequency; the order is fixed
- `Billboards.java:97` · "Bottom" × 4 · setting value, in whole blocks · **SETTING** already; uses the fixed 4 blocks a floor
- `Billboards.java:98` · margin on both sides · widest a picture gets · **SETTING** already
- `Billboards.java:109-112` · at least 1 block wide and high · else no picture · **STAY** smallest there is
- `Billboards.java:128-130` · half the plot · a wall farther back than half the plot can't hold a picture · **SETTING**
- `Billboards.java:134` · doors in the front half only · back doors don't keep room · **SETTING**
- `Billboards.java:135-136` · 1 · one block around a door stays free · **SETTING**
- `Billboards.java:143`, `:177` · front only · never on another side · **SETTING** decided, but fixed
- `Billboards.java:147-151` · leaves and what you walk through don't count · plants may be cut away for a frame · **SETTING**
- `Billboards.java:154-162` · out as far as the plot has room, the rest goes in; all in front is taken away · **SETTING** pillars and sills in front of a picture vanish

## pack/Held.java (what would fall)

- `Held.java:30` · 7 to 9 of 16 · where a chain meets what it hangs from · **STAY** Minecraft's own shape
- `Held.java:38-53` · everything that touches, back to the ground · what counts as held · **SETTING** rule: one thin touch carries a whole tower
- `Held.java:60-65` · loose parts vanish, they don't fall · **SETTING** rule: ruins have no fallen pieces from this
- `Held.java:74-92` · the smallest bit is put back · holds back wear on gates · **SETTING**
- `Held.java:76-78` · one whole slice of every leg · a leg never wears through · **SETTING**
- `Held.java:107`, `:145` · row 0 · the ground · **STAY** start
- `Held.java:138` · air · **STAY** empty
- `Held.java:150-160` · a hanging lantern without a hold goes with its chain · **STAY** Minecraft would drop it
- `Held.java:170-175` · only what fills the middle carries a lantern · **STAY** Minecraft's own
- `Held.java:178-182` · nothing on six sides · alone · **STAY** counted
- `Held.java:186` · invisible light carries nothing · **STAY** can't be seen
- `Held.java:195-206` · fences, walls and panes join to the sides, lanterns up and down · **STAY** Minecraft's shapes

## pack/Packs.java

- `Packs.java:31-33`, `:63` · codecity/pack, .json, .nbt, structure · **STAY** format
- `Packs.java:43-45` · no era, not used · a pack without an era never shows · **PACK** known rule, silent
- `Packs.java:46-47` · a pack that can't be read is left out, only the log says so · **UNSURE** the player sees other styles without knowing why
- `Packs.java:55` · equally many weeks for each era · eras are spaced evenly up to "Weeks to the last era" · **SETTING** no pack can say its own start
- `Packs.java:86-88` · the first pack's words · cards use the first of several packs that share an era, by name · **PACK**
- `Packs.java:98` · 1 each · packs of the same era share files equally · **PACK** no frequency for a pack
- `Packs.java:89` · nothing · no packs, no eras · **STAY** fallback

## pack/Turned.java

- `Turned.java:15`, `:27-42`, `:51-60` · south is the front, quarter turns only · **STAY** how packs are drawn, and Minecraft's blocks
- `Turned.java:47` · 0.5 · middle of a block · **STAY** Minecraft's own

## pack/AirNames.java

- `AirNames.java:29` · { · a particle with details · **STAY** format
- `AirNames.java:64`, `:66` · comma, # · lists and the game's own groups · **STAY** format
- `AirNames.java:35-83` · error texts · **STAY** only for who writes packs

## pack/Hung.java

- `Hung.java:22-25` · names · **STAY** format
- `Hung.java:37` · counted from the left · **STAY** not seen

# mod/mixin

## mixin/AllayRendererMixin.java

- `AllayRendererMixin.java:23` · the pale picture · every colored allay is drawn from one gray picture · **STAY** a color over Minecraft's blue would mix

## mixin/BatMixin.java

- `BatMixin.java:25` · where CodeCityMod says · a city's bats stay around their building · **STAY** amounts are in BATS

## mixin/ClientLevelMixin.java

- `ClientLevelMixin.java:24` · fog and light from CityAir · **STAY** hook
- `ClientLevelMixin.java:31` · GrassColor · grass color of a city · **STAY** setting
- `ClientLevelMixin.java:32-33` · one color · all plain leaves (oak, jungle, mangrove …) get the same "Leaf color", whatever the season · **SETTING** exists, but one for all: July, August and the trees' looks differ only by shape. Water and dry leaves keep Minecraft's color
- `ClientLevelMixin.java:30` · only over a city's sky · **STAY** nothing may change in other worlds

## mixin/FirstPersonHandsMixin.java

- `FirstPersonHandsMixin.java:24-28` · drawn at once · **STAY** hides a blank page

## mixin/FogRendererMixin.java

- `FogRendererMixin.java:21` · CityAir.seenFromAbove · fog is weaker from high up · **STAY** hook; its numbers are in CityAir, not in my folders

## mixin/HudMixin.java

- `HudMixin.java:19` · the name of what you hold stays away while a city's title shows · **SETTING** rule
- `HudMixin.java:31` · no locator bar in the lobby · other players don't show on it there · **SETTING**

## mixin/InventoryChangeTriggerMixin.java

- `InventoryChangeTriggerMixin.java:26` · the map and gifts never earn an advancement · **STAY** nothing of a city may count outside it

## mixin/LevelMixin.java

- `LevelMixin.java:16-18` · the clock follows CodeCity's sky · **STAY** shader packs need it

## mixin/LevelRendererMixin.java

- `LevelRendererMixin.java:21-23` · the outline is behind what you hold · **STAY** or it covers your hand; HOVER turns the outline off

## mixin/LivingEntityRendererMixin.java

- `LivingEntityRendererMixin.java:16` · the person's color · **STAY** hook

## mixin/MapRenderStateMixin.java

- `MapRenderStateMixin.java:11-20` · no fixed rule · **STAY** remembers which map it is

## mixin/MapRendererMixin.java

- `MapRendererMixin.java:29` · a city's map is always drawn by CodeCity, also in a frame on a wall · **STAY** sharper; no setting to get the game's own look

## mixin/MinecraftServerAccessor.java

- `MinecraftServerAccessor.java:17-28` · names of parts of the game · **STAY** technical

## mixin/OctreeMixin.java

- `OctreeMixin.java:23-24` · as tall as the world, in a power of two · **STAY** technical, or parts vanish

## mixin/PlayerSpawnFinderMixin.java

- `PlayerSpawnFinderMixin.java:29` · as if only watching · people start exactly where the lobby says · **STAY** or they start on the roof

## mixin/PortalsMixin.java

- `PortalsMixin.java:21` · never · a Nether or End portal in a city or the lobby does nothing · **STAY** decided: nothing of a city may reach outside it

## mixin/SectionOcclusionGraphMixin.java

- `SectionOcclusionGraphMixin.java:17` · 0 · height doesn't count for how far you see · **STAY** technical, or the city is gone from above

## mixin/ServerLevelMixin.java

- `ServerLevelMixin.java:25` · weather moves once for all of CodeCity's worlds · every city has the same weather at a time · **UNSURE**
- `ServerLevelMixin.java:38`, `:51` · Minecraft's wait divided by "Often" and "Storms" · **STAY** settings; the base wait is Minecraft's
- `ServerLevelMixin.java:61`, `:71` · 0 is never · **STAY** 0 means never
- `ServerLevelMixin.java:31-36`, `:44-49` · only the dry wait is changed · how long rain and storms last is always Minecraft's · **SETTING** length of rain
- `ServerLevelMixin.java:79` · no skeleton riders from lightning · **STAY** decided: nothing harms or scares
- `ServerLevelMixin.java:89` · lightning never burns or hurts, even with GUESTS "Hurt" on · **SETTING** or it follows that setting

## mixin/SingleQuadParticleMixin.java

- `SingleQuadParticleMixin.java:26` · only the game's drifting specks · other particles may still show right at your eyes · **SETTING** special case for one kind
- `SingleQuadParticleMixin.java:27-28` · "Clear air" · setting value, fixed rule: gone at once, without a fade · **SETTING** already

## mixin/SkyRendererMixin.java

- `SkyRendererMixin.java:50` · -90 degrees · sun and moon go from east to west · **STAY** Minecraft's own
- `SkyRendererMixin.java:48-56` · CodeCity's sky, then Minecraft's sun and moon · the sun's and moon's picture and size are always Minecraft's · **SETTING** size could be one
- `SkyRendererMixin.java:57` · none of the rest of Minecraft's sky, such as its stars · **STAY** CodeCity draws its own
- `SkyRendererMixin.java:41` · under shaders, the sky is drawn another way · **STAY** technical

## mixin/SnowMixin.java

- `SnowMixin.java:20` · snow never melts in a city or the lobby · **STAY** or winter trees lose it for good

## mixin/WorldBorderRendererMixin.java

- `WorldBorderRendererMixin.java:22` · 0 · the wall around an island can't be seen, you are just stopped · **SETTING** how visible; the distance is PLAINS.WALL

## mixin/WorldOpenFlowsMixin.java

- `WorldOpenFlowsMixin.java:25-47` · no warning about experiments for CodeCity's own worlds, kept for the game's experiments · **STAY** menus, decided

# Plain maths, named so nothing is only counted

None of these has a value someone would want to change. All **STAY**.

- Halves, to find a middle or an edge (÷ 2, 0.5): `BlockGrid.java:22-23`, `BuildingPack.java:160`, `CityMap.java:52`, `:56`, `CityRenderer.java:277-279`, `:380`, `Island.java:366`, `:385`, `LayoutEngine.java:186`, `:216`, `:227`, `:238-239`, `:296`, `MapView.java:47`, `:59`, `:92`, `:96`, `:101`, `:106`, `:157-166`, `Room.java:51-52`, `:59-60`, `StemSolver.java:71`, `:108-111`, `WallSpace.java:70`, `Waters.java:225-226`
- Full circles (2 × pi): `Island.java:439`, `:441`, `Waters.java:213`
- Blocks to chunks (÷ 16, written >> 4) and two numbers in one (>> 32): `CityRenderer.java:130`, `:202-203`, `:225-226`, `:231`, `:253`, `:355`, `Relief.java:46-48`, `Trees.java:46-47`, `:67`, `:90`, `:107`, `:122`, `Waters.java:399`
- Places in lists, three directions, four corners: `Building.java:203`, `:463`, `RepoAddress.java:30`, `:36`, `RepoSearch.java:72`, `Skin.java:50-51`, `:59`, `:73-80`, `:87-93`, `:99-100`, `Trees.java:159-161`
- Two more blocks so the last measure is inside: `Relief.java:34`
- Repeats of rules listed above: `Island.java:384` (the same a third and a tenth as `:224-225`), `RepoSearch.java:105` and `CodeCityClient.java:111` (200 means yes)
- Lists that double when full: `StemSolver.java:153-154`
- Distance formula: `Room.java:120`

# Counts

279 SETTING (of which 10 already have their amount in a setting and only the rule is fixed), 33 PACK, 312 STAY, 18 UNSURE. One line can name several numbers. The plain maths above isn't counted.

# Files fully read (85)

- core/src/main/java/io/codecity/core/client/CodeCityClient.java
- core/src/main/java/io/codecity/core/client/LoadException.java
- core/src/main/java/io/codecity/core/client/ReplyStream.java
- core/src/main/java/io/codecity/core/client/RepoAddress.java
- core/src/main/java/io/codecity/core/client/RepoSearch.java
- core/src/main/java/io/codecity/core/client/ScanProgress.java
- core/src/main/java/io/codecity/core/client/ScanSource.java
- core/src/main/java/io/codecity/core/client/SseReader.java
- core/src/main/java/io/codecity/core/layout/Axis.java
- core/src/main/java/io/codecity/core/layout/BuildingSize.java
- core/src/main/java/io/codecity/core/layout/CityLayout.java
- core/src/main/java/io/codecity/core/layout/Dimensions.java
- core/src/main/java/io/codecity/core/layout/Facing.java
- core/src/main/java/io/codecity/core/layout/LayoutEngine.java
- core/src/main/java/io/codecity/core/layout/Occupancy.java
- core/src/main/java/io/codecity/core/layout/PlacedBuilding.java
- core/src/main/java/io/codecity/core/layout/PlacedStreet.java
- core/src/main/java/io/codecity/core/layout/Rect.java
- core/src/main/java/io/codecity/core/layout/StartArea.java
- core/src/main/java/io/codecity/core/layout/StemSolver.java
- core/src/main/java/io/codecity/core/render/Ahead.java
- core/src/main/java/io/codecity/core/render/Benches.java
- core/src/main/java/io/codecity/core/render/BlockGrid.java
- core/src/main/java/io/codecity/core/render/BlockRect.java
- core/src/main/java/io/codecity/core/render/BlockSink.java
- core/src/main/java/io/codecity/core/render/CityMap.java
- core/src/main/java/io/codecity/core/render/CityRenderer.java
- core/src/main/java/io/codecity/core/render/Cover.java
- core/src/main/java/io/codecity/core/render/Grounds.java
- core/src/main/java/io/codecity/core/render/Heading.java
- core/src/main/java/io/codecity/core/render/Island.java
- core/src/main/java/io/codecity/core/render/MapView.java
- core/src/main/java/io/codecity/core/render/Plains.java
- core/src/main/java/io/codecity/core/render/Relief.java
- core/src/main/java/io/codecity/core/render/Room.java
- core/src/main/java/io/codecity/core/render/Shortened.java
- core/src/main/java/io/codecity/core/render/Skin.java
- core/src/main/java/io/codecity/core/render/Trees.java
- core/src/main/java/io/codecity/core/render/WallSpace.java
- core/src/main/java/io/codecity/core/render/Waters.java
- core/src/main/java/io/codecity/core/scan/Author.java
- core/src/main/java/io/codecity/core/scan/Commit.java
- core/src/main/java/io/codecity/core/scan/DirNode.java
- core/src/main/java/io/codecity/core/scan/FileNode.java
- core/src/main/java/io/codecity/core/scan/Manifest.java
- core/src/main/java/io/codecity/core/scan/ManifestFormatException.java
- core/src/main/java/io/codecity/core/scan/ManifestParser.java
- core/src/main/java/io/codecity/core/scan/MediaKind.java
- core/src/main/java/io/codecity/core/scan/RangeStat.java
- core/src/main/java/io/codecity/core/scan/TreeNode.java
- core/src/main/java/io/codecity/core/store/CityStore.java
- core/src/main/java/io/codecity/core/store/SafeFiles.java
- mod/src/main/java/io/codecity/mod/mixin/AllayRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/BatMixin.java
- mod/src/main/java/io/codecity/mod/mixin/ClientLevelMixin.java
- mod/src/main/java/io/codecity/mod/mixin/FirstPersonHandsMixin.java
- mod/src/main/java/io/codecity/mod/mixin/FogRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/HudMixin.java
- mod/src/main/java/io/codecity/mod/mixin/InventoryChangeTriggerMixin.java
- mod/src/main/java/io/codecity/mod/mixin/LevelMixin.java
- mod/src/main/java/io/codecity/mod/mixin/LevelRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/LivingEntityRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/MapRenderStateMixin.java
- mod/src/main/java/io/codecity/mod/mixin/MapRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/MinecraftServerAccessor.java
- mod/src/main/java/io/codecity/mod/mixin/OctreeMixin.java
- mod/src/main/java/io/codecity/mod/mixin/PlayerSpawnFinderMixin.java
- mod/src/main/java/io/codecity/mod/mixin/PortalsMixin.java
- mod/src/main/java/io/codecity/mod/mixin/SectionOcclusionGraphMixin.java
- mod/src/main/java/io/codecity/mod/mixin/ServerLevelMixin.java
- mod/src/main/java/io/codecity/mod/mixin/SingleQuadParticleMixin.java
- mod/src/main/java/io/codecity/mod/mixin/SkyRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/SnowMixin.java
- mod/src/main/java/io/codecity/mod/mixin/WorldBorderRendererMixin.java
- mod/src/main/java/io/codecity/mod/mixin/WorldOpenFlowsMixin.java
- mod/src/main/java/io/codecity/mod/pack/AirNames.java
- mod/src/main/java/io/codecity/mod/pack/Billboards.java
- mod/src/main/java/io/codecity/mod/pack/Builder.java
- mod/src/main/java/io/codecity/mod/pack/Building.java
- mod/src/main/java/io/codecity/mod/pack/BuildingPack.java
- mod/src/main/java/io/codecity/mod/pack/Exposed.java
- mod/src/main/java/io/codecity/mod/pack/Held.java
- mod/src/main/java/io/codecity/mod/pack/Hung.java
- mod/src/main/java/io/codecity/mod/pack/Packs.java
- mod/src/main/java/io/codecity/mod/pack/Turned.java

Imports, package lines, blank lines and lines with only a closing brace were hidden while reading. Every other line of every file was read.

# Not fully read

None of my files. Outside my part I only looked up pieces (SettingsLoader, Palette, MapMarks, CityMaps, CityDrawing, the web app's layout), so nothing here is a verdict on those.
