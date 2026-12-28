package io.codecity.core.settings;

/**
 * How what someone looks at stands out to them.
 *
 * @param grow how many times bigger its icon and name get
 * @param bright how much whiter they get, from 0 to 1
 * @param comes how many seconds it takes to light up
 * @param goes and to go back
 */
public record HoverLook(
    boolean shown, double grow, double bright, Ring ring, double comes, double goes) {
  /**
   * The light around its plot.
   *
   * @param high how high it is, in blocks, or 0 for none
   * @param light how strong it is, from 0 to 1
   * @param lift how far over the ground it is, in blocks
   * @param rainbow how much of the gem's colors it has, from 0 to 1
   * @param turn how many seconds they take to go around it once; 0 is never
   */
  public record Ring(double high, int color, double light, double lift, double rainbow, double turn) {
    /** Its color this far along the way around it, from 0 to 1. */
    public int at(double along, double seconds, GemLook gem) {
      double moved = turn == 0 ? 0 : seconds / turn;
      return GemLook.blend(color, gem.around(along - moved), rainbow);
    }
  }

  /** How many times bigger something is, from 0, not looked at, to 1. */
  public double size(double lit) {
    return 1 + (grow - 1) * lit;
  }
}
