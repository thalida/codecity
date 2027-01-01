package io.codecity.core.city;

import io.codecity.core.layout.LayoutEngine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a folder's street looks like and its card says, from everything in it at any depth.
 *
 * @param age how worn its street is, from 0 to 100: the average of its buildings without outliers
 * @param usual the average day of the last edit of those buildings, or null if nobody knows
 * @param edited the day of its latest edit, or null if nobody knows
 * @param folders how many there are with any files
 */
public record FolderFacts(
    double age, Long usual, Long edited, int files, int folders) {
  static final FolderFacts EMPTY = new FolderFacts(0, null, null, 0, 0);

  /** Adds up one folder's files. */
  private static final class Sum {
    private final List<CityBuilding> worn = new ArrayList<>();
    private Long edited;
    private int files;
    private final Set<String> folders = new HashSet<>();

    private void add(CityBuilding b) {
      files++;
      worn.add(b);
      Long last = b.facts().edited();
      if (last != null) edited = edited == null ? last : Long.valueOf(Math.max(edited, last));
    }

    /** Averages whatever is left between the least and the most worn ones. */
    private FolderFacts facts(double outliers) {
      worn.sort(Comparator.comparingDouble(CityBuilding::age));
      double first = worn.size() * outliers;
      double last = worn.size() - first;
      double age = 0;
      double days = 0;
      double dated = 0;
      for (int i = 0; i < worn.size(); i++) {
        // One at either end counts in part, so nothing jumps when there is one file more.
        double part = Math.max(0, Math.min(i + 1, last) - Math.max(i, first));
        age += part * worn.get(i).age();
        Long day = worn.get(i).facts().edited();
        if (day == null) continue;
        days += part * day;
        dated += part;
      }
      return new FolderFacts(
          age / (last - first), dated > 0 ? Math.round(days / dated) : null, edited, files,
          folders.size());
    }
  }

  /**
   * By folder. One without any files isn't there.
   *
   * @param outliers which share of the least worn buildings is left out, and of the most worn ones
   */
  public static Map<String, FolderFacts> of(Collection<CityBuilding> files, double outliers) {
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
    sums.forEach((path, sum) -> out.put(path, sum.facts(outliers)));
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
