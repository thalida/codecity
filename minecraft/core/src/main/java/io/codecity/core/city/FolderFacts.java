package io.codecity.core.city;

import io.codecity.core.layout.LayoutEngine;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * What a folder's street looks like, from everything inside the folder at any depth.
 *
 * @param age of its latest edit, from 0 (just now) towards 100
 * @param created the day its first file was saved, or null if nobody knows
 */
public record FolderFacts(double age, Long created) {
  /** Adds up one folder's files. */
  private static final class Sum {
    private double age = Double.MAX_VALUE;
    private Long created;

    private void add(CityBuilding b) {
      age = Math.min(age, b.age());
      Long own = b.facts().created();
      if (own != null) created = created == null ? own : Long.valueOf(Math.min(created, own));
    }

    private FolderFacts facts() {
      return new FolderFacts(age, created);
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
