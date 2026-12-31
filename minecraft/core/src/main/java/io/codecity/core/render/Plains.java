package io.codecity.core.render;

import java.util.Collection;

/** The natural ground in and around a city, brought level with whatever is built on it. */
public final class Plains {
  private final Land land;
  private final Shape shape;

  /**
   * @param level how many blocks around anything built stay level
   * @param rise how many blocks after that the land takes to get back to its own height
   * @param island how it ends
   */
  public record Land(int level, int rise, Island.Look island) {
    /** How far from anything built the land is still held down by it. */
    public int reach() {
      return level + rise;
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
  }

  Plains(Land land, Shape shape) {
    this.land = land;
    this.shape = shape;
  }

  Island.Look island() {
    return land.island;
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
    double near = land.reach();
    for (BlockRect r : built) near = Math.min(near, r.distance(x, z));
    double far = Math.clamp((near - land.level) / Math.max(1, land.rise), 0, 1);
    return (int) Math.round(natural * far * far * (3 - 2 * far));
  }
}
