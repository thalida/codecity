package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The piece of land a city floats on, cut the way CodeCity's own is: around everything that stands
 * there with room to spare, only ever roughened outward, and tapering to a point far below.
 */
public final class Island {
  private static final String CRYSTAL = "minecraft:amethyst_block";
  private static final String TIP = "minecraft:amethyst_cluster[facing=down]";
  private static final String ROOTS = "minecraft:hanging_roots";
  /** What hangs in a garden besides vines and lanterns. */
  private static final List<String> GROWS =
      List.of(
          "minecraft:glow_lichen[up=true]", "minecraft:glow_lichen[up=true]", ROOTS,
          "minecraft:pale_hanging_moss[tip=true]", "minecraft:spore_blossom");
  /** Vines with glowing berries. Fully grown at the tip, so the game never makes them longer. */
  private static final String VINE = "minecraft:cave_vines_plant[berries=%b]";
  private static final String VINE_TIP = "minecraft:cave_vines[age=25,berries=true]";
  private static final double BERRIES = 0.3;
  private static final String CHAIN = "minecraft:iron_chain[axis=y]";
  private static final String LANTERN = "minecraft:lantern[hanging=true]";
  /** What a garden grows on, with leaves only where nothing has to hang from them. */
  private static final List<String> GARDEN =
      List.of(
          "minecraft:moss_block", "minecraft:moss_block", "minecraft:moss_block",
          "minecraft:azalea_leaves[persistent=true]",
          "minecraft:flowering_azalea_leaves[persistent=true]");
  private static final int LONGEST_CHAIN = 4;
  /** Lights a spot without being seen. */
  static final String GLOW = "minecraft:light[level=%d]";
  /** The lowest any of it reaches, a bit above where Minecraft's world ends. */
  static final int LOWEST = -376;
  private static final int FINEST = 2;
  /** A bigger island is worked out more roughly, or it would take too long. */
  private static final double MOST_SQUARES = 1e6;

  private static final int EDGE = 1;
  private static final int ROCK = 2;
  private static final int CRAGS = 3;
  private static final int SEAM = 4;
  private static final int COVES = 5;
  private static final int CHIPS = 6;
  private static final int PATCHES = 7;
  private static final int PEAKS = 8;
  private static final int GARDENS = 9;
  /** How many blocks across a crag is. */
  private static final int CRAG = 14;
  /** How many blocks deep a cove is and a chip as big as a crag, or pieces would nearly break off. */
  private static final double COVE = 8;
  private static final double CHIP = 2;
  /** Only this much of the rock from below can be seen, so only that is worth mixing. */
  private static final int SKIN = 10;
  /** How much of a wide island's depth is only in the mountains that hang from it. */
  private static final double HANGING = 0.7;
  /** How many blocks up or down the rock of a big island is uneven at most, to stay soft. */
  private static final double UNEVEN = 17;
  /** How many blocks of rock there are for one of earth. */
  private static final int ROCKY = 4;

  /** One place in every square this big has a light, and one in every bigger one some crystals. */
  private static final int CELL = 5;
  private static final int CLUSTER = 32;
  /** How many crystals there are in one place at most, and how far apart. */
  private static final int TOGETHER = 7;
  private static final double SPREAD = 6;
  private static final int SHORTEST = 5;
  private static final int LONGEST = 15;
  /** The same on the deepest island there is room for. */
  private static final int GIANT = 24;
  /** How much longer than wide a crystal is, from its middle. */
  private static final double SLIM = 4.5;
  /** From which share of the deepest rock on every place for crystals has some. */
  private static final double CRYSTALS_ALL = 0.95;
  /** One place in every square this big can have some gems, which are only deep in the rock. */
  private static final int VEIN = 15;
  private static final double SMALLEST_VEIN = 2.5;
  private static final double BIGGEST_VEIN = 4.6;
  /** How far apart seams are in a thick layer at most, and how much of that one takes. */
  private static final double SEAMS = 26;
  private static final double THIN_SEAM = 0.2;
  /** How many blocks across a garden and the rock between two are, about. */
  private static final double GARDEN_WIDE = 36;
  /** How much of the way to the middle has gardens, and how far one takes to thin out. */
  private static final double RIM = 0.4;
  private static final double THIN = 0.2;
  /** How uneven it is where one kind of earth or rock turns into the next, in waves and clumps. */
  private static final double SWAY = 0.05;
  private static final double CLUMPS = 0.02;
  /** How far around a spot its depth is evened out, as a share of the radius. */
  private static final double EVEN = 0.1;
  private static final int SHORTEST_VINE = 2;
  private static final int LONGEST_VINE = 11;

