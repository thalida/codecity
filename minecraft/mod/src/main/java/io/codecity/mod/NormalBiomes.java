package io.codecity.mod;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

/**
 * The normal Overworld's biomes, under our own name so a saved world is known to be a CodeCity one.
 * With the lobby in the world type's file instead, Minecraft calls the world experimental, unless
 * every world gets a lobby.
 */
final class NormalBiomes extends BiomeSource {
  static final MapCodec<NormalBiomes> CODEC =
      BiomeSource.CODEC.fieldOf("biomes").xmap(NormalBiomes::new, b -> b.biomes);

  private final BiomeSource biomes;

  private NormalBiomes(BiomeSource biomes) {
    this.biomes = biomes;
  }

  @Override
  protected MapCodec<? extends BiomeSource> codec() {
    return CODEC;
  }

  @Override
  protected Stream<Holder<Biome>> collectPossibleBiomes() {
    return biomes.possibleBiomes().stream();
  }

  @Override
  public NoiseBiomeResolver createResolver(Climate.Sampler climate) {
    return biomes.createResolver(climate);
  }

  @Override
  public NoiseBiomeResolver createResolverForChunk(
      Climate.Sampler climate, int x, int y, int z, int width, int height, int depth) {
    return biomes.createResolverForChunk(climate, x, y, z, width, height, depth);
  }

  @Override
  public void addDebugInfo(
      BiConsumer<String, String> lines, BlockPos at, Climate.Sampler climate) {
    biomes.addDebugInfo(lines, at, climate);
  }
}
