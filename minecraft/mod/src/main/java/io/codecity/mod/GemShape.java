package io.codecity.mod;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/** The shapes a gem can have, one block from the middle to every corner. */
record GemShape(List<Vector3f[]> faces, List<Vector3f[]> edges) {
  private static final float GOLD = (float) ((1 + Math.sqrt(5)) / 2);

  private static final GemShape FOUR =
      of(
          new float[][] {{1, 1, 1}, {-1, -1, 1}, {-1, 1, -1}, {1, -1, -1}},
          new int[][] {{2, 1, 0}, {0, 3, 2}, {1, 3, 0}, {2, 3, 1}});
  private static final GemShape EIGHT =
      of(
          new float[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}},
          new int[][] {
            {0, 2, 4}, {0, 4, 3}, {0, 3, 5}, {0, 5, 2}, {1, 2, 5}, {1, 5, 3}, {1, 3, 4}, {1, 4, 2}
          });
  private static final GemShape TWENTY =
      of(
          new float[][] {
            {-1, GOLD, 0}, {1, GOLD, 0}, {-1, -GOLD, 0}, {1, -GOLD, 0},
            {0, -1, GOLD}, {0, 1, GOLD}, {0, -1, -GOLD}, {0, 1, -GOLD},
            {GOLD, 0, -1}, {GOLD, 0, 1}, {-GOLD, 0, -1}, {-GOLD, 0, 1}
          },
          new int[][] {
            {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
            {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
            {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
          });

  static final GemShape CUBE =
      of(
          new float[][] {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
          },
          new int[][] {
            {4, 5, 6, 7}, {1, 0, 3, 2}, {5, 1, 2, 6}, {0, 4, 7, 3}, {7, 6, 2, 3}, {0, 1, 5, 4}
          });

  /** Any other number gets the usual one, as in the web app. */
  static GemShape sides(int sides) {
    return switch (sides) {
      case 4 -> FOUR;
      case 20 -> TWENTY;
      default -> EIGHT;
    };
  }

  private static GemShape of(float[][] corners, int[][] sides) {
    List<Vector3f[]> faces = new ArrayList<>();
    List<Vector3f[]> edges = new ArrayList<>();
    for (int[] side : sides) {
      int n = side.length;
      Vector3f[] face = new Vector3f[n];
      for (int i = 0; i < n; i++) face[i] = new Vector3f(corners[side[i]]).normalize();
      faces.add(face);
      // Every edge is on two sides, once in each direction.
      for (int i = 0; i < n; i++)
        if (side[i] < side[(i + 1) % n])
          edges.add(new Vector3f[] {face[i], face[(i + 1) % n]});
    }
    return new GemShape(List.copyOf(faces), List.copyOf(edges));
  }
}
