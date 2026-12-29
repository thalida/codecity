package io.codecity.core.layout;

import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.LayoutSettings;

/**
 * How big buildings and streets are. A port of app/src/city/layout/dimensions.ts that keeps its
 * order of arithmetic; StrictMath makes every computer agree.
 */
public final class Dimensions {
  private Dimensions() {}

  public static BuildingSize of(FileNode f, RangeStat lines, RangeStat bytes, LayoutSettings s) {
    double width = width(f.size(), s.bytes() == null ? bytes : s.bytes(), s);
    int floors;
    double h;
    if (f.isEmpty()) {
      floors = 0;
      h = s.emptySlabFloors() * s.floorHeight();
    } else {
      if (f.isMedia()) {
        floors = wholeFloors(width * aspect(f), s);
      } else if (f.isData()) {
        floors = wholeFloors(width * s.dataHeightRatio(), s);
      } else {
        floors = floorsForLines(f.lines(), s.lines() == null ? lines : s.lines(), s);
      }
      h = floors * s.floorHeight();
    }
    double w = Math.round(width * s.stepsPerUnit()) / s.stepsPerUnit();
    return new BuildingSize(w, w, Math.round(h * 10) / 10.0, floors);
  }

  /** The widest tier the folder reaches by how much is inside it. */
  static double streetWidth(DirNode d, LayoutSettings s) {
    int count = d.widthCount();
    double chosen = s.tiers().getFirst().width();
    for (LayoutSettings.Tier tier : s.tiers()) {
      if (count >= tier.minDescendants()) chosen = tier.width();
    }
    return chosen;
  }

  /**
   * The tier closest to what the buildings along a street ask for. Their average counts each by its
   * own width, so the big ones that make a street look small matter most.
   */
  static double streetWidth(double[] buildings, LayoutSettings s) {
    double sum = 0;
    double squares = 0;
    for (double w : buildings) {
      sum += w;
      squares += w * w;
    }
    double asked = sum == 0 ? 0 : s.streetPerBuilding() * squares / sum;
    double chosen = s.tiers().getFirst().width();
    for (LayoutSettings.Tier tier : s.tiers()) {
      if (Math.abs(tier.width() - asked) < Math.abs(chosen - asked)) chosen = tier.width();
    }
    return chosen;
  }

  private static int wholeFloors(double height, LayoutSettings s) {
    return (int) Math.max(s.minFloors(), Math.round(height / s.floorHeight()));
  }

  private static double aspect(FileNode f) {
    Integer w = f.mediaWidth();
    Integer h = f.mediaHeight();
    double raw = w != null && h != null && w > 0 && h != 0 ? (double) h / w : 1.0;
    return Math.min(2.5, Math.max(0.4, raw));
  }

  private static int floorsForLines(Integer fileLines, RangeStat range, LayoutSettings s) {
    double lines = fileLines != null && fileLines > 0 ? fileLines : 1;
    if (range.max() <= range.min()) return s.minFloors();
    double min = StrictMath.sqrt(range.min());
    double max = StrictMath.sqrt(range.max());
    double t = clamp01((StrictMath.sqrt(lines) - min) / (max - min));

    // A repo of short files stays low: the cap is only reached at a set length.
    double reference = s.fullHeightLines() > 0 ? s.fullHeightLines() : 2000;
    double ceiling = Math.min(1, StrictMath.sqrt(range.max()) / StrictMath.sqrt(reference));
    double repoMax = s.minFloors() + ceiling * (s.maxFloors() - s.minFloors());
    long floors = Math.round(s.minFloors() + t * (repoMax - s.minFloors()));
    return (int) Math.max(s.minFloors(), floors);
  }

  private static double width(Long fileSize, RangeStat range, LayoutSettings s) {
    double min = Math.max(1, range.min());
    double max = Math.max(1, range.max());
    if (max <= min) return s.minWidth();
    double bytes = fileSize != null && fileSize > 0 ? fileSize : 1;
    double logMin = StrictMath.log(min);
    double t = clamp01((StrictMath.log(bytes) - logMin) / (StrictMath.log(max) - logMin));

    double reference = (s.fullWidthKb() > 0 ? s.fullWidthKb() : 64) * 1024;
    double ceiling = clamp01(StrictMath.log(max) / StrictMath.log(reference));
    double repoMax = s.minWidth() + ceiling * (s.maxWidth() - s.minWidth());
    return s.minWidth() + t * (repoMax - s.minWidth());
  }

  private static double clamp01(double v) {
    return v < 0 ? 0 : v > 1 ? 1 : v;
  }
}
