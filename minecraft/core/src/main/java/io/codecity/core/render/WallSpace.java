package io.codecity.core.render;

import java.util.Optional;

/** Finds room for a picture on one side of a building, however uneven that side is. */
public final class WallSpace {
  private static final double SMALLER = 0.9;
  private static final double SMALLEST = 3;
  /** How much a place counts against for each block it's off the middle, up high or set back. */
  private static final double OFF_MIDDLE = 0.02;

  private static final double UP_HIGH = 0.01;
  private static final double SET_BACK = 0.05;

  /**
   * Where a picture goes, in blocks.
   *
   * @param left from the left end of the side
   * @param depth how far in from the side it is; nothing in front of it is in its way
   */
  public record Place(double left, double bottom, double wide, double high, double depth) {}

  private WallSpace() {}

  /**
   * As large as asked, or smaller until it fits.
   *
   * @param depths how far in the first block is, for each block along the side and then upwards
   * @param open what it says where there is no block at all
   * @param high how tall the picture is, for each block it's wide
   * @param uneven how far the wall may be behind the picture, on average
   */
  public static Optional<Place> find(
      int[][] depths, int open, double wide, double high, int bottom, double uneven) {
    double w = wide;
    double least = Math.min(wide, SMALLEST);
    for (; w >= least && w > 0; w *= SMALLER) {
      Optional<Place> found = at(depths, open, w, w * high, bottom, uneven);
      if (found.isPresent()) return found;
    }
    return Optional.empty();
  }

  private static Optional<Place> at(
      int[][] depths, int open, double wide, double high, int bottom, double uneven) {
    int along = depths.length;
    int up = along == 0 ? 0 : depths[0].length;
    int w = (int) Math.ceil(wide);
    int h = (int) Math.ceil(high);
    if (w > along || bottom + h > up) return Optional.empty();
    long[][] sums = sums(depths);
    int[][] low = lowest(depths, h);
    double best = Double.MAX_VALUE;
    Place place = null;
    for (int y = bottom; y + h <= up; y++) {
      for (int x = 0; x + w <= along; x++) {
        int front = Integer.MAX_VALUE;
        for (int i = x; i < x + w; i++) front = Math.min(front, low[i][y]);
        if (front >= open) continue;
        long all = sums[x + w][y + h] - sums[x][y + h] - sums[x + w][y] + sums[x][y];
        double behind = (double) all / (w * h) - front;
        if (behind > uneven) continue;
        double cost =
            behind
                + OFF_MIDDLE * Math.abs(x + w / 2.0 - along / 2.0)
                + UP_HIGH * (y - bottom)
                + SET_BACK * front;
        if (cost >= best) continue;
        best = cost;
        place = new Place(x + (w - wide) / 2, y + (h - high) / 2, wide, high, front);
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
