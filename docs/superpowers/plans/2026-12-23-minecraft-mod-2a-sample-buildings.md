# CodeCity for Minecraft, Plan 2a: Sample Buildings

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Type `/codecity sample` and walk a street of buildings in all four styles, so Thalida can say what to change before any real city uses them.

**Architecture:** `minecraft/core` gains a kit of parts: wall sections and materials in data files, and one builder that stacks them into a finished building. `minecraft/mod` gains a sample world that shows them. Real cities keep their plain boxes until Thalida approves.

**Tech Stack:** As in Plan 1.

**Spec:** `docs/superpowers/specs/2026-12-23-minecraft-mod-design.md`, sections 4.4, 4.5, 4.16 and 4.17

## The sample street, in four rounds

Each round ends with a pack for Thalida's Modrinth app and a yes or no. "No" means change it and show it again. The next round's plan is written after the yes.

| Round  | What Thalida looks at                                                                                  |
| ------ | ------------------------------------------------------------------------------------------------------ |
| **2a** | Outsides of ordinary buildings: four styles, three sizes, new and run-down, and neighbours (this plan) |
| **2b** | The street: lamps, paving, benches, signs, vacant lots, picture and binary buildings                   |
| **2c** | Trees from sapling to ancient, and fireflies                                                           |
| **2d** | Insides: rooms, stairs, lifts, and how they look run-down                                              |

The gem, island, repo name, portals, guidebook, map and menus get their own samples in Plans 3 to 5.

## Global Constraints

- Everything in Plan 1's Global Constraints still applies.
- **Real cities don't change.** `CityRenderer` output for a city stays identical; its tests must pass unedited.
- Style never changes position, footprint, total height, floor count, colour family, door side, or the window and grime fractions.
- Roofs and spires fit inside the building's height. Setbacks only cut inward. Trim sticks out at most 1 block.
- One floor is 4 blocks. Windows: one per 3 blocks of wall, 1 to 8 a side, 1 to 2 wide and 2 tall. Doors: a fifth of the width, 1 to 6 wide, 3 tall, street side only. No windows on the ground floor of the door side.
- The file type's colour covers most of every wall. Each building uses 2 or 3 trim blocks from its style, picked by its path.
- The roof edge has one line of the vivid colour.
- Copper is always waxed and leaves are always persistent. No lava, magma, wither roses, or fire a player can reach.
- The same path, size and ages always give the same building.

## Review Focus

1. **The narrowest buildings (4 to 6 blocks) and one- or two-floor ones.** They should look finished, with a usable door, not like a squashed tower. (Task 3)
2. **Buildings 2 blocks apart.** Trim on both must leave them separate, never merged or overlapping. (Task 3)
3. **A building split across chunks.** It must have no seams, whichever chunk loads first. (Task 3)
4. **Panes, bars and stairs.** They must join their neighbours as if a player had placed them. (Task 5)
5. **Leaving the game inside the sample street, then updating the mod.** The player goes home and the next visit shows the new street, never a mix. (Task 5)

---

### Task 1: What a building should look like

**Files:**

- Create: `minecraft/core/src/main/java/io/codecity/core/style/{Style,Condition,BuildingLook,Facade}.java`
- Test: `minecraft/core/src/test/java/io/codecity/core/style/FacadeTest.java`

**Interfaces:**

- Produces:
  - `enum Style { VICTORIAN, ART_DECO, MID_CENTURY, CONTEMPORARY }`
  - `enum Condition { PRISTINE, LIVED_IN, WORN, ABANDONED }`, with `static Condition of(double recency)` using 0.6, 0.4 and 0.25
  - `record BuildingLook(Style style, Condition condition, double createdAge, double modifiedAge, int hueFamily)`; ages run 0 (newest) to 1 (oldest)
  - `Facade(CityBuilding b, BuildingLook look)` with `int columns(Facing side)`, `Pane pane(Facing side, int column, int floor)`, `double grime(Facing side, int along)` (0 for a clean band)
  - `enum Pane { NONE, MISSING, UNLIT, LIT, LIT_AMBER }`; `NONE` is a cell CodeCity never gives a window

