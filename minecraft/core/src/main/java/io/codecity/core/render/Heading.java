package io.codecity.core.render;

/** Which way to turn to face something. */
public final class Heading {
  private Heading() {}

  /**
   * How far to turn to look at any part of some ground, 0 while you do. On it that's down its
   * longer way, whichever end is closer to where you look.
   */
  public static double turn(BlockRect to, double x, double z, double yaw) {
    double west = to.minX() - x;
    double east = to.maxX() - x;
    double north = to.minZ() - z;
    double south = to.maxZ() - z;
    if (west > 0 || east < 0 || north > 0 || south < 0) {
      return nearest(
          new double[][] {{west, north}, {east, north}, {west, south}, {east, south}},
          turn(Math.clamp(0, west, east), Math.clamp(0, north, south), yaw), yaw);
    }
    boolean along = to.maxX() - to.minX() > to.maxZ() - to.minZ();
    double one =
        along
            ? nearest(new double[][] {{west, north}, {west, south}}, turn(west, 0, yaw), yaw)
            : nearest(new double[][] {{west, north}, {east, north}}, turn(0, north, yaw), yaw);
    double other =
        along
            ? nearest(new double[][] {{east, north}, {east, south}}, turn(east, 0, yaw), yaw)
            : nearest(new double[][] {{west, south}, {east, south}}, turn(0, south, yaw), yaw);
    return Math.abs(one) < Math.abs(other) ? one : other;
  }

  /** @param some the turn to some spot between the corners */
  private static double nearest(double[][] corners, double some, double yaw) {
    double left = 0;
    double right = 0;
    for (double[] c : corners) {
      double aside = around(turn(c[0], c[1], yaw) - some);
      left = Math.min(left, aside);
      right = Math.max(right, aside);
    }
    double ahead = around(-some);
    if (ahead >= left && ahead <= right) return 0;
    double one = around(some + left);
    double other = around(some + right);
    return Math.abs(one) < Math.abs(other) ? one : other;
  }

  /** The same turn, the short way. */
  private static double around(double turn) {
    return turn - 360 * Math.rint(turn / 360);
  }

  /**
   * How far to turn clockwise, in degrees from -180 to 180, where 0 is straight ahead.
   *
   * @param east how far east of you it is
   * @param south how far south of you it is
   * @param yaw where you look, in the game's degrees: 0 is south and 90 is west
   */
  public static double turn(double east, double south, double yaw) {
    double look = Math.toRadians(yaw);
    double ahead = -Math.sin(look) * east + Math.cos(look) * south;
    double right = -Math.cos(look) * east - Math.sin(look) * south;
    return Math.toDegrees(Math.atan2(right, ahead));
  }
}
