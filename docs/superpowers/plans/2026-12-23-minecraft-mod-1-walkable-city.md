# CodeCity for Minecraft, Plan 1: A Walkable Plain City

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Type `/codecity visit thalida/codecity` in Minecraft and walk around that repo's city, with every street and building exactly where codecity.io puts it.

**Architecture:** `minecraft/core` is plain Java with no Minecraft in it: it fetches the scan, runs a Java port of CodeCity's layout, and answers "which block belongs here?". `minecraft/mod` is a thin Fabric layer that supplies the dimension, the commands and the player's trip home. A script exports CodeCity's settings and layout results from the TypeScript source, and the Java port must reproduce them.

**Tech Stack:** Java 25, Gradle 9.9.4, Fabric Loom 1.20.2, Minecraft 26.4.1, Fabric Loader 0.20.1, Fabric API 0.170.1+26.4.1, Gson 2.15.0, ICU4J 78.3 (both already ship with Minecraft), JUnit.

**Spec:** `docs/superpowers/specs/2026-12-23-minecraft-mod-design.md`

## The whole build

The spec's eight stages (section 13) are split into six plans. Each ends with something that runs, and each is written once the one before it works, because it depends on the names and lessons from that one.

| Plan                 | Spec stages | What you can do at the end                                                                   |
| -------------------- | ----------- | -------------------------------------------------------------------------------------------- |
| **1. Walkable city** | 1–2         | Visit any repo by command and walk its plain city (this plan)                                |
| **2. Sample street** | 3           | Walk a street in all four styles, in four rounds, and change it until Thalida likes it       |
| **3. Portals**       | 4           | Build portals, use the form, go home, hop between repos and use the guidebook                |
| **4. Full look**     | 5           | See whole cities in full style, with trees, island, gem, signs, pictures and the map         |
| **5. Living city**   | 6           | Update a city with friends inside, and change every setting in menus                         |
| **6. Finish**        | 7–8         | Interiors, lifts, wear and furniture; the Joining, Removing and Speed checks; a release file |

**Left plain on purpose in this plan:** buildings are hollow boxes without windows, streets have square ends, the ground is a flat rectangle, and there are no trees, gem, signs or protection from building. Plans 2 to 5 cover these.

## Global Constraints

- All work is on branch `feat/minecraft-mod`, never `main`. Do not push.
- Thalida approves everything a player sees or uses, from a sample in Modrinth, before it is built into the full mod (spec section 13). Every later plan starts with its samples.
- Mod id `codecity`; Java package `io.codecity`; everything registered is under `codecity:`.
- **Add nothing to a registry that is synced to clients** (blocks, items, entity types, sounds, command argument types, game rules). Players without the mod must be able to join.
- `minecraft/core` never imports `net.minecraft` or `net.fabricmc`.
- 1 block = 4 CodeCity units. One floor = 4 blocks. Round shapes by their **edges**, never their size.
- The Java layout matches TypeScript to 0.0001 units, with and without the start area.
- The mod always lays out with a start area 192 units wide and 224 deep (48 × 56 blocks).
- Dimension: 1,024 blocks tall, `min_y` −128, ground surface at y = 0. Every city is its own world, `codecity:city/<number>`, centred on the layout's origin.
- No limit on files. Two cities load at once; one per player.
- Only the repo URL and branch are ever sent, and only to the configured CodeCity server, by default `https://codecity.io`. The `User-Agent` is `codecity-minecraft`.
- Comments say **why** only: 2 lines at most, 4 for a file header. Longer guidance goes in `minecraft/README.md`.
- Commit messages end with `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`.

## Review Focus

1. **Names with accents, capitals, digits and symbols** sort exactly as in the web app; a different order moves whole streets. Pinned in Task 6.
2. **The connection drops mid-scan, or the server sends something that isn't a city.** The player gets a plain reason, nothing is saved, and trying again works. Pinned in Task 7.
3. **Missing facts:** `size`, `lines` or dates that are null or absent never crash the city or count as an empty file. Pinned in Tasks 2, 3 and 4.
4. **Cities reach into negative coordinates.** Chunks on both sides of zero join without gaps or doubled walls. Pinned in Task 9.
5. **The game stops while a city is being saved.** The world still opens, and the city is either complete or absent. Pinned in Task 10.

## File Structure

```
app/scripts/minecraft-export.mjs         writes settings and expected layouts from the TypeScript source
minecraft/
  README.md                              how to build, run and test; why things are the way they are
  settings-coverage.json                 every CodeCity setting: same, adapted or left out (spec section 15)
  settings.gradle  build.gradle  gradle.properties  gradlew  gradle/wrapper/
  core/src/main/java/io/codecity/core/
    scan/      Manifest and its parts, ManifestParser
    settings/  LayoutSettings, PaletteSettings, SettingsLoader
    layout/    Dimensions, Occupancy, StemSolver, LayoutEngine, and the result records
    client/    RepoAddress, SseReader, CodeCityClient
    city/      NaturalBreaks, BuildingColors, City, CityFactory, CityLoader
    render/    BlockGrid, BlockSink, CityRenderer
    store/     CityStore, TravelStore
  core/src/main/resources/codecity/      settings-defaults.json (generated), colour-families.json (tuned by hand)
  core/src/test/resources/parity/        expected layouts (generated)
  mod/src/main/java/io/codecity/mod/     CodeCityMod, CityWorlds, CityChunkGenerator, CodeCityCommands, CityTravel
  mod/src/main/resources/                fabric.mod.json, data/codecity/{dimension_type,worldgen/biome}/
  mod/src/gametest/                      in-game tests
.github/workflows/minecraft.yml          its own CI job
```

---

### Task 1: Export settings and expected layouts from CodeCity

**Files:**

- Create: `app/scripts/minecraft-export.mjs`, `minecraft/settings-coverage.json`
- Generate: `minecraft/core/src/main/resources/codecity/settings-defaults.json`, `minecraft/core/src/test/resources/parity/*.json`
- Modify: `docker-compose.test.yml` (service `mcexport`), `justfile` (recipes `mc-export`, `mc-export-check`), `.prettierignore` (the two generated locations)

**Interfaces:**

