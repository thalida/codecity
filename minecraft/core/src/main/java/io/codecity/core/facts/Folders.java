package io.codecity.core.facts;

import io.codecity.core.scan.DirNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Adds up what is in every folder. */
final class Folders {
  private Folders() {}

  /** One that is still being added up. Everything in it is, at any depth. */
  static final class Sum {
    final DirNode dir;
    private final Sum above;
    private final int depth;
    private final List<FileFacts> files = new ArrayList<>();
    private int folders;
    private int beside;
    private int lately;

    Sum(DirNode dir, Sum above) {
      this.dir = dir;
      this.above = above;
      this.depth = above == null ? 0 : above.depth + 1;
    }

    /** @param lately in how many weeks someone worked on it lately */
    void add(FileFacts f, int lately) {
      beside++;
      int first = 0;
      for (Sum at = this; at != null; at = at.above) {
        at.folders += first;
        at.files.add(f);
        at.lately += lately;
        if (at.files.size() == 1) first++;
      }
    }
  }

  /** In how many weeks someone worked on each file in a folder lately, added up. */
  static Map<String, Integer> lately(List<Sum> all) {
    Map<String, Integer> out = new HashMap<>();
    for (Sum s : all) out.put(s.dir.path(), s.lately);
    return out;
  }

  /**
   * @param all each after the one it is in
   * @param outliers which share of the least worn files is left out, and of the most worn ones
   */
  static Map<String, FolderFacts> of(String repo, List<Sum> all, Eras styles, double outliers) {
    Map<String, FolderFacts> out = new LinkedHashMap<>();
    for (Sum s : all) {
      Work around = s.above == null ? Work.outside(styles) : out.get(s.above.dir.path()).work();
      DirNode dir = s.dir;
      out.put(
          dir.path(),
          new FolderFacts(
              dir.path(), s.above == null ? repo : dir.name(), s.depth, s.files.size(),
              s.folders, s.beside, work(s.files, around, styles, outliers)));
    }
    return out;
  }

  /** @param around of the folder it is in, for what its own files can't say */
  static Work work(List<FileFacts> files, Work around, Eras styles, double outliers) {
    Integer weeks = weeks(files, styles);
    if (weeks == null) weeks = around.weeks();
    if (files.isEmpty()) return Work.of(weeks, around, styles, around.wear(), null, around.usual());
    Long edited =
        files.stream()
            .map(f -> f.work().edited()).filter(Objects::nonNull).max(Long::compare).orElse(null);
    List<FileFacts> worn =
        files.stream().sorted(Comparator.comparingDouble(f -> f.work().wear())).toList();
    double first = worn.size() * outliers;
    double last = worn.size() - first;
    double wear = 0;
    double days = 0;
    double dated = 0;
    for (int i = 0; i < worn.size(); i++) {
      // One at either end counts in part, so nothing jumps when there is one file more.
      double part = Math.max(0, Math.min(i + 1, last) - Math.max(i, first));
      wear += part * worn.get(i).work().wear();
      Long day = worn.get(i).work().edited();
      if (day == null) continue;
      days += part * day;
      dated += part;
    }
    return Work.of(
        weeks, around, styles, wear / (last - first), edited,
        dated > 0 ? Math.round(days / dated) : null);
  }

  /** The average of the files in the most common style, or the newer one of two as common. */
  private static Integer weeks(List<FileFacts> files, Eras styles) {
    TreeMap<Integer, List<Integer>> found = new TreeMap<>();
    for (FileFacts f : files)
      if (f.work().weeks() != null)
        found.computeIfAbsent(f.work().style(), k -> new ArrayList<>()).add(f.work().weeks());
    return found.descendingMap().values().stream()
        .reduce((a, b) -> b.size() > a.size() ? b : a)
        .map(w -> (int) Math.round(w.stream().mapToInt(Integer::intValue).average().orElseThrow()))
        .orElse(null);
  }
}
