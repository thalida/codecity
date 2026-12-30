package io.codecity.core.render;

import java.util.OptionalDouble;

/** What someone would come to by going straight on the way they look, however long it takes. */
public final class Ahead {
  private Ahead() {}

  /** Whether someone is on some ground, at any height. */
  public static boolean isOn(BlockRect ground, double x, double z) {
    return x >= ground.minX() && x < ground.maxX() && z >= ground.minZ() && z < ground.maxZ();
  }

  /**
   * How many blocks it is to the first bit of some ground straight ahead, 0 for someone on it, or
   * nothing if they would walk past.
   *
   * @param yaw where they look, in the game's degrees: 0 is south and 90 is west
   */
  public static OptionalDouble to(BlockRect ground, double x, double z, double yaw) {
    double east = -Math.sin(Math.toRadians(yaw));
    double south = Math.cos(Math.toRadians(yaw));
    double[] over = within(ground.minX() - x, ground.maxX() - x, east);
    double[] down = within(ground.minZ() - z, ground.maxZ() - z, south);
    double from = Math.max(0, Math.max(over[0], down[0]));
    double until = Math.min(over[1], down[1]);
    return from < until ? OptionalDouble.of(from) : OptionalDouble.empty();
  }

  /** Between which two distances a way that gains this much per block is between two sides. */
  private static double[] within(double low, double high, double gains) {
    if (Math.abs(gains) < 1e-9) {
      boolean always = low <= 0 && high > 0;
      return always
          ? new double[] {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}
          : new double[] {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
    }
    double one = low / gains;
    double other = high / gains;
    return new double[] {Math.min(one, other), Math.max(one, other)};
  }
}
