package io.codecity.mod;

import io.codecity.core.city.CityLoader;
import io.codecity.core.city.Styles;
import io.codecity.core.client.CodeCityClient;
import io.codecity.core.store.CityStore;
import io.codecity.core.store.ExploredStore;
import io.codecity.mod.pack.Packs;
import java.net.URI;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CodeCityMod implements ModInitializer {
  static final String ID = "codecity";
  static final Logger LOG = LoggerFactory.getLogger("CodeCity");
  private static final int LOADS_AT_ONCE = 2;

  /** Everything that lives as long as one server does. */
  public record Services(
      MinecraftServer server,
      CityStore cities,
      ExploredStore explored,
      ExploredStore walked,
      CityLoader loader,
      CityWorlds worlds,
      Packs packs,
      Map<UUID, CityTravel.Trip> going,
      Map<UUID, ResourceKey<Level>> was,
      Map<UUID, ResourceKey<Level>> shown,
      Map<ResourceKey<Level>, Discoveries> discoveries,
      CityBats bats,
      Set<UUID> accompanied) {}

  private static volatile Services services;

  static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(ID, path);
  }

  public static Services services(MinecraftServer server) {
    Services now = services;
    // In singleplayer, late work for one world could otherwise land in the next one opened.
    if (now == null || now.server != server) throw new IllegalStateException("CodeCity isn't running on " + server);
    return now;
  }

  @Override
  public void onInitialize() {
    WildPlants.register();
    CityGuests.register();
    CityTravel.register();
    Atlas.register();
    MapTravel.register();
    MapRoom.register();
    CityPictures.register();
    Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("city"), CityChunkGenerator.CODEC);
    Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("lobby"), CityChunkGenerator.LOBBY);
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(CityIcons.TYPE, CityIcons.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(CityForest.TYPE, CityForest.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(CityMapSent.TYPE, CityMapSent.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(ExploredSent.TYPE, ExploredSent.CODEC, CityIcons.MOST_BYTES);
    ServerLifecycleEvents.SERVER_STARTING.register(server -> services = start(server));
    ServerLifecycleEvents.SERVER_STARTED.register(server -> {
          services(server).worlds().openLeft();
          WorldRules.started(server);
        });
    ServerLifecycleEvents.SERVER_STOPPING.register(
        server -> {
          services(server).loader().close();
          services(server).cities().close();
          services(server).explored().save();
          services(server).walked().save();
        });
    ServerLifecycleEvents.AFTER_SAVE.register(
        (server, flush, force) -> {
          services(server).explored().save();
          services(server).walked().save();
        });
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> services = null);
    ServerTickEvents.END_SERVER_TICK.register(CityTravel::tick);
    ServerEntityEvents.ENTITY_LOAD.register(
        (entity, level) -> {
          if (entity instanceof ServerPlayer)
            services(level.getServer()).worlds().entered(level);
          else services(level.getServer()).bats().loaded(entity);
          if (entity instanceof Cat cat && CityWorlds.isLobby(level))
            LobbyCats.loaded(cat, services(level.getServer()).worlds().lobby().city().plaza());
        });
    PayloadTypeRegistry.clientboundPlay().register(FriendsSent.TYPE, FriendsSent.CODEC);
    ServerPlayConnectionEvents.JOIN.register(
        (connection, sender, server) -> CityTravel.joined(connection.getPlayer()));
  }

  /** Where a bat that picked this spot flies. Only those that live at a building fly elsewhere. */
  public static BlockPos batFliesTo(Bat bat, ServerLevel level, BlockPos picked) {
    return CityWorlds.isCity(level.dimension())
        ? services(level.getServer()).bats().around(bat, picked)
        : picked;
  }

  /** What stands in the lobby of the world that is open. */
  static Optional<CityDrawing> lobby() {
    Services now = services;
    return now == null ? Optional.empty() : Optional.of(now.worlds.lobby());
  }

  static CodeCityClient codeCity() {
    // For trying a CodeCity server running on your own computer.
    String server = System.getProperty("codecity.server", CodeCityClient.DEFAULT_SERVER.toString());
    return CodeCityClient.connectingTo(URI.create(server));
  }

  private static Services start(MinecraftServer server) {
    Path dir = server.getWorldPath(LevelResource.ROOT).resolve(ID);
    Packs packs =
        Packs.read(
            server.getResourceManager(), server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Styles styles = new Styles(packs.eras(), city -> CityStreets.gateDepths(city, packs));
    CityStore cities = new CityStore(dir, styles);
    return new Services(
        server,
        cities,
        new ExploredStore(dir, "explored"),
        new ExploredStore(dir, "walked"),
        new CityLoader(codeCity(), LOADS_AT_ONCE, styles),
        new CityWorlds(server, cities, packs),
        packs,
        new HashMap<>(),
        new HashMap<>(),
        new HashMap<>(),
        new HashMap<>(),
        new CityBats(),
        new HashSet<>());
  }
}