- Consumes: `layoutCity(manifest, onPlaced?, startArea?)`, `getBuildingDimensions`, `getFieldKeys`, `getFieldDef`, and the generators in `app/tests/_helpers/layoutTreeFixtures.ts`.
- Produces `settings-defaults.json`: `{ "<STORE>": { "<KEY>": { kind, default, label, tip?, min?, max?, step?, options? } } }`. `<STORE>` is the exported name, such as `STREET_LAYOUT`. It holds every export of `app/src/state/settings/fields/*.ts` for which `getFieldKeys` is not empty.
- Produces each parity file: `{ "manifest": {tree, stats}, "plain": L, "reserved": L }`, where `L` is `{ "buildings": [[path, x, y, w, d, h, floors, orient]], "streets": [[path, x, y, length, width, orientation, isRoot, joinSide]] }` in the order the layout returns them. `reserved` uses `{ width: 192, depth: 224 }`.

- [ ] **Step 1: Write the script**

Load the TypeScript through Vite's `createServer({ server: { middlewareMode: true } })` and `ssrLoadModule`, with the `@` alias from `app/vitest.config`. Print one JSON array per line inside `buildings` and `streets`, so diffs stay readable. Flags: `--check` writes nothing, compares with what is committed, names each file that differs and exits 1; `--large` writes only the large cases, to `.local/minecraft-parity/`.

| Case             | Input                                                                                                                                                                                                                                       | Where     |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `one-file`       | `flatTree(1, makeRng(1))`                                                                                                                                                                                                                   | committed |
| `edge-files`     | a root holding `edgeCaseFiles('root')`, plus one file with `size: null, lines: null`                                                                                                                                                        | committed |
| `names`          | a root holding files `a.c`, `B.c`, `b.c`, `Á.c`, `é.c`, `z.c`, `ß.c`, `file2.c`, `file10.c`, `_x.c`, `-x.c`, `.env`, `foo-bar.c`, `foobar.c`, `foo bar.c`, `文.c`, `я.c`, `😀.c`, and folders `src`, `Src2`, `src-old` holding 5 files each | committed |
| `weighted-200`   | `genWeightedTree('root', 'root', 200, 0, makeRng(2))`                                                                                                                                                                                       | committed |
| `nested-600`     | `genNestedTree('root', 'root', 600, 0, makeRng(3))`                                                                                                                                                                                         | committed |
| `weighted-2000`  | `genWeightedTree('root', 'root', 2000, 0, makeRng(0xc0ffee))`                                                                                                                                                                               | committed |
| `t-10k`, `t-30k` | the same generator and seed at 10,000 and 30,000                                                                                                                                                                                            | `--large` |

Every case takes `stats` from `statsFromTree(tree)`.

- [ ] **Step 2: Fill in `settings-coverage.json`**

`{ "<STORE>": { "<KEY>": "same" | "adapted" | "left-out" } }`, copied from spec section 15. `--check` also fails when a setting is missing from this file or listed but gone, naming it as `STORE.KEY`.

- [ ] **Step 3: Add the compose service and recipes**

`mcexport` copies the `gentypes` service's image, mounts and npm setup, then runs `node scripts/minecraft-export.mjs "$@"` from `/repo/app`. `just mc-export` writes the committed files and the large ones; `just mc-export-check` runs `--check`.

- [ ] **Step 4: Prove the check works**

Run: `just mc-export && just mc-export-check`
Expected: exit 0 and `7 files up to date`.
Then change `BUILDING_GAP`'s default from 8 to 9, run `just mc-export-check`, and expect exit 1 naming `settings-defaults.json` and the parity files. Remove one key from `settings-coverage.json` and expect exit 1 naming it. Undo both.

- [ ] **Step 5: Run `just test-app` and `just lint-app`, then commit**

```bash
git add app/scripts/minecraft-export.mjs minecraft docker-compose.test.yml justfile .prettierignore
git commit -m "Export CodeCity's settings and layouts for the Minecraft mod"
```

---

### Task 2: The Java project, reading a scan

**Files:**

- Create: `minecraft/settings.gradle`, `minecraft/build.gradle`, `minecraft/gradle.properties`, the Gradle 9.9.4 wrapper, `minecraft/core/build.gradle`, `minecraft/README.md`
- Create: `core/.../scan/{Manifest,TreeNode,FileNode,DirNode,RangeStat,MediaKind,ManifestParser}.java`
- Test: `core/src/test/java/io/codecity/core/scan/ManifestParserTest.java`
- Modify: `justfile` (recipe `test-mc`: `cd minecraft && ./gradlew test`), `.gitignore` (`minecraft/**/build/`, `minecraft/.gradle/`, `minecraft/mod/run/`)

**Interfaces:**

- Produces:

```java
public sealed interface TreeNode permits FileNode, DirNode { String name(); String path(); }
public record FileNode(String name, String path, String extension, Long size, Integer lines, boolean binary,
    String created, String modified, MediaKind mediaKind, Integer mediaWidth, Integer mediaHeight) implements TreeNode {
  boolean isMedia(); boolean isData(); boolean isEmpty();
}
public record DirNode(String name, String path, List<TreeNode> children, int descendantsCount, int childrenCount) implements TreeNode {
  int widthCount(); int fileCount();
}
public record RangeStat(double min, double max) {}
public record Manifest(DirNode tree, RangeStat lines, RangeStat bytes, String scannedAt, String contentSignature) {}
public final class ManifestParser { public static Manifest parse(Reader json) throws ManifestFormatException; }
```

- [ ] **Step 1: Install Java 25 on the Mac**

Run: `brew install openjdk@25`, then `"$(brew --prefix openjdk@25)/bin/java" -version`
Expected: a version starting `25`. `just test-mc` sets `JAVA_HOME` from `brew --prefix openjdk@25` when it is unset. Nothing else on the Mac changes.

- [ ] **Step 2: Set up the build**

`minecraft/` is a Gradle build with the module `core` (Task 11 adds `mod`). `core` compiles for release 25 and depends on `com.google.code.gson:gson:2.15.0`, `com.ibm.icu:icu4j:78.3` and the current release of `org.junit:junit-bom`. All versions live in `gradle.properties`.

- [ ] **Step 3: Write the failing tests**

