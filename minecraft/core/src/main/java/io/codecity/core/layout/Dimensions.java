package io.codecity.core.layout;

import io.codecity.core.facts.Facts;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.Kind;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.LayoutSettings;

/**
 * How big buildings and streets are: by the repo's own scale, or else as the web app has it. That
 * is a port of app/src/city/layout/dimensions.ts, and StrictMath makes every computer agree.
 */
final class Dimensions {
  private final Facts facts;
  private final LayoutSettings s;
  private final Manifest web;

  /** @param web whose sizes to go from and to as the web app, or null to go by the repo's scale */
  Dimensions(Facts facts, LayoutSettings s, Manifest web) {
    this.facts = facts;
    this.s = s;
    this.web = web;
  }

  /** The size of a file's building. */
  BuildingSize of(String path) {
    FileFacts f = facts.files().get(path);
    double width = width(f.bytes());
    int floors =
        switch (f.kind()) {
          case EMPTY -> 0;
          case IMAGE, DRAWING, VIDEO ->
              wholeFloors(width * Math.clamp(f.shape(), 0.4, 2.5));
          // The web app takes a text file without lines for one of a single line.
          case FONT, DATA, TEXT ->
              f.lines() != null || web != null && f.kind() == Kind.TEXT
                  ? floorsForLines(f.lines()) : wholeFloors(width * s.dataHeightRatio());
        };
    double h = (f.kind() == Kind.EMPTY ? s.emptySlabFloors() : floors) * s.floorHeight();
    double w = Math.round(width * s.stepsPerUnit()) / s.stepsPerUnit();
    return new BuildingSize(w, w, Math.round(h * 10) / 10.0, floors);
  }

  /** The widest tier a folder reaches by how much is inside it. */
  double streetWidth(DirNode dir) {
    if (web == null) {
      int widths = s.tiers().size();
      double share = facts.ends().inside().share(facts.folders().get(dir.path()).inside());
      return s.tiers().get((int) Math.min(widths - 1, widths * share)).width();
    }
    // The web app counts folders too, and only what is right in it if the scan says no more.
    int count = dir.descendantsCount() != 0 ? dir.descendantsCount() : dir.childrenCount();
    double chosen = s.tiers().getFirst().width();
    for (LayoutSettings.Tier tier : s.tiers()) {
      if (count >= tier.minDescendants()) chosen = tier.width();
    }
    return chosen;
  }

  private int wholeFloors(double height) {
    return (int) Math.max(s.minFloors(), Math.round(height / s.floorHeight()));
  }

  private int floorsForLines(Integer fileLines) {
    if (web == null)
      return (int)
          Math.round(facts.ends().lines().between(s.minFloors(), s.maxFloors(), fileLines));
    double lines = fileLines != null && fileLines > 0 ? fileLines : 1;
    RangeStat range = web.lines();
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

  private double width(Long fileSize) {
    if (web == null) return facts.ends().bytes().between(s.minWidth(), s.maxWidth(), fileSize);
    double bytes = fileSize != null && fileSize > 0 ? fileSize : 1;
    double min = Math.max(1, web.bytes().min());
    double max = Math.max(1, web.bytes().max());
    if (max <= min) return s.minWidth();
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
