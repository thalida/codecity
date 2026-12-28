package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.codecity.core.store.TravelStore.Place;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Takes players into cities and home again. */
public final class CityTravel {
  /** How far in from the plaza's back edge players arrive, leaving room for what's behind them. */
  private static final double FROM_BACK = 2.5;
  private static final float EAST = -90;
  private static final float NORTH = 180;

  /** Where people arrive, and which way they look. */
  record Arrival(Vec3 at, float yaw) {}
  private static final double FALLEN_BELOW = -100;
  /** In ticks. */
  private static final int EXPLORES_EVERY = 5;

  private CityTravel() {}

  /** Sends the player to the repo's city, loading it first if nobody has visited it before. */
  static void visit(ServerPlayer player, RepoAddress repo) {
    MinecraftServer server = player.level().getServer();
    UUID id = player.getUUID();
    find(server, repo)
        .thenCompose(
            saved ->
                saved.isPresent()
                    ? CompletableFuture.completedFuture(saved.get())
                    : load(server, repo, id))
        .whenComplete(
            (entry, failure) ->
                withPlayer(
                    server,
                    id,
                    p -> {
                      if (failure == null) enter(p, entry);
                      else p.sendSystemMessage(Component.literal(reason(repo, failure)));
                    }));
  }

  /** The city if it's saved and can be read. Off the game's thread, since a big one takes a while. */
  private static CompletableFuture<Optional<CityStore.Entry>> find(
      MinecraftServer server, RepoAddress repo) {
    CityStore cities = CodeCityMod.services(server).cities();
    return CompletableFuture.supplyAsync(() -> readable(cities, repo), Util.ioPool());
  }

  private static Optional<CityStore.Entry> readable(CityStore cities, RepoAddress repo) {
    return cities.find(repo).filter(e -> cities.city(e.number()).isPresent());
  }