```java
@Test void readsTheTree()                 // one-file.json's manifest: tree has 1 child, a FileNode ending ".c"
@Test void keepsNullSizeUnknown()         // {"size":null,"lines":null} -> size()==null, isEmpty()==false
@Test void zeroBytesIsEmptyEvenForMedia() // size 0, mediaKind "image" -> isEmpty()==true
@Test void zeroLinesTextIsEmpty()         // size 5, lines 0, binary false -> true; binary true -> false
@Test void missingOptionalFields()        // no created, modified, mediaKind or binary -> null, null, null, false
@Test void missingStatsUseSafeRange()     // no stats, or {min:0,max:0} -> RangeStat(1, 1)
@Test void widthCountFallsBack()          // descendants_count 0, children_count 3 -> 3
@Test void ignoresUnknownFields()         // "brandNew": {} at any level is skipped
@Test void rejectsNonsense()              // "[]", "{}", "{\"tree\":5}", truncated JSON -> ManifestFormatException
@Test void deepTreesDoNotOverflow()       // 2,000 nested folders parse
```

Run: `just test-mc`. Expected: FAIL, `ManifestParser` missing.

- [ ] **Step 4: Implement the records and `ManifestParser`**

Stream with Gson's `JsonReader`, keeping an explicit stack of folders, because a scan can be over 100 MB and very deep. The rules for `isMedia`, `isData` and `isEmpty` are those in `app/src/utils/fileKind.ts`.

- [ ] **Step 5: Run `just test-mc` (expect PASS) and commit** as `Start the Minecraft mod with a scan reader`

---

### Task 3: Settings and building sizes

**Files:**

- Create: `core/.../settings/{LayoutSettings,PaletteSettings,SettingsLoader}.java`, `core/.../layout/{Dimensions,BuildingSize}.java`
- Test: `core/src/test/java/io/codecity/core/layout/DimensionsTest.java`, `.../settings/SettingsLoaderTest.java`

**Interfaces:**

- Consumes: Task 1's `settings-defaults.json`; Task 2's `FileNode`, `DirNode`, `RangeStat`.
- Produces:

```java
public record LayoutSettings(int minFloors, int maxFloors, double fullHeightLines, double floorHeight, double emptySlabFloors,
    double minWidth, double maxWidth, double fullWidthKb, double distanceFromRoad, double dataHeightRatio,
    double buildingGap, double streetGap, double rootEndPad, double parentJoinPad,
    double gemRadiusFrac, double gemMinRadius, List<Tier> tiers) { public record Tier(int minDescendants, double width) {} }
public record PaletteSettings(double halfLifeDays, Map<String, Integer> hueByExtension, double haloWidth) {}
public final class SettingsLoader { public static LayoutSettings layoutDefaults(); public static PaletteSettings paletteDefaults(); }
public record BuildingSize(double w, double d, double h, int floors) {}
public final class Dimensions {
  public static BuildingSize of(FileNode f, RangeStat lines, RangeStat bytes, LayoutSettings s);
  public static double streetWidth(DirNode d, LayoutSettings s);
}
```

- [ ] **Step 1: Write the failing tests**

```java
@Test void defaultsComeFromCodeCity()   // buildingGap 8, streetGap 32, maxFloors 64, gemRadiusFrac 0.5, gemMinRadius 8,
                                        // 5 tiers with widths 32,48,80,96,128, halfLifeDays 90, hue ".py" == 52, haloWidth 24
@Test void missingSettingNamesItself()  // a defaults file without STREET_LAYOUT.BUILDING_GAP -> message contains that name
@Test void hundredLinesInAThousandLineRepo() // lines=100, range 10..1000 -> floors 12, h 192
@Test void sameSizeRepoUsesMinimums()   // range min==max -> floors 1, w 16
@Test void unknownSizeIsNotEmpty()      // size null -> floors >= 1, w 16
@Test void emptyFileIsASlab()           // size 0 -> floors 0, h 0.8
@Test void mediaFollowsItsShape()       // 9999:1 and 1:9999 clamp to aspect 0.4 and 2.5; 0x0 counts as square
@ParameterizedTest void matchesEveryExportedBuilding(String parityCase) // w, d, h, floors within 1e-4, all committed cases
```

Run: `just test-mc`. Expected: FAIL, classes missing.

- [ ] **Step 2: Implement**

Port `app/src/city/layout/dimensions.ts` keeping its order of arithmetic. Use `StrictMath.log` and `StrictMath.sqrt`, so every computer agrees, and `Math.round`, which rounds halves the way JavaScript does.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Size buildings and streets as CodeCity does`

---

### Task 4: Colour steps from edit dates

**Files:**

- Create: `core/.../city/{NaturalBreaks,BuildingColors,ColorStep}.java`, `core/src/main/resources/codecity/colour-families.json`
- Test: `core/src/test/java/io/codecity/core/city/{NaturalBreaksTest,BuildingColorsTest}.java`

**Interfaces:**

- Consumes: `FileNode`, `PaletteSettings`.
- Produces:

```java
public final class NaturalBreaks {
  public record Group(long firstDay, long lastDay, int count) {}
  public static List<Group> of(Collection<Long> epochDays, int maxGroups);
}
public enum ColorStep { VIVID, MUTED, FADED }
public final class BuildingColors {
  public BuildingColors(Collection<FileNode> files, Instant scannedAt, PaletteSettings p);
  public static int hue(String extension, PaletteSettings p);
  public static int family(int hue);            // 0..11
  public static double recency(String modified, Instant scannedAt, double halfLifeDays);
  public ColorStep step(FileNode f);
  public String wall(FileNode f);               // "minecraft:yellow_concrete"
  public String vivid(FileNode f);
}
```

- [ ] **Step 1: Write the failing tests**

Day lists are written `day×files`. These expected values come from the prototype used in the design.

```java
@Test void oneDay()          // 0×50 -> [0-0: 50]
@Test void twoBursts()       // 0×10 1×10 2×10 100×20 101×20 -> [0-2: 30] [100-101: 40]
@Test void manyYearGap()     // 0×3 4×3 1900×200 1960×300 2000×250 -> [0-4: 6] [1900-2000: 750]
@Test void lateAddition()    // twoBursts plus 400×5 -> [0-2: 30] [100-101: 40] [400-400: 5]
@Test void steadyWork()      // days 0..99 ×2 -> [0-24: 50] [25-49: 50] [50-74: 50] [75-99: 50]
@Test void noDates()         // empty -> []
@Test void sevenThousandDaysUnderASecond()