  /**
   * @param shown whether the land ends at all
   * @param buffer how far it goes past what stands on it, as a share of the longest side of that
   * @param irregularity how much farther than that its edge can be, as a share of its radius
   * @param depth how deep it is, as a share of its radius
   * @param roundness from 0 for a point to 1 for a bowl
   * @param grass how thick the earth on it is, as a share of its radius
   * @param waves how uneven it is in wide round masses, where 0 is a smooth bowl
   * @param ground what it is made of
   * @param crystals how many places deep under it have crystals, from 0 to 1
   * @param crystalsFrom how deep the rock has to be for them, as a share of the deepest
   * @param gardens how much of the rock near its edge is a hanging garden, from 0 to 1
   * @param thick how many blocks thick the moss in the middle of a garden is
   * @param growth how much of a garden has something small hanging from it, from 0 to 1
   * @param vines how much of a garden has a vine with glowing berries, from 0 to 1
   * @param lanterns how much of a garden has a lantern, from 0 to 1
   * @param glow how bright it is lit from below, from 0 to Minecraft's 15
   */
  public record Look(
      boolean shown, double buffer, double irregularity, double depth, double roundness,
      double grass, double waves, Ground ground, double crystals, double crystalsFrom,
      double gardens, double thick, double growth, double vines, double lanterns, int glow) {
    static final Look NONE =
        new Look(
            false, 0.3, 0, 1, 0, 0, 0, Ground.NONE, 0, 0, 0, 0, 0, 0, 0, 0);
  }

  /**
   * @param layers the kinds of earth and rock it has in layers, from the top down
   * @param seams thin ones of another kind in each of those
   * @param meadow the soil under grass, in patches, as the next two are
   * @param wet the soil under and around water
   * @param woods the soil under the forest
   * @param gems what's in its rock in small groups, from common to rare, which are the deepest
   * @param many how many places have gems, from 0 to 1
   * @param gemsFrom how deep the rock has to be for them, as a share of the deepest
   * @param rocky from 1, every layer as thick as the others, to 0, the upper ones ever thinner
   */
  public record Ground(
      List<String> layers, List<String> seams, List<String> meadow, List<String> wet,
      List<String> woods, List<String> gems, double many, double gemsFrom,
      double rocky) {
    static final Ground NONE =
        new Ground(
            List.of(CityRenderer.STONE), List.of(), List.of(CityRenderer.DIRT),
            List.of(CityRenderer.DIRT), List.of(CityRenderer.DIRT), List.of(), 0, 0, 1);
  }

  /** What is on top of a column, which its soil goes with. */
  enum Above {
    MEADOW,
    WET,
    WOODS
  }

  private final Look look;
  private final Plains.Shape shape;
  private final double radius;
  /** How far each spot is from the sky around the island, and where its smoothest edge would be. */
  private final Room room;
  private final double far;
  private final double edge;
  private final double middle;
  private final BlockRect bounds;
  private final int earth;
  private final double deepest;
  private final double longest;
  /** From 0 for an island as deep as it should be to 1 for one far too wide for the world. */
  private final double flat;
  private final Map<Long, List<Crystal>> clusters = new ConcurrentHashMap<>();

