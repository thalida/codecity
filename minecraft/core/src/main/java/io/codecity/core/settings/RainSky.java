package io.codecity.core.settings;

/**
 * What rain does to a city's sky, besides what the game itself does.
 *
 * @param often how many times as often as in Minecraft it rains, or 0 for never
 * @param storms the same for thunder
 * @param gray how much color the sky loses, from 0 to 1
 * @param dark how much light it takes away
 * @param hides how much it hides of the sun, the moon and the stars
 */
public record RainSky(double often, double storms, double gray, double dark, double hides) {
  /** How much more a storm takes away, next to rain. */
  private static final double STORM = 0.7;

  /** Clouds at night are this much lighter than the sky behind them, above and at the horizon. */
  private static final int NIGHT_TOP = 0x0E0E15;

  private static final int NIGHT_LOW = 0x181825;

  private static final int BLUE = 0xE6EBFF;

  /** @param rain how much of it there is, from 0 to 1, as it starts and stops slowly */
  public SkyLook over(SkyLook clear, double rain, double thunder) {
    if (rain <= 0) return clear;
    double left = 1 - hides * rain;
    double light = Math.max(0, 1 - dark * rain - dark * STORM * thunder);
    double night = rain * (1 - clear.lit());
    return new SkyLook(
        cloud(clear.top(), rain, light, NIGHT_TOP, night),
        cloud(clear.low(), rain, light, NIGHT_LOW, night),
        clear.sun(), clear.glow() * left, clear.river() * left, clear.clouds() * left,
        clear.stars() * left, clear.light(), clear.lit(), clear.bright() * light);
  }

  /** How long until the next one, when the game would wait this long. Never is up to the caller. */
  public static int until(int ticks, double often) {
    return often <= 0 ? ticks : Math.max(1, (int) (ticks / often));
  }

  private int cloud(int color, double rain, double light, int atNight, double night) {
    double even = ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3.0 / 0xFF;
    int grayed = SkyLook.mix(color, SkyLook.mix(0, BLUE, even), gray * rain);
    return SkyLook.mix(0, grayed, light) + SkyLook.mix(0, atNight, night);
  }
}