@Test void knownHues()       // ".py" 52, ".ts" 201, ".md" 145
@Test void unknownHueMatchesTheWeb()   // ".zzz", "", ".文" equal the values getHue() returns (Step 2)
@Test void familiesWrap()    // hue 0 -> 0, 14 -> 0, 15 -> 1, 344 -> 11, 345 -> 0
@Test void recencyCurve()    // same day 1.0, 90 days 0.5, a future date 1.0, null or unreadable 0.5
@Test void sameBurstSameStep()         // files edited 134 and 136 days ago, plus a burst 2 days ago: the first two share a step
@Test void stepsFollowTheGroupAverage()// group averages 0.6 VIVID, 0.59 MUTED, 0.25 MUTED, 0.24 FADED
@Test void missingDateIsMuted()
@Test void everyFamilyHasThreeDifferentBlocks()
```

- [ ] **Step 2: Add `hues` to Task 1's export**

`parity/hues.json` maps `.zzz`, the empty string, `.文`, `.😀` and `.verylongextension` to `getHue(ext, {})`. JavaScript walks this string by code point but reads only the first UTF-16 unit of each, and `<<` works on 32 bits while the running total does not; the Java port must do the same.

- [ ] **Step 3: Implement**

`NaturalBreaks`: one point per distinct day, weighted by the square root of its file count. For 1, 2, … `maxGroups` groups, find the split with the least weighted squared distance to each group's mean by dynamic programming over prefix sums. Stop at the first whose fit, `1 − within ÷ total`, is at least 0.9; when the total is 0, one group fits perfectly. `BuildingColors` uses at most 4 groups and averages recency over each group's files.

`family(hue)` is `((hue + 15) % 360) / 30`. `colour-families.json`, in family order:

| Family     | Vivid                 | Muted           | Faded                 |
| ---------- | --------------------- | --------------- | --------------------- |
| 0 red      | red_concrete          | red_wool        | red_terracotta        |
| 1 orange   | orange_concrete       | orange_wool     | orange_terracotta     |
| 2 yellow   | yellow_concrete       | yellow_wool     | yellow_terracotta     |
| 3 lime     | lime_concrete         | lime_wool       | lime_terracotta       |
| 4 green    | green_concrete        | green_wool      | green_terracotta      |
| 5 sea      | waxed_oxidized_copper | dark_prismarine | warped_planks         |
| 6 cyan     | cyan_concrete         | cyan_wool       | cyan_terracotta       |
| 7 sky      | light_blue_concrete   | light_blue_wool | light_blue_terracotta |
| 8 blue     | blue_concrete         | blue_wool       | blue_terracotta       |
| 9 purple   | purple_concrete       | purple_wool     | purple_terracotta     |
| 10 magenta | magenta_concrete      | magenta_wool    | magenta_terracotta    |
| 11 pink    | pink_concrete         | pink_wool       | pink_terracotta       |

These are first choices; Plan 2's sample street is where they get tuned.

- [ ] **Step 4: Run `just mc-export && just test-mc` (expect PASS) and commit** as `Colour buildings by file type and edit bursts`

---

### Task 5: Finding a free spot along a street

**Files:**

- Create: `core/.../layout/{Rect,Axis,Occupancy,StemSolver}.java`
- Test: `core/src/test/java/io/codecity/core/layout/{OccupancyTest,StemSolverTest}.java`

**Interfaces:**

- Produces:

```java
public enum Axis { X, Y }
public record Rect(double x, double y, double w, double d) {}          // x, y is the centre
final class Occupancy {
  enum Kind { BUILDING, STREET }
  record Entry(double minX, double minY, double maxX, double maxY, Kind kind, boolean parentBody) {}
  void insert(Entry e);
  void query(double minX, double minY, double maxX, double maxY, Consumer<Entry> hit);  // touching is not a hit
}
final class StemSolver {
  record Placement(double stem, int side, boolean mirror) {}
  record Request(List<Rect> childRects, Axis parentAxis, double originX, double originY, double[] priorStems,
      double originPad, double buildingGap, double streetGap, Occupancy.Kind childKind, Occupancy occupancy) {}
  static Placement place(Request r);
}
```

- [ ] **Step 1: Write the failing tests**

Port every behaviour test in `app/tests/city/layout/occupancyIndex.test.ts` and `stemSolver.test.ts` under the same test names and with the same numbers, except those about `trace` or profiling, which the mod doesn't have. Add:

```java
@Test void queryMatchesBruteForce()  // 2,000 random rects, 500 random queries including infinite edges: same set
@Test void parentBodyUsesBuildingGap()  // obstacle kind STREET, parentBody true, building child -> separation 8, not 32
```

Run: `just test-mc`. Expected: FAIL, classes missing.

- [ ] **Step 2: Implement**

`Occupancy` is an R-tree with up to 9 entries a node, as in the `rbush` library CodeCity uses, because the layout makes millions of queries. `StemSolver` ports `findSmallestValidStem`, `isMirrorInvariant` and `placeChild`, including the 1e-9 tolerance and the tie order: smaller stem, then side 0, then unmirrored.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Port CodeCity's street packing`

---

### Task 6: The layout, matching the web app exactly

**Files:**

- Create: `core/.../layout/{LayoutEngine,CityLayout,PlacedBuilding,PlacedStreet,StartArea,Facing}.java`
- Test: `core/src/test/java/io/codecity/core/layout/LayoutParityTest.java`

**Interfaces:**

- Consumes: Tasks 2, 3 and 5.
- Produces:

```java
public record StartArea(double width, double depth) { public static final StartArea PLAZA = new StartArea(192, 224); }
public enum Facing { NORTH, SOUTH, EAST, WEST }                    // CodeCity's n, s, e, w: the side the door is on
public record PlacedBuilding(FileNode file, double x, double y, double w, double d, double h, int floors, Facing door) {}
public record PlacedStreet(DirNode dir, double x, double y, double length, double width, Axis axis, boolean root, JoinEnd join) {
  public enum JoinEnd { LOW, HIGH, NONE }
}
public record CityLayout(List<PlacedBuilding> buildings, List<PlacedStreet> streets) {}
public final class LayoutEngine {
  public static CityLayout layout(Manifest m, LayoutSettings s, StartArea reserved /* nullable */);
}
```

- [ ] **Step 1: Write the failing test**

