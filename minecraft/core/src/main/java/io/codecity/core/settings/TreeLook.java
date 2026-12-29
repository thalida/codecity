package io.codecity.core.settings;

import io.codecity.core.tree.TreeForm;
import java.util.List;

/**
 * How a repo's commits grow as trees, in blocks.
 *
 * @param low how tall one from today is
 * @param high how tall one can get
 * @param halfLife after how many days one is halfway there
 * @param narrow how wide the leaves of a small commit get
 * @param wide how wide those of the biggest one get
 * @param youngWidth how much of that width one from today has, from 0 to 1
 * @param clear how far leaves stay off anything built, as a share of the city's longer side
 * @param hug how much trees would rather be close to a street than at the place of their age
 * @param apart room between trees of different days, where 1 is leaves that touch
 * @param together the same between trees of one day
 * @param grove how many trees of one day stand together, before the rest stand somewhere else
 * @param byAge how much the oldest are nearest to where the city starts, where 0 mixes all ages
 * @param nearStart how much closer together trees are near the start, where 1 is the same all over
 * @param blend for how many months what lies on and under trees goes from one season to the next
 * @param woods the wood of each season, from winter, which starts in December, to fall
 * @param months the leaves of each month, from January to December
 * @param young the shape of all of them when they're new
 * @param old the shape of each season's when it's old, from winter to fall
 * @param light how bright the air around them is, from 0 to 15
 * @param lightEvery how many blocks apart that light is
 * @param litters what lies under the trees of each season, from winter to fall
 * @param litterAmount how much of the ground right at a trunk that covers, from 0 to 1
 * @param litterReach how far out it lies, where 1 is as far as the leaves
 */
public record TreeLook(
    boolean shown, double low, double high, double halfLife, double narrow, double wide,
    double youngWidth, double clear, double hug, double apart, double together, int grove, double byAge,
    double nearStart, double blend,
    List<String> woods, List<String> months, TreeForm young, List<TreeForm> old,
    int light, int lightEvery,
    List<String> litters, double litterAmount, double litterReach) {

  /** How grown a tree is after so many days, from 0 to 1. */
  public double grown(double days) {
    return days / (days + halfLife);
  }

  public double height(double grown) {
    return low + (high - low) * grown;
  }

  /** @param share how big its commit is, from 0 to 1 */
  public double width(double grown, double share) {
    return (narrow + (wide - narrow) * share) * (youngWidth + (1 - youngWidth) * grown);
  }

  /** @param when in which part of the year its commit was made, from 0 to 12 */
  public TreeForm form(double grown, double when) {
    double snow = 0;
    for (int s = 0; s < old.size(); s++) snow += share(s, when) * old.get(s).snow();
    return TreeForm.between(young, old.get(season(when)), grown).withSnow(snow);
  }

  /** The wood of a tree, by the season its commit was made in. */
  public String wood(double when) {
    return woods.get(season(when));
  }

  /**
   * What lies on a spot under a tree. Near a new season some of it is from the one next to it.
   *
   * @param luck of that spot, from 0 to 1
   */
  public String litter(double when, double luck) {
    return litters.get(season(when + (luck - 0.5) * blend));
  }

  /** How much of the time around a day is in a season, from 0 to 1. */
  private double share(int season, double when) {
    if (blend == 0) return season == season(when) ? 1 : 0;
    double share = 0;
    // One season starts in December, so it is looked for in the year before too.
    for (double start = 3 * season - 13; start < 24; start += 12)
      share += Math.max(0, Math.min(when + blend / 2, start + 3) - Math.max(when - blend / 2, start));
    return share / blend;
  }

  private static int season(double when) {
    return Math.floorMod((int) Math.floor(when) + 1, 12) / 3;
  }

  /** @param when from 0, the first of January, to 12, the end of December */
  public String leaves(double when) {
    return months.get((int) when % months.size());
  }
}
