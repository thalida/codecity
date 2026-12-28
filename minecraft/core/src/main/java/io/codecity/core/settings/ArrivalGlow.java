package io.codecity.core.settings;

/**
 * The light that washes over the screen of whoever arrives in a city.
 *
 * @param strength how much it covers at first, from 0 for none to 1
 * @param lasts in seconds
 */
public record ArrivalGlow(double strength, double lasts) {
  /** How much of it is left, from 1 down to 0. */
  public double left(double seconds) {
    double part = lasts == 0 ? 0 : Math.clamp(1 - seconds / lasts, 0, 1);
    return part * part;
  }
}
