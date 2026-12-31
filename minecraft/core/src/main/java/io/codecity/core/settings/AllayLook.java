package io.codecity.core.settings;

import io.codecity.core.tree.Swoop;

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
 * @param narrow how wide a path is at least, as a share of its tree at its widest
 * @param rise how far a leaning one goes up and down, as a share of its tree's height
 * @param trees how many trees have theirs drawn at once
 * @param line how thick the ring along the path of one is, in blocks, or 0 for none
 * @param ring how solid that ring is, from 0 to 1
 * @param dash how much faster they fly down than up, from 0 to 1
 * @param growsFrom from this many blocks away sparkles and rings stay as big to the eye
 * @param seen from how many blocks away they begin to show
 * @param above how many blocks farther for each that someone is over the top of their tree
 * @param small the trail of the smallest one
 * @param big the trail of the biggest. The others are in between, by their size
 * @param shapes whether each author's sparkles have their own shape
 * @param dim how bright they are around the other trees, from 0 to 1
 * @param lit how many times brighter they are around a tree someone looks at
 * @param white how white it is then, from 0 to 1, before it turns into its own color
 * @param hues how far its color can be from its author's, in degrees
 * @param drift how far one floats off before it goes out, in blocks
 */
public record AllayLook(
    boolean shown, double least, double most, double speed, double bob, double bobSpeed,
    double light, double pulse, double pulseSpeed, double flicker, double low, double high,
    double near, double far, double tilt, double narrow, double rise,
    int trees, double line, double ring, double dash,
    double growsFrom, double seen, double above, Trail small, Trail big, boolean shapes,
    double dim, double lit, double white, double hues, double drift) {

  /**
   * The sparkles behind one allay.
   *
   * @param length how much of a whole loop they go back
   * @param sparkles how many there are on every block of it
   * @param sparkle how big one starts, in blocks
   * @param lingers how long they stay bright, where 1 is fading evenly
   */
  public record Trail(double length, double sparkles, double sparkle, double lingers) {
    /** How bright one still is, from 1 for a new one to 0. */
    public double left(double age) {
      return 1 - Math.pow(Math.clamp(age, 0, 1), lingers);
    }

    private Trail towards(Trail o, double by) {
      return new Trail(
          between(length, o.length, by), between(sparkles, o.sparkles, by),
          between(sparkle, o.sparkle, by), between(lingers, o.lingers, by));
    }
  }

  private static double between(double from, double to, double by) {
    return from + (to - from) * by;
  }

  /** @param share how many commits an author has, as a share of whoever has the most */
  public Trail trail(double share) {
    return small.towards(big, share);
  }

  /** How much bigger something thin is drawn this many blocks away. */
  public double grows(double away) {
    return Math.max(1, away / growsFrom);
  }

  /**
   * How much of the ones this many blocks away there is to see, from 0 to 1.
   *
   * @param over how many blocks someone is over the top of their tree, or less than 0
   */
  public double clear(double away, double over) {
    double most = seen + above * Math.max(0, over);
    return Math.clamp(2 * (1 - away / most), 0, 1);
  }

  /** @param share how many commits an author has, as a share of whoever has the most */
  public double size(double share) {
    return between(least, most, share);
  }

  /**
   * How much one on a path that leans this far speeds up and slows down. A level one has no way
   * down, so it does half as much as the steepest.
   */
  public Swoop swoop(double leans) {
    double share = tilt == 0 ? 0 : Math.abs(leans) / Math.toRadians(tilt);
    return new Swoop(dash * (1 + share) / 2);
  }

  /** @param looked from 0, not looked at, to 1 */
  public double trailLight(double looked) {
    return dim * (1 + (lit - 1) * looked);
  }

  /** @param phase where in their cycle one starts, so they don't all twinkle together */
  public double light(double now, double phase) {
    double pulsing = 1 + pulse * Math.sin(now * pulseSpeed + phase);
    // Two waves that never line up look like chance.
    double blink = (1 + Math.sin(now * 5.3 + phase * 7) * Math.sin(now * 3.1 + phase * 3)) / 2;
    return light * pulsing * (1 - flicker * blink);
  }

  /** How many places for sparkles a loop has, where from afar fewer but bigger ones do. */
  public int places(Trail trail, double loop, double away) {
    // By halves, so the ones that stay don't move when someone comes closer.
    double halves = Math.floor(log2(grows(away)));
    double close = Math.round(log2(Math.max(1, loop * trail.sparkles)));
    return 1 << (int) Math.max(2, close - halves);
  }

  private static double log2(double x) {
    return Math.log(x) / Math.log(2);
  }
}
