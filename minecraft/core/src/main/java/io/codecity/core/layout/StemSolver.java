package io.codecity.core.layout;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Finds how far along a street the next building or side street fits. A port of
 * app/src/city/layout/stemSolver.ts, keeping its order of arithmetic.
 */
final class StemSolver {
  private static final double EPS = Occupancy.EPS;
  // Past this many rounds, sorting once is quicker than scanning again.
  private static final int MAX_SCANS = 32;

  /** How far along the street, which side of it, and whether the child is mirrored. */
  record Placement(double stem, int side, boolean mirror) {}

  /** A child's rects in its own frame, and the street it is joining. They all start past clearTo. */
  record Request(
      List<Rect> childRects,
      Axis parentAxis,
      double originX,
      double originY,
      double[] priorStems,
      double originPad,
      double clearTo,
      double buildingGap,
      double streetGap,
      double streetMargin,
      Occupancy.Kind childKind,
      Occupancy occupancy) {}

  private StemSolver() {}

  /** The smallest stem of every side and mirroring; ties go to side 0, then unmirrored. */
  static Placement place(Request r) {
    Placement best = new Placement(smallestStem(r, 0, false), 0, false);
    best = better(best, new Placement(smallestStem(r, 1, false), 1, false));
    if (!mirrorInvariant(r.childRects, r.parentAxis)) {
      best = better(best, new Placement(smallestStem(r, 0, true), 0, true));
      best = better(best, new Placement(smallestStem(r, 1, true), 1, true));
    }
    return best;
  }

  private static Placement better(Placement best, Placement next) {
    if (next.stem < best.stem - EPS) return next;
    if (Math.abs(next.stem - best.stem) > EPS) return best;
    if (next.side != best.side) return next.side < best.side ? next : best;
    return !next.mirror && best.mirror ? next : best;
  }

  static boolean flipX(Axis parent, int side, boolean mirror) {
    return parent == Axis.X ? mirror : side == 0;
  }

  static boolean flipY(Axis parent, int side, boolean mirror) {
    return parent == Axis.X ? side == 0 : mirror;
  }

  static boolean mirrorInvariant(List<Rect> rects, Axis parent) {
    if (rects.isEmpty()) return true;
    boolean x = parent == Axis.X;
    // A lopsided extent can't be symmetric, which rules out most folders cheaply.
    double lo = Double.POSITIVE_INFINITY;
    double hi = Double.NEGATIVE_INFINITY;
    for (Rect r : rects) {
      double centre = x ? r.x() : r.y();
      double half = (x ? r.w() : r.d()) / 2;
      lo = Math.min(lo, centre - half);
      hi = Math.max(hi, centre + half);
    }
    if (Math.abs(lo + hi) > 4 * EPS) return false;
    for (Rect r : rects) {
      Rect mirrored = r.flip(x, !x);
      if (rects.stream().noneMatch(s -> same(s, mirrored))) return false;
    }
    return true;
  }

  private static boolean same(Rect a, Rect b) {
    return Math.abs(a.x() - b.x()) <= EPS
        && Math.abs(a.y() - b.y()) <= EPS
        && Math.abs(a.w() - b.w()) <= EPS
        && Math.abs(a.d() - b.d()) <= EPS;
  }

  /** The smallest stem past the floor at which no child rect hits anything placed. */
  static double smallestStem(Request r, int side, boolean mirror) {
    boolean flipX = flipX(r.parentAxis, side, mirror);
    boolean flipY = flipY(r.parentAxis, side, mirror);
    boolean alongX = r.parentAxis == Axis.X;
    double placingGap = r.childKind == Occupancy.Kind.STREET ? r.streetGap : r.buildingGap;
    double baseline = Math.max(r.priorStems[side], r.originPad);
    if (r.clearTo > 0)
      for (Rect rect : r.childRects) {
        Rect f = rect.flip(flipX, flipY);
        baseline = Math.max(baseline, r.clearTo - (alongX ? f.x() - f.w() / 2 : f.y() - f.d() / 2));
      }
    double maxSeparation = Math.max(Math.max(r.buildingGap, r.streetGap), r.streetMargin);
    double centre = alongX ? r.originY : r.originX;

    Intervals blocked = new Intervals();
    for (Rect rect : r.childRects) {
      Rect f = rect.flip(flipX, flipY);
      double minX = f.x() - f.w() / 2 + r.originX;
      double maxX = f.x() + f.w() / 2 + r.originX;
      double minY = f.y() - f.d() / 2 + r.originY;
      double maxY = f.y() + f.d() / 2 + r.originY;
      double alongMin = alongX ? minX : minY;
      double alongMax = alongX ? maxX : maxY;
      double across0 = alongX ? minY : minX;
      double across1 = alongX ? maxY : maxX;
      // Side streets facing each other across the parent may meet, so stop at its middle.
      double wide0 =
          across0 - (across0 < centre ? r.streetMargin : Math.min(across0 - centre, r.streetMargin));
      double wide1 =
          across1 + (across1 > centre ? r.streetMargin : Math.min(centre - across1, r.streetMargin));
      // Anything ending behind the floor can't block, so don't fetch it.
      double from = alongMin + baseline - maxSeparation - 1;
      r.occupancy.query(
          alongX ? from : wide0,
          alongX ? wide0 : from,
          alongX ? Double.POSITIVE_INFINITY : wide1,
          alongX ? wide1 : Double.POSITIVE_INFINITY,
          e -> {
            boolean margin = r.childKind == Occupancy.Kind.STREET || e.sideStreet();
            double e0 = alongX ? e.minY() : e.minX();
            double e1 = alongX ? e.maxY() : e.maxX();
            boolean inLine = e0 < across1 - EPS && e1 > across0 + EPS;
            if (!inLine && !margin) return;
            double gap = e.kind() == Occupancy.Kind.STREET ? r.streetGap : r.buildingGap;
            double separation = e.parentBody() ? r.buildingGap : Math.max(placingGap, gap);
            if (margin) separation = Math.max(separation, r.streetMargin);
            double lower = (alongX ? e.minX() : e.minY()) - alongMax - separation;
            double upper = (alongX ? e.maxX() : e.maxY()) - alongMin + separation;
            if (upper > lower) blocked.add(lower, upper);
          });
    }
    return blocked.firstFree(baseline);
  }

  /** Stems that would collide, as open intervals. */
  private static final class Intervals {
    private double[] lower = new double[16];
    private double[] upper = new double[16];
    private int size;

    void add(double lo, double hi) {
      if (size == lower.length) {
        lower = Arrays.copyOf(lower, size * 2);
        upper = Arrays.copyOf(upper, size * 2);
      }
      lower[size] = lo;
      upper[size++] = hi;
    }

    double firstFree(double from) {
      double s = from;
      for (int scan = 0; scan < MAX_SCANS; scan++) {
        double next = s;
        for (int i = 0; i < size; i++) {
          if (lower[i] <= s && upper[i] > next) next = upper[i];
        }
        if (next == s) return s;
        s = next;
      }
      int[] order =
          IntStream.range(0, size)
              .boxed()
              .sorted(Comparator.comparingDouble(i -> lower[i]))
              .mapToInt(Integer::intValue)
              .toArray();
      for (int i : order) {
        if (s < lower[i]) break;
        s = Math.max(s, upper[i]);
      }
      return s;
    }
  }
}
