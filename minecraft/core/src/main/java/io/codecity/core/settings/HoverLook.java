package io.codecity.core.settings;

/**
 * How what someone looks at stands out to them.
 *
 * @param grow how many times bigger its icon and name get
 * @param bright how much whiter they get, from 0 to 1
 * @param trees whether trees get an outline around their whole shape
 * @param comes how many seconds it takes to light up
 * @param goes and to go back
 */
public record HoverLook(
    boolean shown, double grow, double bright, Ring ring, boolean trees,
    double comes, double goes) {
  /**
   * The outline around its plot or its road.
   *
   * @param thick how thick it is, in blocks, or 0 for none
   * @param light how solid it is, from 0 to 1
   * @param lift how far over the ground it is, in blocks
   * @param far from this many blocks away it stays as big to the eye
   */
  public record Ring(double thick, int color, double light, double lift, double far) {
    /** How thick it is this many blocks away. */
    public double thick(double away) {
      return thick * grown(away);
    }

    /** How many times thicker a line is this many blocks away than right here. */
    public double grown(double away) {
      return Math.max(1, away / far);
    }
  }

  /** How many times bigger something is, from 0, not looked at, to 1. */
  public double size(double lit) {
    return 1 + (grow - 1) * lit;
  }
}
