package io.codecity.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.WildLook;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

/**
 * Where one kind of wild plant grows around a city: in drifts, as much as the settings ask for,
 * fewer close to anything built and never on it. Which plants there are is in the city's biome.
 *
 * @param what the setting for how much there is of its kind
 * @param count how many times a chunk full of them has one
 * @param drift how many blocks a drift is across
 * @param share how much of the land has any, from 0 to 1
 * @param edge how many blocks it stays off anything built
 * @param from the oldest streets it grows beside, where 0 is the first era and 1 the last
 * @param to the newest streets it grows beside
 * @param pond how many blocks from a pond it may grow, where 0 is only in one and -1 is anywhere
 */
record WildPlants(
    String what, double count, double drift, double share, double edge, double from, double to,
    double pond)
    implements PlacementModifier {
  private static final MapCodec<WildPlants> CODEC =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(
                      Codec.STRING.fieldOf("what").forGetter(WildPlants::what),
                      Codec.DOUBLE.fieldOf("count").forGetter(WildPlants::count),
                      Codec.DOUBLE.fieldOf("drift").forGetter(WildPlants::drift),
                      Codec.DOUBLE.fieldOf("share").forGetter(WildPlants::share),
                      Codec.DOUBLE.fieldOf("edge").forGetter(WildPlants::edge),
                      Codec.DOUBLE.optionalFieldOf("from", 0.0).forGetter(WildPlants::from),
                      Codec.DOUBLE.optionalFieldOf("to", 1.0).forGetter(WildPlants::to),
                      Codec.DOUBLE.optionalFieldOf("pond", -1.0).forGetter(WildPlants::pond))
                  .apply(i, WildPlants::new));

  private static final int CHUNK = 16;

  static void register() {
    Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, CodeCityMod.id("wild"), CODEC);
  }

  @Override
  public void modify(
      PlacementContext in, RandomSource random, BlockPos corner, Consumer<BlockPos> out) {
    if (!(in.generator() instanceof CityChunkGenerator city)) return;
    WildLook look = city.wild();
    int kind = (what + count + drift + share).hashCode();
    long seed = city.seed();
    // The game goes on with this one for what comes up there, so that is the city's own too.
    random.setSeed(corner.asLong() ^ (seed << 32) ^ kind);
    double tries = count * look.amount(what);
    int whole = (int) tries + (random.nextDouble() < tries % 1 ? 1 : 0);
    if (whole == 0) return;
    Collection<BlockRect> built =
        city.built(corner.getX() >> 4, corner.getZ() >> 4, (int) Math.ceil(edge));
    List<CityStreets.Entrance> streets =
        from <= 0 && to >= 1
            ? List.of()
            : city.streets(corner.getX() >> 4, corner.getZ() >> 4, look.eras());
    for (int i = 0; i < whole; i++) {
      int x = corner.getX() + random.nextInt(CHUNK);
      int z = corner.getZ() + random.nextInt(CHUNK);
      double chance = random.nextDouble();
      if (pond >= 0 && city.pond(x, z) > pond) continue;
      if (BlockRect.away(built, x, z) < edge) continue;
      double here =
          Drifts.at(kind, drift * look.drifts(), share, Drifts.from(seed, x), z);
      if (chance < here * fits(streets, look, x, z)) out.accept(new BlockPos(x, corner.getY(), z));
    }
  }

  /** How well it grows beside the nearest street, whose era may not be its own. */
  private double fits(List<CityStreets.Entrance> streets, WildLook look, int x, int z) {
    double nearest = Double.POSITIVE_INFINITY;
    double era = from;
    for (CityStreets.Entrance e : streets) {
      double away = e.street().street().base().distance(x, z);
      if (away >= nearest) continue;
      nearest = away;
      era = e.era();
    }
    return era >= from && era <= to ? 1 : look.strange(nearest);
  }

  @Override
  public InclusiveRange<Integer> modifyXzDomain(InclusiveRange<Integer> from) {
    return new InclusiveRange<>(from.minInclusive(), from.maxInclusive() + CHUNK - 1);
  }

  @Override
  public MapCodec<WildPlants> codec() {
    return CODEC;
  }
}