```java
@ParameterizedTest @ValueSource(strings = {"one-file","edge-files","names","weighted-200","nested-600","weighted-2000"})
void matchesTheWebApp(String name)
// for "plain" (reserved null) and "reserved" (PLAZA): same counts, same order, same paths, floors, door, axis,
// root and join; every coordinate and size within 1e-4. A failure names the file, the field and both values.

@ParameterizedTest @ValueSource(strings = {"t-10k","t-30k"})
void matchesTheWebAppAtScale(String name)
// reads .local/minecraft-parity/. Missing files skip the test, or fail it when CI=true. Each layout takes under 20 s.
```

Run: `just test-mc`. Expected: FAIL, `LayoutEngine` missing.

- [ ] **Step 2: Implement `LayoutEngine`**

Port `estimateDirReaches`, `_seedParentPhantom`, `_seedStartArea`, `_layoutDir`, `_markJoinSides` and `_mirrorOrient` from `app/src/city/layout/algorithm.ts`, keeping the order of arithmetic. Sort children by name with ICU4J's `Collator.getInstance(ULocale.ENGLISH)`, which follows the same rules as JavaScript's `localeCompare`; Java's own `Collator` does not. The sort must be stable.

- [ ] **Step 3: Run `just mc-export && just test-mc`**

Expected: PASS, with both large cases run rather than skipped. If `names` alone fails, the sort is wrong. If everything drifts by tiny amounts, the order of arithmetic is.

- [ ] **Step 4: Commit** as `Lay out cities exactly as CodeCity does`

---

### Task 7: Asking CodeCity for a repo

**Files:**

- Create: `core/.../client/{RepoAddress,SseReader,CodeCityClient,ScanProgress,LoadException}.java`
- Test: `core/src/test/java/io/codecity/core/client/{RepoAddressTest,CodeCityClientTest}.java`

**Interfaces:**

- Consumes: `ManifestParser`.
- Produces:

```java
public record RepoAddress(String url, String branch /* nullable */) {
  public static RepoAddress parse(String typed, String branch) throws LoadException;
  public String key();          // the same for every spelling of one repo and branch
  public String displayName();  // "thalida/codecity"
}
public sealed interface ScanProgress { record Cloning(Integer percent) implements ScanProgress {} record Scanning(Integer files) implements ScanProgress {} }
public final class LoadException extends Exception {
  public enum Reason { BAD_ADDRESS, NOT_FOUND, UNREACHABLE, EMPTY, TOO_LARGE, BAD_RESPONSE, REFUSED }
  public Reason reason();       // getMessage() is what the player reads
}
public final class CodeCityClient {
  public CodeCityClient(URI server, Duration connectTimeout, Duration idleTimeout, long maxBytes);
  public record Scan(Manifest manifest, byte[] rawJson) {}
  public Scan fetch(RepoAddress repo, Consumer<ScanProgress> onProgress) throws LoadException, InterruptedException;
}
```

- [ ] **Step 1: Write the failing address tests**

| Typed                                                                                                                                                                                                 | Result                                |
| ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------- |
| `thalida/codecity`                                                                                                                                                                                    | `https://github.com/thalida/codecity` |
| `git@gitlab.com:group/sub/repo.git`                                                                                                                                                                   | `https://gitlab.com/group/sub/repo`   |
| `https://GitHub.com/Thalida/CodeCity.git/`                                                                                                                                                            | same `key()` as the first             |
| `https://gitlab.com/A/b` and `https://gitlab.com/a/b`                                                                                                                                                 | different keys                        |
| the same repo with branch null, `""` and `main`                                                                                                                                                       | the first two match; `main` differs   |
| `http://…`, `ssh://…`, `file:///etc`, `/Users/x`, `~/x`, `C:\x`, `https://user:pass@host/a/b`, `https://token@host/a/b`, `https://host`, an address with a space, `?` or `#`, nothing, 513 characters | `BAD_ADDRESS`                         |

Hosts ignore case everywhere; paths ignore case only on `github.com`. `BAD_ADDRESS` messages never repeat a username or password.

- [ ] **Step 2: Write the failing client tests**, against a local `com.sun.net.httpserver.HttpServer`

```java
@Test void asksForExactlyTheRepo()    // GET /api/manifest?src=<encoded url>&branch=<encoded>; no branch parameter when null;
                                      // User-Agent "codecity-minecraft"
@Test void reportsProgressThenReturns() // clone-progress {"percent":42}, scan-progress {"files_scanned":310}, manifest-complete
@Test void skipsPartialAndUnknownEvents() // manifest-partial, "future-event" and ": ping" comments change nothing
@Test void joinsMultiLineData()       // one payload split over several data: lines; also \r\n line ends
@Test void repoNotFound()             // error {"code":"repo-not-found"} -> NOT_FOUND
@Test void otherServerErrors()        // error {"error":"branch not found: x"} -> REFUSED with that text
@Test void droppedMidScan()           // stream ends without manifest-complete -> UNREACHABLE, then a second fetch succeeds
@Test void silentServer()             // no bytes for idleTimeout -> UNREACHABLE within twice that time
@Test void notACodeCityServer()       // 200 text/html, or 500 -> BAD_RESPONSE
@Test void refusesEndlessReplies()    // more than maxBytes -> TOO_LARGE
@Test void emptyRepo()                // tree with no files -> EMPTY, "This repo is empty, so there's no city to build"
@Test void stopsWhenInterrupted()     // interrupting the caller closes the connection within 2 s
```

Run: `just test-mc`. Expected: FAIL, classes missing.

- [ ] **Step 3: Implement**

Use `java.net.http.HttpClient`, following no redirects to another host. Production values: connect 10 s, idle 60 s (the server pings every 15), 256 MB. `UNREACHABLE` reads `Can't reach CodeCity`. Server text shown to players is cut to 200 characters with control characters and `§` removed.

- [ ] **Step 4: Run `just test-mc` (expect PASS) and commit** as `Fetch scans from a CodeCity server`

---

### Task 8: From scan to finished city

**Files:**

- Create: `core/.../city/{City,CityFactory,CityLoader}.java`, `core/.../render/BlockGrid.java`
- Test: `core/src/test/java/io/codecity/core/city/{CityFactoryTest,CityLoaderTest}.java`, `.../render/BlockGridTest.java`

**Interfaces:**

- Consumes: Tasks 2 to 7.
- Produces:

