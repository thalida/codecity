package io.codecity.core.render;

import java.util.Optional;
import java.util.function.IntUnaryOperator;

/** Finds room for a framed picture on one side of a building, however uneven that side is. */
public final class WallSpace {
  /** How much a place counts against for each block it's off the middle, up high or set back. */
  private static final double OFF_MIDDLE = 0.02;

  private static final double UP_HIGH = 0.01;
  private static final double SET_BACK = 0.05;

  /**
   * Where a picture goes, in whole blocks.
   *
   * @param left from the left end of the side
   * @param depth how far in from the side it is; nothing in front of it is in its way
   */
  public record Place(int left, int bottom, int wide, int high, int depth) {}

  private WallSpace() {}

  /**
   * As large as asked, or smaller until it fits.
   *
   * @param depths how far in the first block is, for each block along the side and then upwards
   * @param open what it says where there is no block at all
   * @param high how tall it is at each width, or 0 if it can't be that wide
   * @param uneven how far the wall may be behind it, on average
   */
  public static Optional<Place> find(
      int[][] depths, int open, int widest, IntUnaryOperator high, int bottom, double uneven) {
    if (depths.length == 0) return Optional.empty();
    long[][] sums = sums(depths);
    for (int w = Math.min(widest, depths.length); w > 0; w--) {
      int h = high.applyAsInt(w);
      if (h == 0 || bottom + h > depths[0].length) continue;
      Optional<Place> found = at(depths, sums, open, w, h, bottom, uneven);
      if (found.isPresent()) return found;
    }
    return Optional.empty();
  }

  private static double mean(long[][] sums, int x, int y, int w, int h) {
    long all = sums[x + w][y + h] - sums[x][y + h] - sums[x + w][y] + sums[x][y];
    return (double) all / Math.max(1, w * h);
  }

  private static Optional<Place> at(
      int[][] depths, long[][] sums, int open, int w, int h, int bottom, double uneven) {
    int along = depths.length;
    int up = depths[0].length;
    int[][] low = lowest(depths, h);
    double best = Double.MAX_VALUE;
    Place place = null;
    for (int y = bottom; y + h <= up; y++) {
      for (int x = 0; x + w <= along; x++) {
        int front = Integer.MAX_VALUE;
        for (int i = x; i < x + w; i++) front = Math.min(front, low[i][y]);
        if (front >= open) continue;
        double behind = mean(sums, x, y, w, h) - front;
        if (behind > uneven) continue;
        // A roof is no wall: it leans back, so its upper half is farther in than its lower half.
        int half = h / 2;
        double lean = mean(sums, x, y + h - half, w, half) - mean(sums, x, y, w, half);
        if (lean > uneven / 2) continue;
        double cost =
            behind
                + OFF_MIDDLE * Math.abs(x + w / 2.0 - along / 2.0)
                + UP_HIGH * (y - bottom)
                + SET_BACK * front;
        if (cost >= best) continue;
        best = cost;
        place = new Place(x, y, w, h, front);
      }
    }
    return Optional.ofNullable(place);
  }

  /** What everything left of and under each corner adds up to. */
  private static long[][] sums(int[][] of) {
    long[][] out = new long[of.length + 1][of[0].length + 1];
    for (int x = 0; x < of.length; x++)
      for (int y = 0; y < of[0].length; y++)
        out[x + 1][y + 1] = of[x][y] + out[x][y + 1] + out[x + 1][y] - out[x][y];
    return out;
  }

  /** The nearest of the next few blocks upwards, from each one. */
  private static int[][] lowest(int[][] of, int high) {
    int[][] out = new int[of.length][of[0].length];
    for (int x = 0; x < of.length; x++)
      for (int y = 0; y + high <= of[0].length; y++) {
        int least = Integer.MAX_VALUE;
        for (int i = y; i < y + high; i++) least = Math.min(least, of[x][i]);
        out[x][y] = least;
      }
    return out;
  }
}
