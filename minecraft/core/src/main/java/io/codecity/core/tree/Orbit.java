package io.codecity.core.tree;

import io.codecity.core.tree.Tree.Spot;
import java.util.Collection;

/**
 * A round path around a tree, in blocks from the middle of its trunk on the ground. It goes around
 * the leaves it passes, which on a bent tree aren't right over its trunk.
 *
 * @param high how high its middle is
 * @param tilt how far it leans, in radians
 * @param way where it is level, as an angle around the vertical
 * @param rise how far it may go up and down from its middle
 */
public record Orbit(
    double x, double z, double far, double high, double tilt, double way, double rise) {
  /** How often it is widened for what a wider one passes. Leaning ones soon settle. */
  private static final int TRIES = 8;

  /** The lowest one gets over the ground. */
  private static final double LOWEST = 1;

  public record Place(double x, double y, double z) {
    /** This one and so many times another, added up. */
    public Place plus(Place o, double times) {
      return new Place(x + o.x * times, y + o.y * times, z + o.z * times);
    }

    public Place times(double by) {
      return new Place(x * by, y * by, z * by);
    }

    public Place minus(Place o) {
      return plus(o, -1);
    }

    public double dot(Place o) {
      return x * o.x + y * o.y + z * o.z;
    }

    public double length() {
      return Math.sqrt(dot(this));
    }

    /** How alike two directions are, from -1 to 1. */
    double along(Place o) {
      double both = length() * o.length();
      return both == 0 ? 0 : dot(o) / both;
    }
  }

  /**
   * The closest one that clears every part of the tree it passes, and fits the tree as a whole.
   *
   * @param narrow how wide it is at least, as a share of the tree at its widest
   * @param rise how far it goes up and down at most, so a wide one leans less
   */
  public static Orbit around(
      Collection<Spot> tree, double high, double tilt, double way, double narrow, double rise) {
    double least = Math.max(1, narrow * widest(tree));
    Orbit now = new Orbit(0, 0, least, high, tilt, way, rise).leveled();
    for (int i = 0; i < TRIES; i++) now = now.widened(tree).leveled().lifted();
    return now;
  }

  /** Half of how wide a tree is at its widest, from any side. */
  private static double widest(Collection<Spot> tree) {
    var x = tree.stream().mapToDouble(Spot::x).summaryStatistics();
    var z = tree.stream().mapToDouble(Spot::z).summaryStatistics();
    return tree.isEmpty() ? 0 : (Math.max(x.getMax() - x.getMin(), z.getMax() - z.getMin()) + 1) / 2;
  }

  /** Leaning no more than its rise allows. */
  private Orbit leveled() {
    double most = Math.asin(Math.min(1, rise / far));
    return new Orbit(x, z, far, high, Math.clamp(tilt, -most, most), way, rise);
  }

  /** As high as it has to be for its lowest side to stay over the ground. */
  private Orbit lifted() {
    double least = LOWEST + far * Math.abs(Math.sin(tilt));
    return new Orbit(x, z, far, Math.max(high, least), tilt, way, rise);
  }

  private Orbit widened(Collection<Spot> tree) {
    double band = far * Math.abs(Math.sin(tilt)) + 1;
    double west = Double.MAX_VALUE;
    double north = Double.MAX_VALUE;
    double east = -Double.MAX_VALUE;
    double south = -Double.MAX_VALUE;
    for (Spot s : tree) {
      if (Math.abs(s.y() + 0.5 - high) > band) continue;
      west = Math.min(west, s.x());
      east = Math.max(east, s.x());
      north = Math.min(north, s.z());
      south = Math.max(south, s.z());
    }
    if (west > east) return this;
    double midX = (west + east) / 2;
    double midZ = (north + south) / 2;
    double most = 0;
    for (Spot s : tree)
      if (Math.abs(s.y() + 0.5 - high) <= band)
        most = Math.max(
            most, Math.hypot(Math.abs(s.x() - midX) + 0.5, Math.abs(s.z() - midZ) + 0.5));
    // Never narrower again, or one that was lifted past some leaves could sink back into them.
    return new Orbit(midX, midZ, Math.max(far, most), high, tilt, way, rise);
  }

  /** The same one so many times wider, with room for half of whatever flies along it. */
  public Orbit times(double wider, double size) {
    return new Orbit(x, z, far * wider + size / 2, high, tilt, way, rise).leveled().lifted();
  }

  /** The same one around a trunk that stands there. */
  public Orbit from(double x, double y, double z) {
    return new Orbit(this.x + x, this.z + z, far, high + y, tilt, way, rise);
  }

  public Place middle() {
    return new Place(x, high, z);
  }

  /** Where it is lowest, in radians. */
  public double lowest() {
    return way - Math.copySign(Math.PI / 2, tilt);
  }

  /** @param turn how far along, in radians */
  public Place at(double turn) {
    double y = high + Math.sin(turn - way) * Math.sin(tilt) * far;
    return new Place(x + Math.cos(turn) * far, y, z + Math.sin(turn) * far);
  }
}
