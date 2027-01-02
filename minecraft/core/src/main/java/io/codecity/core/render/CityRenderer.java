package io.codecity.core.render;

import io.codecity.core.amount.Amount;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.pack.Palette;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.amount.Scale;
import io.codecity.core.tree.CityTree;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;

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

  private static final String WATER = "minecraft:water";
  private static final String SPILLING = "minecraft:water[level=1]";
  private static final String FALLING = "minecraft:water[level=8]";
  /** Holds water back, and can't be seen or felt. Mist hangs around it, see Mist.java. */
  private static final String END = "minecraft:structure_void";
  private static final int BEDS = 15;
  private static final int POND_PATCHES = 16;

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
  /** Finer than this over a big city would take too long. */
  private static final double MOST_SQUARES = 1e6;
  /** In how many places the land is measured to know how hilly this island is. */
  private static final int MEASURED = 500;
  /** In place of a height, where a city has something of its own. */
  static final int BUILT = Integer.MAX_VALUE;

  /** What touches one chunk, counting the paving around it. */
  private record Contents(List<CityBuilding> buildings, List<CityStreet> streets) {}

  private static final int PUDDLES = 18;

  /** The water on the land, what grows on top of it for that, and where to sit and look at it. */
  private record Wet(Waters waters, Cover cover, List<Benches.Bench> benches) {}

  private static final Contents NOTHING = new Contents(List.of(), List.of());

  private final City city;
  private final int halo;
  private final Predicate<CityBuilding> box;
  private final Plains plains;
  private final Island island;
  private final Trees trees;
  private final TreeLook look;
  /** Worked out when the first chunk needs them, as that takes a moment. */
  private Wet wet;
  private final Map<Long, Contents> chunks = new HashMap<>();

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
    this.plains = new Plains(land, shape);
    this.look = look;
    this.trees = new Trees(city.trees(), look);
    this.island = land.island().shown() ? new Island(standing(look), land.island(), shape) : null;

    for (CityBuilding b : city.buildings()) {
      forEachChunk(b.base().grow(halo), key -> contents(key).buildings.add(b));
    }
    for (CityStreet s : city.streets()) {
      forEachChunk(s.base().grow(halo), key -> contents(key).streets.add(s));
    }
  }

  private synchronized Wet wet() {
    if (wet != null) return wet;
    Plains.Land land = plains.land();
    Map<Long, IntBinaryOperator> dry = new HashMap<>();
    IntBinaryOperator high =
        (x, z) ->
            dry.computeIfAbsent(key(x >> 4, z >> 4), k -> height(x >> 4, z >> 4)).applyAsInt(x, z);
    Waters waters =
        new Waters(
            land, island, plains.shape(),
            Scale.of(city.streets().stream().mapToDouble(CityStreet::width)).usual(), high,
            city.name().hashCode());
    BlockRect all = land().grow(CHUNK);
    int step = Math.max(2, (int) Math.ceil(Math.sqrt(all.area() / MOST_SQUARES)));
    List<BlockRect> forest = new ArrayList<>();
    for (CityTree t : city.trees()) forest.add(under(t, look));
    Room trees = new Room(all, forest, step);
    Cover cover =
        new Cover(
            land.cover(), plains.shape(), new Room(all, waters.still(), step), trees,
            measured(high));
    Benches benches =
        new Benches(
            land, island, waters, new Room(all, standing(), step), trees,
            (x, z) -> {
              Waters.Column water = waters.at(x, z);
              return water != null ? water.top() : waters.shaped(x, z, high.applyAsInt(x, z));
            },
            city.buildings().stream().mapToDouble(CityBuilding::height).max().orElse(0),
            city.name().hashCode());
    return wet = new Wet(waters, cover, benches.all());
  }

  /** How high the open land is, spread evenly over all of it. */
  private int[] measured(IntBinaryOperator high) {
    if (island == null) return new int[0];
    List<int[]> spots = island.open(0).spots();
    int step = Math.max(1, spots.size() / MEASURED);
    return IntStream.iterate(0, i -> i < spots.size(), i -> i + step)
        .map(i -> high.applyAsInt(spots.get(i)[0], spots.get(i)[1]))
        .toArray();
  }

  private static BlockRect under(CityTree t, TreeLook look) {
    return new BlockRect(t.x(), t.z(), t.x() + 1, t.z() + 1).grow(Trees.reach(t, look));
  }

  /** Everything the land has to be under, up to the tips of the trees. */
  private List<BlockRect> standing(TreeLook look) {
    List<BlockRect> out = standing();
    for (CityTree t : city.trees()) out.add(under(t, look));
    return out;
  }

  private List<BlockRect> standing() {
    List<BlockRect> out = new ArrayList<>(List.of(city.plaza()));
    for (CityStreet s : city.streets()) out.add(s.base());
    for (CityBuilding b : city.buildings()) out.add(b.base());
    return out;
  }

  /** Where there is a bench to look at the view from. */
  public List<Benches.Bench> benches() {
    return wet().benches;
  }

  /** The ponds on the land. */
  public List<BlockRect> water() {
    return BlockRect.joined(wet().waters.still());
  }

  /** How many blocks it is to the closest pond, 0 in it, or endless where none is near. */
  public double pond(int x, int z) {
    return wet().waters.pond(x, z);
  }

  /** Where water falls off the edge. */
  public List<BlockRect> falls() {
    return BlockRect.joined(wet().waters.falls());
  }

  /** The land that belongs to the city, for its map. */
  public BlockRect land() {
    if (island != null) return island.bounds();
    BlockRect r = city.bounds();
    int longest = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
    return r.grow((int) Math.round(longest * plains.land().island().buffer()));
  }

  private Set<BlockRect> built(BlockRect chunk, int reach) {
    BlockRect around = chunk.grow(reach);
    Set<BlockRect> out = new HashSet<>(List.of(city.plaza()));
    for (int cx = around.minX() >> 4; cx <= around.maxX() >> 4; cx++)
      for (int cz = around.minZ() >> 4; cz <= around.maxZ() >> 4; cz++) {
        Contents c = chunks.getOrDefault(key(cx, cz), NOTHING);
        for (CityBuilding b : c.buildings) out.add(b.base().grow(halo));
        for (CityStreet s : c.streets) out.add(s.base().grow(halo));
      }
    out.addAll(plains.land().kept());
    out.removeIf(r -> !r.overlaps(around));
    return out;
  }

  /** Everything built no more than this many blocks from a chunk. */
  public Set<BlockRect> built(int chunkX, int chunkZ, int reach) {
    int x = chunkX * CHUNK;
    int z = chunkZ * CHUNK;
    return built(new BlockRect(x, z, x + CHUNK, z + CHUNK), reach);
  }

  /** Everything built that the land of a chunk has to come down or up to. */
  private Set<BlockRect> holding(int chunkX, int chunkZ, double[] natural) {
    double most = Arrays.stream(natural).map(Math::abs).max().orElse(0);
    return built(chunkX, chunkZ, Math.max(offAll(), plains.land().reach(most)));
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
      if (!city.file(b).isEmpty() && b.base().overlaps(chunk) && box.test(b))
        building(b, chunk, out);
    }
  }

  /** How high the ground is where a tree stands, which may be in a chunk that isn't there yet. */
  public int foot(CityTree t) {
    return height(t.x() >> 4, t.z() >> 4).applyAsInt(t.x(), t.z());
  }

  private IntBinaryOperator height(int chunkX, int chunkZ) {
    double[] natural = plains.natural(chunkX, chunkZ);
    Set<BlockRect> built = holding(chunkX, chunkZ, natural);
    return (x, z) ->
        plains.height(
            x, z, natural[(z - chunkZ * CHUNK) * CHUNK + x - chunkX * CHUNK], built);
  }

  private IntBinaryOperator landHeight(int chunkX, int chunkZ) {
    IntBinaryOperator high = height(chunkX, chunkZ);
    Waters waters = wet().waters;
    return (x, z) -> {
      if (island != null && !island.has(x, z)) return Relief.NOTHING;
      Waters.Column water = waters.at(x, z);
      return water != null ? water.top() : waters.shaped(x, z, high.applyAsInt(x, z));
    };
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
    for (CityBuilding b : here.buildings)
      if (city.file(b).isEmpty() && box.test(b)) fill(top, chunk, b.base(), LOT);

    boolean open = Arrays.stream(top).anyMatch(Objects::isNull);
    double[] natural =
        open ? plains.natural(chunk.minX() / CHUNK, chunk.minZ() / CHUNK) : new double[top.length];
    Set<BlockRect> built = holding(chunk.minX() / CHUNK, chunk.minZ() / CHUNK, natural);
    int[] heights = new int[top.length];
    Wet wet = wet();
    for (int i = 0; i < top.length; i++) {
      int x = chunk.minX() + i % CHUNK;
      int z = chunk.minZ() + i / CHUNK;
      int height = 0;
      heights[i] = BUILT;
      if (top[i] == null) {
        Waters.Column water = wet.waters.at(x, z);
        if (island != null && !island.has(x, z)) {
          if (water != null) pour(x, z, wet.waters, out);
          hold(x, z, Integer.MAX_VALUE, wet.waters, out);
          continue;
        }
        height = plains.height(x, z, natural[i], built);
        height = heights[i] = wet.waters.shaped(x, z, height);
        if (water != null) {
          heights[i] = water.top();
          height = water.bottom();
          for (int y = height + 1; y <= water.top(); y++) out.set(x, y, z, WATER);
          top[i] = bed(water, x, z);
        } else if (dry(x, z) < 1) top[i] = wet(dry(x, z));
        else if (wet.waters.isShore(x, z)) top[i] = Cover.MOSS;
        else top[i] = wet.cover.at(x, z, height);
      }
      out.set(x, height, z, top[i]);
      if (island != null) {
        Island.Above above = above(x, z, top[i], wet.waters.at(x, z) != null);
        hold(x, z, island.under(x, height, z, above, out), wet.waters, out);
        continue;
      }
      for (int y = height - 1; y > BOTTOM; y--)
        out.set(x, y, z, y >= height - DIRT_DEPTH ? DIRT : STONE);
      out.set(x, BOTTOM, z, BEDROCK);
    }
    puddles(chunk, top, heights, built, out);
    return heights;
  }

  /** What kind of soil goes with the top of a column. */
  private Island.Above above(int x, int z, String top, boolean water) {
    if (water || dry(x, z) < 1 || Cover.MARSH.equals(top)) return Island.Above.WET;
    boolean woods = Cover.MOSS.equals(top) || Cover.SHADE.equals(top);
    return woods ? Island.Above.WOODS : Island.Above.MEADOW;
  }

  /** How many blocks puddles stay off what is built and the edge, which is as far as lakes do. */
  private int offAll() {
    return (int) Math.ceil(plains.land().water().away());
  }

  /** Shallow water in half of a marsh, only where every side of it is at least as high. */
  private void puddles(
      BlockRect chunk, String[] top, int[] heights, Set<BlockRect> built, BlockSink out) {
    Wet wet = wet();
    Cover.Look cover = plains.land().cover();
    Map<Long, IntBinaryOperator> beside = new HashMap<>();
    IntBinaryOperator high =
        (x, z) ->
            chunk.contains(x, z)
                ? heights[(z - chunk.minZ()) * CHUNK + x - chunk.minX()]
                : beside
                    .computeIfAbsent(key(x >> 4, z >> 4), k -> landHeight(x >> 4, z >> 4))
                    .applyAsInt(x, z);
    for (int i = 0; i < top.length; i++) {
      int x = chunk.minX() + i % CHUNK;
      int z = chunk.minZ() + i / CHUNK;
      if (!Cover.MARSH.equals(top[i]) || wet.waters.pond(x, z) < cover.near()) continue;
      if (plains.shape().wave(PUDDLES, cover.clump(), x, z) < 0) continue;
      if (plains.away(x, z, built) < offAll()) continue;
      if (island != null && island.inland(x, z) < offAll()) continue;
      if (wet.benches.stream().anyMatch(b -> b.seat().distance(x, z) <= Benches.NEAR))
        continue;
      int here = heights[i];
      boolean held =
          high.applyAsInt(x + 1, z) >= here && high.applyAsInt(x - 1, z) >= here
              && high.applyAsInt(x, z + 1) >= here && high.applyAsInt(x, z - 1) >= here;
      if (held) out.set(x, here, z, WATER);
    }
  }

  /** What is under water, in patches: a third each for its shallows, its middle and its deepest. */
  private String bed(Waters.Column water, int x, int z) {
    double wide = plains.land().cover().near();
    Waters.Look look = plains.land().water();
    double deep = water.pond() + look.uneven() * plains.shape().wave(BEDS, wide, x, z);
    List<List<String>> beds = List.of(look.bed().shallow(), look.bed().middle(), look.bed().deep());
    List<String> here = beds.get(new Amount(deep).step(beds.size()));
    return pick(here, (1 + plains.shape().wave(POND_PATCHES, wide, x, z)) / 2);
  }

  /** How far a spot is on the way from a pond to where its wet ground ends, which is uneven. */
  private double dry(int x, int z) {
    double far = plains.land().water().bed().shore();
    double away = pond(x, z);
    Wet wet = wet();
    if (far == 0 || away > wet.waters.wetFrom()) return Double.POSITIVE_INFINITY;
    Cover.Look cover = plains.land().cover();
    double wave = plains.shape().wave(POND_PATCHES, cover.patch(), x, z);
    double bend = 1 + plains.land().water().uneven() * wave;
    double mixed = cover.soft() / 2 * wet.cover.uneven(x, z);
    return Math.max(0, (away / bend + mixed) / far);
  }

  /** The ground around a pond: one kind after the other on the way out, each wider than the last. */
  private String wet(double dry) {
    List<String> of = plains.land().water().bed().beside();
    double parts = of.size() * (of.size() + 1) / 2.0;
    return of.get(Math.min(of.size() - 1, (int) ((Math.sqrt(1 + 8 * dry * parts) - 1) / 2)));
  }

  /** Water on its way down, the way the game leaves it once it has settled. */
  private void pour(int x, int z, Waters water, BlockSink out) {
    Waters.Column here = water.at(x, z);
    out.set(x, here.top(), z, SPILLING);
    for (int y = here.top() - 1; y >= here.bottom(); y--) out.set(x, y, z, FALLING);
    int glow = plains.land().island().glow();
    // Under what holds the water, so its mist can be seen.
    int under = here.bottom() - 2;
    if (glow > 0 && !water.ends(x, z).contains(under)) out.set(x, under, z, Island.GLOW.formatted(glow));
  }

  /** Around the end of a waterfall, or the game would let it go on once anything touches it. */
  private static void hold(int x, int z, int below, Waters waters, BlockSink out) {
    Waters.Column here = waters.at(x, z);
    for (int y : waters.ends(x, z)) {
      boolean wet = here != null && here.falling() && y <= here.top() && y >= here.bottom();
      if (y < below && !wet) out.set(x, y, z, END);
    }
  }

  private static String pick(List<String> of, double at) {
    return of.get(Math.clamp((int) (at * of.size()), 0, of.size() - 1));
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

  /**
   * The rough shape that stands in when no pack can make a building for a file, behind barriers. It
   * wears like any other, in the file's color.
   */
  private void building(CityBuilding b, BlockRect chunk, BlockSink out) {
    BlockRect base = b.base();
    BlockRect shape = base.grow(-BARRIER_ROOM);
    Map<Palette.Spot, Palette.Spot> walls = new HashMap<>();
    for (int z = shape.minZ(); z < shape.maxZ(); z++)
      for (int x = shape.minX(); x < shape.maxX(); x++)
        for (int y = edge(shape, x, z) ? 1 : b.height(); y <= b.height(); y++) {
          Palette.Spot s =
              new Palette.Spot(
                  Palette.WALL, x, y, z, y == b.height(), Palette.Part.STANDS);
          walls.put(s, s);
        }
    FileFacts f = city.file(b);
    Palette.plain(f.color(), f.work().wear())
        .paint(walls, f.path().hashCode(), name -> 0)
        .forEach((s, block) -> {
          if (chunk.contains(s.x(), s.z())) out.set(s.x(), s.y(), s.z(), block);
        });
    int maxX = Math.min(base.maxX(), chunk.maxX());
    int maxZ = Math.min(base.maxZ(), chunk.maxZ());
    for (int z = Math.max(base.minZ(), chunk.minZ()); z < maxZ; z++)
      for (int x = Math.max(base.minX(), chunk.minX()); x < maxX; x++)
        if (edge(base, x, z))
          for (int y = 1; y <= BARRIER_HEIGHT; y++)
            out.set(x, y, z, BARRIER.get(Math.floorMod(x + y + z, BARRIER.size())));
  }

  private static boolean edge(BlockRect r, int x, int z) {
    return x == r.minX() || x == r.maxX() - 1 || z == r.minZ() || z == r.maxZ() - 1;
  }
}
