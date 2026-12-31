package io.codecity.core.render;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;

/**
 * How high a square of land is, measured every few blocks, so a map can show its rises and dips.
 *
 * @param step how many blocks apart it is measured
 * @param across how many times along each side
 * @param heights next to the streets, row after row from north to south
 */
public record Relief(int west, int north, int step, int across, byte[] heights) {
  private static final int FINEST = 4;
  /** The most measures along a side, so a big city's land still fits in one message. */
  private static final int MOST = 256;
  /** In place of a height, where there is no land. */
  static final int NOTHING = Integer.MIN_VALUE;

  /** The top block of the ground at any spot of one chunk. */
  @FunctionalInterface
  interface Land {
    IntBinaryOperator in(int chunkX, int chunkZ);
  }

  static Relief of(BlockRect area, Land land) {
    int side = Math.max(area.maxX() - area.minX(), area.maxZ() - area.minZ());
    int step = FINEST;
    while (side / step + 2 > MOST) step *= 2;
    int west = Math.floorDiv(area.minX(), step) * step;
    int north = Math.floorDiv(area.minZ(), step) * step;
    int across = side / step + 2;
    byte[] heights = new byte[across * across];
    int apart = step;
    int together = Math.max(1, CityRenderer.CHUNK / step);
    IntStream.range(0, (across + together) / together + 1)
        .parallel()
        .forEach(
            part -> {
              // Whole chunks at a time, as each has to be worked out only once.
              int first = Math.floorDiv(north, together * apart) * together + part * together;
              int x = west;
              while (x < west + across * apart) {
                int chunk = x >> 4;
                IntBinaryOperator in = land.in(chunk, first * apart >> 4);
                for (; x < west + across * apart && x >> 4 == chunk; x += apart)
                  for (int row = first; row < first + together; row++) {
                    int at = row - north / apart;
                    if (at < 0 || at >= across) continue;
                    int high = in.applyAsInt(x, row * apart);
                    heights[at * across + (x - west) / apart] =
                        high == NOTHING
                            ? Byte.MIN_VALUE
                            : (byte) Math.clamp(high, Byte.MIN_VALUE + 1, Byte.MAX_VALUE);
                  }
              }
            });
    return new Relief(west, north, step, across, heights);
  }

  /** Whether there is any land here, and not only sky. */
  public boolean has(double x, double z) {
    long column = Math.round((x - west) / step);
    long row = Math.round((z - north) / step);
    return column >= 0 && row >= 0 && column < across && row < across
        && heights[(int) (row * across + column)] != Byte.MIN_VALUE;
  }

  /** How high the land is, evened out between the spots where it was measured. */
  public double at(double x, double z) {
    double column = Math.clamp((x - west) / step, 0, across - 1.001);
    double row = Math.clamp((z - north) / step, 0, across - 1.001);
    int c = (int) column;
    int r = (int) row;
    double right = column - c;
    double down = row - r;
    return (high(c, r) * (1 - right) + high(c + 1, r) * right) * (1 - down)
        + (high(c, r + 1) * (1 - right) + high(c + 1, r + 1) * right) * down;
  }

  /** How far hills and dips are from level with the streets on average, leaving out what is level. */
  public double usual() {
    return IntStream.range(0, heights.length)
        .map(i -> heights[i] == Byte.MIN_VALUE ? 0 : Math.abs(heights[i]))
        .filter(h -> h > 0)
        .average()
        .orElse(0);
  }

  // A record compares an array by which one it is, not by what is in it.
  @Override
  public boolean equals(Object o) {
    return this == o
        || o instanceof Relief r
            && west == r.west
            && north == r.north
            && step == r.step
            && Arrays.equals(heights, r.heights);
  }

  /** Leaves the heights out, as maps look this up in every frame. */
  @Override
  public int hashCode() {
    return Objects.hash(west, north, step, across);
  }

  private int high(int column, int row) {
    byte high = heights[row * across + column];
    return high == Byte.MIN_VALUE ? 0 : high;
  }
}
