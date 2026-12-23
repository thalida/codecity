package io.codecity.core.city;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Splits dates where the real gaps are, so one burst of work stays one group. */
public final class NaturalBreaks {
  /** How much of the spread the groups must explain before we stop adding more. */
  private static final double GOOD_FIT = 0.9;

  /** Days since 1970, both inclusive, and how many files fall in them. */
  public record Group(long firstDay, long lastDay, int count) {}

  private final long[] day;
  private final int[] count;
  // Running totals of weight, weight * day and weight * day squared.
  private final double[] w;
  private final double[] wx;
  private final double[] wxx;

  private NaturalBreaks(TreeMap<Long, Integer> filesByDay) {
    int n = filesByDay.size();
    day = new long[n];
    count = new int[n];
    w = new double[n + 1];
    wx = new double[n + 1];
    wxx = new double[n + 1];
    int i = 0;
    for (Map.Entry<Long, Integer> e : filesByDay.entrySet()) {
      day[i] = e.getKey();
      count[i] = e.getValue();
      // The square root stops one huge import from deciding everything.
      double weight = StrictMath.sqrt(count[i]);
      double x = day[i] - day[0];
      w[i + 1] = w[i] + weight;
      wx[i + 1] = wx[i] + weight * x;
      wxx[i + 1] = wxx[i] + weight * x * x;
      i++;
    }
  }

  /** The fewest groups, oldest first, that fit the days well. */
  public static List<Group> of(Collection<Long> epochDays, int maxGroups) {
    TreeMap<Long, Integer> filesByDay = new TreeMap<>();
    for (Long d : epochDays) filesByDay.merge(d, 1, Integer::sum);
    if (filesByDay.isEmpty()) return List.of();
    return new NaturalBreaks(filesByDay).fewestGroups(maxGroups);
  }

  private List<Group> fewestGroups(int maxGroups) {
    int n = day.length;
    double total = spread(0, n);
    int limit = Math.min(maxGroups, n);
    int[][] cut = new int[limit + 1][n + 1];
    // best[j] is the least spread of the first j days in the current number of groups.
    double[] best = new double[n + 1];
    for (int j = 1; j <= n; j++) best[j] = spread(0, j);
    int groups = 1;
    while (groups < limit && 1 - best[n] / total < GOOD_FIT) {
      groups++;
      double[] next = new double[n + 1];
      for (int j = groups; j <= n; j++) {
        next[j] = Double.POSITIVE_INFINITY;
        for (int i = groups - 1; i < j; i++) {
          double cost = best[i] + spread(i, j);
          if (cost < next[j]) {
            next[j] = cost;
            cut[groups][j] = i;
          }
        }
      }
      best = next;
    }
    List<Group> out = new ArrayList<>();
    for (int g = groups, end = n; g >= 1; g--) {
      int start = cut[g][end];
      int files = 0;
      for (int i = start; i < end; i++) files += count[i];
      out.addFirst(new Group(day[start], day[end - 1], files));
      end = start;
    }
    return List.copyOf(out);
  }

  /** Weighted squared distance of days i to j (exclusive) from their mean. */
  private double spread(int i, int j) {
    double weight = w[j] - w[i];
    double sum = wx[j] - wx[i];
    return Math.max(0, wxx[j] - wxx[i] - sum * sum / weight);
  }
}
