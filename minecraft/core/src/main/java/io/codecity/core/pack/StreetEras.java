package io.codecity.core.pack;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.MostCommon;
import io.codecity.core.layout.LayoutEngine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which style each street gets: the most common one of the files in its folder at any depth, pulled
 * towards those close to it. So a street is always from an era some of its files really are in.
 */
public final class StreetEras {
  private final Eras eras;
  private final double near;
  private final Map<String, Integer> edits = new HashMap<>();

  /**
   * @param near what a file counts for in a style next to its own, from 0, nothing, to 1, as much as
   *     in its own. Two styles away it's that much of that much, and so on
   */
  public StreetEras(Collection<CityBuilding> files, Eras eras, double near) {
    this.eras = eras;
    this.near = near;
    Map<String, List<Integer>> inside = new HashMap<>();
    for (CityBuilding b : files) {
      if (b.facts().edits() == null) continue;
      String at = b.path();
      do {
        at = LayoutEngine.parentPath(at);
        inside.computeIfAbsent(at, k -> new ArrayList<>()).add(b.facts().edits());
      } while (!at.equals(LayoutEngine.ROOT_PATH));
    }
    inside.forEach((path, counts) -> edits.put(path, common(counts)));
  }

  /** The average of the counts that are in the most common style, which is in that style too. */
  private int common(List<Integer> counts) {
    Map<Integer, Integer> styles = new HashMap<>();
    for (Integer n : counts) styles.merge(eras.style(n), 1, Integer::sum);
    int most = MostCommon.of(styles, near, true);
    return (int)
        Math.round(
            counts.stream()
                .filter(n -> eras.style(n) == most)
                .mapToInt(Integer::intValue)
                .average()
                .orElseThrow());
  }

  /** The edits a street goes by. One without files goes by the street it leaves. */
  public Integer edits(String path) {
    String at = path;
    while (!edits.containsKey(at) && !at.equals(LayoutEngine.ROOT_PATH))
      at = LayoutEngine.parentPath(at);
    return edits.get(at);
  }

  public Eras eras() {
    return eras;
  }
}
