package io.codecity.core.settings;

/**
 * How what someone looks at stands out to them.
 *
 * @param grow how many times bigger the allays around it get
 * @param bright how much whiter its icon and name get, from 0 to 1
 * @param outline whether it gets a line around its whole shape
 * @param color of that line, as RGB
 * @param delay how many seconds someone has to look at it first
 * @param comes how many seconds it takes to light up
 * @param goes and to go back
 */
public record HoverLook(
    boolean shown, double grow, double bright, boolean outline, int color, double delay,
    double comes, double goes) {
  /** How many times bigger an allay is, from 0, not looked at, to 1. */
  public double size(double lit) {
    return 1 + (grow - 1) * lit;
  }
}