  Island(List<BlockRect> standing, Look look, Plains.Shape shape) {
    this.look = look;
    this.shape = shape;
    BlockRect all = standing.stream().reduce(BlockRect::union).orElseThrow();
    double across = Math.max(all.maxX() - all.minX(), all.maxZ() - all.minZ());
    double buffer = across * look.buffer();
    radius = across / 2 + buffer;
    double rough = radius * look.irregularity();
    // Closed off from this far out, so gaps between streets don't become bays.
    far = radius + buffer + rough;
    BlockRect area = all.grow((int) Math.ceil(far) + 8 * FINEST);
    int step =
        (int) Math.max(FINEST, Math.ceil(Math.sqrt(area.area() / MOST_SQUARES)));
    area = area.grow(3 * step);
    room = new Room(area, standing, step).within(far);
    edge = far - buffer;
    double most = 0;
    for (float f : room.free) most = Math.max(most, f);
    middle = Math.max(1, most - edge + rough);
    bounds = all.grow((int) Math.ceil(buffer + rough));
    earth = Math.max(1, (int) Math.round(radius * look.grass()));
    deepest = Math.min(radius * look.depth(), -LOWEST - GIANT);
    longest = Math.max(LONGEST, GIANT * deepest / (-LOWEST - GIANT));
    flat = 1 - deepest / Math.max(deepest, radius * look.depth());
  }

  /** No smaller than all of it. */
  BlockRect bounds() {
    return bounds;
  }

  boolean has(int x, int z) {
    return inland(x, z) > 0;
  }

  double radius() {
    return radius;
  }

  /**
   * The land around what stands on it, by a spot in each square of it.
   *
   * @param step how wide those squares are
   */
  record Open(List<int[]> spots, int step) {
    double area() {
      return (double) spots.size() * step * step;
    }

    /** Anywhere on it. */
    int[] any(SplittableRandom random) {
      int[] at = spots.get(random.nextInt(spots.size()));
      return new int[] {at[0] + random.nextInt(step), at[1] + random.nextInt(step)};
    }
  }

  /** All land at least this far outside the outline of what stands on it. */
  Open open(double away) {
    int step = Math.max(1, (int) Math.ceil(Math.sqrt(bounds.area() / MOST_SQUARES)));
    List<int[]> spots = new ArrayList<>();
    for (int x = bounds.minX(); x < bounds.maxX(); x += step)
      for (int z = bounds.minZ(); z < bounds.maxZ(); z += step)
        if (out(x, z) >= away && has(x, z)) spots.add(new int[] {x, z});
    return new Open(spots, step);
  }

  /** How many blocks deep it is at its lowest. */
  double deep() {
    return deepest;
  }

  /** How far outside the outline of all that stands on it a spot is, or 0 and less within. */
  double out(int x, int z) {
    return far - room.at(x, z);
  }

  /** How far from the edge a spot is, or 0 and less past it. */
  double inland(int x, int z) {
    double away = room.at(x, z);
    if (away == 0) return -1;
    double all = radius * look.irregularity();
    double cove = Math.min(COVE, all / 3);
    double chip = Math.min(CHIP, all / 10);
    double rough =
        (all - cove - chip) * (1 + shape.wave(EDGE, radius * 0.6, x, z))
            + cove * (1 + shape.wave(COVES, 3 * CRAG, x, z))
            + chip * (1 + shape.wave(CHIPS, CRAG, x, z));
    return away - edge + rough / 2;
  }

