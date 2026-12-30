package io.codecity.core.tree;

import io.codecity.core.tree.Tree.Spot;
import java.util.Collection;

/**
 * A path around a tree, in blocks from the middle of its trunk on the ground. It goes around
 * the leaves it passes, which on a bent tree aren't right over its trunk.
 *
 * @param high how high its middle is
 * @param tilt how far it leans, in radians
 * @param way where it is level, as an angle around the vertical
 */
public record Orbit(
    double x, double z, double far, double high, double tilt, double way, Wave wave) {
  /**
   * How a path goes up and down on its way: often in one round like a crown, or once in many like
   * a spiral.
   *
   * @param rise how far it gets from its middle, in blocks
   * @param times how often it goes up and down before it is back where it started
   * @param rounds how many times it goes around the tree for that
   */
  public record Wave(double rise, int times, int rounds) {
    public static final Wave NONE = new Wave(0, 0, 1);

    double at(double turn) {
      return rise * Math.sin(turn * times / rounds);
    }
  }

  /** How often it is widened for what a wider one passes. Leaning ones soon settle. */
  private static final int TRIES = 4;

  /** The lowest one gets over the ground. */
  private static final double LOWEST = 1;

  public record Place(double x, double y, double z) {}

  /** The closest one that clears every part of the tree it passes. */
  public static Orbit around(
      Collection<Spot> tree, double high, double tilt, double way, Wave wave) {
    Orbit now = new Orbit(0, 0, 1, high, tilt, way, wave);
    for (int i = 0; i < TRIES; i++) now = now.widened(tree);
    return now;
  }

  private Orbit widened(Collection<Spot> tree) {
    double band = far * Math.abs(Math.sin(tilt)) + wave.rise + 1;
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
    return new Orbit(midX, midZ, most, high, tilt, way, wave);
  }

  /** The same one so many times wider, with room for half of whatever flies along it. */
  public Orbit times(double wider, double size) {
    return new Orbit(x, z, far * wider + size / 2, high, tilt, way, wave);
  }

  /** How far it turns until it is back where it started, in radians. */
  public double whole() {
    return 2 * Math.PI * wave.rounds;
  }

  /** @param turn how far along, in radians */
  public Place at(double turn) {
    double y = high + wave.at(turn) + Math.sin(turn - way) * Math.sin(tilt) * far;
    return new Place(x + Math.cos(turn) * far, Math.max(LOWEST, y), z + Math.sin(turn) * far);
  }
}
