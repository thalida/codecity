package io.codecity.mod;

import io.codecity.core.render.Plains;
import io.codecity.core.settings.SettingsLoader;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/**
 * Plains as the game itself makes them, out of the same noise put together the same way. Its own
 * world would have oceans and mountains too, so where the land lies overall is left to this.
 */
final class CityLand implements Plains.Shape {
  private static final ResourceKey<DensityFunction> ROUGH =
      ResourceKey.create(
          Registries.DENSITY_FUNCTION,
          Identifier.withDefaultNamespace("overworld/base_3d_noise"));

  private static final int CHUNK = 16;
  /** The game works out its land at these corners, and evens it out in between. */
  private static final int WIDE = 4;
  private static final int HIGH = 8;
  private static final int CORNERS = CHUNK / WIDE + 1;

  /** How fast the game's plains turn solid on the way down, for each block. */
  private static final double SOLID = 0.17;
  /** And how much slower they thin out on the way up. */
  private static final double THIN = 0.25;

  /** The setting at which hills are as the game has them. */
  private static final double NATURAL = 10;
  /** How far apart two cities' rough edges can be, so they aren't the same. */
  private static final long FAR = 100_000;

  private final DensitySampler rough;
  private final DensitySampler broad;
  private final double strong;
  private final double wide;
  private final long seed;

  private CityLand(DensitySampler rough, DensitySampler broad, double strong, double wide, long seed) {
    this.rough = rough;
    this.broad = broad;
    this.strong = strong;
    this.wide = wide;
    this.seed = seed;
  }

  /** @param seed which stretch of plains this is */
  static Plains.Shape of(HolderLookup.Provider game, long seed) {
    double hills = SettingsLoader.plainsHills();
    HolderGetter<DensityFunction> functions = game.lookupOrThrow(Registries.DENSITY_FUNCTION);
    RandomState random =
        RandomState.createForTesting(
            game.lookupOrThrow(Registries.NOISE), seed,
            game.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(NoiseGeneratorSettings.OVERWORLD)
                .value());
    return new CityLand(
        random.getSampler(functions.getOrThrow(ROUGH).value()),
        random.getSampler(functions.getOrThrow(NoiseRouterData.RIDGES).value()),
        hills / NATURAL, SettingsLoader.plainsWidth(), seed);
  }

  @Override
  public double[] heights(int chunkX, int chunkZ) {
    int layers = Mth.ceil(NATURAL * 3 * Math.max(1, strong) / HIGH);
    double[][][] solid = new double[CORNERS][CORNERS][2 * layers + 1];
    for (int x = 0; x < CORNERS; x++)
      for (int z = 0; z < CORNERS; z++) {
        int atX = (int) Math.round((chunkX * CHUNK + x * WIDE) / wide);
        int atZ = (int) Math.round((chunkZ * CHUNK + z * WIDE) / wide);
        double ground = NATURAL / 2 * strong * sample(broad, atX, 0, atZ);
        for (int y = 0; y < solid[x][z].length; y++) {
          int up = (y - layers) * HIGH;
          double under = (ground - up) * SOLID;
          solid[x][z][y] =
              (under < 0 ? under * THIN : under) + strong * sample(rough, atX, up, atZ);
        }
      }
    double[] out = new double[CHUNK * CHUNK];
    for (int z = 0; z < CHUNK; z++)
      for (int x = 0; x < CHUNK; x++) out[z * CHUNK + x] = top(solid, x, z, layers);
    return out;
  }

  @Override
  public double wave(int kind, double across, double x, double z) {
    return Drifts.wave(kind, across, x + seed % FAR, z);
  }

  @Override
  public double tint(double x, double z) {
    return Drifts.grass(x, z);
  }

  /** The highest solid block of a column. */
  private static int top(double[][][] solid, int x, int z, int layers) {
    int cx = x / WIDE;
    int cz = z / WIDE;
    double tx = (double) (x % WIDE) / WIDE;
    double tz = (double) (z % WIDE) / WIDE;
    for (int up = layers * HIGH; up > -layers * HIGH; up--) {
      int at = up + layers * HIGH;
      int cy = Math.min(at / HIGH, 2 * layers - 1);
      double here =
          Mth.lerp3(
              (double) (at - cy * HIGH) / HIGH, tx, tz, solid[cx][cz][cy], solid[cx][cz][cy + 1],
              solid[cx + 1][cz][cy], solid[cx + 1][cz][cy + 1], solid[cx][cz + 1][cy],
              solid[cx][cz + 1][cy + 1], solid[cx + 1][cz + 1][cy], solid[cx + 1][cz + 1][cy + 1]);
      if (here > 0) return up;
    }
    return -layers * HIGH;
  }

  private static double sample(DensitySampler from, int x, int y, int z) {
    return from.sampleValue(SamplerContext.EMPTY_UNCACHED, x, y, z);
  }
}
