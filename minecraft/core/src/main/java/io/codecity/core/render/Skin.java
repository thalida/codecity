package io.codecity.core.render;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** The outside of some blocks, which is all it takes to draw a line around them. */
public final class Skin {
  /** Numbers for each side: four corners of three. */
  public static final int SIDE = 12;

  private final int wide;
  private final int high;
  private final int deep;
  private final BitSet full;
  private final List<float[]> boxes = new ArrayList<>();

  /** Room for blocks, counted from its lowest corner. */
  public Skin(int wide, int high, int deep) {
    this.wide = wide;
    this.high = high;
    this.deep = deep;
    full = new BitSet(wide * high * deep);
  }

  /** Adds a whole block. */
  public void add(int x, int y, int z) {
    full.set(at(x, y, z));
  }

  /** Adds something of any size. */
  public void add(double x0, double y0, double z0, double x1, double y1, double z1) {
    boxes.add(
        new float[] {(float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1});
  }

  /** Corners of every side that shows, with those in a row drawn as one. */
  public float[] sides() {
    int[] size = {wide, high, deep};
    List<float[]> all = new ArrayList<>(boxes.size() * 6);
    for (int axis = 0; axis < 3; axis++) {
      // Rows go up the walls, and across what is flat.
      int along = axis == 1 ? 0 : 1;
      int other = 3 - axis - along;
      for (int way = -1; way <= 1; way += 2)
        for (int a = 0; a < size[axis]; a++)
          for (int b = 0; b < size[other]; b++) rows(all, axis, way, along, other, a, b, size);
    }
    for (float[] b : boxes)
      for (int axis = 0; axis < 3; axis++)
        for (int end = 0; end <= 3; end += 3) all.add(side(b, axis, end));
    float[] out = new float[all.size() * SIDE];
    for (int i = 0; i < all.size(); i++) System.arraycopy(all.get(i), 0, out, i * SIDE, SIDE);
    return out;
  }

  private void rows(
      List<float[]> all, int axis, int way, int along, int other, int a, int b, int[] size) {
    int[] at = new int[3];
    at[axis] = a;
    at[other] = b;
    int from = -1;
    for (int i = 0; i <= size[along]; i++) {
      at[along] = i;
      boolean shows = i < size[along] && has(at);
      if (shows) {
        at[axis] = a + way;
        shows = !has(at);
        at[axis] = a;
      }
      if (shows && from < 0) from = i;
      if (shows || from < 0) continue;
      float[] box = new float[6];
      box[axis] = a;
      box[other] = b;
      box[along] = from;
      box[axis + 3] = a + 1;
      box[other + 3] = b + 1;
      box[along + 3] = i;
      all.add(side(box, axis, way < 0 ? 0 : 3));
      from = -1;
    }
  }

  /** @param end 0 for the side at its low end along this axis, 3 for the one at its high end */
  private static float[] side(float[] box, int axis, int end) {
    int u = (axis + 1) % 3;
    int v = (axis + 2) % 3;
    float[] out = new float[SIDE];
    for (int i = 0; i < 4; i++) {
      out[i * 3 + axis] = box[axis + end];
      out[i * 3 + u] = box[u + (i == 1 || i == 2 ? 3 : 0)];
      out[i * 3 + v] = box[v + (i >= 2 ? 3 : 0)];
    }
    return out;
  }

  private boolean has(int[] at) {
    return at[0] >= 0 && at[0] < wide && at[1] >= 0 && at[1] < high && at[2] >= 0 && at[2] < deep
        && full.get(at(at[0], at[1], at[2]));
  }

  private int at(int x, int y, int z) {
    return (y * deep + z) * wide + x;
  }
}
