package io.codecity.core.city;

import java.util.Arrays;

/** Where ages stand among each other, so any city has both new and forgotten places. */
public final class Ranks {
  private Ranks() {}

  /** For each age, the share of the others that are younger: from 0, none, to 1, all of them. */
  public static double[] of(double... ages) {
    double[] sorted = ages.clone();
    Arrays.sort(sorted);
    int others = Math.max(1, ages.length - 1);
    return Arrays.stream(ages).map(a -> (double) younger(sorted, a) / others).toArray();
  }

  private static int younger(double[] sorted, double age) {
    int from = 0;
    int to = sorted.length;
    while (from < to) {
      int middle = (from + to) / 2;
      if (sorted[middle] < age) from = middle + 1;
      else to = middle;
    }
    return from;
  }
}
