package io.codecity.core.render;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.IntBinaryOperator;

/**
 * Ponds outside the outline of what stands on an island. Some lie at its edge and fall off it
 * through gaps in their shore. Each lies at one height with solid ground or more water on every
 * side, so none of it ever moves.
 */
public final class Waters {
  /**
   * @param ponds how many an island has with land all around them
   * @param spilling how many more lie at its edge and fall off it
   * @param across how wide they are, as a share of how far the island is from side to side
   * @param tries how many spots each one tries before it is left out
   * @param gaps how many gaps each of those at the edge has in its shore
   * @param gap how wide one of them is, as a share of its pond
   * @param away how many blocks they stay off everything that stands on the island
   * @param fall how far water falls off the edge, as a share of how deep the island is
   * @param bed what ponds are made of
   */
  public record Look(
      int ponds, int spilling, double across, int tries, int gaps, double gap, double away,
      double fall, Bed bed) {
    static final Look NONE = new Look(0, 0, 0, 0, 0, 0, 0, 0, Bed.NONE);
  }

  /**
   * The ground in and around a pond. In it blocks beside each other in a list also lie beside each
   * other, and those in the middle of it are the most common.
   *
   * @param shore about how many blocks out from it the last wet ground is
   * @param beside what that is, from the water out
   */
  public record Bed(
      double shore, List<String> beside, List<String> shallow, List<String> middle,
      List<String> deep) {
    static final Bed NONE = new Bed(0, List.of(), List.of(), List.of(), List.of());
  }

  /**
   * One column of water with the ground under it, or of water falling past the edge.
   *
   * @param pond how deep it is for the pond it is in, up to 1 at its deepest
   */
  record Column(int top, int bottom, boolean falling, double pond) {}

