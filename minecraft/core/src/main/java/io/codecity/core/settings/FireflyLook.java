package io.codecity.core.settings;

/**
 * The fireflies around each tree, one for every author of its commit.
 *
 * @param least how wide the light of someone with hardly any commits is, in blocks
 * @param most the same for whoever has the most
 * @param speed how fast they circle, in radians a second
 * @param bob how far they drift up and down, in blocks
 * @param light how bright they are, where 1 is their own color
 * @param pulse how much of that comes and goes, from 0 to 1
 * @param flicker how much they blink on top of it, from 0 to 1
 * @param low how high the lowest ones fly, as a share of their tree's height
 * @param near how close the closest ones circle, where 1 just clears the leaves they pass
 * @param tilt how far their paths can lean, in degrees
 * @param glow how many times wider their light is than they are
 * @param trees how many trees have theirs drawn at once
 * @param line how thick the line along the path of one is, in blocks, or 0 for none
 * @param lineFar from this many blocks away that line stays as thick to the eye
 */
public record FireflyLook(
    boolean shown, double least, double most, double speed, double bob, double bobSpeed,
    double light, double pulse, double pulseSpeed, double flicker, double low, double high,
    double near, double far, double tilt, double glow, int trees, double line,
    double lineFar) {

  /** How thick the line along a path is this many blocks away. */
  public double line(double away) {
    return line * Math.max(1, away / lineFar);
  }

  /** @param share how many commits an author has, as a share of whoever has the most */
  public double size(double share) {
    return least + (most - least) * share;
  }

  /** @param phase where in their cycle one starts, so they don't all blink together */
  public double light(double now, double phase) {
    double pulsing = 1 + pulse * Math.sin(now * pulseSpeed + phase);
    // Two waves that never line up look like chance.
    double blink = (1 + Math.sin(now * 5.3 + phase * 7) * Math.sin(now * 3.1 + phase * 3)) / 2;
    return light * pulsing * (1 - flicker * blink);
  }
}
