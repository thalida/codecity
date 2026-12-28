package io.codecity.core.pack;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.LayoutEngine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which style each street gets: the most common one of the files in its folder at any depth, pulled
 * towards those close to it. So a street is always from a time some of its files really are from.
 */
public final class StreetEras {
  /** Scores this close are the same. */
  private static final double SAME = 1e-9;

  private final Eras eras;
  private final double near;
  private final Map<String, Long> days = new HashMap<>();

  /**
   * @param near what a file counts for in a style next to its own, from 0, nothing, to 1, as much as
   *     in its own. Two styles away it's that much of that much, and so on
   */
  public StreetEras(Collection<CityBuilding> files, Eras eras, double near) {
    this.eras = eras;
    this.near = near;
    Map<String, List<Long>> inside = new HashMap<>();
    for (CityBuilding b : files) {
      if (b.facts().created() == null) continue;
      String at = b.path();
      do {
        at = LayoutEngine.parentPath(at);
        inside.computeIfAbsent(at, k -> new ArrayList<>()).add(b.facts().created());
      } while (!at.equals(LayoutEngine.ROOT_PATH));
    }
    inside.forEach((path, created) -> days.put(path, common(created)));
  }

  /** The middle one of the days that are in the style with the highest score. */
  private Long common(List<Long> created) {
    Map<Integer, List<Long>> styles = new HashMap<>();
    for (Long day : created) styles.computeIfAbsent(eras.style(day), k -> new ArrayList<>()).add(day);
    int best = -1;
    double most = 0;
    for (int style : styles.keySet().stream().sorted().toList()) {
      double score = 0;
      for (var other : styles.entrySet())
        score += other.getValue().size() * Math.pow(near, Math.abs(other.getKey() - style));
      // Of two that score the same, the newer one.
      if (best >= 0 && score < most - SAME) continue;
      best = style;
      most = score;
    }
    List<Long> own = styles.get(best).stream().sorted().toList();
    return own.get(own.size() / 2);
  }

  /** The day a street counts as made. One without files goes by the street it leaves. */
  public Long day(String path) {
    String at = path;
    while (!days.containsKey(at) && !at.equals(LayoutEngine.ROOT_PATH))
      at = LayoutEngine.parentPath(at);
    return days.get(at);
  }

  public Eras eras() {
    return eras;
  }
}