```java
public record BlockRect(int minX, int minZ, int maxX, int maxZ) {     // max is exclusive
  boolean contains(int x, int z); BlockRect grow(int blocks); BlockRect union(BlockRect o); boolean overlaps(BlockRect o);
}
public final class BlockGrid { public static int edge(double units); public static BlockRect of(Rect r); }
public record CityBuilding(String path, BlockRect base, int height, Facing door, String wall, String trim, boolean lot) {}
public record CityStreet(String path, BlockRect base, Axis axis, int depth, boolean root) {}
public record City(String name, RepoAddress repo, String contentSignature, List<CityBuilding> buildings,
    List<CityStreet> streets, BlockRect plaza, BlockRect bounds) {}
public final class CityFactory { public static City build(RepoAddress repo, Manifest m, LayoutSettings l, PaletteSettings p); }
public final class CityLoader implements AutoCloseable {
  public CityLoader(CodeCityClient client, int parallel);
  public record Loaded(City city, byte[] rawJson) {}
  public CompletableFuture<Loaded> load(RepoAddress repo, UUID player, Consumer<String> status);
}
```

- [ ] **Step 1: Write the failing tests**

```java
@Test void edgesRoundOneWay()      // edge(0) 0, edge(2) 1, edge(-2) 0, edge(-2.1) -1, edge(6) 2, edge(-6) -1
@Test void neighboursNeverOverlap()// every parity case, "reserved": no two buildings, and no building and street, share a block
@Test void everyBuildingIsAtLeastFourWide() // every parity case
@Test void plazaIsFixed()          // plaza is [-56,-24 .. 0,24) in every parity case, and nothing overlaps it
@Test void heightsInBlocks()       // 6 floors -> 24
@Test void emptyFilesAreLots()     // lot true, height 0
@Test void boundsHoldEverything()

@Test void statusWording()         // "Cloning… 42%", "Cloning…", "Scanning… 310 files", "Laying out streets…"
@Test void hugeReposAreFine()      // 40,000 files in one folder
@Test void onlyTheEdgeOfTheWorldStopsIt() // bounds past 29,999,983 blocks from the origin -> TOO_LARGE
@Test void oneLoadPerPlayer()      // a second repo from the same player is refused while the first runs
@Test void sameRepoSharesOneFetch()// two players, one repo -> one request, both futures complete
@Test void othersWaitInLine()      // parallel 2, third player gets "Waiting… 1 ahead of you"
@Test void failureFreesTheSlot()   // after a failed load, the same player can load again
```

- [ ] **Step 2: Implement**

`edge(u)` is `(int) Math.floor(u / 4 + 0.5)`. A layout position (x, y) is block (x, z). `depth` counts folders from the root. `CityLoader` runs on its own daemon threads and never on the game's.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Turn a scan into a city in blocks`

---

### Task 9: Which block goes where

**Files:**

- Create: `core/.../render/{BlockSink,CityRenderer}.java`
- Test: `core/src/test/java/io/codecity/core/render/CityRendererTest.java`

**Interfaces:**

- Consumes: `City`.
- Produces:

```java
@FunctionalInterface public interface BlockSink { void set(int x, int y, int z, String block); }  // city-local blocks
public final class CityRenderer {
  public CityRenderer(City city, int haloBlocks);
  public void renderChunk(int chunkX, int chunkZ, BlockSink out);
  public Set<String> palette();
}
```

- [ ] **Step 1: Write the failing tests**

```java
@Test void sameAnswerEveryTime()         // rendering a chunk twice, in any order, and from two renderers: identical
@Test void staysInsideItsChunk()         // every set() is within the chunk asked for and 0..895 above, 7 below ground
@Test void chunksJoinAcrossZero()        // a building spanning x = -8..8: assembled chunks equal the expected box, no gaps or doubles
@Test void onePaintPerBlock()            // no position is set twice in one chunk
@Test void parentRoadWinsAtJunctions()   // road runs unbroken along the wider street
@Test void sidewalkWidths()              // street width 8,12,20,24,32 -> road 4,8,12,14,20, centred
@Test void doorFacesTheStreet()          // each Facing: opening on that side only, 3 tall, width max(1, round(w/5)) up to 6, centred
@Test void roofHasAVividEdge()           // top layer: trim round the edge, wall block inside
@Test void lotsHaveNoWalls()             // nothing above y = 0
@Test void emptyOutsideTheCity()         // a chunk past the platform sets nothing
@Test void everyBlockIsNamespaced()      // palette() entries all start "minecraft:"
```

- [ ] **Step 2: Implement**, highest row winning

| Layer     | Where                                                         | Blocks                                                                                     |
| --------- | ------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| Buildings | y 1 to `height`: walls on the edge, hollow, top layer closed  | `wall`; `trim` round the edge of the top layer; door opening left as air                   |
| Lots      | y 0                                                           | `coarse_dirt`                                                                              |
| Streets   | y 0, shallowest folder on top                                 | `gray_concrete` road, the even number nearest 60% of the width; `cyan_terracotta` sidewalk |
| Plaza     | y 0                                                           | `smooth_stone`                                                                             |
| Paving    | y 0, within `haloBlocks` (6) of any building, street or plaza | `black_concrete`                                                                           |
| Platform  | `bounds` grown by 64                                          | `grass_block` at y 0, `dirt` −1 to −3, `stone` −4 to −7                                    |

Sort buildings and streets into chunks once, in the constructor, so a chunk looks only at what touches it.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Draw a plain city in blocks`

---

### Task 10: Saving cities and the way home

**Files:**

- Create: `core/.../store/{CityStore,TravelStore}.java`
- Test: `core/src/test/java/io/codecity/core/store/{CityStoreTest,TravelStoreTest}.java`

**Interfaces:**

- Consumes: `City`, `RepoAddress`, `CityLoader.Loaded`.
- Produces:

```java
public final class CityStore {
  public CityStore(Path dir);                                    // <world>/codecity
  public record Entry(String key, String name, int number, String savedAt) {}
  public Entry save(CityLoader.Loaded loaded) throws IOException;
  public Optional<Entry> find(RepoAddress repo);
  public Optional<City> city(int number);                        // read on first use, then kept
  public List<Entry> list();
}
public final class TravelStore {
  public record Place(String dimension, double x, double y, double z, float yaw, float pitch) {}
  public TravelStore(Path dir);
  public Optional<Place> home(UUID player); public void setHome(UUID player, Place p); public void clearHome(UUID player);
}
```

- [ ] **Step 1: Write the failing tests**

```java
@Test void survivesARestart()        // save, new CityStore on the same folder: find, list and city give an equal City
@Test void sameRepoKeepsItsNumber()  // saving again reuses the number
@Test void newRepoNeverReusesANumber() // even when a deleted city's folder is all that is left
@Test void interruptedSaveIsInvisible() // city files written but index not updated: the city is absent, others load, saving again works
@Test void damagedCityIsSkipped()    // truncated layout file: city is empty and logged, others still load
@Test void damagedIndexIsKept()      // unreadable cities.json is renamed cities.json.broken, never overwritten
@Test void homeSurvivesARestart()
@Test void safeFromSeveralThreads()  // 8 threads saving and reading for 2 s
```

- [ ] **Step 2: Implement**

Files: `cities.json`, `players.json`, and `cities/<number>/{scan.json.gz,city.json.gz}`. Every write goes to a temporary file that is then moved into place, and the index is written last. The finished city is saved, not worked out again, so updating the mod can't mismatch a half-explored city.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Save cities with the world`