  /**
   * Everything below the top block of a column.
   *
   * @return the lowest block there
   */
  int under(int x, int top, int z, Above above, BlockSink out) {
    int depth = depth(x, z);
    int crystal = crystal(x, z, depth);
    double garden = crystal > 0 ? 0 : garden(x, z);
    int more = crystal > 0 ? crystal : (int) Math.round(look.thick() * Math.sqrt(garden));
    int bottom = Math.max(LOWEST, rock(x, top, z, depth) - more);
    int rock = bottom + more;
    int soil = top - Math.clamp((top - rock) / ROCKY, 1, earth);
    String[] column = new String[top - rock];
    for (int y = top - 1; y >= rock; y--) {
      boolean seen = y < rock + SKIN;
      String block = y >= soil ? CityRenderer.DIRT : CityRenderer.STONE;
      if (seen) block = y >= soil ? soil(above, x, y, z) : stone(x, y, z);
      column[y - rock] = block;
    }
    boolean gem = gems(x, z, soil - rock, depth, column);
    for (int i = 0; i < column.length; i++) out.set(x, rock + i, z, column[i]);
    SplittableRandom random = random(x, z);
    boolean solid = false;
    for (int y = rock - 1; y >= bottom; y--) {
      String block = y > bottom ? CRYSTAL : TIP;
      if (crystal == 0) block = GARDEN.get(random.nextInt(GARDEN.size()));
      out.set(x, y, z, block);
      solid = block.equals(GARDEN.getFirst());
    }
    int low = bottom - (solid ? hang(x, bottom - 1, z, garden, random, out) : 0);
    // Lights that can't be seen themselves, so the rock isn't black.
    if (low == bottom && low > LOWEST && look.glow() > 0 && (gem || middle(x, z)))
      out.set(x, --low, z, GLOW.formatted(look.glow()));
    return low;
  }

  /** The lowest rock in a column, without what hangs from it. */
  int rock(int x, int top, int z) {
    return rock(x, top, z, depth(x, z));
  }

  private int rock(int x, int top, int z, int depth) {
    // Follows the hills on top near the edge, or every hill there would end in a wall.
    double follows = 1 - Math.clamp(inland(x, z) / deepest, 0, 1);
    return Math.min((int) Math.round(top * follows) - depth, top - 1);
  }

  /** What hangs from the lowest block of a garden, if anything, and how many blocks long it is. */
  private int hang(int x, int top, int z, double garden, SplittableRandom random, BlockSink out) {
    double chance = random.nextDouble();
    // The longest are in the middle of a garden.
    int length =
        SHORTEST_VINE + (int) ((LONGEST_VINE - SHORTEST_VINE) * garden * random.nextDouble());
    if (top - LONGEST_VINE <= LOWEST) return 0;
    if ((chance -= look.vines()) < 0) {
      vine(x, top, z, length, random, out);
      return length;
    }
    if ((chance -= look.lanterns()) < 0) {
      int chain = random.nextInt(LONGEST_CHAIN);
      for (int i = 0; i < chain; i++) out.set(x, top - i, z, CHAIN);
      out.set(x, top - chain, z, LANTERN);
      return chain + 1;
    }
    if (chance - look.growth() >= 0) return 0;
    out.set(x, top, z, GROWS.get(random.nextInt(GROWS.size())));
    return 1;
  }

  private static void vine(int x, int top, int z, int length, SplittableRandom random, BlockSink out) {
    for (int i = 0; i < length - 1; i++)
      out.set(x, top - i, z, VINE.formatted(random.nextDouble() < BERRIES));
    out.set(x, top - length + 1, z, VINE_TIP);
  }

  private String soil(Above above, int x, int y, int z) {
    List<String> of =
        switch (above) {
          case MEADOW -> look.ground().meadow();
          case WET -> look.ground().wet();
          case WOODS -> look.ground().woods();
        };
    double at = (1 + shape.wave(PATCHES, CRAG, x + 0.8 * y, z - 0.6 * y)) / 2;
    return of.get(Math.clamp((int) (at * of.size()), 0, of.size() - 1));
  }

