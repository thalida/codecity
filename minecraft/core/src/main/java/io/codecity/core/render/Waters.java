package io.codecity.core.render;

import io.codecity.core.settings.Scale;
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
 * Lakes outside the outline of what stands on an island, in all sizes. Where one reaches the edge
 * it falls off through gaps in its shore. Each lies at one height with solid ground or more water
 * on every side, so none of it ever moves.
 */
public final class Waters {
  /**
   * @param share how much of the land outside that outline is water
   * @param gaps how many gaps each of those at the edge has in its shore
   * @param gap how wide one of them is, as a share of its pond
   * @param away how many blocks they stay off everything that stands on the island
   * @param uneven how far its shore, its bed and the ends of what falls are from even, from 0 to 1
   * @param fall how far water falls off the edge, as a share of how deep the island is
   * @param bed what ponds are made of
   */
  public record Look(
      double share, int gaps, double gap, double away, double uneven, double fall, Bed bed) {
    static final Look NONE = new Look(0, 0, 0, 0, 0, 0, Bed.NONE);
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

  private static final int[][] BESIDE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
  private static final int[][] AROUND_ONE = {
    {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
  };
  /** After this many spots in a row without room, the land is taken to be full. */
  private static final int FULL = 200;
  /** As far down as light reaches in water. */
  static final int DEEPEST = 15;
  /** How far apart spots are to tell which way the edge is, in steps. */
  private static final int AROUND = 4;
  /** A quarter of the way around something, next to how far it reaches. */
  private static final double QUARTER = Math.PI / 2;
  private static final int SHORES = 12;
  private static final int RIMS = 11;

  private final Look look;
  private final Plains.Land land;
  /** How far the smallest of them reaches from its middle. */
  private double least;
  /** How much farther than round a lake can get, and how much less far. */
  private final double most;
  private final double off;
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
      double middle = (this.x - edge[0]) * in[0] + (this.z - edge[1]) * in[1];
      return from < middle && across(x, z) <= 1;
    }

    /** How far from the middle of the closest gap a spot is, where 1 is its side. */
    double across(int x, int z) {
      double along = along(x, z);
      return gaps.stream().mapToDouble(g -> Math.abs(along - g.along) / g.half).min().orElse(2);
    }
  }