---

### Task 11: A world for every city

**Files:**

- Create: `minecraft/mod/build.gradle`, `mod/src/main/resources/{fabric.mod.json,codecity.mixins.json}`, `mod/.../{CodeCityMod,CityWorlds,CityChunkGenerator}.java`, `mod/.../mixin/MinecraftServerAccessor.java`
- Create: `mod/src/main/resources/data/codecity/dimension_type/city.json`, `.../worldgen/biome/city.json`
- Test: `mod/src/gametest/java/io/codecity/mod/CityWorldsGameTest.java`
- Modify: `minecraft/settings.gradle`, `justfile` (`test-mc` also runs `:mod:runGameTest`; new recipes `mc-client` for `:mod:runClient` and `mc-server` for `:mod:runServer`)

**Interfaces:**

- Consumes: `CityStore`, `CityRenderer`.
- Produces: `CityWorlds.open(CityStore.Entry)` returning the city's `ServerLevel`, making it if needed; `CityWorlds.isCity(ResourceKey<Level>)`; `CodeCityMod.services(MinecraftServer)` returning `record Services(CityStore cities, TravelStore travel, CityLoader loader, CityWorlds worlds)`, opened when the server starts and closed when it stops.

- [ ] **Step 1: Set up the module**

`main` only, no `client` source set. Loom's Fabric API game tests get their own source set. Bundle `core`'s classes into the mod's jar; Gson comes from Minecraft. ICU4J is bundled, because dedicated servers do not ship it. `fabric.mod.json`: id `codecity`, licence `AGPL-3.0-only`, depends on `minecraft ~26.4.1`, `java >=25` and `fabric-api`. Take method signatures from Minecraft's own classes, not from memory.

- [ ] **Step 2: Write the failing game tests**

```java
void cityWorldOpensWhileRunning()   // open(entry): min y -128, height 1024, in the server's list of worlds
void openingTwiceGivesTheSameWorld()
void citiesAreSeparate()            // a block changed in one city is untouched in another
void cityAppearsInItsWorld()        // save the "edge-files" city, load its chunks: every block equals CityRenderer's answer
void changesSurviveReopening()      // change a block, close the world, open it again: still changed
void savedCitiesOpenAtStartup()     // every saved city has a world once the server has started
void everyPaletteBlockExists()      // each name in colour-families.json and CityRenderer.palette() is a registered block
void otherDimensionsUntouched()     // the overworld's generator and height are vanilla's
```

- [ ] **Step 3: Write the data files**

Start `dimension_type/city.json` from vanilla 26.4.1's `the_end.json` and change: `min_y` −128, `height` 1024, `logical_height` 1024, `has_ender_dragon_fight` false, `has_fixed_time` true, `ambient_light` 0.5, `monster_spawn_light_level` 0. Remove its End music, and set the sky colour to `SCENE.SKY_COLOR` and the fog colour to `SCENE.FOG_COLOR` from `settings-defaults.json`. The biome spawns nothing and generates no features.

- [ ] **Step 4: Implement**

`CityWorlds` builds a `ServerLevel` the way `MinecraftServer.createLevels` builds the extra dimensions, and adds it to the server's worlds. It does so only on the server's thread and between ticks, never while the worlds are being ticked. All saved cities open once the server has started, before anyone can join.

`CityChunkGenerator` extends `ChunkGenerator` and registers its codec as `codecity:city`; that registry isn't sent to players. It holds its city's number and writes `CityRenderer`'s blocks into the chunk, then updates the heightmaps. A block name that doesn't resolve is logged once and drawn as `minecraft:stone`. Terrain steps such as caves, structures and mobs do nothing.

- [ ] **Step 5: Run `just test-mc` (expect PASS) and commit** as `Give every city its own world`

---

### Task 12: Visiting a city and getting home

**Files:**

- Create: `mod/.../CodeCityCommands.java`, `mod/.../CityTravel.java`
- Test: `mod/src/gametest/java/io/codecity/mod/TravelGameTest.java`

**Interfaces:**

- Consumes: `CodeCityMod.Services`, `RepoAddress`, `CityLoader`, `TravelStore`.
- Produces: `CityTravel.enter(ServerPlayer, CityStore.Entry)` and `CityTravel.goHome(ServerPlayer)`, which Plan 3's portals call.

- [ ] **Step 1: Write the failing game tests**, using a local fake CodeCity server

```java
void visitBuildsAndEnters()       // player ends at plaza block (-52, 1, 0) in the city's world, facing east down the main street
void visitAgainIsInstant()        // a second visit makes no request
void homeIsExact()                // same dimension, position to 0.01, same facing
void homeSurvivesCityHops()       // overworld -> city A -> city B -> home lands in the overworld
void homeOutsideACity()           // "You're not in a city"; nobody moves
void fallingReturnsToThePlaza()   // below y -100: back on the plaza, no damage
void failedLoadMovesNobody()      // server down: "Can't reach CodeCity", same place, no city saved
void leftWhileLoading()           // player disconnects: the city is still saved, nothing throws
void onlyOperatorsVisitForNow()   // a non-operator can't use visit, and can use home
```

- [ ] **Step 2: Implement**

`/codecity visit <repo> [branch]` takes one `greedyString`, split at the first space, because addresses contain characters a plain word argument refuses. `/codecity home` and `/codecity list` take nothing. Progress shows above the hotbar. All waiting happens off the game's thread; teleporting and saving Home happen on it. Home is saved before the teleport, and only when coming from another dimension. If the home dimension no longer exists, use the player's respawn point. `visit` is for operators until Plan 3 adds portals.

