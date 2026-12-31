package io.codecity.core.city;

import io.codecity.core.city.MostCommon.Why;
import io.codecity.core.layout.LayoutEngine;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a folder's street looks like and its card says, from everything in it at any depth.
 *
 * @param age how worn its street is, from 0 to 100: as much as most of its buildings
 * @param why what made it that worn
 * @param created the day its first file was saved, or null if nobody knows
 * @param edited the day of its latest edit, or null if nobody knows
 * @param folders how many there are with any files
 */
public record FolderFacts(
    double age, Why why, Long created, Long edited, int files, int folders) {
  static final FolderFacts EMPTY = new FolderFacts(0, Why.COMMON, null, null, 0, 0);

  /** Adds up one folder's files. */
  private static final class Sum {
    private final Map<Integer, Integer> many = new HashMap<>();
    private final Map<Integer, Double> ages = new HashMap<>();
    private Long created;
    private Long edited;
    private int files;
    private final Set<String> folders = new HashSet<>();

    private void add(CityBuilding b) {
      files++;
      int worn = WearWords.of(b.age()).ordinal();
      many.merge(worn, 1, Integer::sum);
      ages.merge(worn, b.age(), Double::sum);
      Long first = b.facts().created();
      if (first != null)
        created = created == null ? first : Long.valueOf(Math.min(created, first));
      Long last = b.facts().edited();
      if (last != null) edited = edited == null ? last : Long.valueOf(Math.max(edited, last));
    }

    private FolderFacts facts(double near) {
      MostCommon most = MostCommon.of(many, near, false);
      double age = ages.get(most.step()) / many.get(most.step());
      return new FolderFacts(age, most.why(), created, edited, files, folders.size());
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
    return new FolderFacts(age, Why.PARENT, created, null, 0, 0);
  }

  public List<String> contents() {
    List<String> out = new ArrayList<>();
    out.add(FileFacts.count(files, "file"));
    if (folders > 0) out.add(FileFacts.count(folders, "folder"));
    return out;
  }

  public List<String> dates(boolean both) {
    Long first = both || edited == null ? created : null;
    return files == 0 ? List.of() : FileFacts.dates(edited, first);
  }

  /** How long ago its first file was created, or null if nobody knows or there is none. */
  public String age(LocalDate today) {
    return files == 0 ? null : FileFacts.age(created, today);
  }
}
