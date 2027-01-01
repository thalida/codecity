package io.codecity.core.city;

import java.util.Map;
import java.util.TreeMap;

/** Which step most of something are on. */
public final class MostCommon {
  private MostCommon() {}

  /**
   * @param many how many are on each step, with at least one
   * @return the higher of two with as many
   */
  public static int of(Map<Integer, Integer> many) {
    int best = -1;
    int most = 0;
    for (var step : new TreeMap<>(many).descendingMap().entrySet()) {
      if (step.getValue() <= most) continue;
      best = step.getKey();
      most = step.getValue();
    }
    return best;
  }
}
