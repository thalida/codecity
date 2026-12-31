package io.codecity.core.render;

import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The piece of land a city floats on, cut the way CodeCity's own is: around everything that stands
 * there with room to spare, only ever roughened outward, and tapering to a point far below.
 */
public final class Island {
  private static final String CRYSTAL = "minecraft:amethyst_block";
  private static final String TIP = "minecraft:amethyst_cluster[facing=down]";
  /** Rock and earth in patches, as they are where Minecraft's own cliffs are weathered. */
  private static final List<String> ROCKS =
      List.of(
          "minecraft:moss_block", "minecraft:mossy_cobblestone", "minecraft:cobblestone",
          CityRenderer.STONE, CityRenderer.STONE, "minecraft:andesite", "minecraft:tuff");
  private static final List<String> EARTH =
      List.of("minecraft:rooted_dirt", CityRenderer.DIRT, CityRenderer.DIRT, "minecraft:coarse_dirt");
  /** What the game has around amethyst. */
  private static final List<String> PALE =
      List.of(
          "minecraft:moss_block", "minecraft:andesite", "minecraft:diorite", "minecraft:calcite",
          "minecraft:calcite", "minecraft:dripstone_block", CityRenderer.STONE);
  /** An island deeper than this is pale from the same height as one this deep. */
  private static final double PALE_FROM = 80;
  /** What hangs from bare rock, and from earth where there's no rock under it. */
  private static final List<String> GROWS =
      List.of(
          "minecraft:glow_lichen[up=true]",
          "minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]");
  private static final String ROOTS = "minecraft:hanging_roots";
  private static final String GLOW = "minecraft:light[level=%d]";
  static final Set<String> PALETTE =
      Stream.of(
              ROCKS, EARTH, PALE, GROWS, List.of(CRYSTAL, TIP, ROOTS),
              IntStream.rangeClosed(1, 15).mapToObj(GLOW::formatted).toList())
          .flatMap(List::stream)
          .collect(Collectors.toUnmodifiableSet());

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
  private static final int LEDGES = 9;
  /** How many blocks across a ledge is, how far it sticks out, and how mixed rock is up close. */
  private static final int LEDGE = 6;
  private static final double OUT = 3;
  private static final double SPECKLE = 0.35;
  /** How many blocks across a crag is. */
  private static final int CRAG = 14;
  /** How many blocks deep a cove is and a chip as big as a crag, or pieces would nearly break off. */
  private static final double COVE = 8;
  private static final double CHIP = 2;
  /** Only this much of the rock from below can be seen, so only that is worth mixing. */
  private static final int SKIN = 10;
  /** How much of a wide island's depth is only in the mountains that hang from it. */
  private static final double HANGING = 0.7;
  /** How many blocks of rock there are for one of earth. */
  private static final int ROCKY = 4;

  /** One place in every square this big can have a crystal. */
  private static final int CELL = 12;
  private static final int SHORTEST = 3;
  private static final int LONGEST = 15;
  /** The same on the deepest island there is room for. */
  private static final int GIANT = 24;
  /** How many blocks up or down the rock of a big island is uneven at most, to stay soft. */
  private static final double UNEVEN = 17;
  /** How much longer than wide a crystal is, from its middle. */
  private static final double SLIM = 4.5;

  /**
   * @param shown whether the land ends at all
   * @param buffer how far it goes past what stands on it, as a share of the longest side of that
   * @param irregularity how much farther than that its edge can be, as a share of its radius
   * @param depth how deep it is, as a share of its radius
   * @param roundness from 0 for a point to 1 for a bowl
   * @param grass how thick the earth on it is, as a share of its radius
   * @param crystals how many places under it have crystals, from 0 to 1
   * @param rough how uneven and mixed its rock is, from 0 for smooth
   * @param growth how much of the rock has something small hanging from it, from 0 to 1
   * @param glow how bright it is lit from below, from 0 to Minecraft's 15
   */
  public record Look(
      boolean shown, double buffer, double irregularity, double depth, double roundness,
      double grass, double crystals, double rough,
      double growth, int glow) {}

  private final Look look;
  private final Plains.Shape shape;
  private final double radius;
  /** How far each spot is from the sky around the island, and where its smoothest edge would be. */
  private final Room room;
  private final double edge;
  private final double middle;
  private final BlockRect bounds;
  private final int earth;
  private final double deepest;
  private final double longest;
  /** From 0 for an island as deep as it should be to 1 for one far too wide for the world. */
  private final double flat;

