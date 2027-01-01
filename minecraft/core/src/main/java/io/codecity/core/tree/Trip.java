package io.codecity.core.tree;

/**
 * The way from one tree to the start of the spiral around the next, which bends neither where it
 * leaves nor where it arrives.
 *
 * @param out how it flies as it leaves, in blocks a second
 * @param in the same as it arrives
 * @param takes how many seconds it is on the way
 * @param arch how many blocks higher than straight there it gets
 * @param joins the spiral there, which starts where this ends
 */
record Trip(Place from, Place out, Place to, Place in, double takes, double arch, Spiral joins) {
  /** From how many sides it tries the next tree. */
  private static final int TRIES = 32;
  private static final double LEAST = 0.1;

  /**
   * @param speed how fast spirals go, in radians a second
   * @param fast how fast it flies there, in blocks a second
   * @param arch how high it goes, as a share of how far
   */
  static Trip between(Place from, Place out, Spiral to, double speed, double fast, double arch) {
    Spiral best = to;
    double least = Double.MAX_VALUE;
    double wide = 2 * to.rings().getFirst().far();
    for (int i = 0; i < TRIES; i++) {
      Spiral next = to.starting(2 * Math.PI * i / TRIES);
      Place way = next.at(0).minus(from);
      // Joining a spiral the way it goes is worth a longer trip to its far side.
      double costs = way.length() - wide * way.along(next.speed(0));
      if (costs >= least) continue;
      least = costs;
      best = next;
    }
    Place end = best.at(0);
    double far = end.minus(from).length();
    return new Trip(
        from, out, end, best.speed(0).times(speed), Math.max(LEAST, far / fast), arch * far, best);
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
