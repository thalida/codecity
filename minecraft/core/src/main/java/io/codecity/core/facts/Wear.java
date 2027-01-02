package io.codecity.core.facts;

import io.codecity.core.settings.Aging;
import java.util.List;

/**
 * How worn a building is, from 0 to 1. It wears while nobody touches its file. An edit repairs part
 * of that, and one that takes the file to a new style builds it anew.
 */
final class Wear {
  private Wear() {}

  /** What nobody has touched since a moment. */
  static double since(long second, long now, Aging aging) {
    return aging.worn(days(second, now));
  }

  /**
   * @param days the last day of work in each week since its building went up, latest first
   */
  static double after(List<Integer> days, long now, Aging aging) {
    double worn = 0;
    for (int i = days.size() - 1; i > 0; i--)
      worn = aging.repaired(on(worn, Math.max(0, days.get(i - 1) - days.get(i)), aging));
    return on(worn, days((long) days.getFirst() * Days.SECONDS, now), aging);
  }

  /** Something repaired goes on as if it had only ever been left alone until it was this worn. */
  private static double on(double worn, double days, Aging aging) {
    return aging.worn(aging.days(worn) + days);
  }

  private static double days(long since, long now) {
    return Math.max(0, now - since) / (double) Days.SECONDS;
  }
}
