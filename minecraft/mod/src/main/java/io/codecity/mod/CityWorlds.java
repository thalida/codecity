package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;

/** Gives every saved city its own world, {@code codecity:city/<number>}. */
public final class CityWorlds {
  // Must match data/codecity/dimension_type/city.json.
  static final int MIN_Y = -128;
  static final int HEIGHT = 1024;

  private static final String PATH = "city/";
  private static final Identifier CITY = CodeCityMod.id("city");
  public static final ResourceKey<DimensionType> TYPE =
      ResourceKey.create(Registries.DIMENSION_TYPE, CITY);
  private static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, CITY);

  private final MinecraftServer server;
  private final CityStore cities;
  private final Packs packs;
  private final Builder builder;
  private final Map<Integer, Supplier<Optional<CityDrawing>>> drawings = new ConcurrentHashMap<>();

  CityWorlds(MinecraftServer server, CityStore cities) {
    this.server = server;
    this.cities = cities;
    HolderGetter<Block> blocks = server.registryAccess().lookupOrThrow(Registries.BLOCK);
    packs = Packs.read(server.getResourceManager(), blocks);
    builder = new Builder(blocks);
  }

  static ResourceKey<Level> key(int number) {
    return ResourceKey.create(Registries.DIMENSION, CodeCityMod.id(PATH + number));
  }

  public static boolean isCity(ResourceKey<Level> world) {
    Identifier id = world.identifier();
    return id.getNamespace().equals(CodeCityMod.ID) && id.getPath().startsWith(PATH);
  }

  /**
   * Opens every saved city's world. Minecraft sends a returning player to the overworld if theirs
   * isn't open yet, so this runs before anyone can join.
   */
  void openAll() {
    cities.list().forEach(this::open);
  }

  public ServerLevel open(CityStore.Entry entry) {
    return open(key(entry.number()), drawing(entry.number()));
  }

  static int number(ResourceKey<Level> world) {
    return Integer.parseInt(world.identifier().getPath().substring(PATH.length()));
  }

  /** What stands in a world. Reads a saved city if nobody has yet, which can take a while. */
  Optional<CityDrawing> city(ResourceKey<Level> world) {
    if (!isCity(world)) return Optional.empty();
    return drawing(number(world)).get();
  }

  /** The world, made the way Minecraft makes its own extra dimensions if it isn't open. */
  private ServerLevel open(ResourceKey<Level> key, Supplier<Optional<CityDrawing>> city) {
    if (!server.isSameThread()) throw new IllegalStateException("Not on the server's thread");
    ServerLevel open = server.getLevel(key);
    if (open != null) return open;

    MinecraftServerAccessor access = (MinecraftServerAccessor) server;
    ServerLevel level =
        new ServerLevel(
            server,
            access.codecity$executor(),
            access.codecity$storage(),
            new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()),
            key,
            new LevelStem(holder(TYPE), new CityChunkGenerator(holder(BIOME), city)),
            List.of(),
            false) {
          /** Without the slow changes, like grass spreading, that would undo how a file looks. */
          @Override
          public void tickChunk(LevelChunk chunk, int tickSpeed) {
            super.tickChunk(chunk, 0);
          }

          /** Whoever or whatever asks: doors may open, but nothing is broken or built. */
          @Override
          public boolean setBlock(BlockPos at, BlockState state, int flags, int more) {
            return state.is(getBlockState(at).getBlock()) && super.setBlock(at, state, flags, more);
          }

          @Override
          public void explode(
              Entity by, DamageSource how, ExplosionDamageCalculator damage, double x, double y,
              double z, float size, boolean fire, ExplosionInteraction blocks, ParticleOptions small,
              ParticleOptions large, WeightedList<ExplosionParticleInfo> dust,
              Holder<SoundEvent> sound) {
            super.explode(
                by, how, damage, x, y, z, size, false, ExplosionInteraction.NONE, small, large, dust,
                sound);
          }
        };
    level.getWorldBorder().setAbsoluteMaxSize(server.getAbsoluteMaxWorldSize());
    server.getPlayerList().addWorldborderListener(level);

    // A new map rather than a change to the old one, which may be being looped over.
    Map<ResourceKey<Level>, ServerLevel> levels = new LinkedHashMap<>(access.codecity$levels());
    levels.put(key, level);
    access.codecity$setLevels(levels);
    ServerLevelEvents.LOAD.invoker().onLevelLoad(server, level);
    return level;
  }

  private <T> Holder<T> holder(ResourceKey<T> key) {
    return server.registryAccess().getOrThrow(key);
  }

  /** The saved city's drawing, made on first use and again whenever the city changes. */
  private Supplier<Optional<CityDrawing>> drawing(int number) {
    return drawings.computeIfAbsent(
        number,
        n ->
            new Supplier<>() {
              private CityDrawing drawn;

              @Override
              public synchronized Optional<CityDrawing> get() {
                Optional<City> city = cities.city(n);
                if (city.isEmpty()) return Optional.empty();
                if (drawn == null || city.get() != drawn.city())
                  drawn = CityDrawing.of(city.get(), packs, builder);
                return Optional.of(drawn);
              }
            });
  }
}
