package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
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

/** Gives every saved city its own world, {@code codecity:city/<number>}. */
public final class CityWorlds {
  // Must match data/codecity/dimension_type/city.json.
  static final int MIN_Y = -128;
  static final int HEIGHT = 1024;
  /** How far paving reaches past streets and buildings, in blocks. */
  static final int PAVING = 6;

  private static final String PATH = "city/";
  private static final Identifier CITY = CodeCityMod.id("city");
  private static final ResourceKey<DimensionType> TYPE =
      ResourceKey.create(Registries.DIMENSION_TYPE, CITY);
  private static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, CITY);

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
    return id.getNamespace().equals(CodeCityMod.ID) && id.getPath().startsWith(PATH);
  }

  /**
   * Opens every saved city's world. Minecraft sends a returning player to the overworld if theirs
   * isn't open yet, so this runs before anyone can join.
   */
  void openAll() {
    cities.list().forEach(this::open);
  }

  /** The city's world, made the way Minecraft makes its own extra dimensions if it isn't open. */
  public ServerLevel open(CityStore.Entry entry) {
    if (!server.isSameThread()) throw new IllegalStateException("Not on the server's thread");
    ResourceKey<Level> key = key(entry.number());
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
                holder(TYPE), new CityChunkGenerator(holder(BIOME), renderer(entry.number()))),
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
