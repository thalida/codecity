package io.codecity.core.settings;

import io.codecity.core.pack.Palette;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.TreeForm;
import io.codecity.core.tree.TreeHabit;
import java.util.List;

/**
 * How a repo's commits grow as trees, in blocks.
 *
 * @param low how tall one from today is
 * @param high how tall one can get
 * @param aging how buildings wear, which trees grow along with
 * @param grownAt how worn a building is when a tree as old as it is full grown, from 0 to 1
 * @param narrow how wide the leaves of a small commit get
 * @param wide how wide those of the biggest one get
 * @param youngWidth how much of that width one from today has, from 0 to 1
 * @param clear how far leaves stay off anything built, as a share of the city's longer side
 * @param hug how much trees would rather be along any street than right by their own
 * @param apart room between trees of different folders, where 1 is leaves that touch
 * @param together the same between trees of one folder
 * @param blend for how many months what lies on and under trees goes from one season to the next
 * @param woods the woods of each season, from winter, which starts in December, to fall
 * @param months the leaves of each month, from January to December
 * @param young the shape of all of them when they're new
 * @param old the shape of each season's when it's old, from winter to fall
 * @param habits the ways any of them can grow
 * @param vary how far any two that grow the same way can be from each other, where 0 is not at all
 * @param oldGrove how many trees of folders that are gone stand together
 * @param light how bright the air around them is, from 0 to 15
 * @param lightEvery how many blocks apart that light is
 * @param litters what lies under the trees of each season, from winter to fall
 * @param litterAmount how much of the ground right at a trunk that covers, from 0 to 1
 * @param litterReach how far out it lies, where 1 is as far as the leaves
 */
public record TreeLook(
    boolean shown, double low, double high, Aging aging, double grownAt,
    double narrow, double wide, double youngWidth, double clear, double hug, double apart, double together,
    double blend, List<List<String>> woods, List<String> months, TreeForm young, List<TreeForm> old,
    List<TreeHabit> habits, double vary, int oldGrove, int light, int lightEvery,
    List<String> litters, double litterAmount, double litterReach) {

  /** How grown a tree is after so many days, from 0 to 1. */
  public double grown(double days) {
    return grownAt == 0 ? 1 : Math.min(1, aging.worn(days) / grownAt);
  }

  public double height(double grown) {
    return low + (high - low) * grown;
  }

  /** @param share how big its commit is, from 0 to 1 */
  public double width(double grown, double share) {
    return (narrow + (wide - narrow) * share) * (youngWidth + (1 - youngWidth) * grown);
  }

  /** How big the commit of a tree this wide is, from 0 to 1. */
  public double share(double grown, double width) {
    double full = width / (youngWidth + (1 - youngWidth) * grown);
    return wide == narrow ? 0 : Math.clamp((full - narrow) / (wide - narrow), 0, 1);
  }

  /** The shape of one tree, which is like its season's in its own way. */
  public TreeForm form(CityTree t) {
    return form(t.grown(), t.when(), t.habit(), t.seed());
  }

  public TreeForm form(double grown, double when, int habit, long seed) {
    return habits.get(habit).of(form(grown, when), seed, vary);
  }

  /** @param when in which part of the year its commit was made, from 0 to 12 */
  public TreeForm form(double grown, double when) {
    double snow = 0;
    for (int s = 0; s < old.size(); s++) snow += share(s, when) * old.get(s).snow();
    return TreeForm.between(young, old.get(season(when)), grown).withSnow(snow);
  }

  /** Whether there is any snow on it, for everything that says or shows so. */
  public boolean isSnowy(CityTree t) {
    return form(t).snow() > 0;
  }

  /** The wood of a tree, which is one of those of the season its commit was made in. */
  public String wood(CityTree t) {
    List<String> any = woods.get(season(t.when()));
    return any.get((int) (Palette.part(t.seed(), 0) * any.size()));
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