- [ ] **Step 1: Write the failing tests**

```java
void conditionSteps()            // of(0.6)=PRISTINE, of(0.59)=LIVED_IN, of(0.39)=WORN, of(0.24)=ABANDONED
void columnsFollowWidth()        // width 4 → 1, 8 → 2, 16 → 5, 24 → 8, 32 → 8
void noWindowsBesideTheDoor()    // every column on floor 0 of the door side is NONE; other sides aren't
void missingFollowsLastEdit()    // over 2,000 paths: modifiedAge 0 → 25% ± 2, 1 → 75% ± 2
void litFollowsLastEdit()        // lit share of panes: age 0 → all, 0.5 → 25% ± 2, 1 → none
void oldFilesGlowAmber()         // createdAge below 0.5 gives LIT, 0.5 and up gives LIT_AMBER
void grimeFollowsCreation()      // grimy bands: createdAge 0 → none, 1 → 55% ± 3
void samePathSameFacade()        // two Facades of one path agree on every cell; another path differs
```

- [ ] **Step 2: Run `just test-mc`** (expect FAIL: no `Facade`)
- [ ] **Step 3: Implement.** The rules are `building.frag.glsl`'s, read from `settings-defaults.json`: missing when `hash < GAP_BASE_THRESHOLD + modifiedAge × GAP_AGE_BONUS`; lit when a second hash `≥ 1 − (1 − modifiedAge)^LIT_FRESHNESS_EXPONENT`; grimy when a third hash `≥ 1 − coverage`. Hashes come from the path, side, column and floor through a 64-bit mixer, not `String.hashCode` alone.
- [ ] **Step 4: Run `just test-mc`** (expect PASS) **and commit** as `Work out each building's windows, lights and grime`

---

### Task 2: The kit of parts

**Files:**

- Create: `minecraft/core/src/main/java/io/codecity/core/style/{Kit,Section,Materials}.java`
- Create: `minecraft/core/src/main/resources/codecity/kit/{victorian,art-deco,mid-century,contemporary}.json`
- Test: `minecraft/core/src/test/java/io/codecity/core/style/KitTest.java`

**Interfaces:**

- Consumes: `Style`, `Condition`, `Pane`
- Produces:
  - `Kit.of(Style)`, cached
  - `Section kit.section(SectionKind kind, long seed)`; `enum SectionKind { WINDOW, PIER, CORNER, DOOR, GROUND, TOP, NARROW }`
  - `String section.role(int along, int up, int out)`: `up` 0 to 3, `out` −1 (inside), 0 (wall) or 1 (sticks out); null for nothing
  - `Materials kit.materials(long seed)`, picking 2 or 3 trims; `String materials.block(String role, Condition condition, long seed)`

A section is drawn as text, so a new part needs no code:

```json
{
  "kind": "WINDOW",
  "width": 3,
  "out": { "0": ["www", "wgw", "wgw", "ttt"], "1": ["   ", "   ", " s ", "   "] },
  "keys": { "w": "wall", "g": "pane", "t": "trim", "s": "sill" }
}
```

Rows run top to bottom. `wall`, `vivid` and `pane` come from the building; every other role comes from the style's materials.

- [ ] **Step 1: Write the failing tests**

```java
void everyStyleHasEveryKind()        // at least 3 WINDOW, 2 GROUND, 2 TOP and 2 DOOR variants per style
void sectionsAreFourTall()           // and every row is as wide as the section says
void sectionsMeetFlush()             // the first and last column at out 0 are never empty, except DOOR
void everyRoleHasABlock()            // for all four conditions
void onlyStandardBlocks()            // every name appears in section 4.17's tables or a colour family
void copperIsWaxed()                 // no block with "copper" in its name lacks "waxed"
void agesByCondition()               // Victorian trim: stone_bricks pristine, cracked or mossy when abandoned
void fewTrimsPerBuilding()           // 2 or 3 distinct trims for each of 500 seeds
```

