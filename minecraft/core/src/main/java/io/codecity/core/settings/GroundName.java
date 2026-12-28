package io.codecity.core.settings;

/**
 * The name of the street someone is on, lying on its road.
 *
 * @param size how tall it is at most for someone on the ground, in blocks; 0 is none
 * @param room how much of the street's width it takes at most, from 0 to 1
 * @param ahead how many blocks in front of them it lies
 * @param off how many blocks from a street they can be
 * @param opacity from 0 to 1
 */
public record GroundName(double size, double room, double ahead, double off, double opacity) {
  /** From this many blocks up it grows, so it stays as big to the eye. */
  private static final double GROWS_FROM = 5;

  /** How tall it is at most for someone this far above the road. */
  public double seenFrom(double up) {
    return size * Math.max(1, up / GROWS_FROM);
  }
}
