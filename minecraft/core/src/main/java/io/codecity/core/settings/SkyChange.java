package io.codecity.core.settings;

/**
 * How a city's night slowly changes: the river of stars brightens while the stars fade, and back again.
 *
 * @param amount how much it changes, from 0, never, to 1
 * @param minutes how long it takes to come round
 * @param stars how much the other stars change next to the river, from 0 to 1
 * @param fog the same for the fog
 */
public record SkyChange(double amount, double minutes, double stars, double fog) {
  /** So the fog doesn't always come with the same sky. */
  private static final double FOG_LASTS = 1.7;

  public double aurora(double seconds) {
    return 1 + amount * wave(seconds, 1);
  }

  public double stars(double seconds) {
    return 1 - amount * stars * wave(seconds, 1);
  }

  public double fog(double seconds) {
    return 1 + amount * fog * wave(seconds, FOG_LASTS);
  }

  private double wave(double seconds, double lasts) {
    return Math.sin(2 * Math.PI * seconds / (minutes * 60 * lasts));
  }
}
