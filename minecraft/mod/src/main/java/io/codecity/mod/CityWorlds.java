package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import org.apache.commons.io.FileUtils;

/**
 * Gives every saved city its own world, {@code codecity:city/<number>}. One that was built again has
 * a new world with {@code -<build>} after that, since half of the old one may be explored.
 */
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
  /** The open worlds someone has been in, as one just opened is still waiting for its visitor. */
  private final Set<ResourceKey<Level>> visited = new HashSet<>();

  CityWorlds(MinecraftServer server, CityStore cities, Packs packs) {
    this.server = server;
    this.cities = cities;
    this.packs = packs;
    builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
  }

  static ResourceKey<Level> key(CityStore.Entry city) {
    String build = city.build() == 0 ? "" : "-" + city.build();
    return ResourceKey.create(Registries.DIMENSION, CodeCityMod.id(PATH + city.number() + build));
  }

  public static boolean isCity(ResourceKey<Level> world) {
    Identifier id = world.identifier();
    return id.getNamespace().equals(CodeCityMod.ID) && id.getPath().startsWith(PATH);
  }

  /**
   * Opens the worlds someone was still in when the game stopped, and deletes what else is left.
   * Minecraft sends a returning player to the overworld if theirs isn't open yet, so this runs
   * before anyone can join.
   */
  void openLeft() {
    Set<Path> kept = new HashSet<>();
    for (CityStore.Entry city : cities.list()) {
      Path folder = folder(key(city));
      if (!Files.isDirectory(folder)) continue;
      open(city);
      kept.add(folder);
    }
    Path all = folder(ResourceKey.create(Registries.DIMENSION, CodeCityMod.id(PATH + 0))).getParent();
    if (!Files.isDirectory(all)) return;
    try (Stream<Path> found = Files.list(all)) {
      found.filter(p -> !kept.contains(p)).forEach(CityWorlds::delete);
    } catch (IOException e) {
      CodeCityMod.LOG.warn("Can't look for old city worlds in {}", all, e);
    }
  }

  private Path folder(ResourceKey<Level> world) {
    return ((MinecraftServerAccessor) server).codecity$storage().getDimensionPath(world);
  }

  private static void delete(Path folder) {
    try {
      if (Files.exists(folder)) FileUtils.deleteDirectory(folder.toFile());
    } catch (IOException e) {
      CodeCityMod.LOG.warn("Can't delete the old world {}", folder, e);
    }
  }

  /** The worlds of a city that was built again since, if any are still open. */
  List<ServerLevel> older(CityStore.Entry city) {
    List<ServerLevel> found = new ArrayList<>();
    for (ServerLevel level : server.getAllLevels()) {
      ResourceKey<Level> key = level.dimension();
      if (isCity(key) && number(key) == city.number() && !key.equals(key(city))) found.add(level);
    }
    return found;
  }

  /** Someone came in, however short they stay and whichever way they came. */
  void entered(ServerLevel level) {
    if (isCity(level.dimension())) visited.add(level.dimension());
  }

  /** Closes and deletes every city's world once the last one there has left. */
  void closeLeft() {
    for (ServerLevel level : List.copyOf(levels())) {
      ResourceKey<Level> key = level.dimension();
      if (!isCity(key)) continue;
      if (level.players().isEmpty()
          && visited.contains(key)
          && level.getChunkSource().getLoadedChunksCount() == 0) close(level);
    }
  }

  private Collection<ServerLevel> levels() {
    return ((MinecraftServerAccessor) server).codecity$levels().values();
  }

  private void close(ServerLevel level) {
    MinecraftServerAccessor access = (MinecraftServerAccessor) server;
    Map<ResourceKey<Level>, ServerLevel> levels = new LinkedHashMap<>(access.codecity$levels());
    levels.remove(level.dimension());
    ServerLevelEvents.UNLOAD.invoker().onLevelUnload(server, level);
    access.codecity$setLevels(levels);
    try {
      level.close();
    } catch (IOException e) {
      CodeCityMod.LOG.warn("Can't close {}", level.dimension().identifier(), e);
      return;
    }
    visited.remove(level.dimension());
    int number = number(level.dimension());
    if (levels().stream().noneMatch(l -> isCity(l.dimension()) && number(l.dimension()) == number)) {
      drawings.remove(number);
      cities.rest(number);
    }
    Path folder = folder(level.dimension());
    if (!Files.isDirectory(folder)) return;
    // Moved out of the way first, as the same city may open again before all of it is deleted.
    Path gone = folder.resolveSibling("left-" + UUID.randomUUID());
    try {
      Files.move(folder, gone);
    } catch (IOException e) {
      CodeCityMod.LOG.warn("Can't move the old world {}", folder, e);
      return;
    }
    Util.ioPool().execute(() -> delete(gone));
  }

  public ServerLevel open(CityStore.Entry entry) {
    return open(key(entry), drawing(entry.number()));
  }

  static int number(ResourceKey<Level> world) {
    return Integer.parseInt(world.identifier().getPath().substring(PATH.length()).split("-")[0]);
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

          /** Whoever asks: a fence may join its neighbor, but nothing breaks, opens or is built. */
          @Override
          public boolean setBlock(BlockPos at, BlockState state, int flags, int more) {
            BlockState is = getBlockState(at);
            return state.is(is.getBlock())
                && state
                    .getOptionalValue(BlockStateProperties.OPEN)
                    .equals(is.getOptionalValue(BlockStateProperties.OPEN))
                && super.setBlock(at, state, flags, more);
          }

          @Override
          public boolean addFreshEntity(Entity entity) {
            if (entity instanceof ItemEntity dropped && CityGuests.givesBack(dropped)) return false;
            return super.addFreshEntity(entity);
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
                  drawn = CityDrawing.of(city.get(), packs, builder, server.registryAccess());
                return Optional.of(drawn);
              }
            });
  }
}
