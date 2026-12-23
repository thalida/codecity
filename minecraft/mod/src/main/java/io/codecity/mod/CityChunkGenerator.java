package io.codecity.mod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.codecity.core.render.CityRenderer;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Fills a city's new chunks with whatever the renderer says belongs there. */
final class CityChunkGenerator extends ChunkGenerator {
  // Minecraft needs a registered codec to name the generator, but never saves one of these.
  static final MapCodec<CityChunkGenerator> CODEC =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome))
                  .apply(i, biome -> new CityChunkGenerator(biome, Optional::empty)));

  private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

  private final Holder<Biome> biome;
  private final Supplier<Optional<CityRenderer>> renderer;

  CityChunkGenerator(Holder<Biome> biome, Supplier<Optional<CityRenderer>> renderer) {
    super(new FixedBiomeSource(biome));
    this.biome = biome;
    this.renderer = renderer;
  }

  @Override
  protected MapCodec<? extends ChunkGenerator> codec() {
    return CODEC;
  }

  @Override
  public CompletableFuture<ChunkAccess> buildTerrain(
      ChunkAccess chunk,
      Blender blender,
      RandomState random,
      StructureManager structures,
      WorldGenRegion region,
      Set<Holder<Biome>> biomes) {
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    renderer
        .get()
        .ifPresent(
            r ->
                r.renderChunk(
                    chunk.getPos().x(),
                    chunk.getPos().z(),
                    (x, y, z, block) -> chunk.setBlockState(pos.set(x, y, z), state(block))));
    return CompletableFuture.completedFuture(chunk);
  }

  private static BlockState state(String name) {
    return STATES.computeIfAbsent(
        name,
        n ->
            BuiltInRegistries.BLOCK
                .getOptional(Identifier.parse(n))
                .orElseGet(
                    () -> {
                      CodeCityMod.LOG.error("No block called {}; using stone", n);
                      return Blocks.STONE;
                    })
                .defaultBlockState());
  }

  @Override
  public ChunkGeneratorStructureState createState(
      HolderLookup<StructureSet> structures, RandomState random, long seed) {
    return ChunkGeneratorStructureState.createForFlat(
        random, seed, getOrigin(random), biomeSource, Stream.empty());
  }

  @Override
  public NoiseColumn getBaseColumn(
      int x, int z, LevelHeightAccessor height, RandomState random) {
    return new NoiseColumn(height.getMinY(), 0);
  }

  @Override
  public void spawnOriginalMobs(WorldGenRegion region) {}

  @Override
  public void addDebugScreenInfo(
      BiConsumer<String, String> add, RandomState random, BlockPos feet, SamplerContext context) {}

  @Override
  public int getMinY() {
    return CityWorlds.MIN_Y;
  }

  @Override
  public int getGenDepth() {
    return CityWorlds.HEIGHT;
  }

  @Override
  public int getSeaLevel() {
    return CityWorlds.MIN_Y;
  }
}
