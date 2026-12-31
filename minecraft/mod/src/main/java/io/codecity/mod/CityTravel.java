package io.codecity.mod;

import com.mojang.serialization.Codec;
import io.codecity.core.city.City;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Facing;
import io.codecity.core.city.Lobby;
import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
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
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Takes players from the lobby into cities and back again. */
public final class CityTravel {
  /** How far in from the plaza's back edge players arrive, leaving room for what's behind them. */
  private static final double FROM_BACK = 3.5;
  private static final float EAST = -90;
  private static final float NORTH = 180;

  /** Where people arrive, and which way they look. */
  record Arrival(Vec3 at, float yaw) {}

  /** In ticks. */
  private static final int EXPLORES_EVERY = 5;
  private static final int CLOSES_EVERY = 100;
  static final int TELLS_EVERY = 5;

  /** How far in front of its gate someone comes back out of a city. */
  private static final double OUT_OF_GATE = 3;
  /** In blocks. A look at every spot on someone's way would miss no portal, however fast. */
  private static final double STEP = 0.5;
  /** Farther than this in a tick is a jump, not a way. */
  private static final double JUMP = 10;
  private static final int LIGHTS_EVERY = 20;

  /**
   * Where someone was a tick ago.
   *
   * @param to where the portal they were in leads, or null
   */
  record Was(ResourceKey<Level> world, Vec3 at, String to) {}

  /** On someone's own save while they are in a city, as it may be gone when they are back. */
  private static final AttachmentType<Boolean> AWAY =
      AttachmentRegistry.createPersistent(CodeCityMod.id("away"), Codec.BOOL);

  private CityTravel() {}

  static void register() {}

