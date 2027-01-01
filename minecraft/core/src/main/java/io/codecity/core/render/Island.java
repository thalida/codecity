package io.codecity.core.render;

import java.util.List;
import java.util.SplittableRandom;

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
  private static final String ROOTS = "minecraft:hanging_roots";
  /** What hangs from bare rock, where there's no earth for roots. */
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
  /** Soft round tufts of green, with leaves only where nothing has to hang from them. */
  private static final List<String> TUFT =
      List.of(
          "minecraft:moss_block", "minecraft:moss_block", "minecraft:azalea_leaves[persistent=true]",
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

  /** One place in every square this big can have a crystal or a tuft. */
  private static final int CELL = 12;
  private static final int SHORTEST = 3;
  private static final int LONGEST = 15;
  /** The same on the deepest island there is room for. */
  private static final int GIANT = 24;
  /** How many blocks up or down the rock of a big island is uneven at most, to stay soft. */
  private static final double UNEVEN = 17;
  /** How much longer than wide a crystal is, from its middle. */
  private static final double SLIM = 4.5;
  /** How much shorter than wide a tuft is, from its middle. */
  private static final double PLUMP = 0.8;
  private static final int SHORTEST_VINE = 2;
  private static final int LONGEST_VINE = 9;

  /**
   * @param shown whether the land ends at all
   * @param buffer how far it goes past what stands on it, as a share of the longest side of that
   * @param irregularity how much farther than that its edge can be, as a share of its radius
   * @param depth how deep it is, as a share of its radius
   * @param roundness from 0 for a point to 1 for a bowl
   * @param grass how thick the earth on it is, as a share of its radius
   * @param crystals how many places under it have crystals, from 0 to 1
   * @param tufts how many places under it have a tuft of moss and azalea instead, from 0 to 1
   * @param rough how uneven and mixed its rock is, from 0 for smooth
   * @param round how much its rock hangs down in round lumps and not in points, from 0 to 1
   * @param growth how much of the rock has something small hanging from it, from 0 to 1
   * @param vines how much of it has a vine with glowing berries, from 0 to 1
   * @param lanterns how much of it has a lantern, from 0 to 1
   * @param glow how bright it is lit from below, from 0 to Minecraft's 15
   */
  public record Look(
      boolean shown, double buffer, double irregularity, double depth, double roundness,
      double grass, double crystals, double tufts, double rough, double round, double growth,
      double vines, double lanterns, int glow) {}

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
  int under(int x, int top, int z, BlockSink out) {
    int depth = depth(x, z);
    Hanging hangs = hanging(x, z, depth);
    int more = hangs.length;
    int bottom = Math.max(LOWEST, rock(x, top, z, depth) - more);
    int rock = bottom + more;
    double deep = -Math.min(deepest, PALE_FROM) * (0.45 + 0.12 * shape.wave(SEAM, 3 * CRAG, x, z));
    int soil = top - Math.clamp((top - rock) / ROCKY, 1, earth);
    for (int y = top - 1; y >= rock; y--) {
      boolean seen = y < rock + SKIN;
      String block;
      if (y >= soil) block = seen ? patch(EARTH, x, y, z) : CityRenderer.DIRT;
      else block = seen ? patch(y <= deep ? PALE : ROCKS, x, y, z) : CityRenderer.STONE;
      out.set(x, y, z, block);
    }
    SplittableRandom random = random(x, z);
    boolean solid = more == 0;
    for (int y = rock - 1; y >= bottom; y--) {
      String block = y > bottom ? CRYSTAL : TIP;
      if (hangs.tuft) block = TUFT.get(random.nextInt(TUFT.size()));
      out.set(x, y, z, block);
      solid = block.equals(TUFT.getFirst());
    }
    int low = bottom - (solid ? hang(x, bottom - 1, z, rock >= soil, random, out) : 0);
    // Lights that can't be seen themselves, so the rock isn't black.
    if (low == bottom && low > LOWEST && look.glow() > 0 && middle(x, z))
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

  /** What hangs from the lowest block of a column, if anything, and how many blocks long it is. */
  private int hang(int x, int top, int z, boolean earth, SplittableRandom random, BlockSink out) {
    double chance = random.nextDouble();
    double much = random.nextDouble();
    // Most are short, or they would look like a curtain.
    int length = SHORTEST_VINE + (int) ((LONGEST_VINE - SHORTEST_VINE) * much * much);
    if (top - LONGEST_VINE <= LOWEST) return 0;
    if ((chance -= look.vines()) < 0) {
      for (int i = 0; i < length - 1; i++)
        out.set(x, top - i, z, VINE.formatted(random.nextDouble() < BERRIES));
      out.set(x, top - length + 1, z, VINE_TIP);
      return length;
    }
    if ((chance -= look.lanterns()) < 0) {
      int chain = random.nextInt(LONGEST_CHAIN);
      for (int i = 0; i < chain; i++) out.set(x, top - i, z, CHAIN);
      out.set(x, top - chain, z, LANTERN);
      return chain + 1;
    }
    if (chance - look.growth() >= 0) return 0;
    out.set(x, top, z, earth ? ROOTS : GROWS.get(random.nextInt(GROWS.size())));
    return 1;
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
        lump(shape.wave(ROCK, radius / 2, x, z)) + lump(shape.wave(CRAGS, soft, x, z));
    double depth = deepest * down + uneven * Math.min(1, 2 * down) * rough;
    depth += OUT * look.rough() * Math.min(1, 8 * down) * shape.wave(LEDGES, LEDGE, x, z);
    return (int) Math.clamp(Math.round(depth), 2L, (long) -LOWEST - GIANT);
  }

  /** Makes whatever hangs lowest rounder, and the gaps between narrower, like the under of a cloud. */
  private double lump(double wave) {
    double up = (1 - wave) / 2;
    return wave * (1 - look.round()) + (1 - 2 * up * up) * look.round();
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

  /** How far a crystal or a tuft reaches out of the rock in one column. */
  private record Hanging(int length, boolean tuft) {}

  private Hanging hanging(int x, int z, int depth) {
    double most = 0;
    boolean tuft = false;
    int column = Math.floorDiv(x, CELL);
    int row = Math.floorDiv(z, CELL);
    for (int c = column - 1; c <= column + 1; c++)
      for (int r = row - 1; r <= row + 1; r++) {
        SplittableRandom random = random(c, r);
        double which = random.nextDouble();
        if (which >= look.crystals() + look.tufts()) continue;
        double away =
            Math.hypot(
                x - c * CELL - random.nextInt(CELL), z - r * CELL - random.nextInt(CELL));
        double full = Math.min(random.nextDouble(SHORTEST, longest), depth);
        boolean round = which >= look.crystals();
        double wide = round ? Math.min(CELL, full / 2 / PLUMP) : Math.max(1, full / SLIM);
        double in = Math.max(0, 1 - away / wide);
        double here = round ? wide * PLUMP * Math.sqrt(in * (2 - in)) : full * in;
        if (here <= most) continue;
        most = here;
        tuft = round;
      }
    return new Hanging((int) Math.round(most), tuft);
  }
}
