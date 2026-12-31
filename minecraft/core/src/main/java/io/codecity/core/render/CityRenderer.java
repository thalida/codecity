package io.codecity.core.render;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntBinaryOperator;
import java.util.function.LongConsumer;
import java.util.function.Predicate;

/**
 * Decides which block goes where on the ground, and draws a rough shape for any building that
 * could not be made. Any chunk can be asked for, in any order, from any thread.
 */
public final class CityRenderer {
  static final String ROAD = "minecraft:gray_concrete";
  static final String PLAZA = "minecraft:smooth_stone";
  static final String LOT = "minecraft:coarse_dirt";
  private static final String PAVING = "minecraft:black_concrete";
  static final String GRASS = "minecraft:grass_block";
  static final String DIRT = "minecraft:dirt";
  static final String STONE = "minecraft:stone";
  private static final String BEDROCK = "minecraft:bedrock";

  private static final int DIRT_DEPTH = 3;
  /** Where land that never ends goes down to. */
  static final int BOTTOM = -64;

  /** Slanted stripes around a building that couldn't be made, as this has to work without a pack. */
  private static final List<String> BARRIER =
      List.of(
          "minecraft:yellow_concrete", "minecraft:yellow_concrete",
          "minecraft:black_concrete", "minecraft:black_concrete");

  private static final int BARRIER_HEIGHT = 2;
  private static final int BARRIER_ROOM = 3;
  static final int CHUNK = 16;
  /** In place of a height, where a city has something of its own. */
  static final int BUILT = Integer.MAX_VALUE;

  /** What touches one chunk, counting the paving around it. */
  private record Contents(List<CityBuilding> buildings, List<CityStreet> streets) {}

  private static final Contents NOTHING = new Contents(List.of(), List.of());

  private final City city;
  private final int halo;
  private final Predicate<CityBuilding> box;
  private final int reach;
  private final Plains plains;
  private final Island island;
  private final Trees trees;
  private final Map<Long, Contents> chunks = new HashMap<>();
  private final Set<String> palette;

  /**
   * @param haloBlocks how far dark ground reaches past everything, or 0 for none
   * @param box which buildings could not be made
   */
  public CityRenderer(
      City city, int haloBlocks, Plains.Land land, Plains.Shape shape, TreeLook look,
      Predicate<CityBuilding> box) {
    this.city = city;
    this.halo = haloBlocks;
    this.box = box;
    this.reach = land.reach();
    this.plains = new Plains(land, shape);
    this.trees = new Trees(city.trees(), look);
    this.island = land.island().shown() ? new Island(standing(look), land.island(), shape) : null;

    Set<String> blocks =
        new TreeSet<>(
            List.of(ROAD, PLAZA, LOT, PAVING, GRASS, DIRT, STONE, BEDROCK));
    blocks.addAll(BARRIER);
    blocks.addAll(Island.PALETTE);
    if (!city.trees().isEmpty()) blocks.addAll(Trees.palette(look));
    for (CityBuilding b : city.buildings()) {
      forEachChunk(b.base().grow(halo), key -> contents(key).buildings.add(b));
      blocks.add(b.wall());
    }
    for (CityStreet s : city.streets()) {
      forEachChunk(s.base().grow(halo), key -> contents(key).streets.add(s));
    }
    this.palette = Set.copyOf(blocks);
  }

  /** Everything the land has to be under, up to the tips of the trees. */
  private List<BlockRect> standing(TreeLook look) {
    List<BlockRect> out = new ArrayList<>(List.of(city.plaza()));
    for (CityStreet s : city.streets()) out.add(s.base());
    for (CityBuilding b : city.buildings()) out.add(b.base());
    for (CityTree t : city.trees())
      out.add(new BlockRect(t.x(), t.z(), t.x() + 1, t.z() + 1).grow(Trees.reach(t, look)));
    return out;
  }

  /** The land that belongs to the city, for its map. */
  public BlockRect land() {
    if (island != null) return island.bounds();
    BlockRect r = city.bounds();
    int longest = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
    return r.grow((int) Math.round(longest * plains.island().buffer()));
  }

  private Set<BlockRect> built(BlockRect chunk) {
    BlockRect around = chunk.grow(reach);
    Set<BlockRect> out = new HashSet<>(List.of(city.plaza()));
    for (int cx = around.minX() >> 4; cx <= around.maxX() >> 4; cx++)
      for (int cz = around.minZ() >> 4; cz <= around.maxZ() >> 4; cz++) {
        Contents c = chunks.getOrDefault(key(cx, cz), NOTHING);
        for (CityBuilding b : c.buildings) out.add(b.base().grow(halo));
        for (CityStreet s : c.streets) out.add(s.base().grow(halo));
      }
    out.removeIf(r -> !r.overlaps(around));
    return out;
  }

  /** Everything built close enough to a chunk to hold its ground level. */
  public Set<BlockRect> built(int chunkX, int chunkZ) {
    int x = chunkX * CHUNK;
    int z = chunkZ * CHUNK;
    return built(new BlockRect(x, z, x + CHUNK, z + CHUNK));
  }

