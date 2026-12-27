package io.codecity.core.render;

/** Which way to turn to face something. */
public final class Heading {
  private Heading() {}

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
