package io.codecity.core.city;

import io.codecity.core.layout.LayoutEngine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * What a folder's street looks like and its card says, from everything in it at any depth.
 *
 * @param age how worn its street is, from 0 to 100: as much as most of its buildings
 * @param usual the average day of the last edit of those buildings, or null if nobody knows
 * @param edited the day of its latest edit, or null if nobody knows
 * @param folders how many there are with any files
 */
public record FolderFacts(
    double age, Long usual, Long edited, int files, int folders) {
  static final FolderFacts EMPTY = new FolderFacts(0, null, null, 0, 0);

  /** Adds up one folder's files. */
  private static final class Sum {
    /** By how worn the buildings are. */
    private final Map<Integer, List<CityBuilding>> worn = new HashMap<>();
    private Long edited;
    private int files;
    private final Set<String> folders = new HashSet<>();

    private void add(CityBuilding b) {
      files++;
      worn.computeIfAbsent(WearWords.of(b.age()).ordinal(), k -> new ArrayList<>()).add(b);
      Long last = b.facts().edited();
      if (last != null) edited = edited == null ? last : Long.valueOf(Math.max(edited, last));
    }

    private FolderFacts facts(double near) {
      Map<Integer, Integer> many = new HashMap<>();
      worn.forEach((how, those) -> many.put(how, those.size()));
      List<CityBuilding> most = worn.get(MostCommon.of(many, near, false));
      double age = most.stream().mapToDouble(CityBuilding::age).average().orElseThrow();
      OptionalDouble usual =
          most.stream()
              .map(b -> b.facts().edited())
              .filter(Objects::nonNull)
              .mapToLong(Long::longValue)
              .average();
      return new FolderFacts(
          age, usual.isPresent() ? Math.round(usual.getAsDouble()) : null, edited, files,
          folders.size());
    }
  }

  /**
   * By folder. One without any files isn't there.
   *
   * @param near what a building counts for next to how worn it is, from 0 to 1
   */
  public static Map<String, FolderFacts> of(Collection<CityBuilding> files, double near) {
    Map<String, Sum> sums = new HashMap<>();
    for (CityBuilding b : files) {
      List<String> below = new ArrayList<>();
      String at = b.path();
      do {
        at = LayoutEngine.parentPath(at);
        Sum sum = sums.computeIfAbsent(at, k -> new Sum());
        sum.add(b);
        sum.folders.addAll(below);
        below.add(at);
      } while (!at.equals(LayoutEngine.ROOT_PATH));
    }
    Map<String, FolderFacts> out = new HashMap<>();
    sums.forEach((path, sum) -> out.put(path, sum.facts(near)));
    return out;
  }

  /** A folder with no files, which looks like the one it's in. */
  FolderFacts empty() {
    return new FolderFacts(age, usual, null, 0, 0);
  }

  public List<String> contents() {
    List<String> out = new ArrayList<>();
    out.add(FileFacts.count(files, "file"));
    if (folders > 0) out.add(FileFacts.count(folders, "folder"));
    return out;
  }

  public List<String> dates() {
    return FileFacts.dates(edited, null);
  }
}
