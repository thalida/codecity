package io.codecity.core.settings;

import io.codecity.core.tree.Flight;
import io.codecity.core.tree.Swoop;

/**
 * The allays, one for every author, and the sparkles behind them and on the trees they worked on.
 *
 * @param least how tall the one of someone with hardly any commits is, in blocks
 * @param most the same for whoever has the most
 * @param flies how they get around
 * @param comes whether they are at once where someone looks at a tree of theirs
 * @param moves whether one too far away to see is at once at one of their trees near someone
 * @param among between how many of their trees one flies, always the closest to someone
 * @param behind how many times farther away trees behind someone count as
 * @param burst how many sparkles show where one comes or goes at once
 * @param burstLasts how many seconds those stay
 * @param left how many sparkles are around a tree for each that circles it
 * @param away the same for each of its authors whose own is somewhere else
 * @param leftSize how big one of those starts, in blocks
 * @param stay how many seconds one of those takes to come and go
 * @param bob how far they drift up and down, in blocks
 * @param light how bright their sparkles are, where 1 is their own color
 * @param pulse how much of that comes and goes, from 0 to 1
 * @param flicker how much they twinkle on top of it, from 0 to 1
 * @param low how high the lowest ones fly, as a share of their tree's height
 * @param near how close the closest ones circle, where 1 just clears the leaves they pass
 * @param tilt how far their paths can lean, in degrees
 * @param narrow how wide a path is at least, as a share of its tree at its widest
 * @param rise how far a leaning one goes up and down, as a share of its tree's height
 * @param trees how many trees have their sparkles and allays at once
 * @param dash how much faster they fly down than up, from 0 to 1
 * @param growsFrom from this many blocks away sparkles stay as big to the eye
 * @param seen from how many blocks away they begin to show
 * @param above how many blocks farther for each that someone is over the top of their tree
 * @param small the trail of the smallest one
 * @param big the trail of the biggest. The others are in between, by their size
 * @param shapes whether each author's sparkles have their own shape
 * @param dim how bright sparkles are around the other trees, from 0 to 1
 * @param lit how many times brighter they are around a tree someone looks at
 * @param white how white it is then, from 0 to 1, before it turns into its own color
 * @param hues how far its color can be from its author's, in degrees
 * @param drift how far one floats off before it goes out, in blocks
 */
public record AllayLook(
    boolean shown, double least, double most, Flight.Rules flies, boolean comes, boolean moves,
    int among, double behind,
    int burst,
    double burstLasts, int left, int away, double leftSize, double stay, double bob, double bobSpeed,
    double light, double pulse, double pulseSpeed, double flicker, double low, double high,
    double near, double far, double tilt, double narrow, double rise,
    int trees, double dash,
    double growsFrom, double seen, double above, Trail small, Trail big, boolean shapes,
    double dim, double lit, double white, double hues, double drift) {

  /**
   * The sparkles behind one allay.
   *
   * @param lasts how many seconds each stays
   * @param sparkles how many it leaves on every block it flies
   * @param sparkle how big one starts, in blocks
   * @param lingers how long they stay bright, where 1 is fading evenly
   */
  public record Trail(double lasts, double sparkles, double sparkle, double lingers) {
    /** How bright one still is, from 1 for a new one to 0. */
    public double left(double age) {
      return 1 - Math.pow(Math.clamp(age, 0, 1), lingers);
    }

    private Trail towards(Trail o, double by) {
      return new Trail(
          between(lasts, o.lasts, by), between(sparkles, o.sparkles, by),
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
   * How far away a tree counts as when it is about which ones are closest to someone.
   *
   * @param ahead how straight ahead it is, from -1 to 1
   */
  public double counts(double away, double ahead) {
    return away * between(behind, 1, (ahead + 1) / 2);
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

  /** Whether this one of the sparkles on a tree is there without an allay. They are spread out. */
  public boolean stays(int which) {
    return which * away % left < away;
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

  /** Only one of this many sparkles shows from there, where fewer but bigger ones do. */
  public int skips(double away) {
    // By halves, so the ones that stay are the same when someone comes closer.
    return 1 << (int) (Math.log(grows(away)) / Math.log(2));
  }
}
