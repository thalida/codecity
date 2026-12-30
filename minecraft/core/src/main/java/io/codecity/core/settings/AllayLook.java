package io.codecity.core.settings;

import io.codecity.core.tree.Orbit;

/**
 * The allays around each tree, one for every author of its commit, and the sparkles behind them.
 *
 * @param least how tall the one of someone with hardly any commits is, in blocks
 * @param most the same for whoever has the most
 * @param speed how fast they circle, in radians a second
 * @param bob how far they drift up and down, in blocks
 * @param light how bright their sparkles are, where 1 is their own color
 * @param pulse how much of that comes and goes, from 0 to 1
 * @param flicker how much they twinkle on top of it, from 0 to 1
 * @param low how high the lowest ones fly, as a share of their tree's height
 * @param near how close the closest ones circle, where 1 just clears the leaves they pass
 * @param tilt how far their paths can lean, in degrees
 * @param shapes what their paths look like
 * @param trees how many trees have theirs drawn at once
 * @param line how thick the line along the path of one is, in blocks, or 0 for none
 * @param ring how solid that line is, from 0 to 1
 * @param growsFrom from this many blocks away sparkles and lines stay as big to the eye
 * @param seen from how many blocks away they begin to show
 * @param trail how much of a whole loop the sparkles go back
 * @param sparkles how many there are on every block of it
 * @param sparkle how big one starts, in blocks
 * @param white how white it is then, from 0 to 1, before it turns into its own color
 * @param hues how far its color can be from its author's, in degrees
 * @param drift how far one floats off before it goes out, in blocks
 */
public record AllayLook(
    boolean shown, double least, double most, double speed, double bob, double bobSpeed,
    double light, double pulse, double pulseSpeed, double flicker, double low, double high,
    double near, double far, double tilt, Shapes shapes, int trees, double line, double ring,
    double growsFrom, double seen, double trail, double sparkles,
    double sparkle, double white, double hues, double drift) {

  /**
   * How many of the paths are something else than a plain ring.
   *
   * @param wavy the share that goes up and down like a crown
   * @param waves how often those do
   * @param waveHigh how far those do, as a share of the tree's height
   * @param spiral the share that winds up around the tree and back down
   * @param rounds how many times those go around on the way up
   * @param spiralHigh how much of the tree's height those cover
   */
  public record Shapes(
      double wavy, int waves, double waveHigh, double spiral, int rounds, double spiralHigh) {

    /** @param luck from 0 to 1, which picks one */
    public Orbit.Wave pick(double luck, double treeHigh) {
      if (luck < spiral) return new Orbit.Wave(treeHigh * spiralHigh / 2, 1, 2 * rounds);
      if (luck < spiral + wavy) return new Orbit.Wave(treeHigh * waveHigh, waves, 1);
      return Orbit.Wave.NONE;
    }
  }

  /** How much bigger something thin is drawn this many blocks away. */
  public double grows(double away) {
    return Math.max(1, away / growsFrom);
  }

  /** How much of the ones this many blocks away there is to see, from 0 to 1. */
  public double clear(double away) {
    return Math.clamp(2 * (1 - away / seen), 0, 1);
  }

  /** @param share how many commits an author has, as a share of whoever has the most */
  public double size(double share) {
    return least + (most - least) * share;
  }

  /** @param phase where in their cycle one starts, so they don't all twinkle together */
  public double light(double now, double phase) {
    double pulsing = 1 + pulse * Math.sin(now * pulseSpeed + phase);
    // Two waves that never line up look like chance.
    double blink = (1 + Math.sin(now * 5.3 + phase * 7) * Math.sin(now * 3.1 + phase * 3)) / 2;
    return light * pulsing * (1 - flicker * blink);
  }

  /** How many places for sparkles a loop has, where from afar fewer but bigger ones do. */
  public int places(double loop, double away) {
    // By halves, so the ones that stay don't move when someone comes closer.
    double halves = Math.floor(log2(grows(away)));
    double close = Math.round(log2(Math.max(1, loop * sparkles)));
    return 1 << (int) Math.max(2, close - halves);
  }

  private static double log2(double x) {
    return Math.log(x) / Math.log(2);
  }
}
