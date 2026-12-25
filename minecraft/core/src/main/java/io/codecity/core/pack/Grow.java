package io.codecity.core.pack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * Makes a building fit a file by repeating the parts its pack says may repeat. Everything is a list
 * of which slice of the original goes where, so nothing is ever scaled or bent.
 */
public final class Grow {
  /** Slices next to each other that repeat together, both ends included. */
  public record Span(int from, int to) {
    public Span {
      if (from < 0 || to < from) throw new IllegalArgumentException("a repeat needs a start and end");
    }

    int size() {
      return to - from + 1;
    }
  }

  private Grow() {}

  /**
   * Repeats marked parts, or leaves them out, to fill the room. Empty if even that is too wide.
   * Every group of versions gets the same ones in the same order, so what matches keeps matching.
   */
  public static Optional<int[]> across(int size, List<Span> repeats, int room, long seed) {
    List<List<Span>> groups = groups(repeats);
    int most = groups.stream().mapToInt(List::size).max().orElse(0);
    int[] wide = new int[most];
    for (int v = 0; v < most; v++) for (List<Span> g : groups) wide[v] += version(g, v).size();
    int left = room - size + repeats.stream().mapToInt(Span::size).sum();
    if (left < 0) return Optional.empty();
    List<Integer> order = new ArrayList<>();
    for (int v; (v = next(wide, order, left, w -> true, seed)) >= 0; left -= wide[v]) order.add(v);
    return Optional.of(
        lay(
            size, groups,
            groups.stream().map(g -> order.stream().map(v -> version(g, v)).toList()).toList()));
  }

  /**
   * Fills the room so that one slice lands on a chosen spot, growing each side on its own. Room
   * that can't be filled is left empty at the edges, as -1. Empty if a side is too wide.
   */
  public static Optional<int[]> around(
      int size, List<Span> repeats, int room, long seed, int slice, int spot) {
    List<Span> before = repeats.stream().filter(s -> s.to < slice).toList();
    int from = slice + 1;
    List<Span> after =
        repeats.stream()
            .filter(s -> s.from >= from)
            .map(s -> new Span(s.from - from, s.to - from))
            .toList();
    Optional<int[]> left = across(slice, before, spot, seed);
    Optional<int[]> right = across(size - from, after, room - spot - 1, seed);
    if (left.isEmpty() || right.isEmpty()) return Optional.empty();
    int[] out = new int[room];
    Arrays.fill(out, -1);
    int start = spot - left.get().length;
    System.arraycopy(left.get(), 0, out, start, left.get().length);
    out[spot] = slice;
    for (int i = 0; i < right.get().length; i++) out[spot + 1 + i] = right.get()[i] + from;
    return Optional.of(out);
  }

  private static Span version(List<Span> group, int which) {
    return group.get(which % group.size());
  }

  /**
   * Repeats marked floors, or leaves them out, until there are exactly as many as a file has, as
   * evenly as that allows. Empty if the building can't have that many.
   *
   * @param floors the first slice of each floor, lowest first
   * @param seed files with another seed get their versions in another order
   */
  public static Optional<int[]> up(
      int size, List<Integer> floors, List<Span> repeats, int wanted, long seed) {
    List<List<Span>> groups = groups(repeats);
    int fixed = floors.size();
    List<int[]> each = new ArrayList<>();
    for (List<Span> g : groups) {
      int[] n = g.stream().mapToInt(s -> has(s, floors)).toArray();
      each.add(n);
      fixed -= Arrays.stream(n).sum();
    }
    int[] share = share(each, wanted - fixed);
    if (share == null) return Optional.empty();
    List<List<Span>> parts = new ArrayList<>();
    for (int i = 0; i < groups.size(); i++) {
      List<Span> g = groups.get(i);
      // A part without a floor in it can't help reach a number of floors, so it stays as drawn.
      if (Arrays.stream(each.get(i)).allMatch(n -> n == 0)) {
        parts.add(g);
        continue;
      }
      boolean[] can = reachable(each.get(i), share[i]);
      List<Integer> order = new ArrayList<>();
      int left = share[i];
      while (left > 0) {
        int v = next(each.get(i), order, left, n -> can[n], seed + i);
        order.add(v);
        left -= each.get(i)[v];
      }
      parts.add(order.stream().map(g::get).toList());
    }
    return Optional.of(lay(size, groups, parts));
  }

  private static int has(Span s, List<Integer> floors) {
    return (int) floors.stream().filter(f -> f >= s.from && f <= s.to).count();
  }

  /** Repeats that touch are versions of each other: any of them can go in any of their places. */
  private static List<List<Span>> groups(List<Span> repeats) {
    List<List<Span>> out = new ArrayList<>();
    for (Span s : repeats.stream().sorted(Comparator.comparingInt(Span::from)).toList()) {
      if (out.isEmpty() || out.getLast().getLast().to + 1 != s.from) out.add(new ArrayList<>());
      out.getLast().add(s);
    }
    return out;
  }

  /** The next version: not the one just used if that can be helped, then the least used one. */
  private static int next(
      int[] sizes, List<Integer> order, int left, IntPredicate rest, long seed) {
    int best = -1;
    double least = 0;
    for (int v = 0; v < sizes.length; v++) {
      if (sizes[v] == 0 || sizes[v] > left || !rest.test(left - sizes[v])) continue;
      double turn =
          Collections.frequency(order, v)
              + Palette.part(seed * 31 + order.size(), 6 + v)
              + (!order.isEmpty() && order.getLast() == v ? order.size() + 1 : 0);
      if (best < 0 || turn < least) {
        best = v;
        least = turn;
      }
    }
    return best;
  }

  /** Which numbers of floors these versions can add up to. */
  private static boolean[] reachable(int[] sizes, int most) {
    boolean[] can = new boolean[most + 1];
    can[0] = true;
    for (int n = 1; n <= most; n++) for (int s : sizes) can[n] |= s > 0 && s <= n && can[n - s];
    return can;
  }

  /** How many floors each group gets, as even as possible, or null if they can't add up. */
  private static int[] share(List<int[]> groups, int wanted) {
    if (wanted < 0) return null;
    int[][] best = new int[wanted + 1][];
    best[0] = new int[0];
    for (int[] sizes : groups) {
      boolean[] can = reachable(sizes, wanted);
      int[][] next = new int[wanted + 1][];
      for (int n = 0; n <= wanted; n++)
        for (int mine = 0; mine <= n; mine++) {
          if (!can[mine] || best[n - mine] == null) continue;
          int[] with = Arrays.copyOf(best[n - mine], best[n - mine].length + 1);
          with[with.length - 1] = mine;
          if (next[n] == null || spread(with) < spread(next[n])) next[n] = with;
        }
      best = next;
    }
    return best[wanted];
  }

  private static int spread(int[] floors) {
    return Arrays.stream(floors).map(f -> f * f).sum();
  }

  /** Every slice in order, with each group's place taken by the parts chosen for it. */
  private static int[] lay(int size, List<List<Span>> groups, List<List<Span>> parts) {
    IntStream.Builder out = IntStream.builder();
    int at = 0;
    for (int i = 0; i < groups.size(); i++) {
      IntStream.range(at, groups.get(i).getFirst().from).forEach(out::add);
      for (Span s : parts.get(i)) IntStream.rangeClosed(s.from, s.to).forEach(out::add);
      at = groups.get(i).getLast().to + 1;
    }
    IntStream.range(at, size).forEach(out::add);
    return out.build().toArray();
  }
}
