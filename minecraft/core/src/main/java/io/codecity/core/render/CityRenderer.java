package io.codecity.core.render;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.layout.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.LongConsumer;
import java.util.function.Predicate;

/**
 * Decides which block goes where on the ground, and draws a plain box for any building that has
 * nothing better. Any chunk can be asked for, in any order, from any thread.
 */
public final class CityRenderer {
  private static final String ROAD = "minecraft:gray_concrete";
  private static final String SIDEWALK = "minecraft:cyan_terracotta";
  private static final String PLAZA = "minecraft:smooth_stone";
  private static final String LOT = "minecraft:coarse_dirt";
  private static final String PAVING = "minecraft:black_concrete";
  private static final String GRASS = "minecraft:grass_block";
  private static final String DIRT = "minecraft:dirt";
  private static final String STONE = "minecraft:stone";

  private static final int PLATFORM_MARGIN = 64;
  private static final int DIRT_BOTTOM = -3;
  private static final int STONE_BOTTOM = -7;
  private static final double ROAD_SHARE = 0.6;
  private static final int DOOR_HEIGHT = 3;
  private static final int MAX_DOOR_WIDTH = 6;
  private static final double WIDTH_PER_DOOR_BLOCK = 5;
  private static final int CHUNK = 16;

  /** What touches one chunk, counting the paving around it. Streets are deepest folder first. */
  private record Contents(List<CityBuilding> buildings, List<CityStreet> streets) {}

  private static final Contents NOTHING = new Contents(List.of(), List.of());

  private final City city;
  private final int halo;
  private final Predicate<CityBuilding> box;
  private final BlockRect platform;
  private final Map<Long, Contents> chunks = new HashMap<>();
  private final Set<String> palette;

  /**
   * @param haloBlocks how far dark ground reaches past everything, or 0 for none
   * @param box which buildings are drawn as plain boxes
   */
  public CityRenderer(City city, int haloBlocks, Predicate<CityBuilding> box) {
    this.city = city;
    this.halo = haloBlocks;
    this.box = box;
    this.platform = city.bounds().grow(PLATFORM_MARGIN);

    Set<String> blocks =
        new TreeSet<>(List.of(ROAD, SIDEWALK, PLAZA, LOT, PAVING, GRASS, DIRT, STONE));
    for (CityBuilding b : city.buildings()) {
      forEachChunk(b.base().grow(halo), key -> contents(key).buildings.add(b));
      blocks.add(b.wall());
      blocks.add(b.trim());
    }
    List<CityStreet> deepestFirst = new ArrayList<>(city.streets());
    deepestFirst.sort(Comparator.comparingInt(CityStreet::depth).reversed());
    for (CityStreet s : deepestFirst) {
      forEachChunk(s.base().grow(halo), key -> contents(key).streets.add(s));
    }
    this.palette = Set.copyOf(blocks);
  }

  private Contents contents(long key) {
    return chunks.computeIfAbsent(key, k -> new Contents(new ArrayList<>(), new ArrayList<>()));
  }

  private static void forEachChunk(BlockRect r, LongConsumer use) {
    for (int cx = r.minX() >> 4; cx <= (r.maxX() - 1) >> 4; cx++) {
      for (int cz = r.minZ() >> 4; cz <= (r.maxZ() - 1) >> 4; cz++) use.accept(key(cx, cz));
    }
  }

  private static long key(int chunkX, int chunkZ) {
    return ((long) chunkX << 32) | (chunkZ & 0xffffffffL);
  }

  /** Every block a chunk of this city can hold. */
  public Set<String> palette() {
    return palette;
  }

  /** The buildings that stand on a chunk, or whose paving reaches it. */
  public List<CityBuilding> near(int chunkX, int chunkZ) {
    return List.copyOf(chunks.getOrDefault(key(chunkX, chunkZ), NOTHING).buildings);
  }

  public void renderChunk(int chunkX, int chunkZ, BlockSink out) {
    int x0 = chunkX * CHUNK;
    int z0 = chunkZ * CHUNK;
    BlockRect chunk = new BlockRect(x0, z0, x0 + CHUNK, z0 + CHUNK);
    if (!chunk.overlaps(platform)) return;
    Contents here = chunks.getOrDefault(key(chunkX, chunkZ), NOTHING);
    ground(chunk, here, out);
    for (CityBuilding b : here.buildings) {
      if (!b.lot() && b.base().overlaps(chunk) && box.test(b)) building(b, chunk, out);
    }
  }

