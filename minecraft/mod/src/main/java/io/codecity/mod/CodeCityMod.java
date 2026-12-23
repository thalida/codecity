package io.codecity.mod;

import io.codecity.core.city.CityLoader;
import io.codecity.core.client.CodeCityClient;
import io.codecity.core.store.CityStore;
import io.codecity.core.store.TravelStore;
import java.net.URI;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CodeCityMod implements ModInitializer {
  static final String ID = "codecity";
  static final Logger LOG = LoggerFactory.getLogger("CodeCity");
  private static final int LOADS_AT_ONCE = 2;

  /** Everything that lives as long as one server does. */
  public record Services(
      CityStore cities, TravelStore travel, CityLoader loader, CityWorlds worlds) {}

  private static volatile Services services;

  static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(ID, path);
  }

  public static Services services(MinecraftServer server) {
    Services now = services;
    if (now == null) throw new IllegalStateException("CodeCity isn't running on " + server);
    return now;
  }

  @Override
  public void onInitialize() {
    Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("city"), CityChunkGenerator.CODEC);
    ServerLifecycleEvents.SERVER_STARTING.register(server -> services = start(server));
    ServerLifecycleEvents.SERVER_STARTED.register(server -> services(server).worlds().openAll());
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> services(server).loader().close());
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> services = null);
    ServerTickEvents.END_SERVER_TICK.register(CityTravel::catchFallers);
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registries, environment) -> CodeCityCommands.register(dispatcher));
  }

  private static Services start(MinecraftServer server) {
    Path dir = server.getWorldPath(LevelResource.ROOT).resolve(ID);
    CityStore cities = new CityStore(dir);
    // For trying a CodeCity server running on your own computer.
    URI codeCity =
        URI.create(
            System.getProperty("codecity.server", CodeCityClient.DEFAULT_SERVER.toString()));
    return new Services(
        cities,
        new TravelStore(dir),
        new CityLoader(CodeCityClient.connectingTo(codeCity), LOADS_AT_ONCE),
        new CityWorlds(server, cities));
  }
}
