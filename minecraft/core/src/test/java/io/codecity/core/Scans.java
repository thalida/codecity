package io.codecity.core;

import io.codecity.core.facts.Eras;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.MediaKind;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Scans of made-up repos, for tests that are about a few files. */
public final class Scans {
  private Scans() {}

  /** One nobody knows much about. */
  public static FileNode file(String path, Long size, Integer lines) {
    return file(path, size, lines, null, List.of());
  }

  /** @param days when it was worked on, latest first */
  public static FileNode file(
      String path, Long size, Integer lines, String modified, List<Integer> days) {
    return new FileNode(
        RepoPath.name(path), path, type(path), size, lines, false, null, modified, days, null,
        null, null);
  }

  public static FileNode binary(String path, MediaKind media, Integer wide, Integer high) {
    return new FileNode(
        RepoPath.name(path), path, type(path), 50_000L, 0, true, null, null, List.of(),
        media, wide, high);
  }

  private static String type(String path) {
    return path.contains(".") ? path.substring(path.lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
  }

  public static Manifest of(String scannedAt, List<FileNode> files, List<Commit> commits) {
    Map<String, List<TreeNode>> inside = new LinkedHashMap<>();
    inside.put(RepoPath.TOP, new ArrayList<>());
    for (FileNode f : files) {
      String at = RepoPath.above(f.path());
      while (!inside.containsKey(at)) {
        inside.put(at, new ArrayList<>());
        at = RepoPath.above(at);
      }
      inside.get(RepoPath.above(f.path())).add(f);
    }
    RangeStat any = new RangeStat(1, 1);
    return new Manifest(dir(RepoPath.TOP, inside), any, any, scannedAt, commits, List.of());
  }

  private static DirNode dir(String path, Map<String, List<TreeNode>> inside) {
    List<TreeNode> all = new ArrayList<>(inside.get(path));
    for (String sub : inside.keySet())
      if (!sub.equals(path) && RepoPath.above(sub).equals(path)) all.add(dir(sub, inside));
    int below =
        all.stream().mapToInt(n -> n instanceof DirNode d ? 1 + d.descendantsCount() : 1).sum();
    return new DirNode(RepoPath.name(path), path, all, below, all.size());
  }

  public static Facts facts(Eras styles, FileNode... files) {
    return Facts.of(
        "a/b", of(null, List.of(files), List.of()), styles, SettingsLoader.worldPalette());
  }
}
