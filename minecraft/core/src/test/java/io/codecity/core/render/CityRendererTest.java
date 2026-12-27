package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityStreet;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CityRendererTest {
  private static final int HALO = 6;
  private static final int HILLS = 10;

  /** Everything lower is stone, too much of it to keep for a whole city. */
  private static final int DEEP = -12;

  private static final BlockRect PLAZA = new BlockRect(-56, -24, 0, 24);
  private static final String WALL = "minecraft:orange_terracotta";
  private static final String TRIM = "minecraft:orange_concrete";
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
    return new CityBuilding("f", base, height, door, "orange", 100, null, "document", height == 0);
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
    return draw(new CityRenderer(c, HALO, HILLS, b -> true), c.bounds().grow(80));
  }

  @Test
  void sameAnswerEveryTime() {
    City c = CityFactoryTest.city("edge-files");
    CityRenderer one = new CityRenderer(c, HALO, HILLS, b -> true);
    Map<Pos, String> first = draw(one, c.bounds());
    draw(one, new BlockRect(0, 0, 16, 16));
    assertEquals(first, draw(one, c.bounds()));
    assertEquals(first, draw(new CityRenderer(c, HALO, HILLS, b -> true), c.bounds()));
  }

  @Test
  void realCitiesPaintOncePerBlock() {
    for (String name : List.of("one-file", "edge-files", "names", "weighted-200")) {
      City c = CityFactoryTest.city(name);
      Map<Pos, String> blocks = draw(c);
      CityRenderer r = new CityRenderer(c, HALO, HILLS, b -> true);
      assertTrue(r.palette().containsAll(blocks.values()), name);
      for (CityBuilding b : c.buildings()) {
        Pos corner = new Pos(b.base().minX(), 1, b.base().minZ());
        assertEquals(b.lot() ? null : b.wall(), blocks.get(corner), b.path());
      }
    }
  }

  @Test
  void chunksJoinAcrossZero() {
    BlockRect base = new BlockRect(-8, 100, 8, 110);
    Map<Pos, String> blocks = draw(city(List.of(building(base, 8, Facing.EAST)), List.of()));
    for (int x = -12; x < 12; x++) {
      for (int z = 96; z < 114; z++) {
        for (int y = 1; y <= 9; y++) {
          boolean onWall =
              base.contains(x, z) && (x == -8 || x == 7 || z == 100 || z == 109);
          boolean door = x == 7 && y <= 3 && (z == 104 || z == 105);
          String expected = null;
          if (y < 8 && onWall && !door) expected = WALL;
          if (y == 8 && base.contains(x, z)) expected = onWall ? TRIM : WALL;
          assertEquals(expected, blocks.get(new Pos(x, y, z)), x + "," + y + "," + z);
        }
      }
    }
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

  @ParameterizedTest
  @EnumSource(Facing.class)
  void doorFacesTheStreet(Facing door) {
    for (int size : new int[] {4, 5, 11, 24, 25, 60}) {
      BlockRect base = new BlockRect(100, 100, 100 + size, 100 + size);
      Map<Pos, String> blocks = draw(city(List.of(building(base, 12, door)), List.of()));
      int width = Math.clamp(Math.round(size / 5f), 1, 6);
      for (Facing side : Facing.values()) {
        for (int y = 1; y < 12; y++) {
          int open = 0;
          int sum = 0;
          for (int i = 0; i < size; i++) {
            Pos p =
                switch (side) {
                  case NORTH -> new Pos(100 + i, y, 100);
                  case SOUTH -> new Pos(100 + i, y, 99 + size);
                  case WEST -> new Pos(100, y, 100 + i);
                  case EAST -> new Pos(99 + size, y, 100 + i);
                };
            if (blocks.get(p) == null) {
              open++;
              sum += i;
            }
          }
          assertEquals(side == door && y <= 3 ? width : 0, open, side + " y " + y);
          // Centred to within half a block.
          if (open > 0) assertTrue(Math.abs((double) sum / open - (size - 1) / 2.0) <= 0.5);
        }
      }
    }
  }

  @Test
  void roofHasAVividEdge() {
    BlockRect base = new BlockRect(100, 100, 106, 106);
    Map<Pos, String> blocks = draw(city(List.of(building(base, 4, Facing.WEST)), List.of()));
    assertEquals(TRIM, blocks.get(new Pos(100, 4, 100)));
    assertEquals(TRIM, blocks.get(new Pos(103, 4, 105)));
    assertEquals(WALL, blocks.get(new Pos(103, 4, 103)));
    assertNull(blocks.get(new Pos(103, 2, 103)));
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
    Map<Pos, String> blocks = draw(new CityRenderer(c, 0, HILLS, b -> true), c.bounds());
    assertFalse(blocks.containsValue("minecraft:black_concrete"));
  }

  @Test
  void theCityStandsOnLevelGround() {
    City c = CityFactoryTest.city("edge-files");
    Map<Pos, String> blocks = draw(c);
    BlockRect level = CityRenderer.level(c);
    for (int x = level.minX(); x < level.maxX(); x++)
      for (int z = level.minZ(); z < level.maxZ(); z++) {
        String top = blocks.get(new Pos(x, 0, z));
        assertFalse(top == null || top.equals("minecraft:water"), x + "," + z + " is " + top);
      }
  }

  @Test
  void hillsRiseWithoutACliff() {
    BlockRect level = new BlockRect(-50, -50, 50, 50);
    Plains plains = new Plains(level, 7, HILLS);
    int low = 0;
    int high = 0;
    for (int x = -600; x < 600; x++)
      for (int z = -600; z < 600; z++) {
        int here = plains.height(x, z);
        if (level.contains(x, z)) assertEquals(0, here);
        assertTrue(Math.abs(here - plains.height(x + 1, z)) <= 1);
        assertTrue(Math.abs(here - plains.height(x, z + 1)) <= 1);
        low = Math.min(low, here);
        high = Math.max(high, here);
      }
    assertTrue(low < plains.water(), "no ponds: " + low);
    assertTrue(high > HILLS / 2 && high <= HILLS, "hills " + high);
  }

  @Test
  void theLandNeverEnds() {
    CityRenderer r = new CityRenderer(city(List.of(), List.of()), HALO, HILLS, b -> true);
    assertFalse(draw(r, new BlockRect(29_000_000, 0, 29_000_016, 16)).isEmpty());
  }

  @Test
  void everyBlockIsNamespaced() {
    CityRenderer r = new CityRenderer(CityFactoryTest.city("edge-files"), HALO, HILLS, b -> true);
    assertFalse(r.palette().isEmpty());
    for (String block : r.palette()) assertTrue(block.startsWith("minecraft:"), block);
  }

  private static CityStreet street(String path, BlockRect base, Axis axis, int depth) {
    return new CityStreet(path, path, base, axis, depth, depth == 0);
  }
}
