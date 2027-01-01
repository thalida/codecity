package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.pack.Air;
import io.codecity.core.pack.Eras;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.CityMap;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.StreetLook;
import io.codecity.core.settings.WorldSettings;
import io.codecity.mod.pack.AirNames;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Ground;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.Hung;
import io.codecity.mod.pack.Packs;
import io.codecity.mod.pack.Turned;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class CityBuildingsGameTest {
  private static final int WIDEST = 48;
  private static final int TALLEST = 32;
  /** Deeper than what closes a street. */
  private static final int END = 6;

  /** Two files as old as each other, three as long, and three commits as big. */
  private static final String TIES =
      """
      {"tree": {"name": "root", "type": "directory", "path": "root", "children_count": 4,
        "descendants_count": 4, "children": [%s, %s, %s, %s]},
       "commits": [%s, %s, %s]}
      """
          .formatted(
              file("a-new", 1, 2020, 2023), file("b-old", 9, 2020, 2021),
              file("d-new", 9, 2022, 2023), file("c-new", 9, 2022, 2023),
              commit("a", 2021), commit("c", 2023), commit("b", 2023));

  private static String file(String name, int lines, int created, int edited) {
    return """
        {"name": "%1$s.txt", "type": "file", "path": "root/%1$s.txt", "extension": ".txt",
         "size": %2$d, "lines": %2$d, "created": "%3$d-01-01T00:00:00Z",
         "modified": "%4$d-01-01T00:00:00Z"}"""
        .formatted(name, lines, created, edited);
  }

  private static String commit(String subject, int year) {
    return """
        {"sha": "%1$s", "date": "%2$d-01-01T00:00:00Z", "files": 3, "subject": "%1$s",
         "authors": ["Someone"]}"""
        .formatted(subject, year);
  }

  private static Packs packs(GameTestHelper t) {
    return Packs.read(
        t.getLevel().getServer().getResourceManager(),
        t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
  }

  /** What laying out a city asks of each building, at every size it can have. */
  @GameTest
  public void everyBuildingCanBePlanned(GameTestHelper t) {
    Packs packs = packs(t);
    t.assertTrue(!packs.styles().isEmpty(), "no packs");
    for (List<BuildingPack> style : packs.styles())
      for (BuildingPack pack : style)
        pack.buildings()
            .forEach(
                (name, b) -> {
                  if (b.use() != Use.BUILDING) return;
                  int fits = 0;
                  Building.Bulk bulk = b.bulk();
                  for (int plot = 1; plot <= WIDEST; plot++)
                    for (int floors = 1; floors <= TALLEST; floors++) {
                      Wanted w = new Wanted(plot, floors, "red", 0, 0);
                      if (b.shape().on(plot, floors, 0).isEmpty()) continue;
                      pack.door(w, name, b.door());
                      pack.beforeDoor(w, name, b.doorDeep());
                      pack.peak(w, name, bulk);
                      fits++;
                    }
                  t.assertTrue(fits > 0, pack.draft().name() + " " + name + " never fits");
                });
    t.succeed();
  }

  /** However worn, a street's paving goes on to where it meets another. */
  @GameTest
  public void everyStreetReachesTheOneItLeaves(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    int paved = 0;
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (var tier : SettingsLoader.worldLayout().tiers())
          for (int age = 0; age <= 100; age += 25)
            for (int seed = 0; seed < 8; seed++) {
              int wide = BlockGrid.edge(tier.width());
              Ground road = new Ground(wide, 40, age, seed);
              String name = pack.piece(Use.STREET, road).orElse(null);
              if (name == null) continue;
              var laid = pack.lay(name, road, pack.palette(road.seed(), Eras.MIDDLE), new Builder(blocks)).blocks();
              for (int x = 1; x < wide - 1; x++) {
                var state = laid.get(new BlockPos(x, -1, road.deep() - 1));
                String what = pack.draft().name() + " " + wide + " wide at age " + age;
                t.assertTrue(
                    state != null && !state.is(Blocks.GRASS_BLOCK), what + " starts with " + state);
                paved++;
              }
            }
    t.assertTrue(paved > 0, "no streets");
    t.succeed();
  }

  /** From the lowest to the highest each can be. */
  @GameTest
  public void everyArchCanBeWalkedThrough(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (var tier : SettingsLoader.worldLayout().tiers()) {
          int wide = BlockGrid.edge(tier.width());
          int before = 0;
          for (int tall = 0; tall <= 10; tall++) {
            Ground road = new Ground(wide, 40, 100, tall, tall / 10.0);
            String name = pack.piece(Use.STREET, road).orElseThrow();
            String what = pack.draft().name() + " " + name + " at " + tall;
            BuildingPack.Entrance e = pack.entrance(name, road);
            t.assertTrue(e.high() >= before, what + " is lower than the one before");
            before = e.high();
            pack.lay(name, road, pack.palette(road.seed(), Eras.MIDDLE), new Builder(blocks))
                .blocks()
                .forEach(
                    (p, state) -> {
                      boolean way = p.getX() == wide / 2 && p.getY() >= 0 && p.getY() < 3;
                      boolean arch = road.deep() - p.getZ() <= e.deep();
                      t.assertTrue(
                          !way || !arch || state.isAir() || BuildingPack.low(state), what + " is blocked by " + state + " at " + p);
                    });
          }
        }
    t.succeed();
  }

  /** In every size and at every age, a billboard is the frontmost thing where it hangs. */
  @GameTest
  public void nothingStandsBeforeAPicture(GameTestHelper t) {
    PictureSettings as = SettingsLoader.pictures();
    Builder builder = new Builder(t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
    int[] hung = {0};
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (int plot = 8; plot <= WIDEST; plot += 5)
          for (int floors = 2; floors <= TALLEST; floors *= 2) {
            // Every age comes by without trying each one at each size.
            int age = 50 * ((plot + floors) % 3);
            Wanted w = new Wanted(plot, floors, "red", age, plot + floors);
            for (String name : pack.fitting(w)) {
              var made = pack.make(w, name, Optional.empty(), builder);
              var with = pack.withPicture(made, w, Optional.empty(), builder, 0.6, as);
              String what = pack.draft().name() + " " + name + " " + w;
              for (Hung h : with.pictures()) {
                hung[0]++;
                for (int a = 0; a < h.wide(); a++)
                  for (int u = 0; u < h.high(); u++)
                    for (int d = 1; h.at().getZ() + d < plot; d++) {
                      BlockPos at = h.at().offset(a, u, d);
                      var state = with.blocks().get(at);
                      t.assertTrue(
                          state == null || state.isAir(), what + " has " + state + " at " + at);
                    }
              }
            }
          }
    t.assertTrue(hung[0] > 0, "no pictures");
    t.succeed();
  }

  /** An old gate has gaps, but it is as wide and as high as a new one, and nothing on it floats. */
  @GameTest
  public void everyOldGateHasGapsAndStillStands(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style) {
        // Together, since the smallest gate is so few blocks that some keep them all.
        int[] all = new int[2];
        for (var tier : SettingsLoader.worldLayout().tiers()) {
          int wide = BlockGrid.edge(tier.width());
          int[] stones = new int[2];
          int[] tops = new int[2];
          Set<BlockPos> built = new HashSet<>();
          for (int old = 0; old < 2; old++) {
            Ground road = new Ground(wide, 40, 100 * old, 0);
            String name = pack.piece(Use.STREET, road).orElseThrow();
            for (var b :
                pack.lay(name, road, pack.palette(road.seed(), Eras.MIDDLE), new Builder(blocks)).blocks().entrySet()) {
              // Curbs and what lies on the road are lower than this, and lights go out with age.
              if (b.getKey().getY() < 2 || b.getValue().isAir()) continue;
              if (old == 0 && b.getValue().getLightEmission() == 0) built.add(b.getKey());
              if (!built.contains(b.getKey())) continue;
              stones[old]++;
              tops[old] = Math.max(tops[old], b.getKey().getY());
            }
          }
          String what =
              pack.draft().name() + " " + wide + " wide: " + stones[0] + " blocks, then " + stones[1];
          if (tops[0] < 3) continue;
          for (int old = 0; old < 2; old++) all[old] += stones[old];
          t.assertTrue(stones[1] > 0.6 * stones[0], what);
          t.assertTrue(
              tops[1] >= tops[0] - 2, what + ", from " + tops[0] + " to " + tops[1] + " high");
        }
        t.assertTrue(
            all[1] < 0.98 * all[0], pack.draft().name() + ": " + all[0] + ", then " + all[1]);
      }
    t.succeed();
  }

  /** Nothing on a road floats over a hole in it. */
  @GameTest
  public void nothingFloatsOverAHoleInARoad(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    int holes = 0;
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (var tier : SettingsLoader.worldLayout().tiers())
          for (int seed = 0; seed < 5; seed++) {
            Ground road = new Ground(BlockGrid.edge(tier.width()), 40, 100, seed);
            String name = pack.piece(Use.STREET, road).orElseThrow();
            var laid = pack.lay(name, road, pack.palette(road.seed(), Eras.MIDDLE), new Builder(blocks)).blocks();
            for (var b : laid.entrySet()) {
              if (b.getKey().getY() != -1 || !b.getValue().hasProperty(SlabBlock.TYPE)) continue;
              if (b.getValue().getValue(SlabBlock.TYPE) != SlabType.BOTTOM) continue;
              holes++;
              BlockState over = laid.get(b.getKey().above());
              t.assertTrue(
                  over == null || over.isAir() || over.is(Blocks.LIGHT),
                  pack.draft().name() + " has " + over + " over a hole at " + b.getKey());
            }
          }
    t.assertTrue(holes > 100, "only " + holes + " holes");
    t.succeed();
  }

  /** You can walk under it, and what holds the gem never cuts into it. */
  @GameTest
  public void everyMainGateHoldsTheGem(GameTestHelper t) {
    GemLook gem = SettingsLoader.gem();
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (var tier : SettingsLoader.worldLayout().tiers()) {
          int wide = BlockGrid.edge(tier.width());
          Ground road = new Ground(wide, 40, 0, 0);
          String name = pack.piece(Use.MAIN, road).orElse(null);
          String what = pack.draft().name() + " " + wide + " wide";
          t.assertTrue(name != null, what + " has no gate for the main street");
          BuildingPack.Entrance e = pack.entrance(name, road);
          double radius = gem.radius(wide);
          double middle = e.high() + wide * gem.lift() + radius;
          pack.lay(name, road, pack.palette(road.seed(), Eras.MIDDLE), new Builder(blocks))
              .blocks()
              .forEach(
                  (p, state) -> {
                    if (state.isAir() || road.deep() - p.getZ() > e.deep()) return;
                    double off = Math.hypot(p.getX() + 0.5 - wide / 2.0, road.deep() - p.getZ() - 0.5 - e.top());
                    boolean inside = off + Math.abs(p.getY() + 0.5 - middle) < radius;
                    t.assertTrue(!inside, what + " cuts into the gem at " + p);
                    boolean way = p.getX() == wide / 2 && p.getY() >= 0 && p.getY() < 3;
                    t.assertTrue(!way || BuildingPack.low(state), what + " can't be walked through at " + p);
                  });
        }
    t.succeed();
  }

  @GameTest
  public void aCityOfBrokenBuildingsStillGetsDrawn(GameTestHelper t) {
    Packs good = packs(t);
    Packs bad =
        new Packs(
            good.styles().stream()
                .map(s -> s.stream().map(CityBuildingsGameTest::broken).toList())
                .toList());
    City city = TestCities.build("broken", "weighted-200");
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    CityDrawing drawing = CityDrawing.of(city, bad, new Builder(blocks), t.getLevel().registryAccess());
    t.assertTrue(
        city.buildings().stream().noneMatch(drawing.buildings()::has), "the buildings aren't bad");
    t.assertTrue(drawn(drawing) > 0, "nothing was drawn");
    t.succeed();
  }

  /** Without a builder, everything a pack draws fails when its chunk is made. */
  @GameTest
  public void aCityWhoseDrawingsAllFailStillHasItsGround(GameTestHelper t) {
    int before = Safely.failures();
    City city = TestCities.build("unmade", "one-file");
    t.assertTrue(drawn(CityDrawing.of(city, packs(t), null, t.getLevel().registryAccess())) > 0, "nothing was drawn");
    t.assertTrue(Safely.failures() > before, "nothing failed");
    t.succeed();
  }

  /** The game only finds out it lacks a particle or a piece of music once it would show it. */
  @GameTest
  public void theGameHasEverythingInTheAir(GameTestHelper t) {
    int found = 0;
    for (var style : packs(t).styles())
      for (BuildingPack pack : style) {
        Air air = pack.draft().air();
        air.drifts().forEach(d -> AirNames.particle(d.particle()));
        if (!air.music().isBlank()) AirNames.sound(air.music());
        if (!air.arrival().sound().isBlank()) AirNames.sound(air.arrival().sound());
        for (Air.Touch touch : air.touches()) {
          AirNames.blocks(touch.blocks());
          if (!touch.sound().isBlank()) AirNames.sound(touch.sound());
          if (!touch.particle().isBlank()) AirNames.particle(touch.particle());
        }
        found += air.drifts().size();
      }
    t.assertTrue(found > 0, "no pack has anything in its air");
    t.succeed();
  }

  /** Whatever a pack says a building has for sure, on a ruin. */
  @GameTest
  public void everyWornBuildingHasWhatItsPackPromises(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    Builder builder = new Builder(blocks);
    List<String> without = new ArrayList<>();
    int made = 0;
    for (var style : packs(t).styles())
      for (BuildingPack pack : style)
        for (String palette : pack.draft().palettes())
          for (String label : pack.draft().rows(palette, PackDraft.Rows.LABELS)) {
            if (!pack.draft().sure(palette, label)) continue;
            for (int plot : List.of(9, 13, 20, 40))
              for (int floors : List.of(1, 2, 6)) {
                var w = new BuildingPack.Wanted(plot, floors, "red", 100, plot + floors);
                for (String name : pack.fitting(w)) {
                  var all = pack.make(w, name, Optional.of(palette), builder).blocks();
                  String is = new Palette(pack.draft(), palette, "red", 100).first(label, 1).orElseThrow();
                  Block promised = blocks.getOrThrow(
                      ResourceKey.create(Registries.BLOCK, Identifier.parse(is))).value();
                  made++;
                  if (all.values().stream().noneMatch(s -> s.is(promised)))
                    without.add(name + " " + plot + "x" + floors);
                }
              }
          }
    t.assertTrue(made > 0, "no pack promises anything");
    t.assertTrue(without.isEmpty(), without.size() + " of " + made + " without: " + without);
    t.succeed();
  }

  /** Failures are left out of a city quietly, so this looks for any. */
  @GameTest
  public void nothingInOurCitiesFails(GameTestHelper t) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    for (String repo : List.of("one-file", "edge-files", "weighted-200")) {
      int before = Safely.failures();
      drawn(
          CityDrawing.of(
              TestCities.build("whole", repo), packs(t), new Builder(blocks),
              t.getLevel().registryAccess()));
      t.assertTrue(Safely.failures() == before, "something in " + repo + " failed: see the log");
    }
    t.succeed();
  }

  /** Past its entrance and before its end, a street has room to walk and no bed without plants. */
  @GameTest
  public void everyStreetHasRoomToWalk(GameTestHelper t) {
    StreetLook look = SettingsLoader.streetLook();
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    int rows = 0;
    for (String repo : List.of("edge-files", "weighted-200")) {
      City city = TestCities.build("whole", repo);
      Packs packs = packs(t);
      var gates = CityStreets.gates(city, packs);
      var drawing =
          CityDrawing.of(city, packs, new Builder(blocks), t.getLevel().registryAccess());
      Map<BlockPos, BlockState> laid = new HashMap<>();
      drawing.streets().all().forEach(s -> laid.put(s.at(), s.state()));
      for (StreetPlan p : StreetPlan.of(city)) {
        Turned road = new Turned(p.road(), p.entrance());
        int gate = new Turned(gates.get(p.street().path()), p.entrance()).deep();
        for (int z = END; z < road.deep() - gate; z++) {
          int most = 0;
          int free = 0;
          for (int x = 1; x < road.wide() - 1; x++) {
            BlockPos at = road.place(new BlockPos(x, CityBuildings.STREET, z));
            var state = laid.get(at);
            boolean clear = state == null || state.isAir() || BuildingPack.low(state);
            free = clear ? free + 1 : 0;
            most = Math.max(most, free);
            boolean middle = Math.abs(x - road.wide() / 2) < road.wide() / 4;
            var under = laid.get(at.below());
            t.assertTrue(
                !middle || under == null || !under.is(Blocks.GRASS_BLOCK)
                    || state != null && !state.isAir(),
                repo + " has bare soil in " + p.street().path() + " at " + at);
          }
          t.assertTrue(
              most >= Math.min(look.clearWay(), road.wide() - 2),
              repo + " has only " + most + " free in " + p.street().path() + " at row " + z);
          rows++;
        }
      }
    }
    t.assertTrue(rows > 0, "no streets");
    t.succeed();
  }

  /** Bushes grow in the road and posts mark each door, however busy a street is. */
  @GameTest
  public void aStreetIsAsBusyAsAsked(GameTestHelper t) {
    City city = TestCities.build("whole", "weighted-200");
    Packs packs = packs(t);
    var gates = CityStreets.gates(city, packs);
    int last = 0;
    for (int busy : new int[] {0, 5, 18, 50}) {
      var laid = streets(t, city, packs, busy);
      int stands = 0;
      for (StreetPlan p : StreetPlan.of(city)) {
        Turned road = new Turned(p.road(), p.entrance());
        int gate = new Turned(gates.get(p.street().path()), p.entrance()).deep();
        for (int z = END; z < road.deep() - gate; z++)
          for (int x = 0; x < road.wide(); x++) {
            var state = laid.get(road.place(new BlockPos(x, CityBuildings.STREET, z)));
            if (!CityStreets.stops(state) || BuildingPack.low(state)) continue;
            stands++;
            boolean curb = x == 0 || x == road.wide() - 1;
            t.assertTrue(
                busy > 0 || curb || state.is(Blocks.AZALEA), state + " on an empty street");
          }
      }
      t.assertTrue(stands > last, "Nothing more at " + busy + ": " + stands + " after " + last);
      last = stands;
    }
    t.succeed();
  }

  /** What is on the streets of a city when its settings ask for them to be this busy. */
  private static Map<BlockPos, BlockState> streets(
      GameTestHelper t, City city, Packs packs, int busy) {
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    WorldSettings settings = WorldSettings.shipped();
    settings.set(new WorldSettings.Field("STREET_LOOK", "BUSY"), busy);
    Map<BlockPos, BlockState> laid = new HashMap<>();
    try {
      settings.use();
      CityDrawing.of(city, packs, new Builder(blocks), t.getLevel().registryAccess())
          .streets().all().forEach(s -> laid.put(s.at(), s.state()));
    } finally {
      WorldSettings.shipped().use();
    }
    return laid;
  }

  /** The old go to what was left alone the longest, all others to what was edited last. */
  @GameTest
  public void whoeverWasLeftAloneOrEditedLastWinsATie(GameTestHelper t) {
    City city = TestCities.read("ties", TIES);
    var blocks = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    var drawing =
        CityDrawing.of(city, packs(t), new Builder(blocks), t.getLevel().registryAccess());
    Map<CityIcons.Kind, String> found = new TreeMap<>();
    for (CityIcons.Find f : Discoveries.of(drawing)) {
      city.buildings().stream()
          .filter(b -> b.base().equals(f.at())).forEach(b -> found.put(f.kind(), b.path()));
      city.trees().stream()
          .filter(c -> CityMap.Tree.crown(c).equals(f.at()))
          .forEach(c -> found.put(f.kind(), c.commit().subject()));
    }
    var wanted =
        Map.of(
            CityIcons.Kind.OLDEST, "root/b-old.txt", CityIcons.Kind.LONGEST, "root/c-new.txt",
            CityIcons.Kind.BIGGEST_FILE, "root/c-new.txt",
            CityIcons.Kind.LATEST, "root/a-new.txt", CityIcons.Kind.FIRST_COMMIT, "a",
            CityIcons.Kind.LAST_COMMIT, "b", CityIcons.Kind.BIGGEST_COMMIT, "b");
    wanted.forEach(
        (kind, name) ->
            t.assertTrue(name.equals(found.get(kind)), kind + " went to " + found.get(kind)));
    t.succeed();
  }

  /** How many blocks the whole city has. */
  private static int drawn(CityDrawing drawing) {
    int[] out = {0};
    Set<Long> chunks = new HashSet<>();
    for (var b : drawing.city().buildings())
      for (int x = b.base().minX() - 16; x < b.base().maxX() + 32; x += 16)
        for (int z = b.base().minZ() - 16; z < b.base().maxZ() + 32; z += 16)
          if (chunks.add(ChunkPos.pack(x >> 4, z >> 4)))
            drawing.draw(x >> 4, z >> 4, (at, state) -> out[0]++);
    return out[0];
  }

  private static BuildingPack broken(BuildingPack pack) {
    Map<String, Building> out = new TreeMap<>();
    pack.buildings()
        .forEach(
            (name, b) -> {
              var blocks = new LinkedHashMap<>(b.blocks());
              blocks.put(new BlockPos(-1, 0, 0), Blocks.STONE.defaultBlockState());
              out.put(name, new Building(b.size(), b.ground(), blocks, b.marks(), b.about()));
            });
    return new BuildingPack(out, pack.draft());
  }
}
