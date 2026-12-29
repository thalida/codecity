package io.codecity.core.settings;

/** CodeCity's sky. The color is RGB, stars are how full of them it is, and 0 turns either off. */
public record SkySettings(int color, double stars, double aurora, Nebula nebula) {
  /**
   * How the aurora is drawn.
   *
   * @param pixel how big its squares are, in degrees, or 0 for none
   * @param steps from its edge to its brightest part
   * @param green how much of it is green, from 0 to 1
   */
  public record Nebula(double pixel, double steps, double green) {}
}