- [ ] **Step 2: Run `just test-mc`** (expect FAIL)
- [ ] **Step 3: Write the four kits and their loader.** Materials are section 4.17's "Outside, by style" and "Condition" tables, word for word. Signature details are section 4.5's table.
- [ ] **Step 4: Run `just test-mc`** (expect PASS) **and commit** as `Add a kit of parts for four building styles`

---

### Task 3: Stacking parts into a building

**Files:**

- Create: `minecraft/core/src/main/java/io/codecity/core/style/{BuildingModel,BuildingAssembler,Roofs}.java`
- Test: `minecraft/core/src/test/java/io/codecity/core/style/BuildingAssemblerTest.java`

**Interfaces:**

- Consumes: `Facade`, `Kit`
- Produces:
  - `static BuildingModel BuildingAssembler.build(CityBuilding b, BuildingLook look)`
  - `BuildingModel`: `String get(int x, int y, int z)` in city coordinates (null for air), `BlockRect area()` (the base grown by 1), `void render(BlockRect chunk, BlockSink out)`

Order: base, ground floor, repeated middle floors with a ledge or variant change every 5 to 8 floors, top floor, roof, then wear on top. Each floor has a plain floor inside, and a light behind every lit pane; rooms come in round 2d.

Roofs, by path: Victorian gable, hip or mansard, plus a clock tower when over 20 floors; art deco stepped crown with a spire, setbacks over 12 floors; mid-century flat with a water tank or plant room; contemporary flat with a garden, terrace or solar panels.

- [ ] **Step 1: Write the failing tests.** `everyShape` means every style × width {4, 5, 7, 8, 16, 24, 32} × floors {1, 2, 3, 10, 30, 64} × condition.

```java
void staysInItsBounds()              // everyShape: nothing outside area(), above b.height(), or 1 out at a corner
void neighboursStayApart()           // two buildings 2 apart share no block position
void nothingFloats()                 // everyShape: every block connects to the ground through touching blocks
void noGapsInWalls()                 // everyShape: no air path from outside to inside except the door
void doorIsUsable()                  // everyShape: 3 tall, clear 2 blocks out and in, no cobweb or vine in it
void windowsMatchTheFacade()         // glass in exactly the LIT, LIT_AMBER and UNLIT cells
void litPanesHaveLight()             // a light block within 2 behind each lit pane, none behind unlit ones
void colourCoversTheWall()           // everyShape: over half of each wall, not counting glass, is b.wall()
void vividLineAtTheRoof()            // b.trim() runs unbroken round the roof edge
void chunksJoinUp()                  // rendering chunk by chunk, in any order, equals the whole model
void alwaysTheSame()                 // two builds are equal
void neighboursDiffer()              // 20 paths, same style and size: at least 15 different models
void wearShows()                     // abandoned has cobwebs, moss or cracks; pristine has none
void nothingHarmful()                // no lava, magma, wither rose; fire only where a player can't reach
```

- [ ] **Step 2: Run `just test-mc`** (expect FAIL)
- [ ] **Step 3: Implement.** One- and two-floor buildings use the `NARROW`, `GROUND` and `TOP` sections alone; widths 4 to 6 use `NARROW` on every floor.
- [ ] **Step 4: Run `just test-mc`** (expect PASS) **and commit** as `Stack parts into finished buildings`

---

### Task 4: The sample street

**Files:**

- Create: `minecraft/core/src/main/java/io/codecity/core/style/SampleStreet.java`
- Test: `minecraft/core/src/test/java/io/codecity/core/style/SampleStreetTest.java`

**Interfaces:**

- Consumes: `BuildingAssembler.build`, `City`, `CityBuilding`, `CityStreet`
- Produces:
  - `record Sample(int number, String label, CityBuilding building, BuildingLook look)`
  - `SampleStreet.city()`, `SampleStreet.samples()`
  - `Optional<Sample> SampleStreet.near(double x, double z)`, the closest building within 12 blocks

