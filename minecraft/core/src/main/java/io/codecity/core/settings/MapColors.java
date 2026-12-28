package io.codecity.core.settings;

/**
 * What a city's map is painted with, each solid.
 *
 * @param earth under a house that hasn't risen yet
 * @param light in the windows
 */
public record MapColors(int paper, int ink, int grass, int earth, int light) {
  /** Every other square of grass. */
  public int mown() {
    return mix(grass, 0, 0.06);
  }

  /** What buildings cast on the grass. */
  public int shadow() {
    return mix(grass, 0, 0.25);
  }

  /** Lines around what nobody has been near. */
  public int sketch() {
    return mix(ink, paper, 0.55);
  }

  /** What nobody has been near. */
  public int faint() {
    return mix(ink, paper, 0.73);
  }

  public int door() {
    return mix(ink, paper, 0.07);
  }

  private static int mix(int from, int to, double much) {
    int out = 0xFF;
    for (int at = 16; at >= 0; at -= 8) {
      int a = from >> at & 0xFF;
      int b = to >> at & 0xFF;
      out = out << 8 | (int) Math.round(a + (b - a) * much);
    }
    return out;
  }
}
