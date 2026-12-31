package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.LoadException.Reason;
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
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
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
  private static final int CLOSES_EVERY = 100;
  static final int TELLS_EVERY = 5;

  /** Follows a visit. */
  interface Watcher {
    /** How the building of the city is going. */
    default void hears(ServerPlayer player, CityLoader.Step step) {
      player.sendOverlayMessage(Component.literal(step.says()));
    }

    /** Called where the player is when it is over, which is where they were if it failed. */
    default void ended(ServerPlayer player) {}
  }

  private CityTravel() {}

  /**
   * Builds the repo's city as it is now and sends the player there. If others are in it they are
   * joined instead, so nothing changes around them.
   */
  static void visit(ServerPlayer player, RepoAddress repo) {
    visit(player, repo, new Watcher() {});
  }

  static void visit(ServerPlayer player, RepoAddress repo, Watcher watcher) {
    MinecraftServer server = player.level().getServer();
    UUID id = player.getUUID();
    find(server, repo)
        .thenAcceptAsync(
            saved ->
                withPlayer(
                    server,
                    id,
                    p -> {
                      if (saved.isEmpty() || !othersIn(p, saved.get())) {
                        build(p, repo, saved, watcher);
                        return;
                      }
                      enter(p, saved.get());
                      watcher.ended(p);
                    }),
            server)
        .exceptionally(
            failure -> {
              withPlayer(
                  server,
                  id,
                  p -> {
                    p.sendSystemMessage(says(reason(repo, failure)));
                    watcher.ended(p);
                  });
              return null;
            });
  }

  /** Builds the city a player is in again, and takes everyone there along. */
  static void rebuild(ServerPlayer player) {
    CityStore cities = CodeCityMod.services(player.level().getServer()).cities();
    Optional<CityStore.Entry> here =
        inCity(player)
            ? cities.entry(CityWorlds.number(player.level().dimension()))
            : Optional.empty();
    if (here.isEmpty()) player.sendSystemMessage(says("You're not in a city"));
    else
      cities
          .city(here.get().number())
          .ifPresentOrElse(
              city -> build(player, city.repo(), here, new Watcher() {}),
              () -> player.sendSystemMessage(says("This city can't be read. Visit its repo again")));
  }

  private static boolean othersIn(ServerPlayer player, CityStore.Entry city) {
    ServerLevel level = player.level().getServer().getLevel(CityWorlds.key(city));
    return level != null && level.players().stream().anyMatch(p -> p != player);
  }

  /** @param saved the city as it was, for when it can't be built now */
  private static void build(
      ServerPlayer player, RepoAddress repo, Optional<CityStore.Entry> saved, Watcher watcher) {
    MinecraftServer server = player.level().getServer();
    UUID id = player.getUUID();
    load(server, repo, id, watcher)
        .whenCompleteAsync(
            (entry, failure) -> {
              if (failure == null) moveIn(server, entry, id);
              withPlayer(
                  server,
                  id,
                  p -> {
                    if (failure == null) {
                      // The last step would stay on the screen for a while.
                      p.sendOverlayMessage(Component.empty());
                      enter(p, entry);
                    }
                    else failed(p, repo, failure, saved);
                    watcher.ended(p);
                  });
            },
            server);
  }

  /** Takes everyone in the city as it was to the new one. */
  private static void moveIn(MinecraftServer server, CityStore.Entry city, UUID builder) {
    CityWorlds worlds = CodeCityMod.services(server).worlds();
    for (ServerLevel old : worlds.older(city))
      for (ServerPlayer p : List.copyOf(old.players())) {
        if (p.getUUID().equals(builder)) continue;
        p.sendSystemMessage(says(city.name() + " was built again"));
        enter(p, city);
      }
  }

  private static void failed(
      ServerPlayer player, RepoAddress repo, Throwable failure, Optional<CityStore.Entry> saved) {
    String why = reason(repo, failure);
    boolean busy = cause(failure) instanceof LoadException e && e.reason() == Reason.BUSY;
    if (saved.isEmpty() || busy) {
      player.sendSystemMessage(says(why));
      return;
    }
    player.sendSystemMessage(says(why + ". This is the city as it was last built"));
    ResourceKey<Level> world = CityWorlds.key(saved.get());
    if (!player.level().dimension().equals(world)) enter(player, saved.get());
  }

  private static Component says(String text) {
    return Component.literal(text);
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
      MinecraftServer server, RepoAddress repo, UUID player, Watcher watcher) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    return services
        .loader()
        .load(
            repo,
            player,
            step -> withPlayer(server, player, p -> watcher.hears(p, step)))
        .thenApplyAsync(loaded -> save(services.cities(), loaded), Util.ioPool());
  }

  private static CityStore.Entry save(CityStore cities, CityLoader.Loaded loaded) {
    try {
      return cities.save(loaded);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static Throwable cause(Throwable failure) {
    return failure instanceof CompletionException ? failure.getCause() : failure;
  }

  private static String reason(RepoAddress repo, Throwable failure) {
    Throwable cause = cause(failure);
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

  /** Someone alone hears it only once, when the last of the others has left. */
  private static void tellFriends(ServerPlayer player, CodeCityMod.Services services) {
    FriendsSent friends = inCity(player) ? FriendsSent.to(player) : new FriendsSent(List.of());
    boolean any = !friends.friends().isEmpty();
    boolean had =
        any
            ? !services.accompanied().add(player.getUUID())
            : services.accompanied().remove(player.getUUID());
    if (!any && !had) return;
    if (ServerPlayNetworking.canSend(player, FriendsSent.TYPE))
      ServerPlayNetworking.send(player, friends);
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
    CityGuests.joined(player);
  }

  static void tick(MinecraftServer server) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    if (server.getTickCount() % CLOSES_EVERY == 0) services.worlds().closeLeft();
    for (ServerLevel level : server.getAllLevels())
      if (CityWorlds.isCity(level.dimension())) {
        services.bats().tick(level);
        services.rides().tick(level);
      }
    for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
      if (player.isDeadOrDying()) continue;
      if (services.stranded().remove(player.getUUID())) sendHome(player);
      // Checked here because there are many ways out: dying, commands, other mods' portals.
      services.travel().setInCity(player.getUUID(), inCity(player));
      CityGuests.tick(player);
      StreetPace.tick(player);
      if (server.getTickCount() % TELLS_EVERY == 0) tellFriends(player, services);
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
    if (world == services.shown().put(player.getUUID(), world)) return;
    if (!inCity(player)) {
      if (SettingsLoader.citiesAreApart()) CityMaps.takeBack(player, null);
      return;
    }
    CityMaps.takeBack(player, CityMaps.id(world));
    int number = CityWorlds.number(world);
    var found =
        CompletableFuture.supplyAsync(() -> services.worlds().city(world), Util.ioPool());
    // The map is already in view on arrival, so it doesn't wait for anything else.
    var map = found.thenApplyAsync(f -> f.map(city -> CityMaps.of(world, city)), Util.ioPool());
    whenIn(
        player, "map", map, m -> m,
        (p, m) -> {
          send(p, m);
          var seen = services.explored().squares(p.getUUID(), number);
          send(p, new ExploredSent(world, seen, false));
          if (SettingsLoader.givesMap()) CityMaps.give(p, m.id(), m.map().name());
        });
    whenIn(
        player, "icons", found, city -> CityIcons.of(world, city), CityTravel::send);
    whenIn(
        player, "forest", found, city -> CityForest.of(world, city), CityTravel::send);
    whenIn(
        player, "discoveries", found, Discoveries::of,
        (p, there) -> services.discoveries().put(world, there));
    whenIn(
        player, "map's picture", map, m -> CityMaps.picture(m.map()),
        (p, picture) -> CityMaps.save(p, world, picture));
  }

  /** Works something out about the player's city, off the game's thread, and then hands it over. */
  private static <S, T> void whenIn(
      ServerPlayer player, String what, CompletableFuture<Optional<S>> found, Function<S, T> of,
      BiConsumer<ServerPlayer, T> then) {
    ServerLevel level = player.level();
    ResourceKey<Level> world = level.dimension();
    found
        .thenApplyAsync(city -> city.map(of), Util.ioPool())
        .thenAccept(
            made ->
                made.ifPresent(
                    all ->
                        withPlayer(
                            level.getServer(), player.getUUID(),
                            p -> {
                              if (p.level().dimension() == world) then.accept(p, all);
                            })))
        .exceptionally(
            e -> {
              CodeCityMod.LOG.error("No {} for {}", what, world.identifier(), e);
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
