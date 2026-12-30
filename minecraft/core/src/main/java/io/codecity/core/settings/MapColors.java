package io.codecity.core.settings;

/**
 * What a city's map is painted with, each solid.
 *
 * @param earth under a house that hasn't risen yet
 * @param page about what lies under everything
 * @param night whether it's the land in the dark with streets that shine, or paper and ink
 * @param glow how much streets shine around them, from 0 to 1
 * @param hills how much lighter high land and darker low land is in the dark, from 0 to 1
 * @param detail how many patches across the map the land has at most
 * @param eras how much of its era's color a street has, from 0 to 1
 * @param trees how much of their own color trees have, from 0, only the ground's, to 1
 * @param tint what the game's own map paper is colored with, white to leave it as it is
 */
public record MapColors(
    int paper, int ink, int grass, int earth, int page, boolean night, double glow,
    double hills,
    int detail, double eras, double trees, int tint) {
  /** A street in the color of its era, or like all the others by day. */
  public int road(int era) {
    return night ? mix(paper, era, eras) : paper;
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

  /** A tree's leaves, fainter still the more the map is for finding your way. */
  public int leaves(int color, double far) {
    return quiet(color, 1 - trees * (1 - 0.7 * far));
  }

  /** A building's own color with the ground showing through, from 0 to 1. */
  public int quiet(int color, double much) {
    return mix(color, grass, much);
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