- [ ] **Step 3: Run `just test-mc` (expect PASS) and commit** as `Visit a repo's city and come home again`

---

### Task 13: CI, instructions, and a look at the real thing

**Files:**

- Create: `.github/workflows/minecraft.yml`
- Modify: `minecraft/README.md`, `AGENTS.md` (one Layout entry for `minecraft/`, and the `mc-` recipes)

- [ ] **Step 1: Add the workflow**

It runs on pull requests and on `main` when `minecraft/**`, `app/src/city/layout/**`, `app/src/state/settings/**`, `app/src/constants/buildings.ts`, `app/src/utils/fileKind.ts`, `app/tests/_helpers/layoutTreeFixtures.ts`, `app/scripts/minecraft-export.mjs` or the workflow itself changes. Steps: `mc-export-check`, the large export, Java 25, `just test-mc`, `./gradlew :mod:build`, and test reports uploaded on failure.

- [ ] **Step 2: Write the README**

Cover: what `core` and `mod` are for; running the tests, the game and a server; changing CodeCity's layout (run `just mc-export`, then port the change); why ICU4J and `StrictMath` are used; why nothing goes in synced registries.

- [ ] **Step 3: Check it by hand**

| Check                 | How                                                                                          | Passes when                                                               |
| --------------------- | -------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| It looks right        | `just mc-client`, new world, `/codecity visit thalida/codecity`, fly above it                | Same streets and buildings as codecity.io, compared in screenshots        |
| It is fast            | The log line `city ready in N ms after scan`, and the tick time while flying across the city | Under 15,000 ms, and the game holds 20 ticks a second                     |
| Friends can join      | `just mc-server`, joined from an unmodified 26.4.1 game                                      | They connect, visit and go home. Thalida's account is needed for this one |
| Other worlds are safe | A copy of an existing world, opened with the mod and then without it, keeping Fabric API     | It opens both times, and the overworld is unchanged                       |

- [ ] **Step 4: Run everything**

Run: `just test-mc`, `just mc-export-check`, `just test-app`, `just lint-app`
Expected: all exit 0.

- [ ] **Step 5: Commit** as `Build and test the Minecraft mod in CI`, then show Thalida the screenshots before writing Plan 2

## Finished

Every task is done and reviewed, and Thalida approved the night light on 2026-12-23.

### Decided while building

Each line gives the decision, the reason, and what it costs if it was wrong.

- the exporter gives itself a jsdom window — a settings file reads the page URL on import — no cost if wrong, --check would show drift
- edge-files also holds four files with mediaKind — the shared fixtures have none, so picture sizing went untested — no cost if wrong
- days are counted in UTC, where the web app uses the viewer's own timezone — a shared world must look the same to everyone — a file edited near midnight can land one day off
- no redirects are followed at all, not even on the same host — simpler, and the address can't leak — a server that redirects /api/manifest would say it didn't answer like CodeCity
- github.com/owner/repo without https:// is accepted; GitHub addresses must be exactly owner/repo — people paste both — a link to a file or branch page is refused with a hint
- rawJson is the server's whole final reply, not just the manifest inside it — a later server can add fields without breaking the mod — readers must use parseReply
- CityLoader takes a ScanSource interface that CodeCityClient implements — tests can drive it without a server — no cost if wrong
- every city is its own world (codecity:city/<number>), replacing plots in one shared dimension — Thalida's decision; tried first in a real server: worlds added, saved, closed and reopened while running, 200 in 0.2 s — needs two accessors into Minecraft internals, which a Minecraft update could break
- no size limits except the world's edge and a quarter of the game's memory for one reply — Thalida's decision — a very large repo on a small server is refused for memory
- all saved cities' worlds open at server start — Minecraft puts a returning player in the overworld if their world isn't open yet — hundreds of cities add a little to start time and to each tick
- a street whose width comes out odd in blocks gets an odd-width road — keeps the road centred — no cost if wrong
- ICU4J (15 MB) is bundled inside the mod — dedicated servers don't ship it, and without it names sort differently from the web app — a bigger download; could be trimmed later
- worlds are added by swapping in a new copy of the server's list, so it is safe at any point in a tick — simpler than waiting for a gap — another mod that keeps the old list wouldn't see new cities
- sky is Minecraft's own night sky with stars, sun and clouds off, rather than the End's — the design asks for stars — no cost if wrong
- the CodeCity server can be set with -Dcodecity.server until settings arrive — tests and local development need it — no cost if wrong
- home always returns to the exact spot, even if something has been built there since; the design's "nearest safe place" (3.6) isn't in this plan's tests and moves to the plan that adds portals — a player could land inside a block until then
- a player who is dead when their city finishes is told it's ready rather than moved — moving a dead player breaks respawning — no cost if wrong
- added a Modrinth pack (`just mc-pack`), which the plan didn't have — Thalida asked for it — its Fabric API id must be updated along with the version
- in-game checks are done in Thalida's Modrinth app rather than a development copy — Thalida asked — `just mc-look` is written but has never been run to the end
- night brightened (ambient_light_color #0a0a0a → #b0aca8) after Thalida's screenshots — design says everything stays readable — a sample until approved
- building, breaking, hunger and item loss work normally in cities — design section 8 rules come in a later plan — players can alter a city until then
- visit teleports without a Go button, and needs cheats in singleplayer — portals (plan 3) replace the command — inconvenient until then
- no refresh or delete for cities — plan 5 — a city stays as first scanned
- visited cities stay in memory while the game runs — not measured — many huge cities use more memory
- name order follows ICU's English, so another browser language could order streets differently — small position differences
- git@ addresses accept a few odd forms — CodeCity rejects bad ones itself — a vaguer error message
- homes are written to disk on the game thread — tiny file — a short stutter on a slow disk
- addresses on private networks are passed on — the CodeCity server decides — relies on its checks
- joining without the mod and other mods that change the world list are untested — design section 12, plan 6 — problems would show up late

### Left for later

- A player taken from bed leaves the bed marked occupied
- Running out of memory gives a general message instead of "too large"
- Names with separately typed accents may sort differently from codecity.io
- A busy or failing codecity.io gives the wrong reason
- Java 26 may cut scans off at 60 s (unverified)
- Deleting only the codecity folder restarts city numbers at 0, over old worlds
