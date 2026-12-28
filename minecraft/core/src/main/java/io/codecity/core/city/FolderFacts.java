package io.codecity.core.city;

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
 * @param age of its latest edit, from 0 (just now) towards 100
 * @param created the day its first file was saved, or null if nobody knows
 * @param average the average day its files were first saved, or null if nobody knows
 * @param edited the day of its latest edit, or null if nobody knows
 * @param folders how many there are with any files
 */
public record FolderFacts(double age, Long created, Long average, Long edited, int files, int folders) {
  /** Adds up one folder's files. */
  private static final class Sum {
    private double age = Double.MAX_VALUE;
    private Long created;
    private long days;
    private int dated;
    private Long edited;
    private int files;
    private final Set<String> folders = new HashSet<>();

    private void add(CityBuilding b) {
      files++;
      age = Math.min(age, b.age());
      Long first = b.facts().created();
      if (first != null) {
        created = created == null ? first : Long.valueOf(Math.min(created, first));
        days += first;
        dated++;
      }
      Long last = b.facts().edited();
      if (last != null) edited = edited == null ? last : Long.valueOf(Math.max(edited, last));
    }

    private FolderFacts facts() {
      Long average = dated == 0 ? null : Long.valueOf(Math.round((double) days / dated));
      return new FolderFacts(age, created, average, edited, files, folders.size());
    }
  }

  /** By folder. One without any files isn't there. */
  public static Map<String, FolderFacts> of(Collection<CityBuilding> files) {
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
    sums.forEach((path, sum) -> out.put(path, sum.facts()));
    return out;
  }

  /** A folder with no files, which looks like the one it's in. */
  FolderFacts empty() {
    return new FolderFacts(age, created, average, null, 0, 0);
  }

  public List<String> contents() {
    List<String> out = new ArrayList<>();
    out.add(FileFacts.count(files, "file"));
    if (folders > 0) out.add(FileFacts.count(folders, "folder"));
    return out;
  }

  public List<String> dates() {
    return files == 0 ? List.of() : FileFacts.dates(edited, created);
  }

  /** How long ago its first file was created, or null if nobody knows or there is none. */
  public String age(LocalDate today) {
    return files == 0 ? null : FileFacts.age(created, today);
  }
}
