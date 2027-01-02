package io.codecity.core.render;

import java.util.Collection;
import java.util.List;

/** The natural ground in and around a city, brought level with whatever is built on it. */
public final class Plains {
  private final Land land;
  private final Shape shape;

  /**
   * @param level how many blocks around anything built stay level
   * @param slope how many blocks higher or lower it may be for each one farther away
   * @param kept what else on it has to stay level and dry
   * @param island how it ends
   */
  public record Land(
      int level, double slope, List<BlockRect> kept, Island.Look island, Waters.Look water,
      Cover.Look cover, Benches.Look benches) {
    public Land keeping(List<BlockRect> more) {
      return new Land(level, slope, more, island, water, cover, benches);
    }

    /** How far from anything built land this high or low is its own again. */
    int reach(double natural) {
      return level + (int) Math.ceil(2 * Math.abs(natural) / slope);
    }
  }

  /** The land as it would be with nothing built on it. */
  @FunctionalInterface
  public interface Shape {
    Shape FLAT = (x, z) -> new double[CityRenderer.CHUNK * CityRenderer.CHUNK];

    /** How far over the streets each column of a chunk is, row after row from north to south. */
    double[] heights(int chunkX, int chunkZ);

    /**
     * Smooth unevenness from -1 to 1, for whatever else is rough about the land.
     *
     * @param kind one for each thing, so no two are rough in the same places
     * @param across how many blocks one rise and dip takes
     */
    default double wave(int kind, double across, double x, double z) {
      return 0;
    }

    /** Which of its two colors the grass here has, from -1 to 1. */
    default double tint(double x, double z) {
      return 0;
    }
  }

  Plains(Land land, Shape shape) {
    this.land = land;
    this.shape = shape;
  }

  Land land() {
    return land;
  }

  Shape shape() {
    return shape;
  }

  double[] natural(int chunkX, int chunkZ) {
    return shape.heights(chunkX, chunkZ);
  }

  /**
   * The top block of the ground here, where the city's streets are at 0.
   *
   * @param natural how high the land itself is here
   * @param built what the ground has to be level with
   */
  int height(int x, int z, double natural, Collection<BlockRect> built) {
    double most = Math.max(0, away(x, z, built) - land.level) * land.slope;
    double own = Math.abs(natural);
    // It starts as steep as it may be and evens out, so it meets its own height without an edge.
    if (most >= 2 * own) return (int) Math.round(natural);
    return (int) Math.round(Math.signum(natural) * (most - most * most / (4 * own)));
  }

  /** How many blocks it is to the closest of these. */
  double away(int x, int z, Collection<BlockRect> built) {
    double near = Double.POSITIVE_INFINITY;
    for (BlockRect r : built) near = Math.min(near, r.distance(x, z));
    return near;
  }
}
