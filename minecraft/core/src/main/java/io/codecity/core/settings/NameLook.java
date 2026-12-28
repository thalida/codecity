package io.codecity.core.settings;

/**
 * How the city's name over the gem looks. Sizes are in blocks.
 *
 * @param size how tall its letters are; 0 is none
 * @param up from the top of the main gate to its bottom, where it stays if it follows no look
 * @param widest how wide a long name may get, in letter heights, before it is made smaller
 * @param far from this many blocks away it stays as big to the eye
 * @param low how close over the gem it comes when it follows a look down
 * @param highest how far up the gem's beam it follows a look; 0 is not at all
 * @param follow how fast it does; higher is faster
 * @param deep how thick the letters are, in dots of the game's letters
 * @param tint how much of the gem's colors they take, from 0 to 1
 * @param gleam how bright the light passing over them is, from 0 to 1
 * @param speed how fast its colors and light move
 */
public record NameLook(
    double size, double up, double widest, double far, double low, double highest, double follow,
    double deep, int color, int edge, double tint, double gleam, double speed, double opacity) {
  /** Where its bottom goes for a look this far up the beam, with the gem's top at {@code gem}. */
  public double at(double looked, double gem) {
    if (highest == 0) return up;
    return Math.clamp(looked - size / 2, gem + low, Math.max(gem + low, highest));
  }
}
