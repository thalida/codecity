package io.codecity.core.settings;

/**
 * How the city's name over the gem looks. Sizes are in blocks.
 *
 * @param size how tall its letters are; 0 is none
 * @param up from the top of the main gate to its bottom, where it stays if it follows no look
 * @param widest how wide a long name may get, in letter heights, before it is made smaller
 * @param far from this many blocks away it stays as big to the eye
 * @param low how close over the gem it comes when it follows a look down
 * @param screen how much of the screen it may fill, from 0 to 1, before it is made smaller
 * @param highest how far up the gem's beam it follows a look; 0 is not at all
 * @param follow how fast it does; higher is faster
 * @param deep how thick the letters are, in dots of the game's letters
 * @param tint how much of the gem's colors they take, from 0 to 1
 * @param gleam how bright the light passing over them is, from 0 to 1
 * @param speed how fast its colors and light move
 * @param shaded how bright it is under a shader pack, from 0 to 1
 */
public record NameLook(
    double size, double up, double widest, double far, double low, double screen, double highest,
    double follow, double deep, int color, int edge, double tint, double gleam, double speed, double opacity,
    double shaded) {
  /**
   * How tall its letters are for someone this far away.
   *
   * @param wide how wide the name is, in letter heights
   * @param seesWide how many blocks fit across the screen, for each block they are away
   * @param seesHigh and from its bottom to its top
   */
  public double tall(double wide, double away, double seesWide, double seesHigh) {
    double tall = size * Math.min(1, widest / wide) * Math.max(1, away / far);
    return Math.min(tall, screen * away * Math.min(seesWide / wide, seesHigh));
  }

  /**
   * Where its bottom goes for a look this far up the beam.
   *
   * @param gem where the gem's top is
   * @param tall how tall its letters are now
   */
  public double at(double looked, double gem, double tall) {
    if (highest == 0) return up;
    return Math.clamp(looked - tall / 2, gem + low, Math.max(gem + low, highest));
  }
}