  /** Layers of earth and then rock, each a little uneven, with thin seams in them. */
  private String stone(int x, int y, int z) {
    List<String> layers = look.ground().layers();
    List<String> seams = look.ground().seams();
    double at =
        -y / deepest + SWAY * shape.wave(SEAM, 5 * CRAG, x, z)
            + CLUMPS * shape.wave(PATCHES, CRAG, x + 0.8 * y, z - 0.6 * y);
    int layer =
        Math.clamp(
            (int) (Math.pow(Math.max(0, at), look.ground().rocky()) * layers.size()), 0,
            layers.size() - 1);
    double thick = deepest / layers.size();
    double in = at * deepest / (thick / Math.ceil(thick / SEAMS));
    boolean seam =
        layer < seams.size() && Math.abs(in - Math.floor(in) - 0.5) < THIN_SEAM / 2;
    return (seam ? seams : layers).get(layer);
  }

  /**
   * Small groups of gems where the rock can be seen, rarer ones only the deeper it is.
   *
   * @return whether this is the middle of one, which is lit so the gems can be told apart
   */
  private boolean gems(int x, int z, int soil, int depth, String[] blocks) {
    List<String> gems = look.ground().gems();
    if (gems.isEmpty() || depth < look.ground().gemsFrom() * deepest) return false;
    int column = Math.floorDiv(x, VEIN);
    int row = Math.floorDiv(z, VEIN);
    SplittableRandom random = random(column + 29, row - 17);
    if (random.nextDouble() >= look.ground().many()) return false;
    double size = random.nextDouble(SMALLEST_VEIN, BIGGEST_VEIN);
    double off = BIGGEST_VEIN + 1;
    double atX = column * VEIN + random.nextDouble(off, VEIN - off);
    double atZ = row * VEIN + random.nextDouble(off, VEIN - off);
    double away = Math.hypot(x - atX, (z - atZ) * random.nextDouble(0.8, 1.6));
    if (away >= size) return false;
    double deep = depth((int) atX, (int) atZ) / deepest;
    double from = look.ground().gemsFrom();
    double rare = Math.clamp((deep - from) / (1 - from), 0, 1);
    double which = Math.pow(random.nextDouble(), 1.3) * (0.4 + 0.6 * rare);
    String gem = gems.get(Math.min(gems.size() - 1, (int) (which * gems.size())));
    int high = (int) Math.ceil(size - away) + 1;
    Arrays.fill(blocks, 0, Math.clamp(soil, 0, high), gem);
    return x == (int) Math.floor(atX) && z == (int) Math.floor(atZ);
  }

  /** From 0 for bare rock to 1 in the middle of a garden, which are mostly close to the edge. */
  private double garden(int x, int z) {
    double rim = Math.clamp(1 - inland(x, z) / (RIM * Math.min(middle, deepest)), 0, 1);
    double most = look.gardens() * (0.6 + 0.4 * rim);
    double here = (1 + shape.wave(GARDENS, GARDEN_WIDE, x, z)) / 2;
    return look.gardens() == 0 ? 0 : Math.clamp((here - 1 + most) / THIN, 0, 1);
  }

  /** CodeCity's own curve from the edge to the lowest point. */
  private double curve(double inland, double middle) {
    double in = Math.clamp(inland / middle, 0, 1);
    double taper = 2 - 1.93 * look.roundness();
    return Math.pow(1 - Math.pow(1 - in, 1 / taper), 0.8);
  }

  /** How far from the edge a spot is, but without the small bits that are broken off there. */
  private double evenly(int x, int z) {
    int off = (int) Math.max(1, radius * EVEN);
    double away = 0;
    for (int dx = -1; dx <= 1; dx++)
      for (int dz = -1; dz <= 1; dz++) away += room.at(x + dx * off, z + dz * off) / 9;
    double all = radius * look.irregularity();
    double loose = Math.min(COVE, all / 3) + Math.min(CHIP, all / 10);
    return away - edge + ((all - loose) * (1 + shape.wave(EDGE, radius * 0.6, x, z)) + loose) / 2;
  }