  private void ground(BlockRect chunk, Contents here, BlockSink out) {
    // Painted lowest layer first, so the last to claim a block keeps it.
    String[] top = new String[CHUNK * CHUNK];
    fill(top, chunk, platform, GRASS);
    if (halo > 0) {
      fill(top, chunk, city.plaza().grow(halo), PAVING);
      for (CityStreet s : here.streets) fill(top, chunk, s.base().grow(halo), PAVING);
      for (CityBuilding b : here.buildings) fill(top, chunk, b.base().grow(halo), PAVING);
    }
    fill(top, chunk, city.plaza(), PLAZA);
    for (CityStreet s : here.streets) {
      fill(top, chunk, s.base(), SIDEWALK);
      fill(top, chunk, road(s), ROAD);
    }
    for (CityBuilding b : here.buildings) if (b.lot()) fill(top, chunk, b.base(), LOT);

    for (int i = 0; i < top.length; i++) {
      if (top[i] == null) continue;
      int x = chunk.minX() + i % CHUNK;
      int z = chunk.minZ() + i / CHUNK;
      out.set(x, 0, z, top[i]);
      for (int y = -1; y >= STONE_BOTTOM; y--) out.set(x, y, z, y >= DIRT_BOTTOM ? DIRT : STONE);
    }
  }

  private static void fill(String[] top, BlockRect chunk, BlockRect area, String block) {
    int maxX = Math.min(area.maxX(), chunk.maxX());
    int maxZ = Math.min(area.maxZ(), chunk.maxZ());
    for (int z = Math.max(area.minZ(), chunk.minZ()); z < maxZ; z++) {
      for (int x = Math.max(area.minX(), chunk.minX()); x < maxX; x++) {
        top[(z - chunk.minZ()) * CHUNK + x - chunk.minX()] = block;
      }
    }
  }

  private static BlockRect road(CityStreet s) {
    BlockRect b = s.base();
    boolean alongX = s.axis() == Axis.X;
    int width = alongX ? b.maxZ() - b.minZ() : b.maxX() - b.minX();
    // Taken off both sides alike, so the road is always centred.
    int side = (int) Math.ceil(width * (1 - ROAD_SHARE) / 2 - 0.5);
    return alongX
        ? new BlockRect(b.minX(), b.minZ() + side, b.maxX(), b.maxZ() - side)
        : new BlockRect(b.minX() + side, b.minZ(), b.maxX() - side, b.maxZ());
  }

  private static void building(CityBuilding b, BlockRect chunk, BlockSink out) {
    BlockRect base = b.base();
    BlockRect door = door(b);
    int maxX = Math.min(base.maxX(), chunk.maxX());
    int maxZ = Math.min(base.maxZ(), chunk.maxZ());
    for (int z = Math.max(base.minZ(), chunk.minZ()); z < maxZ; z++) {
      for (int x = Math.max(base.minX(), chunk.minX()); x < maxX; x++) {
        boolean edge =
            x == base.minX() || x == base.maxX() - 1 || z == base.minZ() || z == base.maxZ() - 1;
        if (edge) {
          int from = door.contains(x, z) ? DOOR_HEIGHT + 1 : 1;
          for (int y = from; y < b.height(); y++) out.set(x, y, z, b.wall());
        }
        out.set(x, b.height(), z, edge ? b.trim() : b.wall());
      }
    }
  }

  private static BlockRect door(CityBuilding b) {
    BlockRect r = b.base();
    return switch (b.door()) {
      case NORTH -> acrossX(r, r.minZ());
      case SOUTH -> acrossX(r, r.maxZ() - 1);
      case WEST -> acrossZ(r, r.minX());
      case EAST -> acrossZ(r, r.maxX() - 1);
    };
  }

  private static BlockRect acrossX(BlockRect r, int z) {
    int wall = r.maxX() - r.minX();
    int from = r.minX() + (wall - doorWidth(wall)) / 2;
    return new BlockRect(from, z, from + doorWidth(wall), z + 1);
  }

  private static BlockRect acrossZ(BlockRect r, int x) {
    int wall = r.maxZ() - r.minZ();
    int from = r.minZ() + (wall - doorWidth(wall)) / 2;
    return new BlockRect(x, from, x + 1, from + doorWidth(wall));
  }

  private static int doorWidth(int wall) {
    return Math.clamp(Math.round(wall / WIDTH_PER_DOOR_BLOCK), 1, MAX_DOOR_WIDTH);
  }
}
