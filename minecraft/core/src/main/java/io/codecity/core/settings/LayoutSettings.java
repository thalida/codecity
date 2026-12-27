package io.codecity.core.settings;

import java.util.List;

/**
 * CodeCity's sizing and spacing settings, in CodeCity units.
 *
 * @param streetMargin empty ground around a side street and everything along it; the web app has none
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
}
