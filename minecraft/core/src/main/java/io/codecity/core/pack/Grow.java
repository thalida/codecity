package io.codecity.core.pack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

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

  /** Repeats every span equally often, as many times as fit, so what matches keeps matching. */
  public static int[] across(int size, List<Span> repeats, int room) {
    int more = repeats.stream().mapToInt(Span::size).sum();
    int[] times = new int[repeats.size()];
    Arrays.fill(times, more == 0 || room < size ? 1 : 1 + (room - size) / more);
    return lay(size, repeats, times);
  }

  /**
   * Repeats floors until there are exactly as many as a file has, as evenly as that allows. Empty if
   * the building can't have that many.
   *
   * @param floors the first slice of each floor, lowest first
   */
  public static Optional<int[]> up(int size, List<Integer> floors, List<Span> repeats, int wanted) {
    int[] each =
        repeats.stream()
            .mapToInt(s -> (int) floors.stream().filter(f -> f >= s.from && f <= s.to).count())
            .toArray();
    int[] times = new int[repeats.size()];
    Arrays.fill(times, 1);
    if (!share(each, times, wanted - floors.size())) return Optional.empty();
    return Optional.of(lay(size, repeats, times));
  }

  /** Finds how often each span goes in so they fill exactly this many floors. */
  private static boolean share(int[] each, int[] times, int left) {
    if (left < 0) return false;
    // For every number of floors, the span to add last that keeps the most-used one least used.
    int[][] best = new int[left + 1][];
    best[0] = times.clone();
    for (int n = 1; n <= left; n++)
      for (int i = 0; i < each.length; i++) {
        if (each[i] == 0 || each[i] > n || best[n - each[i]] == null) continue;
        int[] next = best[n - each[i]].clone();
        next[i]++;
        if (best[n] == null || spread(next) < spread(best[n])) best[n] = next;
      }
    if (best[left] == null) return false;
    System.arraycopy(best[left], 0, times, 0, times.length);
    return true;
  }

  private static int spread(int[] times) {
    return Arrays.stream(times).map(t -> t * t).sum();
  }

  private static int[] lay(int size, List<Span> repeats, int[] times) {
    List<Integer> out = new ArrayList<>();
    for (int at = 0; at < size; at++) {
      out.add(at);
      for (int i = 0; i < times.length; i++) {
        if (repeats.get(i).to != at) continue;
        for (int t = 1; t < times[i]; t++)
          for (int s = repeats.get(i).from; s <= at; s++) out.add(s);
      }
    }
    return out.stream().mapToInt(Integer::intValue).toArray();
  }
}
