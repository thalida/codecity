package io.codecity.mod;

import io.codecity.core.settings.AllayLook;
import io.codecity.core.tree.Loop;
import io.codecity.core.tree.Orbit;
import java.util.SplittableRandom;

/** Somewhere an allay flies to: one of its person's trees, or a spot everyone can come by. */
sealed interface Stop permits CityForest.Standing, Stop.Perch {
  /**
   * A spot of the whole city's, around its gem or over one of its streets.
   *
   * @param far how far from its middle allays circle it at least
   * @param isGem whether they stay for a while. Over streets they fly on along them
   */
  record Perch(Orbit.Place at, double far, boolean isGem) implements Stop {
    /** How much farther out than others someone can circle it, and how far that can lean. */
    private static final double WIDER = 1;
    private static final double TILT = 0.4;

    /** Everyone circles in their own way, so those who come at once don't fly as one. */
    Loop loop(String who, AllayLook look) {
      SplittableRandom own = new SplittableRandom(who.hashCode());
      double wide = isGem ? far * (1 + WIDER * own.nextDouble()) : far;
      double tilt = isGem ? TILT * (2 * own.nextDouble() - 1) : 0;
      Orbit orbit =
          new Orbit(at.x(), at.z(), wide, at.y(), tilt, own.nextDouble(2 * Math.PI), wide);
      return new Loop(orbit, look.swoop(tilt), own.nextBoolean() ? 1 : -1);
    }
  }
}
