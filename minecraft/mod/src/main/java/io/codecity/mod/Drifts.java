package io.codecity.mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Soft-edged patches of land, the same ones every time a city is made. */
final class Drifts {
  /** How far from its middle to its edge a patch thins out, next to how far apart they rise. */
  private static final double SOFT = 0.45;

  /** How far apart two cities' patches can be, so they aren't the same. */
  private static final long FAR = 100_000;

  private static final int GRASS = 7;
  private static final double GRASS_ACROSS = 90;

  private static final Map<Integer, SimplexNoise> KINDS = new ConcurrentHashMap<>();

  private Drifts() {}

  /** A spot as seen from a city's own stretch of them. */
  static double from(long seed, double x) {
    return x + seed % FAR;
  }

  /** How high or low it is here, from -1 to 1. */
  static double wave(int kind, double across, double x, double z) {
    SimplexNoise noise =
        KINDS.computeIfAbsent(kind, k -> new SimplexNoise(RandomSource.create(k)));
    double broad = noise.get(x / across, z / across);
    double fine = noise.get(x / across * 3 + 50, z / across * 3 + 50);
    return Math.clamp(broad * 0.8 + fine * 0.2, -1, 1);
  }

  /** Which of its two colors grass has here, from -1 for the first to 1 for the second. */
  static double grass(double x, double z) {
    return wave(GRASS, GRASS_ACROSS, x, z);
  }

  /**
   * How thick a patch is here, from 0 to 1.
   *
   * @param share about how much of the land has any
   */
  static double at(int kind, double across, double share, double x, double z) {
    double starts = 1 - 2 * share;
    return Math.clamp((wave(kind, across, x, z) - starts * 0.75) / SOFT, 0, 1);
  }
}
