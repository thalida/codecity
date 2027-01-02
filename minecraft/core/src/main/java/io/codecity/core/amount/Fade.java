package io.codecity.core.amount;

/** The one way anything comes and goes, over time, in seconds, or with distance. */
public final class Fade {
  /** How much of the way is left when something that follows counts as there. */
  private static final double THERE = 0.05;

  private Fade() {}

  /**
   * How much of something there is now, from 0 to 1, as it comes or goes evenly.
   *
   * @param comes how long it takes to come all the way
   * @param goes and to go
   * @param passed how long it has been since it was this much
   */
  public static double step(
      double now, boolean wanted, double comes, double goes, double passed) {
    double takes = wanted ? comes : goes;
    double by = takes == 0 ? 1 : passed / takes;
    return Math.clamp(now + (wanted ? by : -by), 0, 1);
  }

  /**
   * How much of something there is from this far away, from 1 to 0.
   *
   * @param from up to where it is all there
   * @param to from where there is none
   */
  public static double far(double away, double from, double to) {
    return away <= from ? 1 : to <= from ? 0 : Math.max(0, (to - away) / (to - from));
  }

  /** Where something is now that follows something else, slower the closer it gets. */
  public static double near(double now, double wanted, double takes, double passed) {
    return now + (wanted - now) * part(takes, passed);
  }

  /** How much of what is left of the way it goes in this time. */
  public static double part(double takes, double passed) {
    return takes == 0 ? 1 : 1 - Math.pow(THERE, Math.max(0, passed) / takes);
  }
}
