package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.render.ChunkRenderer;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.store.CityStore;
import io.codecity.core.style.SampleStreet;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * Gives every saved city its own world, {@code codecity:city/<number>}, and the street for trying
 * out building styles another, {@code codecity:sample}.
 */
public final class CityWorlds {
  // Must match data/codecity/dimension_type/city.json.
  static final int MIN_Y = -128;
  static final int HEIGHT = 1024;
  /** How far paving reaches past streets and buildings, in blocks. */
  static final int PAVING = 6;

  private static final String PATH = "city/";
  private static final Identifier CITY = CodeCityMod.id("city");
  public static final ResourceKey<DimensionType> TYPE =
      ResourceKey.create(Registries.DIMENSION_TYPE, CITY);
  private static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, CITY);

  static final ResourceKey<Level> SAMPLE =
      ResourceKey.create(Registries.DIMENSION, CodeCityMod.id("sample"));

  private final MinecraftServer server;
  private final CityStore cities;

  CityWorlds(MinecraftServer server, CityStore cities) {
    this.server = server;
    this.cities = cities;
  }

  static ResourceKey<Level> key(int number) {
    return ResourceKey.create(Registries.DIMENSION, CodeCityMod.id(PATH + number));
  }

  public static boolean isCity(ResourceKey<Level> world) {
    Identifier id = world.identifier();
    return world == SAMPLE
        || id.getNamespace().equals(CodeCityMod.ID) && id.getPath().startsWith(PATH);
  }

  /**
   * Opens every saved city's world. Minecraft sends a returning player to the overworld if theirs
   * isn't open yet, so this runs before anyone can join.
   */
  void openAll() {
    cities.list().forEach(this::open);
  }

  public ServerLevel open(CityStore.Entry entry) {
    return open(key(entry.number()), renderer(entry.number()));
  }

  /** What stands in a world. Reads a saved city if nobody has yet, which can take a while. */
  Optional<City> city(ResourceKey<Level> world) {
    if (world == SAMPLE) return Optional.of(SampleStreet.city());
    if (!isCity(world)) return Optional.empty();
    return cities.city(Integer.parseInt(world.identifier().getPath().substring(PATH.length())));
  }

  ServerLevel openSample() {
    return open(SAMPLE, () -> Optional.of(SampleStreet.renderer()));
  }

  /** Deletes the sample street, so a new version of the mod never shows the last one's. */
  static void clearSample(LevelStorageSource.LevelStorageAccess storage) throws IOException {
    Path dir = storage.getDimensionPath(SAMPLE);
    if (!Files.exists(dir)) return;
    try (Stream<Path> found = Files.walk(dir)) {
      for (Path p : found.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
    }
  }

  /** The world, made the way Minecraft makes its own extra dimensions if it isn't open. */
  private ServerLevel open(
      ResourceKey<Level> key, Supplier<? extends Optional<? extends ChunkRenderer>> renderer) {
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
            new LevelStem(
                holder(TYPE), new CityChunkGenerator(holder(BIOME), renderer)),
            List.of(),
            false);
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

  /** The saved city's renderer, made on first use and again whenever the city changes. */
  private Supplier<Optional<CityRenderer>> renderer(int number) {
    return new Supplier<>() {
      private City drawn;
      private CityRenderer renderer;

      @Override
      public synchronized Optional<CityRenderer> get() {
        Optional<City> city = cities.city(number);
        if (city.isEmpty()) return Optional.empty();
        if (city.get() != drawn) {
          renderer = new CityRenderer(city.get(), PAVING);
          drawn = city.get();
        }
        return Optional.of(renderer);
      }
    };
  }
}
