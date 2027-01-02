package io.codecity.core.settings;

import io.codecity.core.facts.Kind;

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
 * @param pixels how many each block of a picture has along a side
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
    int pixels,
    double uneven) {
  public boolean shows(Kind kind) {
    return switch (kind) {
      case TEXT, EMPTY, DRAWING -> false;
      case IMAGE -> images;
      case FONT, VIDEO, DATA -> bytes;
    };
  }
}
