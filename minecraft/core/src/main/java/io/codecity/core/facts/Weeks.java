package io.codecity.core.facts;

import java.util.ArrayList;
import java.util.List;

/** Work soon after each other is one piece of it, so the weeks someone worked are what counts. */
final class Weeks {
  private static final int DAYS = 7;

  private Weeks() {}

  /**
   * The last day of work in each week, latest first. A week starts with the first work after the
   * one before it is over, so a weekend can't make two out of one piece of work.
   *
   * @param days of work, latest first. One can be there more than once
   */
  static List<Integer> of(List<Integer> days) {
    List<Integer> out = new ArrayList<>();
    int start = 0;
    for (int day : days.reversed()) {
      if (!out.isEmpty() && day < start + DAYS) out.set(out.size() - 1, day);
      else {
        out.add(day);
        start = day;
      }
    }
    return List.copyOf(out.reversed());
  }

  /** How far into the last of those weeks the work went, from 0 for a single day up to 1. */
  static double into(List<Integer> days) {
    int start = 0;
    boolean any = false;
    for (int day : days.reversed())
      if (!any || day >= start + DAYS) {
        any = true;
        start = day;
      }
    return any ? (double) (days.getFirst() - start) / DAYS : 0;
  }
}
