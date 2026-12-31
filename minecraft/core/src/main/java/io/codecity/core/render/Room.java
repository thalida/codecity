package io.codecity.core.render;

import java.util.Arrays;
import java.util.List;

/** The ground around a city in small squares, with how far each is from anything built. */
public final class Room {
  private static final float FAR = 1e12f;

  public final int step;
  public final int wide;
  public final int deep;
  private final int minX;
  private final int minZ;
  /** In blocks, and 0 where something stands. */
  public final float[] free;

  public Room(BlockRect area, List<BlockRect> built, int step) {
    this.step = step;
    minX = area.minX();
    minZ = area.minZ();
    wide = Math.max(1, (area.maxX() - minX) / step);
    deep = Math.max(1, (area.maxZ() - minZ) / step);
    free = new float[wide * deep];
    Arrays.fill(free, FAR);
    for (BlockRect r : built)
      for (int i = Math.max(0, column(r.minX())); i <= Math.min(wide - 1, column(r.maxX() - 1)); i++)
        for (int j = Math.max(0, row(r.minZ())); j <= Math.min(deep - 1, row(r.maxZ() - 1)); j++)
          free[j * wide + i] = 0;
    spread();
  }

  /** The same squares, with how far each is from any that is farther than this from what's built. */
  private Room(Room of, double away) {
    step = of.step;
    minX = of.minX;
    minZ = of.minZ;
    wide = of.wide;
    deep = of.deep;
    free = new float[wide * deep];
    for (int n = 0; n < free.length; n++) free[n] = of.free[n] > away ? 0 : FAR;
    spread();
  }

  Room within(double away) {
    return new Room(this, away);
  }

  /** Whether a spot is in here, and not right at the end of it. */
  boolean has(int x, int z) {
    double column = (x - minX + 0.5) / step - 0.5;
    double row = (z - minZ + 0.5) / step - 0.5;
    return column >= 0 && row >= 0 && column < wide - 1 && row < deep - 1;
  }

  /** How far a spot is, evened out between the squares around it, or 0 past all of them. */
  double at(int x, int z) {
    if (!has(x, z)) return 0;
    double column = (x - minX + 0.5) / step - 0.5;
    double row = (z - minZ + 0.5) / step - 0.5;
    int c = (int) column;
    int r = (int) row;
    double right = column - c;
    double down = row - r;
    int n = r * wide + c;
    return (free[n] * (1 - right) + free[n + 1] * right) * (1 - down)
        + (free[n + wide] * (1 - right) + free[n + wide + 1] * right) * down;
  }

  private void spread() {
    float[] line = new float[Math.max(wide, deep)];
    for (int j = 0; j < deep; j++) spread(line, j * wide, 1, wide);
    for (int i = 0; i < wide; i++) spread(line, i, wide, deep);
    for (int n = 0; n < free.length; n++) free[n] = (float) Math.sqrt(free[n]) * step;
  }

  public int column(double x) {
    return (int) Math.floor((x - minX) / step);
  }

  public int row(double z) {
    return (int) Math.floor((z - minZ) / step);
  }

  public int x(int n) {
    return minX + n % wide * step + step / 2;
  }

  public int z(int n) {
    return minZ + n / wide * step + step / 2;
  }

  /**
   * One pass of the exact distance transform by Felzenszwalb and Huttenlocher: the lowest of a
   * parabola on every square of the line. Rows first and then columns give squared distances.
   */
  private void spread(float[] line, int from, int next, int many) {
    for (int q = 0; q < many; q++) line[q] = free[from + q * next];
    int[] at = new int[many];
    double[] edge = new double[many + 1];
    int k = 0;
    edge[0] = Double.NEGATIVE_INFINITY;
    edge[1] = Double.POSITIVE_INFINITY;
    for (int q = 1; q < many; q++) {
      double s = meet(line, at[k], q);
      while (s <= edge[k]) s = meet(line, at[--k], q);
      at[++k] = q;
      edge[k] = s;
      edge[k + 1] = Double.POSITIVE_INFINITY;
    }
    k = 0;
    for (int q = 0; q < many; q++) {
      while (edge[k + 1] < q) k++;
      double away = q - at[k];
      free[from + q * next] = (float) (away * away + line[at[k]]);
    }
  }

  private static double meet(float[] line, int a, int b) {
    return ((line[b] + (double) b * b) - (line[a] + (double) a * a)) / (2.0 * b - 2.0 * a);
  }
}
