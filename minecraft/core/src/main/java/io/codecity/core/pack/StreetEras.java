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
 * towards those close to it. So a street is always from an era some of its files really are in.
 */
public final class StreetEras {
  /** Scores this close are the same. */
  private static final double SAME = 1e-9;

  private final Eras eras;
  private final double near;
  private final Map<String, Common> edits = new HashMap<>();

  /** What made a street the style it is. */
  public enum Why {
    COMMON("like most buildings here"),
    NEAR("a mix of the buildings here"),
    PARENT("like the street it leaves");

    private final String says;

    Why(String says) {
      this.says = says;
    }

    public String says() {
      return says;
    }
  }

  private record Common(int edits, Why why) {}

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

  /** The middle one of the counts that are in the style with the highest score. */
  private Common common(List<Integer> counts) {
    Map<Integer, List<Integer>> styles = new HashMap<>();
    for (Integer n : counts) styles.computeIfAbsent(eras.style(n), k -> new ArrayList<>()).add(n);
    int best = -1;
    double top = 0;
    for (int style : styles.keySet().stream().sorted().toList()) {
      double score = 0;
      for (var other : styles.entrySet())
        score += other.getValue().size() * Math.pow(near, Math.abs(other.getKey() - style));
      // Of two that score the same, the newer one.
      if (best >= 0 && score < top - SAME) continue;
      best = style;
      top = score;
    }
    List<Integer> own = styles.get(best).stream().sorted().toList();
    int most = styles.values().stream().mapToInt(List::size).max().orElse(0);
    return new Common(own.get(own.size() / 2), own.size() == most ? Why.COMMON : Why.NEAR);
  }

  /** The edits a street goes by. One without files goes by the street it leaves. */
  public Integer edits(String path) {
    Common found = edits.get(from(path));
    return found == null ? null : found.edits();
  }

  /** Why a street has its style, or null if no file says. */
  public Why why(String path) {
    String from = from(path);
    Common found = edits.get(from);
    if (found == null) return null;
    return from.equals(path) ? found.why() : Why.PARENT;
  }

  /** The nearest street it can go by, itself if possible. */
  private String from(String path) {
    String at = path;
    while (!edits.containsKey(at) && !at.equals(LayoutEngine.ROOT_PATH))
      at = LayoutEngine.parentPath(at);
    return at;
  }

  public Eras eras() {
    return eras;
  }
}
