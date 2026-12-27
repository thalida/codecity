package io.codecity.core.render;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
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
  static final String ROAD = "minecraft:gray_concrete";
  static final String PLAZA = "minecraft:smooth_stone";
  static final String LOT = "minecraft:coarse_dirt";
  private static final String PAVING = "minecraft:black_concrete";
  static final String GRASS = "minecraft:grass_block";
  private static final String DIRT = "minecraft:dirt";
  private static final String STONE = "minecraft:stone";
  private static final String SAND = "minecraft:sand";
  private static final String WATER = "minecraft:water";
  private static final String BEDROCK = "minecraft:bedrock";

  private static final int DIRT_DEPTH = 3;
  static final int BOTTOM = -64;
  private static final int DOOR_HEIGHT = 3;
  private static final int MAX_DOOR_WIDTH = 6;
  private static final double WIDTH_PER_DOOR_BLOCK = 5;
  private static final int CHUNK = 16;

  /** What touches one chunk, counting the paving around it. */
  private record Contents(List<CityBuilding> buildings, List<CityStreet> streets) {}

  private static final Contents NOTHING = new Contents(List.of(), List.of());

  private final City city;
  private final int halo;
  private final Predicate<CityBuilding> box;
  private final BlockRect level;
  private final Plains plains;
  private final Map<Long, Contents> chunks = new HashMap<>();
  private final Set<String> palette;

  /**
   * @param haloBlocks how far dark ground reaches past everything, or 0 for none
   * @param hills how high the hills around the city are, in blocks
   * @param box which buildings are drawn as plain boxes
   */
  public CityRenderer(City city, int haloBlocks, int hills, Predicate<CityBuilding> box) {
    this.city = city;
    this.halo = haloBlocks;
    this.box = box;
    this.level = level(city);
    this.plains = new Plains(level, city.name().hashCode(), hills);

    Set<String> blocks =
        new TreeSet<>(
            List.of(ROAD, PLAZA, LOT, PAVING, GRASS, DIRT, STONE, SAND, WATER, BEDROCK));
    for (CityBuilding b : city.buildings()) {
      forEachChunk(b.base().grow(halo), key -> contents(key).buildings.add(b));
      blocks.add(b.wall());
      blocks.add(b.trim());
    }
    for (CityStreet s : city.streets()) {
      forEachChunk(s.base().grow(halo), key -> contents(key).streets.add(s));
    }
    this.palette = Set.copyOf(blocks);
  }

  /** The city's own ground, all as high as its streets. */
  static BlockRect level(City city) {
    BlockRect r = city.bounds();
    int longest = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
    return r.grow((int) Math.round(longest * SettingsLoader.worldGround()));
  }

  /** Whether nature may grow plants on a chunk: only clear of the city's own ground. */
  public boolean wild(int chunkX, int chunkZ) {
    int x0 = chunkX * CHUNK;
    int z0 = chunkZ * CHUNK;
    // Plants can spread a chunk over from where they start.
    return !new BlockRect(x0, z0, x0 + CHUNK, z0 + CHUNK).grow(CHUNK).overlaps(level);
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
    Contents here = chunks.getOrDefault(key(chunkX, chunkZ), NOTHING);
    ground(chunk, here, out);
    for (CityBuilding b : here.buildings) {
      if (!b.lot() && b.base().overlaps(chunk) && box.test(b)) building(b, chunk, out);
    }
  }

  private void ground(BlockRect chunk, Contents here, BlockSink out) {
    // Painted lowest layer first, so the last to claim a block keeps it.
    String[] top = new String[CHUNK * CHUNK];
    fill(top, chunk, level, GRASS);
    if (halo > 0) {
      fill(top, chunk, city.plaza().grow(halo), PAVING);
      for (CityStreet s : here.streets) fill(top, chunk, s.base().grow(halo), PAVING);
      for (CityBuilding b : here.buildings) fill(top, chunk, b.base().grow(halo), PAVING);
    }
    fill(top, chunk, city.plaza(), PLAZA);
    for (CityStreet s : here.streets) fill(top, chunk, s.base(), ROAD);
    for (CityBuilding b : here.buildings) if (b.lot()) fill(top, chunk, b.base(), LOT);

    for (int i = 0; i < top.length; i++) {
      int x = chunk.minX() + i % CHUNK;
      int z = chunk.minZ() + i / CHUNK;
      int height = 0;
      if (top[i] == null) {
        height = plains.height(x, z);
        boolean wet = height < plains.water();
        top[i] = wet ? SAND : GRASS;
        for (int y = height + 1; wet && y <= plains.water(); y++) out.set(x, y, z, WATER);
      }
      out.set(x, height, z, top[i]);
      for (int y = height - 1; y > BOTTOM; y--)
        out.set(x, y, z, y >= height - DIRT_DEPTH ? DIRT : STONE);
      out.set(x, BOTTOM, z, BEDROCK);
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
