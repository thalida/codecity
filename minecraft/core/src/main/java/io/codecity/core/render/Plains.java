package io.codecity.core.render;

import java.util.Collection;

/** The natural ground in and around a city: level beside what is built, and rolling farther out. */
public final class Plains {
  /** The small bumps on the hills, next to the hills themselves. */
  private static final double BUMPS = 0.31;

  private final long seed;
  private final Land land;

  /**
   * @param hills how far the highest hills and lowest dips are from the streets, in blocks
   * @param level how many blocks around anything built stay level
   * @param rise how many blocks after that the hills take to reach their full height
   * @param wide about how far one hill is from the next, in blocks
   */
  public record Land(int hills, int level, int rise, int wide) {
    /** How far from anything built the land is still held down by it. */
    int reach() {
      return level + rise;
    }
  }

  Plains(long seed, Land land) {
    this.seed = seed;
    this.land = land;
  }

  /**
   * The top block of the ground here, where the city's streets are at 0.
   *
   * @param built what the ground has to be level with
   */
  int height(int x, int z, Collection<BlockRect> built) {
    double near = land.reach();
    for (BlockRect r : built) near = Math.min(near, r.distance(x, z));
    double far = smooth(Math.max(0, near - land.level) / Math.max(1, land.rise));
    if (far == 0 || land.hills == 0) return 0;
    double wide = land.wide;
    double small = wide * BUMPS;
    double wave = 0.75 * noise(x / wide, z / wide, 1) + 0.25 * noise(x / small, z / small, 2);
    return (int) Math.round(land.hills * far * wave);
  }

  /** From -1 to 1, changing slowly from one spot to the next. */
  private double noise(double x, double z, int layer) {
    long cx = (long) Math.floor(x);
    long cz = (long) Math.floor(z);
    double tx = smooth(x - cx);
    double tz = smooth(z - cz);
    double near = mix(corner(cx, cz, layer), corner(cx + 1, cz, layer), tx);
    double next = mix(corner(cx, cz + 1, layer), corner(cx + 1, cz + 1, layer), tx);
    return mix(near, next, tz);
  }

  private double corner(long x, long z, int layer) {
    long v = ((seed * 31 + x) * 1_000_003 + z) * 31 + layer;
    v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
    v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
    return ((v ^ (v >>> 31)) >>> 11) * 0x1.0p-52 - 1;
  }

  private static double mix(double a, double b, double t) {
    return a + (b - a) * t;
  }

  private static double smooth(double t) {
    return t * t * (3 - 2 * t);
  }
}