  /** One heavy bowl of big round masses, with full flanks however wide it is. */
  private int depth(int x, int z) {
    double inland = evenly(x, z);
    double slope = Math.clamp(inland / deepest, 0, 1);
    double down = (1 - flat) * curve(inland, middle) + flat * slope;
    // One point would look like a plate this wide, so it gets many.
    double peak = (1 + shape.wave(PEAKS, 1.5 * deepest, x, z)) / 2;
    down *= 1 - HANGING * flat * (1 - peak * peak * (3 - 2 * peak));
    double uneven = look.waves() * Math.min(UNEVEN, 2 * look.irregularity() * deepest);
    double soft = Math.max(2 * CRAG, deepest / 3);
    double rough =
        lump(shape.wave(ROCK, radius / 2, x, z)) + lump(shape.wave(CRAGS, soft, x, z)) / 2
            + lump(shape.wave(CRAGS, 2 * CRAG, x, z)) / 3;
    double depth = deepest * down + uneven * Math.min(1, 2 * down) * rough;
    return (int) Math.clamp(Math.round(depth), 2L, (long) -LOWEST - GIANT);
  }

  /** Round where it hangs lowest and narrow in between, like the under of a cloud. */
  private static double lump(double wave) {
    double up = (1 - wave) / 2;
    return 1 - 2 * up * up;
  }

  /** The one place in each square where a light hangs. */
  private static boolean middle(int x, int z) {
    int column = Math.floorDiv(x, CELL);
    int row = Math.floorDiv(z, CELL);
    SplittableRandom random = random(column, row);
    random.nextDouble();
    return x == column * CELL + random.nextInt(CELL) && z == row * CELL + random.nextInt(CELL);
  }

  private static SplittableRandom random(int column, int row) {
    return new SplittableRandom(column * 341_873_128_712L + row * 132_897_987_541L);
  }

  private record Crystal(double x, double z, double length) {}

  /** A tall crystal with shorter ones close around it, or none. */
  private List<Crystal> cluster(int column, int row) {
    SplittableRandom random = random(column - 7, row + 13);
    double chance = random.nextDouble();
    if (chance >= look.crystals()) return List.of();
    double x = (column + random.nextDouble()) * CLUSTER;
    double z = (row + random.nextDouble()) * CLUSTER;
    double deep = depth((int) x, (int) z) / deepest;
    double from = look.crystalsFrom();
    double fits = Math.clamp((deep - from) / (CRYSTALS_ALL - from), 0, 1);
    if (chance >= look.crystals() * fits) return List.of();
    double tall = random.nextDouble((SHORTEST + longest) / 2, longest);
    List<Crystal> out = new ArrayList<>(List.of(new Crystal(x, z, tall)));
    int more = random.nextInt(TOGETHER / 2, TOGETHER);
    double turn = random.nextDouble(2 * Math.PI);
    for (int i = 0; i < more; i++) {
      double way = turn + 2 * Math.PI * i / more;
      double off = SPREAD * random.nextDouble(0.5, 1) * tall / LONGEST;
      double length = Math.max(SHORTEST, tall * random.nextDouble(0.3, 0.7));
      out.add(new Crystal(x + off * Math.cos(way), z + off * Math.sin(way), length));
    }
    return out;
  }

  /** How far a crystal reaches out of the rock in one column. */
  private int crystal(int x, int z, int depth) {
    double most = 0;
    int column = Math.floorDiv(x, CLUSTER);
    int row = Math.floorDiv(z, CLUSTER);
    for (int c = column - 1; c <= column + 1; c++)
      for (int r = row - 1; r <= row + 1; r++) {
        int atColumn = c;
        int atRow = r;
        List<Crystal> here =
            clusters.computeIfAbsent(CityRenderer.key(c, r), k -> cluster(atColumn, atRow));
        for (Crystal k : here) {
          double full = Math.min(k.length, depth);
          double wide = Math.max(1, full / SLIM);
          most = Math.max(most, full * (1 - Math.hypot(x - k.x, z - k.z) / wide));
        }
      }
    return (int) Math.round(most);
  }
}