  private Contents contents(long key) {
    return chunks.computeIfAbsent(key, k -> new Contents(new ArrayList<>(), new ArrayList<>()));
  }

  private static void forEachChunk(BlockRect r, LongConsumer use) {
    for (int cx = r.minX() >> 4; cx <= (r.maxX() - 1) >> 4; cx++) {
      for (int cz = r.minZ() >> 4; cz <= (r.maxZ() - 1) >> 4; cz++) use.accept(key(cx, cz));
    }
  }

  static long key(int chunkX, int chunkZ) {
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
    int[] heights = ground(chunk, here, out);
    trees.draw(chunk, heights, this::foot, out);
    for (CityBuilding b : here.buildings) {
      if (!b.lot() && b.base().overlaps(chunk) && box.test(b)) building(b, chunk, out);
    }
  }

  /** How high the ground is where a tree stands, which may be in a chunk that isn't there yet. */
  public int foot(CityTree t) {
    return height(t.x() >> 4, t.z() >> 4).applyAsInt(t.x(), t.z());
  }

  private IntBinaryOperator height(int chunkX, int chunkZ) {
    double[] natural = plains.natural(chunkX, chunkZ);
    Set<BlockRect> built = built(chunkX, chunkZ);
    return (x, z) ->
        plains.height(
            x, z, natural[(z - chunkZ * CHUNK) * CHUNK + x - chunkX * CHUNK], built);
  }

  private IntBinaryOperator landHeight(int chunkX, int chunkZ) {
    IntBinaryOperator high = height(chunkX, chunkZ);
    return (x, z) -> island == null || island.has(x, z) ? high.applyAsInt(x, z) : Relief.NOTHING;
  }

  /** The city's land for its map, which is square, and some more all around. Slow. */
  public Relief relief(int more) {
    BlockRect r = land();
    int half = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ()) / 2 + more;
    int x = (r.minX() + r.maxX()) / 2;
    int z = (r.minZ() + r.maxZ()) / 2;
    return Relief.of(new BlockRect(x - half, z - half, x + half, z + half), this::landHeight);
  }

  private int[] ground(BlockRect chunk, Contents here, BlockSink out) {
    // Painted lowest layer first, so the last to claim a block keeps it.
    String[] top = new String[CHUNK * CHUNK];
    if (halo > 0) {
      fill(top, chunk, city.plaza().grow(halo), PAVING);
      for (CityStreet s : here.streets) fill(top, chunk, s.base().grow(halo), PAVING);
      for (CityBuilding b : here.buildings) fill(top, chunk, b.base().grow(halo), PAVING);
    }
    fill(top, chunk, city.plaza(), PLAZA);
    for (CityStreet s : here.streets) fill(top, chunk, s.base(), ROAD);
    for (CityBuilding b : here.buildings) if (b.lot() && box.test(b)) fill(top, chunk, b.base(), LOT);

    Set<BlockRect> built = built(chunk);
    boolean open = Arrays.stream(top).anyMatch(Objects::isNull);
    double[] natural =
        open ? plains.natural(chunk.minX() / CHUNK, chunk.minZ() / CHUNK) : new double[top.length];
    int[] heights = new int[top.length];
    for (int i = 0; i < top.length; i++) {
      int x = chunk.minX() + i % CHUNK;
      int z = chunk.minZ() + i / CHUNK;
      int height = 0;
      heights[i] = BUILT;
      if (top[i] == null) {
        if (island != null && !island.has(x, z)) continue;
        height = heights[i] = plains.height(x, z, natural[i], built);
        top[i] = GRASS;
      }
      out.set(x, height, z, top[i]);
      if (island != null) {
        island.under(x, height, z, out);
        continue;
      }
      for (int y = height - 1; y > BOTTOM; y--)
        out.set(x, y, z, y >= height - DIRT_DEPTH ? DIRT : STONE);
      out.set(x, BOTTOM, z, BEDROCK);
    }
    return heights;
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

  /** A rough shape in the file's color behind barriers, the same in every style. */
  private static void building(CityBuilding b, BlockRect chunk, BlockSink out) {
    BlockRect base = b.base();
    BlockRect shape = base.grow(-BARRIER_ROOM);
    int maxX = Math.min(base.maxX(), chunk.maxX());
    int maxZ = Math.min(base.maxZ(), chunk.maxZ());
    for (int z = Math.max(base.minZ(), chunk.minZ()); z < maxZ; z++) {
      for (int x = Math.max(base.minX(), chunk.minX()); x < maxX; x++) {
        if (edge(base, x, z))
          for (int y = 1; y <= BARRIER_HEIGHT; y++)
            out.set(x, y, z, BARRIER.get(Math.floorMod(x + y + z, BARRIER.size())));
        if (!shape.contains(x, z)) continue;
        if (edge(shape, x, z)) for (int y = 1; y < b.height(); y++) out.set(x, y, z, b.wall());
        out.set(x, b.height(), z, b.wall());
      }
    }
  }

  private static boolean edge(BlockRect r, int x, int z) {
    return x == r.minX() || x == r.maxX() - 1 || z == r.minZ() || z == r.maxZ() - 1;
  }
}
