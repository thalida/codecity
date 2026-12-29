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
 * @param blend how much of the months beside its own a tree has, from 0 to 1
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
    return TreeForm.between(young, old.get(season(when)), grown);
  }

  /** The wood of a tree, by the season its commit was made in. */
  public String wood(double when) {
    return woods.get(season(when));
  }

  /** What a tree drops, by the season its commit was made in. */
  public String litter(double when) {
    return litters.get(season(when));
  }

  private static int season(double when) {
    return ((int) when + 1) % 12 / 3;
  }

  /**
   * The leaves of a tree. Its top is a little ahead of the rest, so one month turns into the next.
   *
   * @param when from 0, the first of January, to 12, the end of December
   * @param light from 0, under a bunch, to 1, on top of it
   */
  public String leaves(double when, double light) {
    double at = when + (light - 0.5) * blend;
    return months.get(Math.floorMod((int) Math.floor(at), months.size()));
  }
}