  /** How much narrower water may get to fit in. */
  private static final double NARROWER = 0.7;
  private static final int[][] BESIDE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
  private static final int[][] AROUND_ONE = {
    {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
  };
  /** An island smaller than this from middle to edge has less water, as it would be all water. */
  private static final double SMALL = 100;
  /** The narrowest ponds where there is room, from their middle to each side. */
  private static final double POND = 6;
  /** How far one at the edge is from it, as a share of how far it reaches. */
  private static final double OFF = 0.7;
  /** How many blocks of land are between it and the edge, at least and at most. */
  private static final double RIM = 2;
  private static final double WIDE_RIM = 5;
  /** How much of the side toward the edge has gaps, as a share of how far it reaches. */
  private static final double OPEN = 0.5;
  /** How far the ground slopes down to the water at least and at most. */
  private static final int BANK = 9;
  private static final int LONG_BANK = 24;
  /** How many blocks of that there are for each one down. */
  private static final double SLOPE = 2;
  /** What is steeper than its banks can be would need cliffs around its water. */
  private static final int STEEP = 2;
  private static final int DEEP = 3;
  /** As far down as light reaches in water. */
  static final int DEEPEST = 15;
  /** How far apart spots are to tell which way the edge is, in steps. */
  private static final int AROUND = 4;
  /** How much shorter than the middle of a waterfall its sides are, and any part by chance. */
  private static final double SIDES = 0.6;
  private static final double UNEVEN = 0.45;

  /** How much farther than round a pond gets where its shore is farthest out. */
  private static final double SHORE = 1.35;
  private static final int SHORES = 12;
  private static final int RIMS = 11;

  private final Look look;
  private final Island island;
  private final Plains.Shape shape;
  private final Collection<BlockRect> kept;
  private final IntBinaryOperator ground;
  private final Map<Long, Column> columns = new HashMap<>();
  /** How high the land may be beside water. */
  private final Map<Long, Integer> banks = new HashMap<>();
  /** How far the land around ponds is from their water. */
  private final Map<Long, Double> beside = new HashMap<>();
  /** What holds each waterfall up where it ends, by column. */
  private final Map<Long, Set<Integer>> ends = new HashMap<>();
  /** Too close to other water for more of it. */
  private final Set<Long> taken = new HashSet<>();

  /** A gap in a shore: how far along it from the closest edge, and how far to each side it goes. */
  private record Gap(double along, double half) {}

  /**
   * @param edge the closest spot on the island's edge
   * @param in the way from there to its middle
   */
  private record Pond(
      double x, double z, double reach, int[] edge, double[] in, List<Gap> gaps) {
    /** How far along the edge a spot is from the closest one. */
    double along(int x, int z) {
      return (z - edge[1]) * in[0] - (x - edge[0]) * in[1];
    }

    /** Whether a spot is between the edge and the middle in one of the gaps. */
    boolean isOpen(int x, int z) {
      double from = (x - edge[0]) * in[0] + (z - edge[1]) * in[1];
      return from < OFF * reach && across(x, z) <= 1;
    }

    /** How far from the middle of the closest gap a spot is, where 1 is its side. */
    double across(int x, int z) {
      double along = along(x, z);
      return gaps.stream().mapToDouble(g -> Math.abs(along - g.along) / g.half).min().orElse(2);
    }
  }

  /**
   * @param island what the water is on, or null for land that never ends, which has none
   * @param kept what else on the island has to stay dry
   * @param ground how high the land is anywhere
   */
  Waters(
      Look look, Island island, Plains.Shape shape, Collection<BlockRect> kept,
      IntBinaryOperator ground, long seed) {
    this.look = look;
    this.island = island;
    this.shape = shape;
    this.kept = kept;
    this.ground = ground;
    if (island == null) return;
    SplittableRandom random = new SplittableRandom(seed);
    double share = Math.min(1, Math.sqrt(island.radius() / SMALL));
    double wide = Math.max(POND, look.across * island.radius());
    around(random, (int) Math.round(look.ponds * share), wide, false);
    around(random, (int) Math.round(look.spilling * share), wide, true);
  }

  /** The water in a column, or null for none. */
  Column at(int x, int z) {
    return columns.get(CityRenderer.key(x, z));
  }

  /** The land's height once it slopes down to any water near it. */
  int shaped(int x, int z, int height) {
    Integer most = banks.get(CityRenderer.key(x, z));
    return most == null ? height : Math.min(height, most);
  }

  boolean isShore(int x, int z) {
    for (int right = -1; right <= 1; right++)
      for (int down = -1; down <= 1; down++) if (at(x + right, z + down) != null) return true;
    return false;
  }

  /** How many blocks it is to the closest pond, 0 in it, or endless where none is near. */
  double pond(int x, int z) {
    Column here = at(x, z);
    if (here != null) return here.falling ? Double.POSITIVE_INFINITY : 0;
    return beside.getOrDefault(CityRenderer.key(x, z), Double.POSITIVE_INFINITY);
  }

  /** Where in a column something has to hold up the end of a waterfall. */
  Set<Integer> ends(int x, int z) {
    return ends.getOrDefault(CityRenderer.key(x, z), Set.of());
  }

  /** Every column of still water, for what depends on how wet the land is. */
  List<BlockRect> still() {
    List<BlockRect> out = new ArrayList<>();
    columns.forEach(
        (key, c) -> {
          if (!c.falling) out.add(new BlockRect(x(key), z(key), x(key) + 1, z(key) + 1));
        });
    return out;
  }

  /** Water that falls off the edge. */
  List<BlockRect> falls() {
    List<BlockRect> out = new ArrayList<>();
    columns.forEach((key, c) -> {
      if (c.falling) out.add(new BlockRect(x(key), z(key), x(key) + 1, z(key) + 1));
    });
    return out;
  }

  /** Tries to find room for each in its own part of the island, a little narrower every time. */
  private void around(SplittableRandom random, int many, double wide, boolean spills) {
    double turned = random.nextDouble();
    for (int i = 0; i < many; i++)
      for (int n = 0; n < look.tries(); n++) {
        double turn = 2 * Math.PI * (turned + (i + random.nextDouble()) / many);
        int[] edge = edge(turn);
        if (edge == null) continue;
        double reach = wide * (1 - NARROWER * n / look.tries());
        Pond pond = spills ? spilling(edge, reach, random) : pond(edge, reach, random);
        if (pond != null && fill(pond, random)) break;
      }
  }

  /** The outermost land in one direction from the middle. */
  private int[] edge(double turn) {
    BlockRect all = island.bounds();
    double x = (all.minX() + all.maxX()) / 2.0;
    double z = (all.minZ() + all.maxZ()) / 2.0;
    for (double far = Math.hypot(all.maxX() - x, all.maxZ() - z); far > 0; far--) {
      int atX = (int) Math.round(x + far * Math.cos(turn));
      int atZ = (int) Math.round(z + far * Math.sin(turn));
      if (island.has(atX, atZ)) return new int[] {atX, atZ};
    }
    return null;
  }

  private Pond pond(int[] edge, double most, SplittableRandom random) {
    double[] in = inward(edge[0], edge[1]);
    // Its shore is uneven, so it needs more than it is wide.
    double free = (wide(edge[0], edge[1]) - look.away) / 2 / SHORE - 1;
    double reach = Math.min(free, most * random.nextDouble(0.75, 1.25));
    if (reach < 2) return null;
    double far = 1 + SHORE * (reach + random.nextDouble() * 2 * (free - reach));
    return new Pond(edge[0] + far * in[0], edge[1] + far * in[1], reach, edge, in, List.of());
  }

  /** One so close to the edge that only a narrow strip of land with gaps is left there. */
  private Pond spilling(int[] edge, double most, SplittableRandom random) {
    double[] in = inward(edge[0], edge[1]);
    double free = (wide(edge[0], edge[1]) - look.away) / (OFF + SHORE);
    double reach = Math.min(free, most * random.nextDouble(0.75, 1.25));
    if (reach < 2) return null;
    List<Gap> gaps = new ArrayList<>();
    for (int i = 0; i < look.gaps; i++) {
      double at = 2 * (i + random.nextDouble(0.25, 0.75)) / look.gaps - 1;
      double half = Math.max(1, look.gap * reach * random.nextDouble(0.6, 1.4));
      gaps.add(new Gap(OPEN * reach * at, half));
    }
    double far = OFF * reach;
    return new Pond(edge[0] + far * in[0], edge[1] + far * in[1], reach, edge, in, gaps);
  }

  /** How many blocks of open land there are here from what stands on the island to its edge. */
  private double wide(double x, double z) {
    int atX = (int) Math.round(x);
    int atZ = (int) Math.round(z);
    return island.out(atX, atZ) + island.inland(atX, atZ);
  }

  /** Which way the middle of the island is from a spot near its edge. */
  private double[] inward(int atX, int atZ) {
    double right = island.out(atX - AROUND, atZ) - island.out(atX + AROUND, atZ);
    double down = island.out(atX, atZ - AROUND) - island.out(atX, atZ + AROUND);
    double full = Math.hypot(right, down);
    return full == 0 ? new double[] {1, 0} : new double[] {right / full, down / full};
  }

  private boolean isDry(int x, int z) {
    return island.out(x, z) >= look.away
        && kept.stream().allMatch(r -> r.distance(x, z) >= Math.min(look.away, 3));
  }

  /** Puts water in, unless the land here is too steep or taken. */
  private boolean fill(Pond pond, SplittableRandom random) {
    int deepest = Math.clamp((long) (pond.reach / 3), DEEP, DEEPEST);
    int bank = Math.clamp((long) pond.reach, BANK, LONG_BANK);
    Map<Long, Integer> wet = new HashMap<>();
    int far = (int) Math.ceil(pond.reach * 1.4);
    for (int x = (int) pond.x - far; x <= pond.x + far + 1; x++)
      for (int z = (int) pond.z - far; z <= pond.z + far + 1; z++) {
        double inland = island.inland(x, z);
        if (inland <= 0) continue;
        double bend = 1 + 0.35 * shape.wave(SHORES, 1.6 * pond.reach, x, z);
        double in = 1 - Math.hypot(x - pond.x, z - pond.z) / (pond.reach * bend);
        double rim = RIM + (WIDE_RIM - RIM) * (1 + shape.wave(RIMS, pond.reach, x, z)) / 2;
        if (!pond.isOpen(x, z) && (in < 0 || inland < rim)) continue;
        if (!isDry(x, z)) return false;
        wet.put(CityRenderer.key(x, z), 1 + (int) (Math.max(0, in) * pond.reach * 0.8));
      }
    if (wet.isEmpty() || wet.keySet().stream().anyMatch(taken::contains)) return false;
    List<Long> shore =
        wet.keySet().stream().filter(k -> isShore(wet, x(k), z(k))).toList();
    int low = Integer.MAX_VALUE;
    int high = Integer.MIN_VALUE;
    for (long key : shore)
      for (int right = -1; right <= 1; right++)
        for (int down = -1; down <= 1; down++) {
          if (!island.has(x(key) + right, z(key) + down)) continue;
          int here = ground.applyAsInt(x(key) + right, z(key) + down);
          low = Math.min(low, here);
          high = Math.max(high, here);
        }
    if (high - low > bank / SLOPE + STEEP) return false;
    int level = low;
    double most = Math.min(deepest, Collections.max(wet.values()));
    wet.forEach(
        (key, full) -> {
          int deep = Math.clamp(holds(x(key), z(key), level), 1, Math.min(deepest, full));
          columns.put(key, new Column(level, level - deep, false, deep / most));
        });
    taken.addAll(wet.keySet());
    slope(shore, level, bank);
    for (long key : shore)
      for (int[] side : BESIDE)
        if (!island.has(x(key) + side[0], z(key) + side[1]))
          spill(x(key) + side[0], z(key) + side[1], level, pond, random);
    return true;
  }

  /** How deep water can be before it runs out of the side of an island this thin. */
  private int holds(int x, int z, int level) {
    int deep = level - island.rock(x, level, z);
    for (int[] side : BESIDE)
      if (island.has(x + side[0], z + side[1]))
        // The land beside it can be a little higher, and its rock with it.
        deep = Math.min(deep, level - island.rock(x + side[0], level + 2, z + side[1]));
    return deep;
  }

  private static boolean isShore(Map<Long, Integer> wet, int x, int z) {
    for (int[] side : AROUND_ONE)
      if (!wet.containsKey(CityRenderer.key(x + side[0], z + side[1]))) return true;
    return false;
  }

  /** Lets the land come down to the water, working outwards from its shore. */
  private void slope(List<Long> shore, int level, int bank) {
    Map<Long, Long> closest = new HashMap<>();
    Deque<Long> next = new ArrayDeque<>(shore);
    for (long key : shore) closest.put(key, key);
    while (!next.isEmpty()) {
      long at = next.remove();
      long from = closest.get(at);
      for (int[] side : AROUND_ONE) {
        long to = CityRenderer.key(x(at) + side[0], z(at) + side[1]);
        double far = far(from, to);
        Long known = closest.get(to);
        Column water = columns.get(to);
        if (far > Math.max(bank + 2, 1.5 * look.bed.shore) || water != null) continue;
        if (known != null && far(known, to) <= far) continue;
        closest.put(to, from);
        next.add(to);
      }
    }
    closest.forEach(
        (key, from) -> {
          double far = far(from, key);
          if (far <= bank + 2) taken.add(key);
          beside.merge(key, far, Math::min);
          if (far <= bank && island.out(x(key), z(key)) > 1)
            banks.merge(key, level + (int) ((far - 1) / SLOPE), Math::min);
        });
  }

  private static double far(long a, long b) {
    return Math.hypot(x(a) - x(b), z(a) - z(b));
  }

  /** Water falling past the edge: longest in its middle, and every part ending somewhere else. */
  private void spill(
      int x, int z, int level, Pond pond, SplittableRandom random) {
    long key = CityRenderer.key(x, z);
    if (columns.containsKey(key)) return;
    double aside = pond.across(x, z);
    double part = (1 - SIDES * Math.min(1, aside * aside)) * (1 - UNEVEN * random.nextDouble());
    int bottom =
        Math.max(Island.LOWEST, level - Math.max(2, (int) (island.deep() * look.fall * part)));
    columns.put(key, new Column(level, bottom, true, 0));
    end(x, z, bottom - 1);
    end(x + 1, z, bottom);
    end(x - 1, z, bottom);
    end(x, z + 1, bottom);
    end(x, z - 1, bottom);
  }

  private void end(int x, int z, int y) {
    ends.computeIfAbsent(CityRenderer.key(x, z), k -> new HashSet<>()).add(y);
  }

  private static int x(long key) {
    return (int) (key >> 32);
  }

  private static int z(long key) {
    return (int) key;
  }
}
