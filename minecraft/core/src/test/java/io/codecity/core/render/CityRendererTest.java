package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityStreet;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.Kind;
import io.codecity.core.facts.Work;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CityRendererTest {
  private static final int HALO = 6;
  private static final Waters.Bed BED =
      new Waters.Bed(
          2, List.of("minecraft:pond_shore"), List.of("minecraft:pond_shallow"),
          List.of("minecraft:pond_middle"), List.of("minecraft:pond_deep"));
  private static final List<String> ROCKS =
      List.of("minecraft:rock_0", "minecraft:rock_1", "minecraft:rock_2", "minecraft:rock_3");
  private static final Island.Ground GROUND =
      new Island.Ground(
          ROCKS, List.of(), List.of("minecraft:soil"), List.of("minecraft:wet_soil"),
          List.of("minecraft:forest_soil"), List.of("minecraft:gem"), 1, 0.3, 1);
  private static final Plains.Land LAND =
      new Plains.Land(
          2, 0.25, List.of(),
          new Island.Look(
              true, 0.3, 0.12, 1.2, 0.7, 0.025, 1, GROUND, 1, 0.65, 0.5, 3, 0.3, 0.16, 0.02, 13),
          new Waters.Look(0.12, 2, 0.12, 4, 0.3, 0.8, BED),
          new Cover.Look(
              1.6, 1, 1, 1, 60, 2, 5, 0.55),
          new Benches.Look(10));
  private static final Plains.Land ENDLESS =
      new Plains.Land(
          2, 0.25, List.of(), Island.Look.NONE,
          Waters.Look.NONE, Cover.Look.NONE, Benches.Look.NONE);
  /** Steep steps, so anything that isn't brought level shows. */
  private static final Plains.Shape HILLS =
      (cx, cz) -> {
        double[] out = new double[256];
        Arrays.fill(out, 8 * (Math.floorMod(cx + cz, 3) - 1));
        return out;
      };

  private static final TreeLook LOOK = SettingsLoader.trees();

  /** Everything lower is stone, too much of it to keep for a whole city. */
  private static final int DEEP = -12;

  private static final BlockRect PLAZA = new BlockRect(-56, -24, 0, 24);
  private static final String WALL = "minecraft:orange_terracotta";
  private static final String ROAD = "minecraft:gray_concrete";

  private record Pos(int x, int y, int z) {}

  private static City city(List<CityBuilding> buildings, List<CityStreet> streets) {
    BlockRect bounds = PLAZA;
    for (CityBuilding b : buildings) bounds = bounds.union(b.base());
    for (CityStreet s : streets) bounds = bounds.union(s.base());
    RepoAddress repo = new RepoAddress("https://github.com/a/b", null);
    Facts none = Facts.none("a/b");
    Map<String, FileFacts> files = new HashMap<>();
    for (CityBuilding b : buildings) files.put(b.path(), file(b));
    Facts facts =
        new Facts(
            none.repo(), 0, none.styles(), files, none.folders(), none.commits(), none.people(),
            none.landmarks(), none.amounts());
    return new City(repo, facts, buildings, streets, PLAZA, bounds, List.of());
  }

  /** One as worn as can be. */
  private static FileFacts file(CityBuilding b) {
    return new FileFacts(
        b.path(), b.height() == 0 ? Kind.EMPTY : Kind.TEXT, "document", "orange", null, null, null,
        null, null, new Work(null, 0, 0, 0, 1, null, null));
  }

  private static CityBuilding building(BlockRect base, int height, Facing door) {
    return new CityBuilding("f", base, height, door);
  }

  /** Draws every chunk touching the area, checking each stays inside itself and paints once. */
  private static Map<Pos, String> draw(CityRenderer r, BlockRect area) {
    Map<Pos, String> out = new HashMap<>();
    for (int cx = area.minX() >> 4; cx <= (area.maxX() - 1) >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= (area.maxZ() - 1) >> 4; cz++) {
        int chunkX = cx;
        int chunkZ = cz;
        r.renderChunk(
            cx,
            cz,
            (x, y, z, block) -> {
              assertEquals(chunkX, x >> 4);
              assertEquals(chunkZ, z >> 4);
              assertTrue(y >= Island.LOWEST && y <= 895, "y " + y);
              if (y < DEEP && y != CityRenderer.BOTTOM) return;
              assertNull(out.put(new Pos(x, y, z), block), "painted twice");
            });
      }
    }
    return out;
  }

  private static Map<Pos, String> draw(City c) {
    return draw(new CityRenderer(c, HALO, LAND, HILLS, LOOK, b -> true), c.bounds().grow(80));
  }

  @Test
  void sameAnswerEveryTime() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer one = new CityRenderer(c, HALO, LAND, HILLS, LOOK, b -> true);
    Map<Pos, String> first = draw(one, c.bounds());
    draw(one, new BlockRect(0, 0, 16, 16));
    assertEquals(first, draw(one, c.bounds()));
    assertEquals(first, draw(new CityRenderer(c, HALO, LAND, HILLS, LOOK, b -> true), c.bounds()));
  }

  @Test
  void realCitiesPaintOncePerBlock() {
    for (String name : List.of("one-file", "edge-files", "names", "weighted-200")) {
      City c = CityFactoryTest.city(name);
      Map<Pos, String> blocks = draw(c);
      for (CityBuilding b : c.buildings()) {
        BlockRect inside = b.base().grow(-3);
        if (inside.maxX() <= inside.minX() || inside.maxZ() <= inside.minZ()) continue;
        Pos corner = new Pos(inside.minX(), 1, inside.minZ());
        String color = c.file(b).color();
        List<String> walls = List.of(BuildingColors.vivid(color), BuildingColors.faded(color));
        if (c.file(b).isEmpty()) assertNull(blocks.get(corner), b.path());
        else assertTrue(walls.contains(blocks.get(corner)), b.path());
      }
    }
  }

  @Test
  void chunksJoinAcrossZero() {
    BlockRect base = new BlockRect(-10, 97, 10, 113);
    BlockRect shape = base.grow(-3);
    Map<Pos, String> blocks = draw(city(List.of(building(base, 8, Facing.EAST)), List.of()));
    for (int x = -12; x < 12; x++)
      for (int z = 96; z < 114; z++)
        for (int y = 3; y <= 9; y++) {
          boolean rim = shape.contains(x, z) && !shape.grow(-1).contains(x, z);
          boolean there = y < 8 ? rim : y == 8 && shape.contains(x, z);
          assertEquals(
              there ? WALL : null, blocks.get(new Pos(x, y, z)), x + "," + y + "," + z);
        }
  }

  @Test
  void whatCouldNotBeMadeIsFencedOff() {
    BlockRect base = new BlockRect(100, 100, 128, 128);
    Map<Pos, String> blocks = draw(city(List.of(building(base, 12, Facing.WEST)), List.of()));
    Set<String> used = new HashSet<>();
    for (int i = 100; i < 128; i++)
      for (int y = 1; y <= 2; y++)
        for (Pos p :
            List.of(
                new Pos(i, y, 100), new Pos(i, y, 127), new Pos(100, y, i), new Pos(127, y, i)))
          used.add(blocks.get(p));
    assertEquals(Set.of("minecraft:yellow_concrete", "minecraft:black_concrete"), used);
  }

  @Test
  void theWholeStreetIsRoad() {
    CityStreet main = street(".", new BlockRect(0, -10, 200, 10), Axis.X, 0);
    CityStreet side = street("a", new BlockRect(50, 0, 55, 100), Axis.Y, 1);
    Map<Pos, String> blocks = draw(city(List.of(), List.of(side, main)));
    for (CityStreet s : List.of(main, side))
      for (int x = s.base().minX(); x < s.base().maxX(); x++)
        for (int z = s.base().minZ(); z < s.base().maxZ(); z++)
          assertEquals(ROAD, blocks.get(new Pos(x, 0, z)));
    assertEquals("minecraft:black_concrete", blocks.get(new Pos(49, 0, 50)));
  }

  @Test
  void lotsHaveNoWalls() {
    BlockRect base = new BlockRect(100, 100, 106, 106);
    Map<Pos, String> blocks = draw(city(List.of(building(base, 0, Facing.WEST)), List.of()));
    for (int y = 1; y < 12; y++) assertNull(blocks.get(new Pos(103, y, 103)));
    assertEquals("minecraft:coarse_dirt", blocks.get(new Pos(103, 0, 103)));
  }

  @Test
  void groundInLayers() {
    City c = city(List.of(), List.of());
    CityRenderer r = new CityRenderer(c, HALO, ENDLESS, Plains.Shape.FLAT, LOOK, b -> true);
    Map<Pos, String> blocks = draw(r, c.bounds().grow(80));
    assertEquals("minecraft:smooth_stone", blocks.get(new Pos(-56, 0, -24)));
    assertEquals("minecraft:black_concrete", blocks.get(new Pos(-62, 0, 0)));
    assertEquals("minecraft:grass_block", blocks.get(new Pos(-63, 0, 0)));
    assertEquals("minecraft:dirt", blocks.get(new Pos(-56, -3, 0)));
    assertEquals("minecraft:stone", blocks.get(new Pos(-56, -4, 0)));
    assertEquals("minecraft:bedrock", blocks.get(new Pos(-56, CityRenderer.BOTTOM, 0)));
  }

  @Test
  void withoutAHaloNothingIsPaved() {
    City c = CityFactoryTest.city("edge-files");
    Map<Pos, String> blocks = draw(new CityRenderer(c, 0, LAND, HILLS, LOOK, b -> false), c.bounds());
    assertFalse(blocks.containsValue("minecraft:black_concrete"));
  }

  @Test
  void everythingBuiltStandsOnLevelGround() {
    City c = CityFactoryTest.city("edge-files");
    Map<Pos, String> blocks = draw(c);
    List<BlockRect> built = new ArrayList<>(List.of(c.plaza()));
    c.streets().forEach(s -> built.add(s.base()));
    c.buildings().forEach(b -> built.add(b.base()));
    for (BlockRect r : built)
      for (int x = r.minX() - LAND.level(); x < r.maxX() + LAND.level(); x++)
        for (int z = r.minZ() - LAND.level(); z < r.maxZ() + LAND.level(); z++) {
          String top = blocks.get(new Pos(x, 0, z));
          assertTrue(top != null, "Nothing at " + x + "," + z);
        }
  }

  @Test
  void theLandIsLevelBesideBuildingsAndItsOwnFartherOut() {
    BlockRect built = new BlockRect(0, 0, 30, 30);
    Plains plains = new Plains(LAND, HILLS);
    int before = 0;
    for (int out = 0; out <= LAND.reach(8) + 5; out++) {
      int here = plains.height(29 + out, 15, 8, List.of(built));
      if (out <= LAND.level()) assertEquals(0, here);
      assertTrue(here >= before && here - before <= 1, "a step from " + before + " to " + here);
      double most = Math.max(0, out - LAND.level()) * LAND.slope();
      assertTrue(here <= most + 0.5, here + " high " + out + " blocks out");
      before = here;
    }
    assertEquals(8, before);
    assertEquals(-8, plains.height(500, 500, -8, List.of(built)));
  }

  @Test
  void theLandIsAllGrassWithNoLakes() {
    CityRenderer r = new CityRenderer(city(List.of(), List.of()), HALO, ENDLESS, HILLS, LOOK, b -> true);
    Map<Pos, String> blocks = draw(r, new BlockRect(-600, 200, 600, 1000));
    assertEquals(
        Set.of("minecraft:grass_block", "minecraft:dirt", "minecraft:stone", "minecraft:bedrock"),
        new HashSet<>(blocks.values()));
  }

  @Test
  void theLandNeverEnds() {
    CityRenderer r = new CityRenderer(city(List.of(), List.of()), HALO, ENDLESS, HILLS, LOOK, b -> true);
    assertFalse(draw(r, new BlockRect(29_000_000, 0, 29_000_016, 16)).isEmpty());
  }

  /** Every block of an island, one after another, as all at once are too many to keep. */
  private static void each(CityRenderer r, BiConsumer<Pos, String> use) {
    BlockRect area = r.land().grow(16);
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++)
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++)
        r.renderChunk(cx, cz, (x, y, z, block) -> use.accept(new Pos(x, y, z), block));
  }

  /** Water falls past the edge, and what ends it and lights its mist is around that. */
  private static boolean isPast(String block) {
    return block.startsWith("minecraft:water")
        || block.startsWith("minecraft:light[")
        || block.equals("minecraft:structure_void");
  }

  @Test
  void anIslandEndsPastTheLastTreeAndHasNoHoles() {
    City bare = CityFactoryTest.city("edge-files");
    CityTree tree =
        new CityTree(
            bare.bounds().maxX() + 90, bare.bounds().minZ() - 60, 30, 28, 0.9, 4, "abc123");
    City c =
        new City(
            bare.repo(), bare.facts(), bare.buildings(), bare.streets(), bare.plaza(),
            bare.bounds(), List.of(tree));
    CityRenderer r = new CityRenderer(c, 0, LAND, Plains.Shape.FLAT, LOOK, b -> true);
    BlockRect land = r.land();
    Set<Pos> blocks = new HashSet<>();
    each(
        r,
        (p, block) -> {
          boolean past = isPast(block);
          assertTrue(past || land.contains(p.x, p.z), "land outside its bounds at " + p);
          if (p.y == 0 && (!past || block.equals("minecraft:water"))) blocks.add(p);
        });
    Set<Integer> skies = new HashSet<>();
    int half = (int) (tree.width() / 2);
    for (int x = tree.x() - half; x <= tree.x() + half; x++)
      for (int z = tree.z() - half; z <= tree.z() + half; z++)
        assertTrue(blocks.contains(new Pos(x, 0, z)), "no land under the tree at " + x + "," + z);
    for (int z = land.minZ(); z < land.maxZ(); z++) {
      int edges = 0;
      for (int x = land.minX() - 32; x < land.maxX() + 32; x++) {
        boolean here = blocks.contains(new Pos(x, 0, z));
        if (here != blocks.contains(new Pos(x - 1, 0, z))) edges++;
        if (!here) skies.add(x);
      }
      assertTrue(edges <= 4, edges + " edges along " + z);
    }
    assertTrue(skies.contains(land.minX() - 1) && skies.contains(land.maxX()), "it never ends");
  }

  @Test
  void anIslandIsDeepestInItsMiddle() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, Plains.Shape.FLAT, LOOK, b -> true);
    BlockRect land = r.land();
    Map<Integer, Integer> low = new HashMap<>();
    int z = (land.minZ() + land.maxZ()) / 2;
    each(
        r,
        (p, block) -> {
          if (p.z == z && !isPast(block)) low.merge(p.x, p.y, Math::min);
        });
    int middle = low.get((land.minX() + land.maxX()) / 2);
    int edge = low.get(low.keySet().stream().min(Integer::compare).orElseThrow());
    assertTrue(middle < 3 * edge, middle + " in the middle and " + edge + " at the edge");
  }

  @Test
  void anIslandIsSmoothFromBelowAndChangesInLayers() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    Map<Pos, Integer> low = new HashMap<>();
    Map<String, List<Integer>> deep = new HashMap<>();
    each(
        r,
        (p, block) -> {
          if (!ROCKS.contains(block)) return;
          low.merge(new Pos(p.x, 0, p.z), p.y, Math::min);
          deep.computeIfAbsent(block, k -> new ArrayList<>()).add(p.y);
        });
    for (int i = 1; i < ROCKS.size(); i++)
      assertTrue(average(deep.get(ROCKS.get(i))) < average(deep.get(ROCKS.get(i - 1))));
    long bumps =
        low.entrySet().stream()
            .filter(
                e -> {
                  Pos p = e.getKey();
                  Integer west = low.get(new Pos(p.x - 4, 0, p.z));
                  Integer east = low.get(new Pos(p.x + 4, 0, p.z));
                  return west != null && east != null
                      && e.getValue() < Math.min(west, east) - 2;
                })
            .count();
    assertTrue(bumps < low.size() / 100, bumps + " bumps in " + low.size());
  }

  @Test
  void everyRepoHasCrystalsAndGemsOfItsOwn() {
    City c = CityFactoryTest.city("edge-files");
    List<BlockRect> on = List.of(c.plaza(), c.bounds());
    Map<Pos, String> one = under(new Island(on, LAND.island(), ROLLING, 1));
    assertEquals(one, under(new Island(on, LAND.island(), ROLLING, 1)));
    Map<Pos, String> two = under(new Island(on, LAND.island(), ROLLING, 2));
    for (String kind : List.of("minecraft:amethyst_block", "minecraft:gem")) {
      Set<Pos> here = of(one, kind);
      assertFalse(here.isEmpty(), "no " + kind);
      assertNotEquals(here, of(two, kind), kind);
    }
  }

  private static Set<Pos> of(Map<Pos, String> blocks, String kind) {
    return blocks.entrySet().stream()
        .filter(e -> e.getValue().equals(kind)).map(Map.Entry::getKey).collect(Collectors.toSet());
  }

  private static Map<Pos, String> under(Island island) {
    Map<Pos, String> out = new HashMap<>();
    BlockRect all = island.bounds();
    for (int x = all.minX(); x < all.maxX(); x++)
      for (int z = all.minZ(); z < all.maxZ(); z++)
        if (island.has(x, z))
          island.under(
              x, 0, z, Island.Above.MEADOW,
              (atX, y, atZ, block) -> out.put(new Pos(atX, y, atZ), block));
    return out;
  }

  @Test
  void anIslandHasGems() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    Map<Pos, String> last = new HashMap<>();
    each(r, last::put);
    assertTrue(last.containsValue("minecraft:gem"));
  }

  /** Rolling land that is different everywhere, as a real city's is. */
  private static final Plains.Shape ROLLING =
      new Plains.Shape() {
        @Override
        public double[] heights(int chunkX, int chunkZ) {
          double[] out = new double[256];
          for (int i = 0; i < out.length; i++)
            out[i] = 6 * wave(0, 40, chunkX * 16 + i % 16, chunkZ * 16 + i / 16);
          return out;
        }

        @Override
        public double wave(int kind, double across, double x, double z) {
          return Math.sin(3 * x / across + kind) * Math.cos(3 * z / across - kind);
        }
      };

  /** The game moves any water that has air beside or under it. */
  @Test
  void waterLiesStillOutsideTheCityAndFallsOffTheEdge() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    Map<Pos, String> water = new HashMap<>();
    each(
        r,
        (p, block) -> {
          if (block.startsWith("minecraft:water")) water.put(p, block);
        });
    Set<Pos> closed = new HashSet<>();
    water.forEach(
        (p, block) -> {
          for (CityStreet s : c.streets()) assertTrue(s.base().distance(p.x, p.z) >= 4, "by a street");
          for (CityBuilding b : c.buildings())
            assertTrue(b.base().distance(p.x, p.z) >= 4, "by a house");
          Pos below = new Pos(p.x, p.y - 1, p.z);
          closed.add(below);
          // Falling water with more of it below only goes down.
          if (!block.equals("minecraft:water") && water.containsKey(below)) return;
          for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            closed.add(new Pos(p.x + side[0], p.y, p.z + side[1]));
        });
    each(r, (p, block) -> closed.remove(p));
    assertEquals(Set.of(), closed);
    long still = water.values().stream().filter("minecraft:water"::equals).count();
    long falls = water.values().stream().filter("minecraft:water[level=1]"::equals).count();
    assertTrue(still > 40 && falls > 2, still + " blocks of water, " + falls + " columns falling");
  }

  @Test
  void lakesAtTheEdgeFallOffIt() {
    City c = CityFactoryTest.city("edge-files");
    int one = falls(c, new Waters.Look(0.12, 1, 0.12, 4, 0.3, 0.8, BED));
    int two = falls(c, new Waters.Look(0.12, 2, 0.12, 4, 0.3, 0.8, BED));
    assertTrue(one > 0 && two > one, one + " with one gap, " + two + " with two");
  }

  @Test
  void asMuchOfTheLandIsWaterAsAskedFor() {
    for (String name : List.of("edge-files", "nested-600", "weighted-2000")) {
      City c = CityFactoryTest.city(name);
      for (double share : new double[] {0, 0.05, 0.1}) {
        Plains.Land land =
            new Plains.Land(
                LAND.level(), LAND.slope(), LAND.kept(), LAND.island(),
                new Waters.Look(share, 2, 0.12, 4, 0.3, 0.8, BED), LAND.cover(), Benches.Look.NONE);
        CityRenderer r = new CityRenderer(c, 0, land, ROLLING, LOOK, b -> true);
        double water = r.water().stream().mapToDouble(BlockRect::area).sum();
        Island on = new Island(List.of(c.plaza(), c.bounds()), LAND.island(), ROLLING, c.seed());
        double is = water / on.open(4).area();
        assertTrue(Math.abs(is - share) <= share / 3, name + " at " + share + " has " + is);
      }
    }
  }

  private static int falls(City c, Waters.Look water) {
    Plains.Land land =
        new Plains.Land(
            LAND.level(), LAND.slope(), LAND.kept(), LAND.island(), water, LAND.cover(),
            LAND.benches());
    CityRenderer r = new CityRenderer(c, 0, land, ROLLING, LOOK, b -> true);
    assertFalse(r.water().isEmpty());
    return r.falls().stream().mapToInt(f -> (int) f.area()).sum();
  }

  @Test
  void pondsHaveAMuddyShoreAndABedThatGetsDeeper() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    double most = (1 + LAND.water().uneven()) * (BED.shore() + LAND.cover().soft() / 2);
    List<Double> shore = new ArrayList<>();
    Map<String, List<Integer>> found = new HashMap<>();
    each(
        r,
        (p, block) -> {
          double away = r.pond(p.x, p.z);
          if (BED.beside().contains(block)) {
            assertTrue(away > 0 && away <= most, "shore at " + away);
            shore.add(away);
          }
          else if (block.startsWith("minecraft:pond_")) assertEquals(0, away);
          else return;
          found.computeIfAbsent(block, b -> new ArrayList<>()).add(p.y);
        });
    assertEquals(4, found.size(), found.keySet().toString());
    double usual = shore.stream().mapToDouble(d -> d).average().orElseThrow();
    assertTrue(usual <= BED.shore(), "its shore is mostly " + usual + " out");
  }

  @Test
  void theGroundAroundAPondChangesInOrder() {
    City c = CityFactoryTest.city("edge-files");
    List<String> bands = List.of("minecraft:band_0", "minecraft:band_1", "minecraft:band_2");
    Waters.Bed wide = new Waters.Bed(12, bands, BED.shallow(), BED.middle(), BED.deep());
    Plains.Land land =
        new Plains.Land(
            LAND.level(), LAND.slope(), LAND.kept(), LAND.island(),
            new Waters.Look(0.12, 2, 0.12, 4, 0.3, 0.8, wide), LAND.cover(), LAND.benches());
    CityRenderer r = new CityRenderer(c, 0, land, ROLLING, LOOK, b -> true);
    Map<Pos, Integer> at = new HashMap<>();
    each(
        r,
        (p, block) -> {
          if (bands.contains(block)) at.put(new Pos(p.x, 0, p.z), bands.indexOf(block));
        });
    Set<Integer> found = new HashSet<>(at.values());
    assertEquals(Set.of(0, 1, 2), found);
    long skips =
        at.entrySet().stream()
            .filter(
                e -> {
                  Integer beside = at.get(new Pos(e.getKey().x + 1, 0, e.getKey().z));
                  return beside != null && Math.abs(beside - e.getValue()) > 1;
                })
            .count();
    assertTrue(skips < at.size() / 100, skips + " skips in " + at.size());
  }

  @Test
  void benchesStandOnLevelLandApartFromEachOther() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    List<Benches.Bench> benches = r.benches();
    assertTrue(benches.size() > 3, benches.size() + " benches");
    Map<Pos, String> land = new HashMap<>();
    each(r, land::put);
    for (Benches.Bench b : benches) {
      for (int x = b.x() - 1; x <= b.x() + 1; x++)
        for (int z = b.z() - 1; z <= b.z() + 1; z++) {
          String under = land.get(new Pos(x, b.y() - 1, z));
          assertTrue(under != null && !under.startsWith("minecraft:water"), b + " on " + under);
          assertNull(land.get(new Pos(x, b.y(), z)), b + " is in something");
        }
      for (Benches.Bench other : benches)
        assertTrue(b == other || Math.hypot(b.x() - other.x(), b.z() - other.z()) >= 10);
    }
  }

  @Test
  void theGroundFollowsTheLand() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, ROLLING, LOOK, b -> true);
    Map<String, List<Integer>> heights = new HashMap<>();
    each(r, (p, block) -> {
          if (block.equals(Cover.TEAL) || block.equals(Cover.VIOLET))
            heights.computeIfAbsent(block, k -> new ArrayList<>()).add(p.y);
        });
    assertEquals(2, heights.size());
    assertTrue(average(heights.get(Cover.TEAL)) < average(heights.get(Cover.VIOLET)));
  }

  private static double average(List<Integer> of) {
    return of.stream().mapToInt(i -> i).average().orElseThrow();
  }

  /** On hills, across chunks and beside a street, a tree is whole and hangs over nothing built. */
  @Test
  void treesStandOnTheGroundAndNeverOverTheCity() {
    CityStreet road = street("root", new BlockRect(-4, -200, 4, 0), Axis.Y, 0);
    City bare = city(List.of(), List.of(road));
    for (int x : new int[] {12, 90}) {
      CityTree tree = new CityTree(x, -100, 30, 28, 0.95, 4.3, "abc123");
      City c =
          new City(
              bare.repo(), bare.facts(), bare.buildings(), bare.streets(), bare.plaza(),
              bare.bounds(), List.of(tree));
      CityRenderer r = new CityRenderer(c, 0, ENDLESS, HILLS, LOOK, b -> true);
      BlockRect area = new BlockRect(x - 48, -148, x + 48, -52);
      Map<Pos, String> with = draw(r, area);
      Map<Pos, String> without =
          draw(new CityRenderer(bare, 0, ENDLESS, HILLS, LOOK, b -> true), area);
      with.keySet().removeAll(without.keySet());
      assertTrue(with.size() > 500, "only " + with.size() + " blocks");
      for (Pos p : with.keySet())
        assertFalse(road.base().contains(p.x, p.z), "over the street");
      int low =
          with.keySet().stream()
              .filter(p -> p.x == x && p.z == -100)
              .mapToInt(Pos::y)
              .min()
              .orElseThrow();
      assertTrue(without.containsKey(new Pos(x, low - 1, -100)), "it floats");
    }
  }

  @Test
  void everyBlockIsNamespaced() {
    for (String block : draw(CityFactoryTest.city("edge-files")).values())
      assertTrue(block.startsWith("minecraft:"), block);
  }

  private static CityStreet street(String path, BlockRect base, Axis axis, int depth) {
    return new CityStreet(path, base, axis);
  }
}