  /**
   * @param island what the water is on, or null for land that never ends, which has none
   * @param street how wide a street is, which the smallest lake is too if there is enough water
   * @param ground how high the land is anywhere
   */
  Waters(
      Plains.Land land, Island island, Plains.Shape shape, double street,
      IntBinaryOperator ground, long seed) {
    this.land = land;
    this.look = land.water();
    this.island = island;
    this.shape = shape;
    this.kept = land.kept();
    this.ground = ground;
    most = 1 + look.uneven;
    off = 1 - look.uneven;
    if (island == null) return;
    Island.Open open = island.open(look.away);
    double water = look.share * open.area();
    least = Math.max(1, Math.min(street / 2, Math.sqrt(water / area(1))));
    flood(open, water, new SplittableRandom(seed));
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

  /** Puts one lake after another on the land, until enough of it is water. */
  private void flood(Island.Open open, double water, SplittableRandom random) {
    double left = water;
    for (int missed = 0; missed < FULL && left >= area(least) / 2; missed++) {
      int[] at = open.any(random);
      Pond pond = lake(at[0], at[1], Math.max(least, Math.sqrt(left / area(1))), random);
      int wet = pond == null ? 0 : fill(pond, random);
      if (wet == 0) continue;
      left -= wet;
      missed = -1;
    }
  }

  private static double area(double reach) {
    return Math.PI * reach * reach;
  }

  /**
   * One about here, of any size there is room for, by the one formula. It spills if it is so big
   * that it reaches the edge.
   *
   * @param left how far it may reach at most
   */
  private Pond lake(int x, int z, double left, SplittableRandom random) {
    double[] in = inward(x, z);
    double inland = island.inland(x, z);
    int[] edge = {(int) Math.round(x - inland * in[0]), (int) Math.round(z - inland * in[1])};
    double room = Math.min(left, (wide(x, z) - look.away) / (off + most));
    if (room < least) return null;
    double reach = new Scale(least, land.cover().step() * least, room).number(random.nextDouble());
    // Its shore is uneven, so it needs more than it is wide.
    double needs = most * reach + 1;
    if (needs + rim(reach, 1) <= inland && needs + look.away <= island.out(x, z))
      return new Pond(x, z, reach, edge, in, List.of());
    List<Gap> gaps = new ArrayList<>();
    // They are spread over all of it that comes close to the edge.
    double open = reach * Math.sqrt(1 - off * off);
    for (int i = 0; i < look.gaps; i++) {
      double at = 2 * (i + uneven(random) / 2) / look.gaps - 1;
      double half = Math.max(1, look.gap * reach * uneven(random));
      gaps.add(new Gap(open * at, half));
    }
    double far = off * reach;
    return new Pond(edge[0] + far * in[0], edge[1] + far * in[1], reach, edge, in, gaps);
  }

  /** About 1, as far from it as shores are from round. */
  private double uneven(SplittableRandom random) {
    return off + (most - off) * random.nextDouble();
  }

  /** How many blocks of land are between a lake and the edge, where a wave goes from -1 to 1. */
  private double rim(double reach, double wave) {
    return 1 + look.uneven * reach * (1 + wave) / 2;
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
        && kept.stream().allMatch(r -> r.distance(x, z) >= look.away);
  }

  /** Puts water in, unless the land here is too steep or taken, and says how much. */
  private int fill(Pond pond, SplittableRandom random) {
    // Its ground goes on down in it as the land around it does.
    int deepest = Math.clamp((long) Math.ceil(pond.reach * land.slope()), 1, DEEPEST);
    Map<Long, Integer> wet = new HashMap<>();
    int far = (int) Math.ceil(pond.reach * most);
    for (int x = (int) pond.x - far; x <= pond.x + far + 1; x++)
      for (int z = (int) pond.z - far; z <= pond.z + far + 1; z++) {
        double inland = island.inland(x, z);
        if (inland <= 0) continue;
        double bend = 1 + look.uneven * shape.wave(SHORES, QUARTER * pond.reach, x, z);
        double in = 1 - Math.hypot(x - pond.x, z - pond.z) / (pond.reach * bend);
        double rim = rim(pond.reach, shape.wave(RIMS, pond.reach, x, z));
        if (!pond.isOpen(x, z) && (in < 0 || inland < rim)) continue;
        if (!isDry(x, z)) return 0;
        wet.put(CityRenderer.key(x, z), 1 + (int) (Math.max(0, in) * pond.reach * land.slope()));
      }
    if (wet.isEmpty() || wet.keySet().stream().anyMatch(taken::contains)) return 0;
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
    if (high - low > 2 * pond.reach * land.slope()) return 0;
    int level = low;
    double full = Math.min(deepest, Collections.max(wet.values()));
    wet.forEach(
        (key, down) -> {
          int deep = Math.clamp(holds(x(key), z(key), level), 1, Math.min(deepest, down));
          columns.put(key, new Column(level, level - deep, false, deep / full));
        });
    taken.addAll(wet.keySet());
    slope(shore, level);
    for (long key : shore)
      for (int[] side : BESIDE)
        if (!island.has(x(key) + side[0], z(key) + side[1]))
          spill(x(key) + side[0], z(key) + side[1], level, pond, random);
    return wet.size();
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

  /** Lets the land come down to the water, working outwards from its shore until it has. */
  private void slope(List<Long> shore, int level) {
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
        if (columns.get(to) != null || known != null && far(known, to) <= far) continue;
        if (far > wetFrom() && !isBank(to, level, far)) continue;
        closest.put(to, from);
        next.add(to);
      }
    }
    closest.forEach(
        (key, from) -> {
          double far = far(from, key);
          beside.merge(key, far, Math::min);
          // Two lakes never touch, as the land between them could only go down to one.
          if (far <= look.away) taken.add(key);
          if (!isBank(key, level, far)) return;
          taken.add(key);
          banks.merge(key, bank(level, far), Math::min);
        });
  }

  /** From how far out the ground can still be wet, as where that ends is uneven. */
  double wetFrom() {
    return look.bed.shore * most + land.cover().soft();
  }

  private int bank(int level, double far) {
    return level + (int) ((far - 1) * land.slope());
  }

  /** Whether the land here is too high for how close it is to water. */
  private boolean isBank(long key, int level, double far) {
    int x = x(key);
    int z = z(key);
    return island.has(x, z) && island.out(x, z) > land.level()
        && ground.applyAsInt(x, z) > bank(level, far);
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
    double part =
        (1 - look.uneven * Math.min(1, aside * aside)) * (1 - look.uneven * random.nextDouble());
    int bottom =
        Math.max(Island.LOWEST, level - Math.max(1, (int) (island.deep() * look.fall * part)));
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
