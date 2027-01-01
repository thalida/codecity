package io.codecity.core.settings;

import io.codecity.core.city.Picture;

/**
 * How the pictures on buildings look.
 *
 * @param images whether picture files show themselves
 * @param bytes whether fonts show a letter, and other binary files the pattern of their bytes
 * @param margin the share of a wall left free on each side
 * @param bottom how many floors up they start
 * @param board the color behind a picture, seen until it has loaded
 * @param pattern the color of a byte pattern
 * @param imageLight from 0, black, to 1, as bright as the file
 * @param most how many buildings show theirs at once, the nearest first
 * @param pixels how many each block of a picture has along a side
 * @param dims how fast they go dark as their building wears, from 0, never
 * @param least how much of its light one keeps on the most worn building, from 0 to 1
 * @param uneven how many blocks the wall may be behind one, on average
 */
public record PictureSettings(
    boolean images,
    boolean bytes,
    double margin,
    double bottom,
    int board,
    int pattern,
    double imageLight,
    double patternLight,
    int most,
    int pixels,
    double dims,
    double least,
    double uneven) {
  /**
   * How much of its light one keeps.
   *
   * @param age how worn its building is, from 0 to 100
   */
  public double lit(double age) {
    double fresh = Math.pow(1 - Math.clamp(age / 100, 0, 1), dims);
    return dims == 0 ? 1 : least + (1 - least) * fresh;
  }

  public boolean shows(Picture kind) {
    return switch (kind) {
      case NONE -> false;
      case IMAGE -> images;
      case LETTER, BYTES -> bytes;
    };
  }
}
