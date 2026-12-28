package io.codecity.mod;

import io.codecity.core.settings.GemLook;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/**
 * Two of a shape, joined corner to corner through a fourth direction, as we would see it from there:
 * the one farther off is smaller, inside the nearer one, until it all turns and they trade places.
 */
record Tesseract(List<Corner> corners, List<int[]> edges, List<int[]> faces) {
  /**
   * @param near how much bigger than its own size anything is there, for being nearer
   * @param first whether it is on the first of the two shapes
   */
  record Corner(Vector3f at, float near, int number, boolean first) {}

  static Tesseract of(GemShape shape, GemLook look, double seconds) {
    List<Vector3f> own = new ArrayList<>();
    for (Vector3f[] f : shape.faces()) for (Vector3f at : f) if (!own.contains(at)) own.add(at);
    Vector3f[] edge = shape.edges().getFirst();
    // As long that way as any other edge, or it would be a flat one of its kind.
    double half = edge[0].distance(edge[1]) / 2;
    double most = Math.sqrt(1 + half * half);
    double eye = most * (2 - look.inside()) / look.inside();
    double turned = 2 * Math.PI * (seconds / look.turn() % 1);
    List<Corner> corners = new ArrayList<>();
    for (boolean first : new boolean[] {true, false})
      for (Vector3f c : own) {
        double w = first ? half : -half;
        double y = c.y * Math.cos(turned) - w * Math.sin(turned);
        double away = c.y * Math.sin(turned) + w * Math.cos(turned);
        float near = (float) ((eye - half) / (eye - away));
        corners.add(
            new Corner(new Vector3f(c.x, (float) y, c.z).mul(near), near, corners.size(), first));
      }
    int n = own.size();
    List<int[]> edges = new ArrayList<>();
    List<int[]> faces = new ArrayList<>();
    for (int i = 0; i < n; i++) edges.add(new int[] {i, i + n});
    for (Vector3f[] e : shape.edges()) {
      int a = own.indexOf(e[0]);
      int b = own.indexOf(e[1]);
      edges.add(new int[] {a, b});
      edges.add(new int[] {a + n, b + n});
      faces.add(new int[] {a, b, b + n, a + n});
    }
    for (Vector3f[] f : shape.faces())
      for (int from : new int[] {0, n}) {
        int[] face = new int[f.length];
        for (int i = 0; i < f.length; i++) face[i] = from + own.indexOf(f[i]);
        faces.add(face);
      }
    return new Tesseract(corners, edges, faces);
  }
}
