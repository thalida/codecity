package io.codecity.core.settings;

import io.codecity.core.scan.RangeStat;
import java.util.List;

/**
 * CodeCity's sizing and spacing settings, in CodeCity units.
 *
 * @param streetMargin empty ground around a side street and everything along it; the web app has none
 * @param bytes the file sizes that get the least and the most width, the same in every city; null
 *     goes by the smallest and biggest file of each repo, like the web app
 * @param lines the same for the fewest and the most floors
 * @param streetPerBuilding how wide a street gets for each unit of width of the buildings along it;
 *     the web app only goes by how much is inside, which is 0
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
    RangeStat bytes,
    RangeStat lines,
    double distanceFromRoad,
    double dataHeightRatio,
    double buildingGap,
    double streetGap,
    double streetMargin,
    double streetPerBuilding,
    double rootEndPad,
    double parentJoinPad,
    boolean endBuffer,
    double gemRadiusFrac,
    double gemMinRadius,
    List<Tier> tiers) {

  /** Folders holding at least this many items get a street this wide. */
  public record Tier(int minDescendants, double width) {}
}
