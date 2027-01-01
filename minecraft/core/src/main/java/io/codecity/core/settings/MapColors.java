package io.codecity.core.settings;

/**
 * What a city's map is painted with, each solid.
 *
 * @param earth where a file is empty
 * @param page about what lies under everything
 * @param night whether it's the land in the dark with streets that shine, or paper and ink
 * @param glow how much streets shine around them, from 0 to 1
 * @param hills how much lighter high land and darker low land is in the dark, from 0 to 1
 * @param detail how many patches across the map the land has at most
 * @param eras how much of its era's color a street has, from 0 to 1
 * @param trees how much of their own color trees have, from 0, only the ground's, to 1
 * @param treesFar how much of that is gone on a map for finding your way, from 0 to 1
 * @param streetFade how much streets fade as they wear next to buildings, from 0 to 1
 * @param glowReach how far their light goes, as a share of how wide they are
 * @param patches how much of its hills' usual height land needs to look high or low
 * @param faint how much of something else is in what matters less
 * @param things what else there is in the world
 * @param tint what the game's own map paper is colored with, white to leave it as it is
 */
public record MapColors(
    int paper, int ink, int grass, int earth, int page, boolean night, double glow,
    double hills,
    int detail, double eras, double trees, double treesFar, double streetFade,
    double glowReach, double patches, Faint faint, Things things, int tint) {

  /**
   * @param mown how much darker every other square of grass is, each from 0 to 1
   * @param shadow how dark shadows are
   * @param soft how much of the page is in writing that matters less
   */
  public record Faint(double mown, double shadow, double soft) {}

  /**
   * @param falls water past the island's edge
   * @param gates how much a street's gate stands out from it, from 0 to 1
   * @param smallFrom how many blocks across a map is that begins to show benches
   */
  public record Things(
      int water, int falls, int portal, int bench, double gates, double smallFrom) {}

  /** The gate of a street that has this color itself. */
  public int gate(int street) {
    return mix(street, ink, things.gates);
  }

  /** How much there is to see of small things on a map this many blocks across, from 0 to 1. */
  public double small(double blocks) {
    return Math.clamp(2 * (things.smallFrom / blocks - 1), 0, 1);
  }

  /** A street in the color of its era, or like all the others by day. */
  public int road(int era) {
    return night ? mix(paper, era, eras) : paper;
  }

  /** Every other square of grass. */
  public int mown() {
    return mix(grass, 0, faint.mown);
  }

  /** What buildings cast on the grass. */
  public int shadow() {
    return mix(grass, 0, faint.shadow);
  }

  /** Writing that matters less. */
  public int soft() {
    return mix(ink, page, faint.soft);
  }

  /** A tree's leaves, fainter still the more the map is for finding your way. */
  public int leaves(int color, double far) {
    return quiet(color, 1 - trees * (1 - treesFar * far));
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
