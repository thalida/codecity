package io.codecity.core.settings;

/**
 * A city's day. What it looks like goes by how high the sun is, so a day can take any time.
 *
 * @param changes whether there is one, or it's always midnight
 * @param minutes how long it takes
 * @param dark how far under the horizon the sun is when it's all night, in degrees
 * @param near how far from the horizon it is at dawn, sunrise, sunset and dusk
 * @param high how far over it the sun is when it's all day
 * @param twilight while the sun is under the horizon
 */
public record SkyDay(boolean changes, double minutes, double dark, double near, double high,
    SkyLook twilight, SkyLook sunrise, SkyLook day, SkyLook sunset) {
  public static final double NOON = 0.25;
  public static final double MIDNIGHT = 0.75;

  private static final double WHOLE = 360;

  /** When in a day the sun comes up to a height, in degrees. */
  public static double rising(double height) {
    return height / WHOLE;
  }

  public static double setting(double height) {
    return 0.5 - height / WHOLE;
  }

  /** @param turn how much of the day is over, from 0 at sunrise to 1 */
  public SkyLook at(double turn) {
    double around = 2 * Math.PI * turn;
    double height = Math.toDegrees(Math.asin(Math.sin(around)));
    SkyLook low = Math.cos(around) > 0 ? sunrise : sunset;
    if (height < -near) return between(twilight.night(), -dark, twilight, -near, height);
    if (height < near) return between(twilight, -near, low, near, height);
    return between(low, near, day, high, height);
  }

  private static SkyLook between(SkyLook a, double from, SkyLook b, double to, double height) {
    double part = Math.clamp((height - from) / (to - from), 0, 1);
    return a.toward(b, part * part * (3 - 2 * part));
  }
}