One straight street 16 blocks wide, one stretch per style from oldest to newest. In each stretch the left side is pristine and the right side abandoned, each small (8 wide, 3 floors), medium (16 wide, 10 floors) and tall (24 wide, 30 floors). Then come three medium lived-in neighbours, and one 5-wide, 2-floor worn building. That makes 10 per style and 40 in all, numbered 1 to 40 from the plaza. Colours rotate through blue, yellow, red, green and purple families.

- [ ] **Step 1: Write the failing tests**

```java
void fortyBuildings()        // numbers 1..40 in walking order, 10 per style
void labelsReadPlainly()     // "7: Victorian, medium, lived-in"
void nothingOverlaps()       // every pair of bases is at least 2 apart and clear of the street
void nearFindsTheRightOne()  // in front of each door gives that building; mid-plaza gives nothing
```

- [ ] **Step 2: Run `just test-mc`** (expect FAIL), implement, run it again (expect PASS)
- [ ] **Step 3: Commit** as `Lay out a sample street`

---

### Task 5: Walking it in the game

**Files:**

- Create: `minecraft/mod/src/main/java/io/codecity/mod/SampleWorld.java`
- Modify: `CityChunkGenerator.java` (block states, joining blocks), `CityWorlds.java` (share world making, `isCity` covers the sample), `CodeCityCommands.java`, `CityTravel.java`, `CodeCityMod.java`
- Test: `minecraft/mod/src/gametest/java/io/codecity/mod/SampleGameTest.java`

**Interfaces:**

- Consumes: `SampleStreet`, `CityTravel.move`
- Produces: `/codecity sample` (operators, like `visit`); world `codecity:sample`

`BlockSink` names may now carry a state, such as `minecraft:oak_stairs[facing=north]`, read with Minecraft's `BlockStateParser`. Panes, bars, fences and walls are marked for post-processing so Minecraft joins them up. While a player is in the sample world, the label of the building in front of them shows above the hotbar.

The mod deletes only its own `codecity:sample` world folder when the server starts, before any world opens, so each new version of the mod shows a fresh street. A player who left the game there goes home through Plan 1's `CityTravel.joined`.

- [ ] **Step 1: Write the failing game tests**

```java
void sampleOpens()               // the player stands on the sample plaza, facing down the street
void sampleMatchesTheKit()       // blocks in the world equal the models', for buildings 1, 13 and 40
void panesJoinUp()               // a glass pane beside a wall reports itself connected to it
void everyKitBlockExists()       // every name and state in the four kits parses
void labelShows()                // in front of building 7 the player is told "7: Victorian, medium, lived-in"
void homeFromTheSample()         // /codecity home returns to the exact spot
void freshAfterARestart()        // a block changed in the sample is gone after the start-up clean; a city's isn't
void realCitiesUnchanged()       // a visited city still has its plain walls
```

- [ ] **Step 2: Run `just test-mc`** (expect FAIL), implement, run it again (expect PASS)
- [ ] **Step 3: Commit** as `Walk the sample street with /codecity sample`

---

### Task 6: Thalida looks at it

**Files:**

- Modify: `minecraft/README.md` (the kit's file format, and `/codecity sample`)

- [ ] **Step 1: Run `just test-mc`, `just mc-export-check`, `just lint-app` and `just test-app`** (expect PASS), then commit as `Explain the kit of parts`
- [ ] **Step 2: Run `just mc-pack`**, and once Thalida has quit the game and said yes, replace the mod file in the CodeCity instance
- [ ] **Step 3: Ask for screenshots and changes by building number.** Change the kit files, repeat Step 2, and stop when Thalida approves
- [ ] **Step 4: Write down what was approved** at the end of this plan, then write Plan 2b

## For the plan that dresses real cities

A repo written over three days in a row would get three building styles, though there is no quiet spell between those days. Settle with Thalida how long a quiet spell must be before it starts a new era. The sample street doesn't depend on it.
