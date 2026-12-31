package io.codecity.core.pack;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.MostCommon;
import io.codecity.core.city.MostCommon.Why;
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
  private final Map<String, Common> edits = new HashMap<>();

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

  /**
   * For streets that stand for whole repos.
   *
   * @param each what every one of them goes by. The main street takes after them
   */
  public StreetEras(Map<String, Integer> each, Eras eras, double near) {
    this.eras = eras;
    this.near = near;
    each.forEach((path, n) -> edits.put(path, new Common(n, Why.COMMON)));
    if (!each.isEmpty())
      edits.put(LayoutEngine.ROOT_PATH, common(List.copyOf(each.values())));
  }

  /** The middle one of the counts that are in the most common style. */
  private Common common(List<Integer> counts) {
    Map<Integer, Integer> styles = new HashMap<>();
    for (Integer n : counts) styles.merge(eras.style(n), 1, Integer::sum);
    MostCommon most = MostCommon.of(styles, near, true);
    List<Integer> own =
        counts.stream().filter(n -> eras.style(n) == most.step()).sorted().toList();
    return new Common(own.get(own.size() / 2), most.why());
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