  Island(List<BlockRect> standing, Look look, Plains.Shape shape) {
    this.look = look;
    this.shape = shape;
    BlockRect all = standing.stream().reduce(BlockRect::union).orElseThrow();
    double across = Math.max(all.maxX() - all.minX(), all.maxZ() - all.minZ());
    double buffer = across * look.buffer();
    radius = across / 2 + buffer;
    double rough = radius * look.irregularity();
    // Closed off from this far out, so gaps between streets don't become bays.
    double far = radius + buffer + rough;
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

  /** How far from the edge a spot is, or 0 and less past it. */
  private double inland(int x, int z) {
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

  /** Everything below the top block of a column. */
  void under(int x, int top, int z, BlockSink out) {
    int depth = depth(x, z);
    int crystal = crystal(x, z, depth);
    // Follows the hills on top near the edge, or every hill there would end in a wall.
    double follows = 1 - Math.clamp(inland(x, z) / deepest, 0, 1);
    int under = (int) Math.round(top * follows) - depth;
    int bottom = Math.max(LOWEST, Math.min(under, top - 1) - crystal);
    int rock = bottom + crystal;
    double deep = -Math.min(deepest, PALE_FROM) * (0.45 + 0.12 * shape.wave(SEAM, 3 * CRAG, x, z));
    int soil = top - Math.clamp((top - rock) / ROCKY, 1, earth);
    for (int y = top - 1; y >= rock; y--) {
      boolean seen = y < rock + SKIN;
      String block;
      if (y >= soil) block = seen ? patch(EARTH, x, y, z) : CityRenderer.DIRT;
      else block = seen ? patch(y <= deep ? PALE : ROCKS, x, y, z) : CityRenderer.STONE;
      out.set(x, y, z, block);
    }
    for (int y = rock - 1; y >= bottom; y--) out.set(x, y, z, y > bottom ? CRYSTAL : TIP);
    if (bottom <= LOWEST) return;
    SplittableRandom random = random(x, z);
    if (look.glow() > 0 && middle(x, z)) out.set(x, bottom - 1, z, GLOW.formatted(look.glow()));
    else if (crystal == 0 && random.nextDouble() < look.growth())
      out.set(
          x, bottom - 1, z,
          rock >= soil ? ROOTS : GROWS.get(random.nextInt(GROWS.size())));
  }

  private String patch(List<String> of, int x, int y, int z) {
    double speckle = SPECKLE * look.rough() * (random(x + 31 * y, z - 17 * y).nextDouble() - 0.5);
    double at = (1 + shape.wave(PATCHES, CRAG / 2.0, x + 0.8 * y, z - 0.6 * y)) / 2 + speckle;
    return of.get(Math.clamp((int) (at * of.size()), 0, of.size() - 1));
  }

  /** CodeCity's own curve from the edge to the lowest point. */
  private double curve(double inland, double middle) {
    double in = Math.clamp(inland / middle, 0, 1);
    double taper = 2 - 1.93 * look.roundness();
    return Math.pow(1 - Math.pow(1 - in, 1 / taper), 0.8);
  }

  /** Sloping in evenly from the edge however wide it is, and rocks hanging off it. */
  private int depth(int x, int z) {
    double inland = inland(x, z);
    double slope = Math.clamp(inland / deepest, 0, 1);
    double down = (1 - flat) * curve(inland, middle) + flat * slope;
    // One point would look like a plate this wide, so it gets many.
    double peak = (1 + shape.wave(PEAKS, 1.5 * deepest, x, z)) / 2;
    down *= 1 - HANGING * flat * (1 - peak * peak * (3 - 2 * peak));
    double uneven = Math.min(UNEVEN, 2 * look.irregularity() * deepest);
    double soft = Math.max(CRAG, deepest / 6);
    double rough =
        shape.wave(ROCK, radius / 2, x, z) + shape.wave(CRAGS, soft, x, z);
    double depth = deepest * down + uneven * Math.min(1, 2 * down) * rough;
    depth += OUT * look.rough() * Math.min(1, 8 * down) * shape.wave(LEDGES, LEDGE, x, z);
    return (int) Math.clamp(Math.round(depth), 2L, (long) -LOWEST - GIANT);
  }

  /** The one place in each square that can have a crystal, and where the light hangs. */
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

  /** How far a crystal reaches out of the rock here. */
  private int crystal(int x, int z, int depth) {
    if (look.crystals() == 0) return 0;
    double most = 0;
    int column = Math.floorDiv(x, CELL);
    int row = Math.floorDiv(z, CELL);
    for (int c = column - 1; c <= column + 1; c++)
      for (int r = row - 1; r <= row + 1; r++) {
        SplittableRandom random = random(c, r);
        if (random.nextDouble() >= look.crystals()) continue;
        double away =
            Math.hypot(
                x - c * CELL - random.nextInt(CELL), z - r * CELL - random.nextInt(CELL));
        double full = random.nextDouble(SHORTEST, longest);
        most = Math.max(most, Math.min(full, depth) * (1 - away / Math.max(1, full / SLIM)));
      }
    return (int) Math.round(most);
  }
}
