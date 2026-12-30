package io.codecity.core.settings;

/**
 * How a city's night slowly changes: the river of stars brightens while the stars fade, and back again.
 *
 * @param amount how much it changes, from 0, never, to 1
 * @param minutes how long it takes to come round
 */
public record SkyChange(double amount, double minutes) {
  /** Next to the aurora's, how much the stars and the fog change. */
  private static final double STARS = 0.6;
  private static final double FOG = 0.3;
  /** So the fog doesn't always come with the same sky. */
  private static final double FOG_LASTS = 1.7;

  public double aurora(double seconds) {
    return 1 + amount * wave(seconds, 1);
  }

  public double stars(double seconds) {
    return 1 - amount * STARS * wave(seconds, 1);
  }

  public double fog(double seconds) {
    return 1 + amount * FOG * wave(seconds, FOG_LASTS);
  }

  private double wave(double seconds, double lasts) {
    return Math.sin(2 * Math.PI * seconds / (minutes * 60 * lasts));
  }
}
