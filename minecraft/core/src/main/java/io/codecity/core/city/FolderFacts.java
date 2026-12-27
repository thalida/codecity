package io.codecity.core.city;

import io.codecity.core.layout.LayoutEngine;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * What a folder's street looks like, from everything inside the folder at any depth.
 *
 * @param color the one most of its files have
 * @param age of its latest edit, from 0 (just now) towards 100
 * @param created the day its first file was saved, or null if nobody knows
 */
public record FolderFacts(String color, double age, Long created) {
  /** Adds up one folder's files. */
  private static final class Sum {
    private final Map<String, Integer> colors = new HashMap<>();
    private double age = Double.MAX_VALUE;
    private Long created;

    private void add(CityBuilding b) {
      colors.merge(b.color(), 1, Integer::sum);
      age = Math.min(age, b.age());
      if (b.created() != null)
        created = created == null ? b.created() : Long.valueOf(Math.min(created, b.created()));
    }

    private FolderFacts facts() {
      // By name too, so two colors with as many files never take turns.
      String most =
          colors.entrySet().stream()
              .max(
                  Map.Entry.<String, Integer>comparingByValue()
                      .thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder())))
              .orElseThrow()
              .getKey();
      return new FolderFacts(most, age, created);
    }
  }

  /** By folder. One without any files isn't there. */
  public static Map<String, FolderFacts> of(Collection<CityBuilding> files) {
    Map<String, Sum> sums = new HashMap<>();
    for (CityBuilding b : files) {
      String at = b.path();
      do {
        at = LayoutEngine.parentPath(at);
        sums.computeIfAbsent(at, k -> new Sum()).add(b);
      } while (!at.equals(LayoutEngine.ROOT_PATH));
    }
    Map<String, FolderFacts> out = new HashMap<>();
    sums.forEach((path, sum) -> out.put(path, sum.facts()));
    return out;
  }
}
