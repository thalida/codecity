package io.codecity.mod;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.WildLook;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** Fills a city's new chunks with whatever its drawing says belongs there. */
final class CityChunkGenerator extends ChunkGenerator {
  // Minecraft needs a registered codec to name the generator, but never saves one of these.
  static final MapCodec<CityChunkGenerator> CODEC =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome))
                  .apply(i, biome -> new CityChunkGenerator(biome, Optional::empty)));
  /** The lobby's, which a world is saved with. What stands there comes from the running game. */
  static final MapCodec<CityChunkGenerator> LOBBY =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome))
                  .apply(i, biome -> new CityChunkGenerator(biome, CodeCityMod::lobby, true)));

  private final Holder<Biome> biome;
  private final Supplier<Optional<CityDrawing>> city;
  private final boolean lobby;

  CityChunkGenerator(Holder<Biome> biome, Supplier<Optional<CityDrawing>> city) {
    this(biome, city, false);
  }

  private CityChunkGenerator(
      Holder<Biome> biome, Supplier<Optional<CityDrawing>> city, boolean lobby) {
    super(new FixedBiomeSource(biome));
    this.biome = biome;
    this.city = city;
    this.lobby = lobby;
  }

  Optional<CityDrawing> drawing() {
    return city.get();
  }

  /** The streets no farther than this from a chunk. */
  List<CityStreets.Entrance> streets(int chunkX, int chunkZ, double reach) {
    int x = (chunkX << 4) + 8;
    int z = (chunkZ << 4) + 8;
    return drawing().stream()
        .flatMap(c -> c.streets().entrances().stream())
        .filter(e -> e.street().street().base().distance(x, z) < reach + 12)
        .toList();
  }

  /** What everything by chance goes by here, whatever world it is in. */
  long seed() {
    return city.get().map(c -> c.city().seed()).orElse(0L);
  }

  WildLook wild() {
    return lobby ? SettingsLoader.lobbyWild() : SettingsLoader.wild();
  }

  /** How many blocks it is to the closest pond, or endless where none is near. */
  double pond(int x, int z) {
    return city.get().map(c -> c.ground().pond(x, z)).orElse(Double.POSITIVE_INFINITY);
  }

  /** Everything built near a chunk, for what grows around it. */
  Collection<BlockRect> built(int chunkX, int chunkZ, int reach) {
    return city.get().map(c -> c.ground().built(chunkX, chunkZ, reach)).orElse(Set.of());
  }

  @Override
  protected MapCodec<? extends ChunkGenerator> codec() {
    return lobby ? LOBBY : CODEC;
  }

  @Override
  public CompletableFuture<ChunkAccess> buildTerrain(
      ChunkAccess chunk,
      Blender blender,
      RandomState random,
      StructureManager structures,
      WorldGenRegion region,
      Set<Holder<Biome>> biomes) {
    int x = chunk.getPos().x();
    int z = chunk.getPos().z();
    Safely.make(
        "the part of a city at " + chunk.getPos(),
        () -> {
          city.get()
              .ifPresent(
                  c -> {
                    c.draw(x, z, (at, state) -> put(chunk, at, state));
                    CityPictures.put(chunk, c.pictures(x, z));
                    MapRoom.place(region, chunk.getPos(), c.city().plaza(), lobby);
                    MapRoom.sit(region, chunk.getPos(), c.ground().benches());
                  });
          return null;
        },
        null);
    return CompletableFuture.completedFuture(chunk);
  }

  private static void put(ChunkAccess chunk, BlockPos at, BlockState state) {
    chunk.setBlockState(at, state);
    if (joins(state.getBlock())) chunk.markPosForPostProcessing(at);
    chunk.removeBlockEntity(at);
    // A sign that says nothing works as a plain block, and live ones cost time in every frame.
    if (!state.hasBlockEntity() || state.getBlock() instanceof SignBlock) return;
    // How the game itself notes, while a chunk is being made, that a chest or barrel goes here.
    CompoundTag tag = new CompoundTag();
    tag.putString("id", "DUMMY");
    tag.putInt("x", at.getX());
    tag.putInt("y", at.getY());
    tag.putInt("z", at.getZ());
    chunk.setBlockEntityNbt(tag);
  }

  /** Blocks whose shape depends on what's beside them, which Minecraft works out later. */
  private static boolean joins(Block block) {
    return block instanceof CrossCollisionBlock
        || block instanceof WallBlock
        || block instanceof StairBlock;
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
