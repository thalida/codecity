package io.codecity.core.settings;

import java.util.List;

/**
 * How the gem at the start of a city looks and moves. Sizes are in blocks, times in seconds.
 *
 * @param radius as a share of the main street's width, and never under {@code least}
 * @param lift from the ground to its lowest corner, as a share of the main street's width
 * @param faces the colors its sides take in turn
 * @param opacity from 0, clear, to 1, solid
 * @param spin in radians a second
 * @param bobs how fast it goes up and down, in radians a second
 * @param bob how far it does, as a share of its radius
 * @param beam how wide the light going up from it is; 0 is none
 */
public record GemLook(
    int sides, double radius, double least, double lift, List<Integer> faces, int edges,
    double opacity,
    double spin, double bobs, double bob, Halo inner, Halo outer, double cycle, double beam) {
  /** A clear shell of light around it, as wide as this many of its radiuses. 0 strength is none. */
  public record Halo(double width, double strength) {}

  /** For a main street this wide. */
  public double radius(double street) {
    return Math.max(least, street * radius);
  }

  /** The color of its light at a moment, going through its sides' colors or that of its edges. */
  public int light(double seconds, double ahead) {
    if (cycle == 0) return edges;
    double at = seconds / cycle + ahead;
    double step = (at - Math.floor(at)) * faces.size();
    int from = faces.get((int) step % faces.size());
    int to = faces.get(((int) step + 1) % faces.size());
    return blend(from, to, step - Math.floor(step));
  }

  private static int blend(int from, int to, double by) {
    int out = 0;
    for (int bit = 16; bit >= 0; bit -= 8) {
      int a = from >> bit & 255;
      int b = to >> bit & 255;
      out |= (int) Math.round(a + (b - a) * by) << bit;
    }
    return out;
  }
}
