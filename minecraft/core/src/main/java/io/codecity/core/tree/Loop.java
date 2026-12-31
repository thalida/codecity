package io.codecity.core.tree;

import io.codecity.core.tree.Orbit.Place;

/**
 * How something flies around one tree.
 *
 * @param swoop how it speeds up and slows down on the way
 * @param way 1 or -1, for either way around
 */
public record Loop(Orbit orbit, Swoop swoop, int way) {
  private static final double STEP = 1e-3;
  private static final int TRIES = 32;

  /** @param even how far along it would be at one speed, in radians from the lowest part */
  public Place at(double even) {
    return on(swoop.turn(even));
  }

  /** @param turn how far along its ring it is */
  public Place on(double turn) {
    return orbit.at(orbit.lowest() + way * turn);
  }

  /** Where on it is closest to a spot, as {@link #at} counts it. */
  public double closest(Place to) {
    double best = 0;
    for (int i = 1; i < TRIES; i++) {
      double even = 2 * Math.PI * i / TRIES;
      if (at(even).minus(to).length() < at(best).minus(to).length()) best = even;
    }
    return best;
  }

  /** Which way it flies there and how fast, in blocks for each radian at one speed. */
  Place speed(double even) {
    return at(even + STEP).minus(at(even)).times(1 / STEP);
  }
}
