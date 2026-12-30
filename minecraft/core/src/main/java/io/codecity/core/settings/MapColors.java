package io.codecity.core.settings;

/**
 * What a city's map is painted with, each solid.
 *
 * @param earth under a house that hasn't risen yet
 * @param light in the windows
 * @param grass the land. At night it is this on the whole, and differs from spot to spot
 * @param page about what lies under everything
 * @param night whether it's the land in the dark with streets that shine, or paper and ink
 * @param glow how much streets shine around them, from 0 to 1
 * @param clear how much of the land's own color shows in the dark, from 0 to 1
 * @param hills how much lighter and darker slopes are in the dark, 1 as on any Minecraft map
 * @param tint what the game's own map paper is colored with, white to leave it as it is
 */
public record MapColors(
    int paper, int ink, int grass, int earth, int light, int page, boolean night, double glow,
    double clear, double hills,
    int tint) {
  /** A street, brighter the wider it is next to the widest, from 0 to 1. By day all match. */
  public int road(double wide) {
    return !night ? paper : mix(paper, grass, 0.6 * (1 - wide));
  }

  /** Every other square of grass. */
  public int mown() {
    return mix(grass, 0, 0.06);
  }

  /** What buildings cast on the grass. */
  public int shadow() {
    return mix(grass, 0, 0.25);
  }

  /** Writing that matters less. */
  public int soft() {
    return mix(ink, page, 0.3);
  }

  /** Lines around what nobody has been near. */
  public int sketch() {
    return mix(ink, page, 0.55);
  }

  /** What nobody has been near. */
  public int faint() {
    return mix(ink, page, 0.73);
  }

  /** A building's own color with the ground showing through, from 0 to 1. */
  public int quiet(int color, double much) {
    return mix(color, grass, much);
  }

  /** What some color of the land looks like at night. */
  public int dark(int color) {
    return mix(page, color, clear);
  }

  static int mix(int from, int to, double much) {
    int out = 0xFF;
    for (int at = 16; at >= 0; at -= 8) {
      int a = from >> at & 0xFF;
      int b = to >> at & 0xFF;
      out = out << 8 | (int) Math.round(a + (b - a) * much);
    }
    return out;
  }
}