  /**
   * Builds the repo's city as it is now and sends the player there. If others are in it they are
   * joined instead, so nothing changes around them.
   */
  static void visit(ServerPlayer player, RepoAddress repo) {
    if (!CodeCityMod.services(player.level().getServer()).going().add(player.getUUID())) return;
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
                        build(p, repo, saved);
                        return;
                      }
                      enter(p, saved.get());
                      over(p);
                    }),
            server)
        .exceptionally(
            failure -> {
              withPlayer(
                  server,
                  id,
                  p -> {
                    p.sendSystemMessage(says(reason(repo, failure)));
                    over(p);
                  });
              return null;
            });
  }

  private static void over(ServerPlayer player) {
    CodeCityMod.services(player.level().getServer()).going().remove(player.getUUID());
  }

  private static boolean othersIn(ServerPlayer player, CityStore.Entry city) {
    ServerLevel level = player.level().getServer().getLevel(CityWorlds.key(city));
    return level != null && level.players().stream().anyMatch(p -> p != player);
  }

  /** @param saved the city as it was, for when it can't be built now */
  private static void build(
      ServerPlayer player, RepoAddress repo, Optional<CityStore.Entry> saved) {
    MinecraftServer server = player.level().getServer();
    UUID id = player.getUUID();
    load(server, repo, id)
        .whenCompleteAsync(
            (entry, failure) -> {
              if (failure == null) {
                moveIn(server, entry, id);
                CodeCityMod.services(server).worlds().lobby().refresh();
              }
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
                    over(p);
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
      MinecraftServer server, RepoAddress repo, UUID player) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    return services
        .loader()
        .load(
            repo,
            player,
            step ->
                withPlayer(
                    server, player,
                    p -> p.sendOverlayMessage(Component.literal(step.says()))))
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

  /** Moves the player to the city's plaza. */
  public static void enter(ServerPlayer player, CityStore.Entry entry) {
    if (player.isDeadOrDying()) {
      player.sendSystemMessage(Component.literal(entry.name() + " is ready to visit"));
      return;
    }
    enter(player, CodeCityMod.services(player.level().getServer()).worlds().open(entry));
  }

  static void enter(ServerPlayer player, ServerLevel city) {
    Arrival start = arrival(city);
    move(player, city, start.at, start.yaw, 0);
  }

  /** On the plaza, looking down the main street. A city too damaged to read has nothing there. */
  static Arrival arrival(ServerLevel city) {
    return CodeCityMod.services(city.getServer())
        .worlds()
        .city(city.dimension())
        .map(d -> arrival(d.city()))
        .orElse(new Arrival(new Vec3(0.5, 1, FROM_BACK), NORTH));
  }

  private static Arrival arrival(City city) {
    // Cities saved before the main street ran north still have theirs running east.
    boolean east = city.streets().stream().anyMatch(s -> s.root() && s.axis() == Axis.X);
    return east
        ? new Arrival(new Vec3(city.plaza().minX() + FROM_BACK, 1, 0.5), EAST)
        : new Arrival(new Vec3(0.5, 1, city.plaza().maxZ() - FROM_BACK), NORTH);
  }

  /** Out of a city into the lobby, in front of the gate that leads there. */
  static void goBack(ServerPlayer player) {
    MinecraftServer server = player.level().getServer();
    CodeCityMod.Services services = CodeCityMod.services(server);
    ServerLevel lobby = server.overworld();
    Arrival start =
        services
            .cities()
            .entry(CityWorlds.number(player.level().dimension()))
            .flatMap(e -> gate(services, lobby, e.key()))
            .orElseGet(() -> arrival(lobby));
    move(player, lobby, start.at, start.yaw, 0);
  }

  private static Optional<Arrival> gate(
      CodeCityMod.Services services, ServerLevel lobby, String repo) {
    return services.worlds().city(lobby.dimension()).stream()
        .flatMap(d -> d.streets().entrances().stream())
        .map(CityStreets.Entrance::street)
        .filter(p -> p.street().path().equals(repo))
        .findFirst()
        .map(
            p -> {
              BlockRect r = p.road();
              boolean east = p.entrance() == Facing.WEST;
              double x = east ? r.minX() - OUT_OF_GATE : r.maxX() + OUT_OF_GATE;
              Vec3 at = new Vec3(x, CityBuildings.STREET, (r.minZ() + r.maxZ()) / 2.0);
              return new Arrival(at, east ? -EAST : EAST);
            });
  }

  /** Takes whoever went into a portal where it leads, and welcomes who came to the lobby. */
  private static void portals(ServerPlayer player, CodeCityMod.Services services) {
    ResourceKey<Level> world = player.level().dimension();
    Vec3 now = player.position();
    Was was = services.was().get(player.getUUID());
    boolean away = inCity(player);
    // Only on the way in, so whoever is given another game mode in here keeps it.
    if (away && (was == null || !player.hasAttached(AWAY))) CityGuests.explores(player);
    if (away && !player.hasAttached(AWAY)) player.setAttached(AWAY, true);
    if (!away) CityGuests.explored(player);
    if (CityWorlds.isLobby(player.level()) && (was == null || was.world != world))
      CityGuests.welcome(player);
    // Minecraft puts them at the same place in here, which can be inside anything.
    if (!away && player.removeAttached(AWAY) != null && was == null) {
      Arrival start = arrival(player.level());
      move(player, player.level(), start.at, start.yaw, 0);
      now = player.position();
    }
    String to = null;
    if (player.level().getChunkSource().getGenerator() instanceof CityChunkGenerator made) {
      Portals all = made.drawing().map(CityDrawing::portals).orElse(null);
      if (all != null) {
        if (player.level().getGameTime() % LIGHTS_EVERY == 0) all.light(player.level());
        boolean came = was != null && was.world == world && was.at.closerThan(now, JUMP);
        to = through(all, came ? was.at : now, now);
      }
    }
    services.was().put(player.getUUID(), new Was(world, now, to));
    // Only on the way in, or they would go again and again while they stand there.
    if (to == null || was != null && was.world == world && to.equals(was.to)) return;
    if (to.equals(Lobby.BACK)) goBack(player);
    else if (to.equals(Lobby.ADD)) {
      // Out of the portal first, or the screen would swim behind the question.
      gate(services, player.level(), to)
          .ifPresent(g -> move(player, player.level(), g.at, player.getYRot(), player.getXRot()));
      AddRepo.ask(player);
    }
    else {
      String key = to;
      services.cities().list().stream()
          .filter(e -> e.key().equals(key))
          .findFirst()
          .ifPresent(e -> visit(player, e.repo()));
    }
  }

  private static String through(Portals all, Vec3 from, Vec3 to) {
    int steps = (int) Math.ceil(from.distanceTo(to) / STEP);
    for (int i = 0; i <= steps; i++) {
      BlockPos feet = BlockPos.containing(steps == 0 ? to : from.lerp(to, (double) i / steps));
      String way = all.ways().getOrDefault(feet, all.ways().get(feet.above()));
      if (way != null) return way;
    }
    return null;
  }

  private static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw, float pitch) {
    p.resetFallDistance();
    p.teleport(
        new TeleportTransition(to, at, Vec3.ZERO, yaw, pitch, TeleportTransition.DO_NOTHING));
  }

  /** Someone alone hears it only once, when the last of the others has left. */
  private static void tellFriends(ServerPlayer player, CodeCityMod.Services services) {
    FriendsSent friends = isHere(player) ? FriendsSent.to(player) : new FriendsSent(List.of());
    boolean any = !friends.friends().isEmpty();
    boolean had =
        any
            ? !services.accompanied().add(player.getUUID())
            : services.accompanied().remove(player.getUUID());
    if (!any && !had) return;
    if (ServerPlayNetworking.canSend(player, FriendsSent.TYPE))
      ServerPlayNetworking.send(player, friends);
  }

  /** Someone who died starts over, even where they died. */
  static void arrivesAgain(ServerPlayer player) {
    CodeCityMod.Services services = CodeCityMod.services(player.level().getServer());
    services.shown().remove(player.getUUID());
    services.was().remove(player.getUUID());
  }

  static void joined(ServerPlayer player) {
    CodeCityMod.Services services = CodeCityMod.services(player.level().getServer());
    services.shown().remove(player.getUUID());
    services.was().remove(player.getUUID());
    services.going().remove(player.getUUID());
  }

  static void tick(MinecraftServer server) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    if (server.getTickCount() % CLOSES_EVERY == 0) services.worlds().closeLeft();
    for (ServerLevel level : server.getAllLevels())
      if (CityWorlds.isCity(level.dimension())) services.bats().tick(level);
    for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
      if (player.isDeadOrDying()) continue;
      if (!isHere(player)) {
        services.shown().remove(player.getUUID());
        continue;
      }
      CityGuests.tick(player);
      if (server.getTickCount() % TELLS_EVERY == 0) tellFriends(player, services);
      showCity(player, services);
      if (server.getTickCount() % EXPLORES_EVERY == 0) explore(player, services);
      // Last, as it may take them somewhere else.
      portals(player, services);
    }
  }

  /** Fills in the map around the player. */
  private static void explore(ServerPlayer player, CodeCityMod.Services services) {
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
          CityMaps.turn(p, m.id(), m.map().name(), !inCity(p));
        });
    whenIn(
        player, "icons", found, city -> CityIcons.of(world, city), CityTravel::send);
    whenIn(
        player, "forest", found, city -> CityForest.of(world, city), CityTravel::send);
    if (inCity(player))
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

  private static boolean isHere(ServerPlayer player) {
    return CityWorlds.isOurs(player.level());
  }

  private static boolean inCity(ServerPlayer player) {
    return CityWorlds.isCity(player.level().dimension());
  }
}
