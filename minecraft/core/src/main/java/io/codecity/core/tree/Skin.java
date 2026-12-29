package io.codecity.core.tree;

import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.Map;

/** The outside of a tree, which is all it takes to draw a line around it. */
public final class Skin {
  /** Numbers for each side of a block: four corners of three. */
  public static final int SIDE = 12;

  /** How many layers of snow fill a block. */
  private static final float LAYERS = 8;

  /** Toward each side, and then the corners of that side of a block. */
  private static final int[][] TOWARD = {
    {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}
  };

  private static final int[][] CORNERS = {
    {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0},
    {1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1},
    {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1},
    {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
    {0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0},
    {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}
  };

  private Skin() {}

  /** Corners counted from the lowest corner of the block its trunk stands in. */
  public static float[] of(Map<Spot, Part> tree) {
    int sides = 0;
    for (Spot s : tree.keySet())
      for (int[] to : TOWARD) if (shows(tree, s, to)) sides++;
    float[] out = new float[sides * SIDE];
    int n = 0;
    for (var e : tree.entrySet()) {
      Spot s = e.getKey();
      float high = e.getValue() instanceof Part.Snow snow ? snow.thick() / LAYERS : 1;
      for (int side = 0; side < TOWARD.length; side++) {
        if (!shows(tree, s, TOWARD[side])) continue;
        for (int i = 0; i < SIDE; i += 3) {
          out[n++] = s.x() + CORNERS[side][i];
          out[n++] = s.y() + CORNERS[side][i + 1] * high;
          out[n++] = s.z() + CORNERS[side][i + 2];
        }
      }
    }
    return out;
  }

  /** Not where another block covers it, or in the ground. */
  private static boolean shows(Map<Spot, Part> tree, Spot s, int[] to) {
    if (s.y() < 0) return false;
    Part beside = tree.get(new Spot(s.x() + to[0], s.y() + to[1], s.z() + to[2]));
    return beside == null || beside instanceof Part.Snow;
  }
}
