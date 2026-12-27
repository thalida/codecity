package io.codecity.core.render;

/** The natural ground around a city: level with its streets beside it, and rolling farther out. */
final class Plains {
  /** How far from the city its hills take to reach their full height. */
  private static final double RISE = 96;

  private static final double WIDE = 90;
  private static final double SMALL = 28;

  private final BlockRect flat;
  private final long seed;
  private final int hills;
  private final int water;

  /**
   * @param flat the ground that is level
   * @param hills how far the highest hills and lowest dips are from it, in blocks
   */
  Plains(BlockRect flat, long seed, int hills) {
    this.flat = flat;
    this.seed = seed;
    this.hills = hills;
    this.water = -(int) Math.ceil(hills * 0.4);
  }

  /** The top block of the ground here, where the city's streets are at 0. */
  int height(int x, int z) {
    double dx = Math.max(0, Math.max(flat.minX() - x, x - flat.maxX() + 1));
    double dz = Math.max(0, Math.max(flat.minZ() - z, z - flat.maxZ() + 1));
    double far = smooth(Math.min(1, Math.sqrt(dx * dx + dz * dz) / RISE));
    if (far == 0 || hills == 0) return 0;
    double wave = 0.75 * noise(x / WIDE, z / WIDE, 1) + 0.25 * noise(x / SMALL, z / SMALL, 2);
    return (int) Math.round(hills * far * wave);
  }

  /** Dips lower than this fill with water up to it. */
  int water() {
    return water;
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
