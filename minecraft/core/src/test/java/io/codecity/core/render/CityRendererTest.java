package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.FileFacts;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.scan.Commit;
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
import org.junit.jupiter.api.Test;

class CityRendererTest {
  private static final int HALO = 6;
  private static final Plains.Land LAND =
      new Plains.Land(2, 32, new Island.Look(true, 0.3, 0.12, 1.2, 0.7, 0.025, 0.35, 1, 0.12, 13));
  private static final Plains.Land ENDLESS =
      new Plains.Land(2, 32, new Island.Look(false, 0.3, 0, 1, 0, 0, 0, 0, 0, 0));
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
    return new City("a/b", repo, "sig", buildings, streets, PLAZA, bounds, List.of(), List.of());
  }

  private static CityBuilding building(BlockRect base, int height, Facing door) {
    return new CityBuilding(
        "f", base, height, door, "orange", 100, "document", height == 0, FileFacts.UNKNOWN);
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
      CityRenderer r = new CityRenderer(c, HALO, LAND, HILLS, LOOK, b -> true);
      assertTrue(r.palette().containsAll(blocks.values()), name);
      for (CityBuilding b : c.buildings()) {
        BlockRect inside = b.base().grow(-3);
        if (inside.maxX() <= inside.minX() || inside.maxZ() <= inside.minZ()) continue;
        Pos corner = new Pos(inside.minX(), 1, inside.minZ());
        assertEquals(b.lot() ? null : b.wall(), blocks.get(corner), b.path());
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
    for (int out = 0; out <= LAND.reach() + 5; out++) {
      int here = plains.height(29 + out, 15, 8, List.of(built));
      if (out <= LAND.level()) assertEquals(0, here);
      assertTrue(here >= before && here - before <= 1, "a step from " + before + " to " + here);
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

  /** What a column holds, from the top down, with nothing kept back. */
  private static Map<Pos, String> all(CityRenderer r, BlockRect area) {
    Map<Pos, String> out = new HashMap<>();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++)
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++)
        r.renderChunk(cx, cz, (x, y, z, block) -> out.put(new Pos(x, y, z), block));
    return out;
  }

  @Test
  void anIslandEndsPastTheLastTreeAndHasNoHoles() {
    City bare = CityFactoryTest.city("edge-files");
    Commit commit = new Commit("abc123", "2020-05-01", 3, "", List.of("Ada"), "Start");
    CityTree tree =
        new CityTree(bare.bounds().maxX() + 90, bare.bounds().minZ() - 60, 30, 28, 0.9, 4, commit);
    City c =
        new City(
            "a/b", bare.repo(), "sig", bare.buildings(), bare.streets(), bare.plaza(),
            bare.bounds(), List.of(tree), List.of());
    CityRenderer r = new CityRenderer(c, 0, LAND, Plains.Shape.FLAT, LOOK, b -> true);
    BlockRect land = r.land();
    Map<Pos, String> blocks = all(r, land.grow(32));
    Set<Integer> skies = new HashSet<>();
    int half = (int) (tree.width() / 2);
    for (int x = tree.x() - half; x <= tree.x() + half; x++)
      for (int z = tree.z() - half; z <= tree.z() + half; z++)
        assertTrue(blocks.containsKey(new Pos(x, 0, z)), "no land under the tree at " + x + "," + z);
    for (int z = land.minZ(); z < land.maxZ(); z++) {
      int edges = 0;
      for (int x = land.minX() - 32; x < land.maxX() + 32; x++) {
        boolean here = blocks.containsKey(new Pos(x, 0, z));
        if (here != blocks.containsKey(new Pos(x - 1, 0, z))) edges++;
        if (!here) skies.add(x);
      }
      assertTrue(edges <= 4, edges + " edges along " + z);
    }
    assertTrue(skies.contains(land.minX() - 1) && skies.contains(land.maxX()), "it never ends");
    for (Pos p : blocks.keySet())
      assertTrue(land.contains(p.x, p.z), "land outside its bounds at " + p);
  }

  @Test
  void anIslandIsDeepestInItsMiddle() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer r = new CityRenderer(c, 0, LAND, Plains.Shape.FLAT, LOOK, b -> true);
    BlockRect land = r.land();
    Map<Integer, Integer> low = new HashMap<>();
    int z = (land.minZ() + land.maxZ()) / 2;
    all(r, land).keySet().stream()
        .filter(p -> p.z == z)
        .forEach(p -> low.merge(p.x, p.y, Math::min));
    int middle = low.get((land.minX() + land.maxX()) / 2);
    int edge = low.get(low.keySet().stream().min(Integer::compare).orElseThrow());
    assertTrue(middle < 3 * edge, middle + " in the middle and " + edge + " at the edge");
  }

  /** On hills, across chunks and beside a street, a tree is whole and hangs over nothing built. */
  @Test
  void treesStandOnTheGroundAndNeverOverTheCity() {
    Commit commit = new Commit("abc123", "2020-05-01", 3, "", List.of("Ada"), "Start");
    CityStreet road = street("root", new BlockRect(-4, -200, 4, 0), Axis.Y, 0);
    City bare = city(List.of(), List.of(road));
    for (int x : new int[] {12, 90}) {
      CityTree tree = new CityTree(x, -100, 30, 28, 0.95, 4.3, commit);
      City c =
          new City(
              "a/b", bare.repo(), "sig", bare.buildings(), bare.streets(), bare.plaza(),
              bare.bounds(), List.of(tree), List.of());
      CityRenderer r = new CityRenderer(c, 0, ENDLESS, HILLS, LOOK, b -> true);
      BlockRect area = new BlockRect(x - 48, -148, x + 48, -52);
      Map<Pos, String> with = draw(r, area);
      Map<Pos, String> without =
          draw(new CityRenderer(bare, 0, ENDLESS, HILLS, LOOK, b -> true), area);
      with.keySet().removeAll(without.keySet());
      assertTrue(with.size() > 500, "only " + with.size() + " blocks");
      assertTrue(r.palette().containsAll(with.values()));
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
    CityRenderer r = new CityRenderer(CityFactoryTest.city("edge-files"), HALO, LAND, HILLS, LOOK, b -> true);
    assertFalse(r.palette().isEmpty());
    for (String block : r.palette()) assertTrue(block.startsWith("minecraft:"), block);
  }

  private static CityStreet street(String path, BlockRect base, Axis axis, int depth) {
    return new CityStreet(path, path, base, axis, depth, depth == 0);
  }
}
