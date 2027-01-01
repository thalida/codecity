package io.codecity.core.settings;

/**
 * What the sun's light does to the sky and the city. It lies over the night's sky, which never goes away.
 *
 * @param top the sky's color right above, RGB
 * @param low the same at the horizon
 * @param sun the color of the glow around the sun
 * @param glow how strong that is
 * @param river how much is left of the night's river of stars
 * @param clouds how much that river shows as pale clouds, from 0 to 1
 * @param stars how bright stars are next to at night, as a light sky hides some
 * @param light the color of the light on the city
 * @param lit how much of the night's own color that replaces, from 0 to 1
 * @param bright how much there is of it, from 0 at night to 1
 */
public record SkyLook(int top, int low, int sun, double glow, double river, double clouds,
    double stars, int light, double lit, double bright) {
  private static final int RED = 16;
  private static final int GREEN = 8;

  /** What is left of it in the dark. */
  SkyLook night() {
    return new SkyLook(0, 0, sun, 0, 1, 0, 1, light, 0, 0);
  }

  SkyLook toward(SkyLook o, double part) {
    return new SkyLook(
        mix(top, o.top, part), mix(low, o.low, part), mix(sun, o.sun, part),
        mix(glow, o.glow, part), mix(river, o.river, part), mix(clouds, o.clouds, part),
        mix(stars, o.stars, part), mix(light, o.light, part), mix(lit, o.lit, part),
        mix(bright, o.bright, part));
  }

  private static double mix(double a, double b, double part) {
    return a + (b - a) * part;
  }

  static int mix(int a, int b, double part) {
    int all = 0;
    for (int at : new int[] {RED, GREEN, 0})
      all |= (int) Math.round(mix((double) (a >> at & 0xFF), b >> at & 0xFF, part)) << at;
    return all;
  }
}
