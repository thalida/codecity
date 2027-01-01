package io.codecity.core.tree;

import io.codecity.core.tree.Tree.Spot;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;

/**
 * A path that winds up around a tree just clear of its leaves, and back down for who stays. How far
 * along it something is counts in radians, from 0 at the lowest part.
 *
 * @param rings how wide it is from its lowest part to its highest, evenly apart
 * @param turns how often it goes around on the way up
 * @param way 1 or -1, for either way around
 * @param from where it starts, as an angle around the vertical
 */
public record Spiral(List<Ring> rings, double turns, int way, double from) {
  /** What it goes around at one height. */
  public record Ring(Place middle, double far) {}

  private static final int RINGS = 9;
  private static final double STEP = 1e-3;
  /** The lowest it gets over the ground. */
  private static final double LOWEST = 1;

  /**
   * The closest one that clears every part of a tree, in blocks from the middle of its trunk on
   * the ground.
   *
   * @param narrow how wide it is at least, as a share of the tree at its widest
   */
  public static Spiral around(Collection<Spot> tree, double low, double high, double narrow) {
    double least = Math.max(1, narrow * widest(tree));
    double first = Math.max(LOWEST, low);
    double apart = Math.max(0, high - first) / (RINGS - 1);
    List<Ring> rings =
        IntStream.range(0, RINGS)
            .mapToObj(i -> ring(tree, first + i * apart, apart + 1, least))
            .toList();
    return new Spiral(rings, 1, 1, 0);
  }

  /** Half of how wide a tree is at its widest, from any side. */
  private static double widest(Collection<Spot> tree) {
    var x = tree.stream().mapToDouble(Spot::x).summaryStatistics();
    var z = tree.stream().mapToDouble(Spot::z).summaryStatistics();
    return tree.isEmpty() ? 0 : (Math.max(x.getMax() - x.getMin(), z.getMax() - z.getMin()) + 1) / 2;
  }

  /** @param band how many blocks over and under it still count, which has to reach the next one */
  private static Ring ring(Collection<Spot> tree, double high, double band, double least) {
    List<Spot> near = tree.stream().filter(s -> Math.abs(s.y() + 0.5 - high) <= band).toList();
    if (near.isEmpty()) return new Ring(new Place(0, high, 0), least);
    var x = near.stream().mapToDouble(Spot::x).summaryStatistics();
    var z = near.stream().mapToDouble(Spot::z).summaryStatistics();
    double midX = (x.getMin() + x.getMax()) / 2;
    double midZ = (z.getMin() + z.getMax()) / 2;
    double most =
        near.stream()
            .mapToDouble(
                s -> Math.hypot(Math.abs(s.x() - midX) + 0.5, Math.abs(s.z() - midZ) + 0.5))
            .max()
            .orElseThrow();
    return new Ring(new Place(midX, high, midZ), Math.max(least, most));
  }

  /** The same one so many times wider, with room for half of whatever flies along it. */
  public Spiral times(double wider, double size) {
    return with(rings.stream().map(r -> new Ring(r.middle, r.far * wider + size / 2)).toList());
  }

  /** The same one around a trunk that stands there. */
  public Spiral at(Place foot) {
    return with(rings.stream().map(r -> new Ring(r.middle.plus(foot, 1), r.far)).toList());
  }

  private Spiral with(List<Ring> rings) {
    return new Spiral(rings, turns, way, from);
  }

  public Spiral winding(double turns, int way) {
    return new Spiral(rings, turns, way, from);
  }

  /** The same one that starts at another side of the tree. */
  public Spiral starting(double from) {
    return new Spiral(rings, turns, way, from);
  }

  /** The same one that starts on the side closest to a spot. */
  public Spiral facing(Place to) {
    Place off = to.minus(rings.getFirst().middle);
    return starting(Math.atan2(off.z(), off.x()));
  }

  /** How far along it is at its highest. */
  public double top() {
    return 2 * Math.PI * turns;
  }

  public Place at(double along) {
    // Slow at both ends, so it turns around softly.
    return on((1 - Math.cos(Math.PI * along / top())) / 2, from + way * along);
  }

  /**
   * @param up how high, from 0 for its lowest part to 1
   * @param angle around the vertical
   */
  public Place on(double up, double angle) {
    double at = Math.clamp(up, 0, 1) * (rings.size() - 1);
    int low = Math.min(rings.size() - 2, (int) at);
    Ring under = rings.get(low);
    Ring over = rings.get(low + 1);
    double by = at - low;
    double soft = by * by * (3 - 2 * by);
    Place middle = under.middle.towards(over.middle, soft);
    double far = under.far + (over.far - under.far) * soft;
    return new Place(
        middle.x() + Math.cos(angle) * far,
        under.middle.y() + (over.middle.y() - under.middle.y()) * by,
        middle.z() + Math.sin(angle) * far);
  }

  public Place middle() {
    return rings.get(rings.size() / 2).middle;
  }

  /** Which way it goes there and how fast, in blocks for each radian. */
  Place speed(double along) {
    return at(along + STEP).minus(at(along)).times(1 / STEP);
  }
}
