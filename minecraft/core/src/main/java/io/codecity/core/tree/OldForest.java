package io.codecity.core.tree;

import io.codecity.core.city.City;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where commits about folders that are gone grow: in groves all the way around the city, with a
 * stretch for each of the repo's old main folders that is as long as it has commits.
 */
final class OldForest {
  /** Spreads trees after each other well away from each other, however many there are. */
  private static final double GOLDEN = (Math.sqrt(5) - 1) / 2;

  private record Point(double x, double z) {}

  /** What one old folder has: how many trees, and how many come before it on the way around. */
  private static final class Stretch {
    private final int which;
    private final int from;
    private int many;
    private int placed;

    private Stretch(int which, int from) {
      this.which = which;
      this.from = from;
    }
  }

  private final Map<String, Stretch> stretches = new HashMap<>();
  private final List<BlockRect> groves = new ArrayList<>();
  private final int all;

  /**
   * @param gone the folder of every commit whose folder is gone, newest first
   * @param together how many trees a grove has
   * @param closest how many blocks there are from one grove to the next at least
   */
  OldForest(City city, List<String> gone, int together, int closest) {
    all = gone.size();
    Map<String, Integer> many = new LinkedHashMap<>();
    for (String folder : gone) many.merge(top(folder), 1, Integer::sum);
    int from = 0;
    for (var e : many.entrySet()) {
      Stretch s = new Stretch(stretches.size(), from);
      s.many = e.getValue();
      stretches.put(e.getKey(), s);
      from += s.many;
    }
    if (all == 0) return;
    List<Point> outline = outline(city);
    double around = 0;
    for (int i = 0; i < outline.size(); i++) around += length(outline, i);
    int count = Math.max(1, (int) Math.min(around / closest, Math.ceil((double) all / together)));
    for (int n = 0; n < count; n++) groves.add(at(outline, around * n / count));
  }

  /** Which of the old folders it is in, from 0. */
  int which(String folder) {
    return stretches.get(top(folder)).which;
  }

  /** Where the next newest commit of a folder's stretch goes. */
  BlockRect next(String folder) {
    Stretch s = stretches.get(top(folder));
    double along = (s.placed++ * GOLDEN) % 1;
    return groves.get((int) ((s.from + along * s.many) / all * groves.size()));
  }

  private static String top(String folder) {
    return folder.split("/", 2)[0];
  }

  private static double length(List<Point> outline, int i) {
    Point a = outline.get(i);
    Point b = outline.get((i + 1) % outline.size());
    return Math.hypot(b.x - a.x, b.z - a.z);
  }

  private static BlockRect at(List<Point> outline, double along) {
    double left = along;
    for (int i = 0; i < outline.size(); i++) {
      double side = length(outline, i);
      if (left <= side && side > 0) {
        Point a = outline.get(i);
        Point b = outline.get((i + 1) % outline.size());
        int x = (int) Math.round(a.x + (b.x - a.x) * left / side);
        int z = (int) Math.round(a.z + (b.z - a.z) * left / side);
        return new BlockRect(x, z, x + 1, z + 1);
      }
      left -= side;
    }
    Point first = outline.getFirst();
    return new BlockRect((int) first.x, (int) first.z, (int) first.x + 1, (int) first.z + 1);
  }

  /** The tightest line around everything that stands, without any bays, starting at the plaza. */
  private static List<Point> outline(City city) {
    List<Point> all = new ArrayList<>();
    city.buildings().forEach(b -> corners(b.base(), all));
    city.streets().forEach(s -> corners(s.base(), all));
    corners(city.plaza(), all);
    all.sort(Comparator.comparingDouble(Point::x).thenComparingDouble(Point::z));
    List<Point> out = new ArrayList<>(half(all));
    out.addAll(half(all.reversed()));
    BlockRect start = city.plaza();
    int first = 0;
    for (int i = 1; i < out.size(); i++)
      if (away(start, out.get(i)) < away(start, out.get(first))) first = i;
    Collections.rotate(out, -first);
    return out;
  }

  private static double away(BlockRect from, Point p) {
    return from.distance((int) p.x, (int) p.z);
  }

  private static void corners(BlockRect r, List<Point> out) {
    for (int x : new int[] {r.minX(), r.maxX()})
      for (int z : new int[] {r.minZ(), r.maxZ()}) out.add(new Point(x, z));
  }

  /** One side of the outline, without its last corner, which the other side starts with. */
  private static List<Point> half(List<Point> sorted) {
    List<Point> out = new ArrayList<>();
    for (Point p : sorted) {
      while (out.size() > 1 && !turns(out.get(out.size() - 2), out.getLast(), p)) out.removeLast();
      out.add(p);
    }
    out.removeLast();
    return out;
  }

  private static boolean turns(Point a, Point b, Point c) {
    return (b.x - a.x) * (c.z - a.z) - (b.z - a.z) * (c.x - a.x) > 0;
  }
}
