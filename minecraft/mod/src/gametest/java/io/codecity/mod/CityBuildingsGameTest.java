package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.Air;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.amount.Amount;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.StreetLook;
import io.codecity.core.settings.WorldSettings;
import io.codecity.mod.pack.AirNames;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack.Ground;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.Hung;
import io.codecity.mod.pack.Packs;
import io.codecity.mod.pack.Turned;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

public class CityBuildingsGameTest {
  private static final double HALFWAY = Amount.MIDDLE.share();
  private static final int WIDEST = 48;
  private static final int TALLEST = 32;
  /** Deeper than what closes a street. */
  private static final int END = 6;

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
              Ground road = new Ground(wide, 40, age / 100.0, seed);
              String name = pack.piece(Use.STREET, road).orElse(null);
              if (name == null) continue;
              var laid = pack.lay(name, road, pack.palette(road.seed(), HALFWAY), new Builder(blocks)).blocks();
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
            Ground road = new Ground(wide, 40, 1, tall, new Amount(tall / 10.0));
            String name = pack.piece(Use.STREET, road).orElseThrow();
            String what = pack.draft().name() + " " + name + " at " + tall;
            BuildingPack.Entrance e = pack.entrance(name, road);
            t.assertTrue(e.high() >= before, what + " is lower than the one before");
            before = e.high();
            pack.lay(name, road, pack.palette(road.seed(), HALFWAY), new Builder(blocks))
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
            Wanted w = new Wanted(plot, floors, "red", age / 100.0, plot + floors);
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

  /** Nobody sees how a window is lit: where a pane or the wall beside it fell, its light is out. */
  @GameTest
  public void noLightShowsThroughAHole(GameTestHelper t) {
    Builder builder = new Builder(t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
    // What is behind the glass from new to dim.
    Set<BlockState> glows = new HashSet<>();
    for (Block b :
        List.of(
            Blocks.PEARLESCENT_FROGLIGHT, Blocks.CONCRETE.gray(), Blocks.CONCRETE.lightGray()))
      glows.addAll(b.getStateDefinition().getPossibleStates());
    // Old enough for parts to fall, and young enough for most windows to be lit.
    double worn = (WearWords.WORN.from() + 1) / 2;
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (int plot = 8; plot <= WIDEST; plot += 8)
          for (int floors = 2; floors <= TALLEST; floors *= 2) {
            Wanted fresh = new Wanted(plot, floors, "red", 0, plot + floors);
            Wanted old = new Wanted(plot, floors, "red", worn, plot + floors);
            for (String name : pack.fitting(fresh)) {
              var colors = pack.palette(plot + floors, worn);
              var before = pack.make(fresh, name, colors, builder).blocks();
              var after = pack.make(old, name, colors, builder).blocks();
              Predicate<BlockPos> fell = p -> !isGone(before.get(p)) && isGone(after.get(p));
              before.forEach(
                  (p, lit) -> {
                    BlockState now = after.get(p);
                    if (!lit.is(Blocks.PEARLESCENT_FROGLIGHT) || !glows.contains(now)) return;
                    // Any other lamp is there to be seen.
                    if (Direction.stream().noneMatch(d -> isGlass(before.get(p.relative(d))))) return;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                      BlockPos pane = p.relative(d);
                      // A thin pane shrinks to half its width once nothing is beside it.
                      boolean half =
                          after.containsKey(pane)
                              && after.get(pane).getBlock() instanceof IronBarsBlock
                              && (fell.test(pane.relative(d.getClockWise()))
                                  || fell.test(pane.relative(d.getCounterClockWise())));
                      t.assertTrue(
                          !fell.test(pane) && !half,
                          pack.draft().name() + " " + name + " " + old + " shows " + now
                              + " at " + p + (half ? " beside half a pane" : " through a hole"));
                    }
                  });
            }
          }
    t.succeed();
  }

  /** A pane with nothing to reach on one side is only half as wide, and its light shows beside it. */
  @GameTest
  public void everyPaneCoversItsLight(GameTestHelper t) {
    Builder builder = new Builder(t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<String, String> half = new TreeMap<>();
    for (List<BuildingPack> style : packs(t).styles())
      for (BuildingPack pack : style)
        for (int plot = 8; plot <= WIDEST; plot += 5)
          for (int floors = 2; floors <= TALLEST; floors *= 2) {
            Wanted w = new Wanted(plot, floors, "red", 0, plot + floors);
            for (String name : pack.fitting(w)) {
              var blocks = pack.make(w, name, pack.palette(plot + floors, 0), builder).blocks();
              blocks.forEach(
                  (p, lit) -> {
                    if (!lit.is(Blocks.PEARLESCENT_FROGLIGHT)) return;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                      BlockPos pane = p.relative(d);
                      if (!isPane(blocks.get(pane))) continue;
                      if (!reaches(blocks, pane, d.getClockWise())
                          || !reaches(blocks, pane, d.getCounterClockWise()))
                        half.putIfAbsent(pack.draft().name() + " " + name, w + " at " + pane);
                    }
                  });
            }
          }
    t.assertTrue(half.isEmpty(), "half a pane in " + half);
    t.succeed();
  }

  private static boolean isPane(BlockState s) {
    return s != null && s.is(Blocks.STAINED_GLASS_PANE.red());
  }

  /** Whether a pane joins what is beside it on this side, as the game decides it. */
  private static boolean reaches(Map<BlockPos, BlockState> blocks, BlockPos pane, Direction side) {
    BlockState s = blocks.get(pane.relative(side));
    return s != null
        && ((IronBarsBlock) Blocks.STAINED_GLASS_PANE.red())
            .attachsTo(
                s, s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side.getOpposite()));
  }

  private static boolean isGlass(BlockState s) {
    return s != null
        && (s.is(Blocks.STAINED_GLASS.red()) || s.is(Blocks.STAINED_GLASS_PANE.red()));
  }

  private static boolean isGone(BlockState s) {
    return s == null || s.isAir();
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
            Ground road = new Ground(wide, 40, old, 0);
            String name = pack.piece(Use.STREET, road).orElseThrow();
            for (var b :
                pack.lay(name, road, pack.palette(road.seed(), HALFWAY), new Builder(blocks)).blocks().entrySet()) {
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
            Ground road = new Ground(BlockGrid.edge(tier.width()), 40, 1, seed);
            String name = pack.piece(Use.STREET, road).orElseThrow();
            var laid = pack.lay(name, road, pack.palette(road.seed(), HALFWAY), new Builder(blocks)).blocks();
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
          pack.lay(name, road, pack.palette(road.seed(), HALFWAY), new Builder(blocks))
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
            boolean bush = state.is(Blocks.AZALEA) || state.is(Blocks.FLOWERING_AZALEA);
            t.assertTrue(busy > 0 || curb || bush, state + " on an empty street");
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
