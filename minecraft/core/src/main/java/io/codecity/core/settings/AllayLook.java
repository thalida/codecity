package io.codecity.core.settings;

import io.codecity.core.amount.Amount;
import io.codecity.core.amount.Fade;
import io.codecity.core.tree.Flight;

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
 * @param left how many sparkles are around a tree for the smallest one that circles it
 * @param leftMost the same for the biggest
 * @param away the same as left for each of its authors whose own is somewhere else
 * @param leftSize how big one of those starts, in blocks
 * @param stay how many seconds one of those takes to come and go
 * @param bob how far they drift up and down, in blocks
 * @param light how bright their sparkles are, where 1 is their own color
 * @param pulse how much of that comes and goes, from 0 to 1
 * @param flicker how much they twinkle on top of it, from 0 to 1
 * @param turns how often they go around a tree before they fly on
 * @param low how high they start around a tree, as a share of its height
 * @param high the same for where they leave it
 * @param near how close the closest ones circle, where 1 just clears the leaves they pass
 * @param narrow how wide a path is at least, as a share of its tree at its widest
 * @param growsFrom from this many blocks away sparkles stay as big to the eye
 * @param clear up to how many blocks away they show all the way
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
    double burstLasts, int left, int leftMost, int away, double leftSize, double stay,
    double bob, double bobSpeed,
    double light, double pulse, double pulseSpeed, double flicker, double turns,
    double low, double high, double near, double far, double narrow,
    double growsFrom, double clear, double seen, double above, Trail small, Trail big, boolean shapes,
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

    private Trail towards(Trail o, Amount by) {
      return new Trail(
          by.between(lasts, o.lasts), by.between(sparkles, o.sparkles),
          by.between(sparkle, o.sparkle), by.between(lingers, o.lingers));
    }
  }

  /** @param person how much an author made of it */
  public Trail trail(Amount person) {
    return small.towards(big, person);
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
    return away * new Amount((ahead + 1) / 2).between(behind, 1);
  }

  /**
   * How much of the ones this many blocks away there is to see, from 0 to 1.
   *
   * @param over how many blocks someone is over the top of their tree, or less than 0
   */
  public double clear(double away, double over) {
    double most = seen + above * Math.max(0, over);
    return Fade.far(away, most * clear / seen, most);
  }

  /** @param person how much an author made of it */
  public double size(Amount person) {
    return person.between(least, most);
  }

  /** How many sparkles someone has around a tree while theirs circles it. */
  public int around(Amount person) {
    return (int) Math.round(person.between(left, leftMost));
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
