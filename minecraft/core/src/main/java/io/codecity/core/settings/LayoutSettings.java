package io.codecity.core.settings;

import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.TreeNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * CodeCity's sizing and spacing settings, in CodeCity units.
 *
 * @param streetMargin empty ground around a side street and everything along it; the web app has none
 * @param repo what this repo's own sizes go from and to, or null to do as the web app
 * @param stepsPerUnit how finely widths are rounded: 10 is to a tenth of a unit
 */
public record LayoutSettings(
    int minFloors,
    int maxFloors,
    double fullHeightLines,
    double floorHeight,
    double emptySlabFloors,
    double minWidth,
    double maxWidth,
    double stepsPerUnit,
    double fullWidthKb,
    Repo repo,
    double distanceFromRoad,
    double dataHeightRatio,
    double buildingGap,
    double streetGap,
    double streetMargin,
    double rootEndPad,
    double parentJoinPad,
    boolean endBuffer,
    double gemRadiusFrac,
    double gemMinRadius,
    List<Tier> tiers) {

  /** Folders holding at least this many items get a street this wide. */
  public record Tier(int minDescendants, double width) {}

  /**
   * From the least to the most there is of everything in one repo.
   *
   * @param bytes of its files
   * @param lines of those that have any
   * @param inside how much its folders hold
   */
  public record Repo(Scale bytes, Scale lines, Scale inside) {
    static Repo of(Manifest m) {
      List<FileNode> files = new ArrayList<>();
      List<DirNode> folders = new ArrayList<>();
      Deque<DirNode> left = new ArrayDeque<>(List.of(m.tree()));
      while (!left.isEmpty()) {
        DirNode dir = left.pop();
        folders.add(dir);
        for (TreeNode n : dir.children())
          switch (n) {
            case FileNode f when f.isEmpty() -> {}
            case FileNode f -> files.add(f);
            case DirNode d -> left.push(d);
          }
      }
      return new Repo(
          Scale.of(files.stream().filter(f -> f.size() != null).mapToDouble(FileNode::size)),
          Scale.of(
              files.stream().filter(f -> f.lines() != null && f.lines() > 0)
                  .mapToDouble(FileNode::lines)),
          Scale.of(folders.stream().mapToDouble(DirNode::widthCount)));
    }
  }

  /** The same for one repo, from its own smallest to its own biggest. */
  public LayoutSettings in(Manifest m) {
    return new LayoutSettings(
        minFloors, maxFloors, fullHeightLines, floorHeight, emptySlabFloors, minWidth, maxWidth,
        stepsPerUnit, fullWidthKb, Repo.of(m), distanceFromRoad, dataHeightRatio, buildingGap,
        streetGap, streetMargin, rootEndPad, parentJoinPad, endBuffer, gemRadiusFrac, gemMinRadius,
        tiers);
  }
}
