package io.codecity.core.city;

import java.util.Map;
import java.util.TreeMap;

/**
 * What a street takes after its buildings: the step most of them are on, pulled towards the steps
 * right next to it. So it is always a step that some of them really are on.
 */
public record MostCommon(int step, Why why) {
  /** Scores this close are the same. */
  private static final double SAME = 1e-9;

  /** What made a street the way it is. */
  public enum Why {
    COMMON(""),
    NEAR("a mix of its buildings"),
    PARENT("like its parent street");

    private final String says;

    Why(String says) {
      this.says = says;
    }

    public String says() {
      return says;
    }
  }

  /**
   * @param many how many buildings are on each step, with at least one
   * @param near what a building counts for on a step next to its own, from 0, nothing, to 1, as
   *     much as on its own. Two steps away it's that much of that much, and so on
   * @param higher whether the higher of two steps that score the same wins, or the lower
   */
  public static MostCommon of(Map<Integer, Integer> many, double near, boolean higher) {
    TreeMap<Integer, Integer> steps = new TreeMap<>(many);
    int best = -1;
    double top = 0;
    for (int step : higher ? steps.descendingKeySet() : steps.keySet()) {
      double score = 0;
      for (var other : steps.entrySet())
        score += other.getValue() * Math.pow(near, Math.abs(other.getKey() - step));
      if (score <= top + SAME) continue;
      best = step;
      top = score;
    }
    int most = steps.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    return new MostCommon(best, steps.get(best) == most ? Why.COMMON : Why.NEAR);
  }
}
