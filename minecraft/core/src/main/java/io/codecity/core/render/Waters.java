package io.codecity.core.render;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.IntBinaryOperator;

/**
 * Ponds, and streams that run off an island's edge, all outside the outline of what stands on it.
 * Each lies at one height with solid ground or more water on every side, so none of it ever moves.
 */
public final class Waters {
  /**
   * @param streams how many run off an island
   * @param ponds how many more ponds it has
   * @param wide how wide streams are, as a share of how far the island is from side to side
   * @param across the same for ponds
   * @param away how many blocks they stay off everything that stands on the island
   * @param fall how far water falls off the edge, as a share of how deep the island is
   */
  public record Look(
      int streams, int ponds, double wide, double across, double away, double fall) {
    static final Look NONE = new Look(0, 0, 0, 0, 0, 0);
  }

  /** One column of water with the ground under it, or of water falling past the edge. */
  record Column(int top, int bottom, boolean falling) {}

  private static final int TRIES = 24;
  /** How much narrower water may get to fit in. */
  private static final double NARROWER = 0.7;
  private static final int[][] BESIDE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
  private static final int[][] AROUND_ONE = {
    {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
  };
  /** An island smaller than this from middle to edge has less water, as it would be all water. */
  private static final double SMALL = 100;
  /** The narrowest streams and ponds where there is room, from their middle to each side. */
  private static final double STREAM = 2.6;
  private static final double POND = 8;
  /** How many steps a stream takes, and how many it should, if there is anywhere it can. */
  private static final int SHORTEST = 7;
  private static final int WANTED = 28;
  private static final int LONGEST = 70;
  /** How far the ground slopes down to the water at least and at most. */
  private static final int BANK = 9;
  private static final int LONG_BANK = 24;
  /** How many blocks of that there are for each one down. */
  private static final double SLOPE = 2;
  /** What is steeper than its banks can be would need cliffs around its water. */
  private static final int STEEP = 2;
  private static final int DEEP = 3;
  /** As far down as light reaches in water, so the middle of wide water is dark. */
  private static final int DEEPEST = 15;
  /** How far apart spots are to tell which way the edge is, in steps. */
  private static final int AROUND = 4;
  /** How much shorter than the middle of a waterfall its sides are, and any part by chance. */
  private static final double SIDES = 0.6;
  private static final double UNEVEN = 0.45;

  /** How much farther than round a pond gets where its shore is farthest out. */
  private static final double SHORE = 1.35;
  private static final int BENDS = 10;
  private static final int WIDTHS = 11;
  private static final int SHORES = 12;

  private final Look look;
  private final Island island;
  private final Plains.Shape shape;
  private final Collection<BlockRect> kept;
  private final IntBinaryOperator ground;
  private final Map<Long, Column> columns = new HashMap<>();
  /** How high the land may be beside water. */
  private final Map<Long, Integer> banks = new HashMap<>();
  /** What holds each waterfall up where it ends, by column. */
  private final Map<Long, Set<Integer>> ends = new HashMap<>();
  /** Too close to other water for more of it. */
  private final Set<Long> taken = new HashSet<>();

  /** A middle of water, and how far it reaches from there. */
  private record Drop(double x, double z, double reach, boolean pond) {}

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
    // Ponds first, as they need the most room.
    double share = Math.min(1, Math.sqrt(island.radius() / SMALL));
    int ponds = (int) Math.round(look.ponds * share);
    int streams = (int) Math.round(look.streams * share);
    around(random, ponds, Math.max(POND, look.across * island.radius()), false);
    around(random, streams, Math.max(STREAM, look.wide * island.radius()), true);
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
  private void around(SplittableRandom random, int many, double wide, boolean stream) {
    double turned = random.nextDouble();
    for (int i = 0; i < many; i++)
      for (int n = 0; n < TRIES; n++) {
        double turn = 2 * Math.PI * (turned + (i + random.nextDouble()) / many);
        int[] edge = edge(turn);
        if (edge == null) continue;
        double reach = wide * (1 - NARROWER * n / TRIES);
        int least = WANTED - (WANTED - SHORTEST) * n / (TRIES - 1);
        List<Drop> drops =
            stream ? stream(edge, reach, least, random) : pond(edge, reach, random);
        if (fill(drops, edge, reach, random)) break;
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

  private List<Drop> pond(int[] edge, double most, SplittableRandom random) {
    double[] in = inward(edge[0], edge[1], AROUND);
    double wide = wide(edge[0], edge[1]);
    // Its shore is uneven, so it needs more than it is wide.
    double free = (wide - look.away) / 2 / SHORE - 1;
    double reach = Math.min(free, most * random.nextDouble(0.75, 1.25));
    if (reach < 2) return List.of();
    double far = 1 + SHORE * (reach + random.nextDouble() * 2 * (free - reach));
    return List.of(new Drop(edge[0] + far * in[0], edge[1] + far * in[1], reach, true));
  }

  /** From just past the edge inward, then along the open land, to a small pond it comes from. */
  private List<Drop> stream(int[] edge, double half, int least, SplittableRandom random) {
    // A wide stream is a narrow one seen from closer up, so its steps and bends are longer.
    double step = Math.max(1, half / STREAM);
    int around = (int) Math.round(AROUND * step);
    double[] in = inward(edge[0], edge[1], around);
    double x = edge[0] - 3 * step * in[0];
    double z = edge[1] - 3 * step * in[1];
    double side = random.nextBoolean() ? 1 : -1;
    double keep = random.nextDouble(0.4, 0.65);
    int most = (int) (least + (LONGEST - least) * Math.pow(random.nextDouble(), 1.3));
    double headX = in[0];
    double headZ = in[1];
    List<Drop> out = new ArrayList<>();
    for (int n = 0; n < most + 3; n++) {
      double bend = 1 + 0.45 * shape.wave(WIDTHS, 9 * step, x, z);
      // Wider where it pours over the edge.
      double reach = half * bend * (1 + Math.max(0, 1 - n / 8.0));
      if (n > 5 && !dry(x, z, reach)) break;
      out.add(new Drop(x, z, reach, false));
      in = inward(x, z, around);
      double depth = island.inland((int) Math.round(x), (int) Math.round(z));
      double toward = n < 6 ? 3 : Math.clamp((keep * wide(x, z) - depth) / (4 * step), -1.2, 1.2);
      double sway = 0.9 * shape.wave(BENDS, 16 * step, x, z);
      double nextX = in[0] * (toward + sway) - in[1] * side;
      double nextZ = in[1] * (toward + sway) + in[0] * side;
      double full = Math.max(0.01, Math.hypot(nextX, nextZ));
      headX = 0.7 * headX + 0.3 * nextX / full;
      headZ = 0.7 * headZ + 0.3 * nextZ / full;
      double head = Math.max(0.01, Math.hypot(headX, headZ));
      x += step * headX / head;
      z += step * headZ / head;
    }
    if (out.size() < least) return List.of();
    Drop last = out.getLast();
    double spring = half * random.nextDouble(1.5, 2.5);
    while (spring > last.reach && !dry(last.x, last.z, spring * SHORE)) spring -= 0.5;
    if (spring > last.reach) out.add(new Drop(last.x, last.z, spring, true));
    return out;
  }

  /** How many blocks of open land there are here from what stands on the island to its edge. */
  private double wide(double x, double z) {
    int atX = (int) Math.round(x);
    int atZ = (int) Math.round(z);
    return island.out(atX, atZ) + island.inland(atX, atZ);
  }

  /** @param around how many blocks apart the spots are that tell which way the edge is */
  private double[] inward(double x, double z, int around) {
    int atX = (int) Math.round(x);
    int atZ = (int) Math.round(z);
    double right = island.out(atX - around, atZ) - island.out(atX + around, atZ);
    double down = island.out(atX, atZ - around) - island.out(atX, atZ + around);
    double full = Math.hypot(right, down);
    return full == 0 ? new double[] {1, 0} : new double[] {right / full, down / full};
  }

  /** Whether water that reaches this far from a spot leaves everything around it dry. */
  private boolean dry(double x, double z, double reach) {
    int atX = (int) Math.round(x);
    int atZ = (int) Math.round(z);
    double away = look.away + reach;
    return island.out(atX, atZ) >= away
        && kept.stream().allMatch(r -> r.distance(atX, atZ) >= Math.min(away, reach + 3));
  }

  /** Puts water in, unless the land here is too steep or taken. */
  private boolean fill(
      List<Drop> drops, int[] edge, double half, SplittableRandom random) {
    int deepest = Math.clamp((long) (half / 3), DEEP, DEEPEST);
    int bank = Math.clamp((long) half, BANK, LONG_BANK);
    Map<Long, Integer> wet = new HashMap<>();
    for (Drop d : drops) {
      int far = (int) Math.ceil(d.reach * 1.4);
      for (int x = (int) d.x - far; x <= d.x + far + 1; x++)
        for (int z = (int) d.z - far; z <= d.z + far + 1; z++) {
          double bend = d.pond ? 1 + 0.35 * shape.wave(SHORES, 1.6 * d.reach, x, z) : 1;
          double in = 1 - Math.hypot(x - d.x, z - d.z) / (d.reach * bend);
          if (in < 0 || !island.has(x, z)) continue;
          if (!dry(x, z, 0)) return false;
          wet.merge(CityRenderer.key(x, z), 1 + (int) (in * d.reach * 0.8), Math::max);
        }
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
    wet.forEach(
        (key, deep) ->
            columns.put(key, new Column(level, level - Math.min(deepest, deep), false)));
    taken.addAll(wet.keySet());
    slope(shore, level, bank);
    for (long key : shore)
      for (int[] side : BESIDE)
        if (!island.has(x(key) + side[0], z(key) + side[1]))
          spill(x(key) + side[0], z(key) + side[1], level, edge, half, random);
    return true;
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
        if (far > bank + 2 || water != null || known != null && far(known, to) <= far) continue;
        closest.put(to, from);
        next.add(to);
      }
    }
    closest.forEach(
        (key, from) -> {
          taken.add(key);
          double far = far(from, key);
          if (far <= bank && island.out(x(key), z(key)) > 1)
            banks.merge(key, level + (int) ((far - 1) / SLOPE), Math::min);
        });
  }

  private static double far(long a, long b) {
    return Math.hypot(x(a) - x(b), z(a) - z(b));
  }

  /** Water falling past the edge: longest in its middle, and every part ending somewhere else. */
  private void spill(
      int x, int z, int level, int[] edge, double half, SplittableRandom random) {
    long key = CityRenderer.key(x, z);
    if (columns.containsKey(key)) return;
    double aside = Math.hypot(x - edge[0], z - edge[1]) / (3 * half);
    double part = (1 - SIDES * Math.min(1, aside * aside)) * (1 - UNEVEN * random.nextDouble());
    int bottom =
        Math.max(Island.LOWEST, level - Math.max(2, (int) (island.deep() * look.fall * part)));
    columns.put(key, new Column(level, bottom, true));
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