  private static CompletableFuture<CityStore.Entry> load(
      MinecraftServer server, RepoAddress repo, UUID player) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    return services
        .loader()
        .load(
            repo,
            player,
            status ->
                withPlayer(server, player, p -> p.sendOverlayMessage(Component.literal(status))))
        .thenApplyAsync(loaded -> save(services.cities(), loaded), Util.ioPool());
  }

  /** Saves a city once, however many players were waiting for it. */
  private static CityStore.Entry save(CityStore cities, CityLoader.Loaded loaded) {
    synchronized (cities) {
      return readable(cities, loaded.city().repo())
          .orElseGet(
              () -> {
                try {
                  return cities.save(loaded);
                } catch (IOException e) {
                  throw new UncheckedIOException(e);
                }
              });
    }
  }

  private static String reason(RepoAddress repo, Throwable failure) {
    Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
    if (cause instanceof LoadException e) {
      if (e.getCause() != null) CodeCityMod.LOG.warn("Can't load {}", repo.key(), e);
      return e.getMessage();
    }
    CodeCityMod.LOG.error("Can't open {}", repo.key(), cause);
    return cause instanceof UncheckedIOException
        ? "The city couldn't be saved. The server's log says why"
        : "Something went wrong. The server's log says why";
  }

  /** Runs on the game's thread, if the player is still here. */
  private static void withPlayer(MinecraftServer server, UUID id, Consumer<ServerPlayer> action) {
    server.execute(
        () -> {
          ServerPlayer player = server.getPlayerList().getPlayer(id);
          if (player != null) action.accept(player);
        });
  }

  /** Moves the player to the city's plaza, remembering where they came from. */
  public static void enter(ServerPlayer player, CityStore.Entry entry) {
    if (player.isDeadOrDying()) {
      player.sendSystemMessage(Component.literal(entry.name() + " is ready to visit"));
      return;
    }
    enter(player, CodeCityMod.services(player.level().getServer()).worlds().open(entry));
  }

  static void enter(ServerPlayer player, ServerLevel city) {
    if (!inCity(player)) {
      CodeCityMod.services(player.level().getServer())
          .travel()
          .setHome(player.getUUID(), here(player));
    }
    Arrival start = arrival(city);
    move(player, city, start.at, start.yaw, 0);
  }

  /** On the plaza, looking down the main street. A city too damaged to read has nothing there. */
  static Arrival arrival(ServerLevel city) {
    return CodeCityMod.services(city.getServer())
        .cities()
        .city(CityWorlds.number(city.dimension()))
        .map(CityTravel::arrival)
        .orElse(new Arrival(new Vec3(0.5, 1, FROM_BACK), NORTH));
  }

  private static Arrival arrival(City city) {
    // Cities saved before the main street ran north still have theirs running east.
    boolean east = city.streets().stream().anyMatch(s -> s.root() && s.axis() == Axis.X);
    return east
        ? new Arrival(new Vec3(city.plaza().minX() + FROM_BACK, 1, 0.5), EAST)
        : new Arrival(new Vec3(0.5, 1, city.plaza().maxZ() - FROM_BACK), NORTH);
  }

  private static Place here(ServerPlayer p) {
    return new Place(
        p.level().dimension().identifier().toString(),
        p.getX(),
        p.getY(),
        p.getZ(),
        p.getYRot(),
        p.getXRot());
  }

  /** Back to where the player last entered CodeCity from, or to their respawn point. */
  public static void goHome(ServerPlayer player) {
    if (!inCity(player)) {
      player.sendSystemMessage(Component.literal("You're not in a city"));
      return;
    }
    sendHome(player);
  }

  private static void sendHome(ServerPlayer player) {
    MinecraftServer server = player.level().getServer();
    CodeCityMod.Services services = CodeCityMod.services(server);
    Optional<Place> home = services.travel().home(player.getUUID());
    ServerLevel level = home.map(h -> world(server, h.dimension())).orElse(null);
    if (level == null) {
      player.resetFallDistance();
      player.teleport(
          player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING));
    } else {
      Place h = home.get();
      move(player, level, new Vec3(h.x(), h.y(), h.z()), h.yaw(), h.pitch());
    }
    services.travel().clearHome(player.getUUID());
    services.travel().setInCity(player.getUUID(), false);
  }

  private static ServerLevel world(MinecraftServer server, String dimension) {
    Identifier id = Identifier.tryParse(dimension);
    return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
  }

  private static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw, float pitch) {
    p.resetFallDistance();
    p.teleport(
        new TeleportTransition(to, at, Vec3.ZERO, yaw, pitch, TeleportTransition.DO_NOTHING));
  }

  /**
   * Minecraft puts a player whose city is missing in the overworld at the same coordinates, which is
   * often inside stone. They go home at the end of the tick, once they have fully joined.
   */
  static void joined(ServerPlayer player) {
    CodeCityMod.Services services = CodeCityMod.services(player.level().getServer());
    services.shown().remove(player.getUUID());
    if (services.travel().inCity(player.getUUID()) && !inCity(player)) {
      services.stranded().add(player.getUUID());
    }
  }

  static void tick(MinecraftServer server) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
      if (player.isDeadOrDying()) continue;
      if (services.stranded().remove(player.getUUID())) sendHome(player);
      // Checked here because there are many ways out: dying, commands, other mods' portals.
      services.travel().setInCity(player.getUUID(), inCity(player));
      showCity(player, services);
      if (server.getTickCount() % EXPLORES_EVERY == 0) explore(player, services);
      // Back to the plaza, long before the void would hurt them.
      if (player.getY() < FALLEN_BELOW && inCity(player)) {
        Arrival start = arrival(player.level());
        move(player, player.level(), start.at, start.yaw, 0);
      }
    }
  }

  /** Fills in the map around the player. */
  private static void explore(ServerPlayer player, CodeCityMod.Services services) {
    if (!inCity(player)) return;
    ResourceKey<Level> world = player.level().dimension();
    List<Long> found =
        services
            .explored()
            .visit(
                player.getUUID(), CityWorlds.number(world), player.getX(), player.getZ(),
                SettingsLoader.mapReveal());
    if (!found.isEmpty()) send(player, new ExploredSent(world, found, true));
    Discoveries there = services.discoveries().get(world);
    if (there != null) Safely.run("Discoveries", () -> there.look(player, services));
  }

  /** Gives the player's game the city's icons and map, once each time they come to it. */
  private static void showCity(ServerPlayer player, CodeCityMod.Services services) {
    ResourceKey<Level> world = player.level().dimension();
    if (world == services.shown().put(player.getUUID(), world) || !inCity(player)) return;
    int number = CityWorlds.number(world);
    CompletableFuture.supplyAsync(() -> services.worlds().city(world), Util.ioPool())
        .thenAccept(
            found ->
                found.ifPresent(
                    city -> {
                      CityIcons icons = CityIcons.of(world, city);
                      CityMapSent map = CityMaps.of(world, city);
                      byte[] picture = CityMaps.picture(map.map());
                      Discoveries there = Discoveries.of(city);
                      withPlayer(
                          services.server(),
                          player.getUUID(),
                          p -> {
                            if (p.level().dimension() != world) return;
                            services.discoveries().put(world, there);
                            send(p, icons);
                            send(p, map);
                            var seen = services.explored().squares(p.getUUID(), number);
                            send(p, new ExploredSent(world, seen, false));
                            CityMaps.save(p, map, picture);
                            if (SettingsLoader.givesMap())
                              CityMaps.give(p, map.id(), city.city().name());
                          });
                    }))
        .exceptionally(
            e -> {
              CodeCityMod.LOG.error("No icons or map for {}", world.identifier(), e);
              return null;
            });
  }

  private static void send(ServerPlayer player, CustomPacketPayload news) {
    if (ServerPlayNetworking.canSend(player, news.type())) ServerPlayNetworking.send(player, news);
  }

  private static boolean inCity(ServerPlayer player) {
    return CityWorlds.isCity(player.level().dimension());
  }
}
