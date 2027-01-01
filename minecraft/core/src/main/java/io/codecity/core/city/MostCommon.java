package io.codecity.core.city;

import java.util.Map;
import java.util.TreeMap;

/**
 * Which era a street takes after its buildings: the step most of them are on, pulled towards the steps
 * right next to it. So it is always a step that some of them really are on.
 */
public final class MostCommon {
  /** Scores this close are the same. */
  private static final double SAME = 1e-9;

  private MostCommon() {}

  /**
   * @param many how many buildings are on each step, with at least one
   * @param near what a building counts for on a step next to its own, from 0, nothing, to 1, as
   *     much as on its own. Two steps away it's that much of that much, and so on
   * @return the higher of two that score the same
   */
  public static int of(Map<Integer, Integer> many, double near) {
    TreeMap<Integer, Integer> steps = new TreeMap<>(many);
    int best = -1;
    double top = 0;
    for (int step : steps.descendingKeySet()) {
      double score = 0;
      for (var other : steps.entrySet())
        score += other.getValue() * Math.pow(near, Math.abs(other.getKey() - step));
      if (score <= top + SAME) continue;
      best = step;
      top = score;
    }
    return best;
  }
}
