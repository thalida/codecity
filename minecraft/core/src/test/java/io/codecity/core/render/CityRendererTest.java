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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CityRendererTest {
  private static final int HALO = 6;
  private static final Plains.Land LAND = new Plains.Land(10, 2, 32, 90);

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
    return new City("a/b", repo, "sig", buildings, streets, PLAZA, bounds);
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
              assertTrue(y >= CityRenderer.BOTTOM && y <= 895, "y " + y);
              if (y < DEEP && y > CityRenderer.BOTTOM) return;
              assertNull(out.put(new Pos(x, y, z), block), "painted twice");
            });
      }
    }
    return out;
  }

  private static Map<Pos, String> draw(City c) {
    return draw(new CityRenderer(c, HALO, LAND, b -> true), c.bounds().grow(80));
  }

  @Test
  void sameAnswerEveryTime() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer one = new CityRenderer(c, HALO, LAND, b -> true);
    Map<Pos, String> first = draw(one, c.bounds());
    draw(one, new BlockRect(0, 0, 16, 16));
    assertEquals(first, draw(one, c.bounds()));
    assertEquals(first, draw(new CityRenderer(c, HALO, LAND, b -> true), c.bounds()));
  }

  @Test
  void realCitiesPaintOncePerBlock() {
    for (String name : List.of("one-file", "edge-files", "names", "weighted-200")) {
      City c = CityFactoryTest.city(name);
      Map<Pos, String> blocks = draw(c);
      CityRenderer r = new CityRenderer(c, HALO, LAND, b -> true);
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
    Map<Pos, String> blocks = draw(c);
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
    Map<Pos, String> blocks = draw(new CityRenderer(c, 0, LAND, b -> false), c.bounds());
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
  void hillsRiseWithoutACliff() {
    // Two buildings with a wide gap, where the land rolls too.
    List<BlockRect> built =
        List.of(new BlockRect(-150, -50, -60, 50), new BlockRect(60, -50, 150, 50));
    Plains plains = new Plains(7, LAND);
    Set<Integer> between = new HashSet<>();
    int low = 0;
    int high = 0;
    for (int x = -600; x < 600; x++)
      for (int z = -600; z < 600; z++) {
        int here = plains.height(x, z, built);
        if (built.get(0).contains(x, z) || built.get(1).contains(x, z)) assertEquals(0, here);
        if (Math.abs(x) < 60 && Math.abs(z) < 50) between.add(here);
        assertTrue(Math.abs(here - plains.height(x + 1, z, built)) <= 1);
        assertTrue(Math.abs(here - plains.height(x, z + 1, built)) <= 1);
        low = Math.min(low, here);
        high = Math.max(high, here);
      }
    assertTrue(between.size() > 2, "flat between buildings: " + between);
    assertTrue(low < -LAND.hills() / 2, "no dips: " + low);
    assertTrue(high > LAND.hills() / 2 && high <= LAND.hills(), "hills " + high);
  }

  @Test
  void theLandIsAllGrassWithNoLakes() {
    CityRenderer r = new CityRenderer(city(List.of(), List.of()), HALO, LAND, b -> true);
    Map<Pos, String> blocks = draw(r, new BlockRect(-600, 200, 600, 1000));
    assertEquals(
        Set.of("minecraft:grass_block", "minecraft:dirt", "minecraft:stone", "minecraft:bedrock"),
        new HashSet<>(blocks.values()));
  }

  @Test
  void theLandNeverEnds() {
    CityRenderer r = new CityRenderer(city(List.of(), List.of()), HALO, LAND, b -> true);
    assertFalse(draw(r, new BlockRect(29_000_000, 0, 29_000_016, 16)).isEmpty());
  }

  @Test
  void everyBlockIsNamespaced() {
    CityRenderer r = new CityRenderer(CityFactoryTest.city("edge-files"), HALO, LAND, b -> true);
    assertFalse(r.palette().isEmpty());
    for (String block : r.palette()) assertTrue(block.startsWith("minecraft:"), block);
  }

  private static CityStreet street(String path, BlockRect base, Axis axis, int depth) {
    return new CityStreet(path, path, base, axis, depth, depth == 0);
  }
}
