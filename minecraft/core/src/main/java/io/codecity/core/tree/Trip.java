package io.codecity.core.tree;

import io.codecity.core.tree.Orbit.Place;

/**
 * The way from one tree to the next, which starts and ends as the loops there go on.
 *
 * @param out how it flies as it leaves, in blocks a second
 * @param in the same as it arrives
 * @param takes how many seconds it is on the way
 * @param arch how many blocks higher than straight there it gets
 * @param joins where on the next loop it arrives, as {@link Loop#at} counts it
 */
record Trip(Place from, Place out, Place to, Place in, double takes, double arch, double joins) {
  /** How many places on the next loop it tries. */
  private static final int TRIES = 32;
  private static final double LEAST = 0.1;

  /**
   * @param speed how fast loops go, in radians a second
   * @param fast how fast it flies there, in blocks a second
   * @param arch how high it goes, as a share of how far
   */
  static Trip between(Place from, Place out, Loop to, double speed, double fast, double arch) {
    double best = 0;
    double least = Double.MAX_VALUE;
    for (int i = 0; i < TRIES; i++) {
      double even = 2 * Math.PI * i / TRIES;
      Place way = to.at(even).minus(from);
      // Joining a loop the way it goes is worth a longer trip to its far side.
      double costs = way.length() - 2 * to.orbit().far() * way.along(to.speed(even));
      if (costs >= least) continue;
      least = costs;
      best = even;
    }
    Place end = to.at(best);
    double far = end.minus(from).length();
    return new Trip(
        from, out, end, to.speed(best).times(speed), Math.max(LEAST, far / fast), arch * far,
        best);
  }

  /** @param passed for how many seconds it has been on the way */
  Place at(double passed) {
    double t = Math.clamp(passed / takes, 0, 1);
    double left = 1 - t;
    Place at =
        from.times(left * left * (1 + 2 * t))
            .plus(out, takes * t * left * left)
            .plus(to, t * t * (3 - 2 * t))
            .plus(in, -takes * t * t * left);
    // Flat at both ends, so it doesn't bend where it leaves and arrives.
    double up = 16 * t * t * left * left * arch;
    return new Place(at.x(), at.y() + up, at.z());
  }
}
