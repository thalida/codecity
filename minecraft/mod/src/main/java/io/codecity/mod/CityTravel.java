package io.codecity.mod;

import com.mojang.serialization.Codec;
import io.codecity.core.city.City;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.netty.buffer.ByteBuf;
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
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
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
  /** How far in from the plaza's back edge players arrive, leaving room for the way back. */
  private static final double FROM_BACK = 3.5;
  private static final float EAST = -90;
  private static final float NORTH = 180;

  /** Where people arrive, and which way they look. */
  record Arrival(Vec3 at, float yaw) {}

  /** In ticks. */
  private static final int EXPLORES_EVERY = 5;
  private static final int CLOSES_EVERY = 100;
  static final int TELLS_EVERY = 5;

  /** On someone's own save while they are in a city, as it may be gone when they are back. */
  private static final AttachmentType<Boolean> AWAY =
      AttachmentRegistry.createPersistent(CodeCityMod.id("away"), Codec.BOOL);

  private CityTravel() {}

  /** Someone goes back to the lobby by the map they hold. */
  enum Left implements CustomPacketPayload {
    INSTANCE;

    static final Type<Left> TYPE = new Type<>(CodeCityMod.id("left"));
    static final StreamCodec<ByteBuf, Left> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<Left> type() {
      return TYPE;
    }
  }

  static void register() {
    PayloadTypeRegistry.serverboundPlay().register(Left.TYPE, Left.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Left.TYPE,
        (left, context) -> {
          ServerPlayer player = context.player();
          if (inCity(player) && !player.isDeadOrDying()) goBack(player);
        });
  }

  /** Someone on their way to a city. Only the last place each player picked counts. */
  static final class Trip {
    private final UUID player;
    private final RepoAddress repo;

    private Trip(UUID player, RepoAddress repo) {
      this.player = player;
      this.repo = repo;
    }
  }

  /**
   * Builds the repo's city as it is now and sends the player there, instead of anywhere they were
   * still on the way to. If others are in it they are joined, so nothing changes around them.
   */
  static void visit(ServerPlayer player, RepoAddress repo) {
    MinecraftServer server = player.level().getServer();
    CodeCityMod.Services services = CodeCityMod.services(server);
    Trip last = services.going().get(player.getUUID());
    if (last != null && last.repo.key().equals(repo.key())) return;
    Trip trip = new Trip(player.getUUID(), repo);
    services.going().put(trip.player, trip);
    services.loader().leave(trip.player);
    find(server, repo)
        .thenAcceptAsync(
            saved ->
                traveler(server, trip)
                    .ifPresent(
                        p -> {
                          if (saved.isEmpty() || !othersIn(p, saved.get())) {
                            build(server, trip, saved);
                            return;
                          }
                          over(server, trip);
                          arrive(p, saved.get());
                        }),
            server)
        .exceptionallyAsync(failure -> stuck(server, trip, failure), server);
  }

  /** Whoever is on this trip, unless they left the game or are on their way elsewhere by now. */
  private static Optional<ServerPlayer> traveler(MinecraftServer server, Trip trip) {
    if (CodeCityMod.services(server).going().get(trip.player) != trip) return Optional.empty();
    return Optional.ofNullable(server.getPlayerList().getPlayer(trip.player));
  }

  private static void over(MinecraftServer server, Trip trip) {
    CodeCityMod.services(server).going().remove(trip.player, trip);
  }

  private static void arrive(ServerPlayer player, CityStore.Entry city) {
    // The last step would stay on the screen for a while.
    player.sendOverlayMessage(Component.empty());
    enter(player, city);
  }

  private static Void stuck(MinecraftServer server, Trip trip, Throwable failure) {
    Optional<ServerPlayer> player = traveler(server, trip);
    over(server, trip);
    String why = reason(trip.repo, failure);
    player.ifPresent(p -> tell(p, trip, why));
    return null;
  }

  private static boolean othersIn(ServerPlayer player, CityStore.Entry city) {
    ServerLevel level = player.level().getServer().getLevel(CityWorlds.key(city));
    return level != null && level.players().stream().anyMatch(p -> p != player);
  }

  /** @param saved the city as it was, for when it can't be built now */
  private static void build(MinecraftServer server, Trip trip, Optional<CityStore.Entry> saved) {
    load(server, trip)
        .handleAsync(
            (entry, failure) -> {
              if (failure == null) moveIn(server, entry, trip.player);
              Optional<ServerPlayer> player = traveler(server, trip);
              over(server, trip);
              player.ifPresent(
                  p -> {
                    if (failure == null) arrive(p, entry);
                    else failed(p, trip, failure, saved);
                  });
              return (Void) null;
            },
            server)
        .exceptionallyAsync(failure -> stuck(server, trip, failure), server);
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
      ServerPlayer player, Trip trip, Throwable failure, Optional<CityStore.Entry> saved) {
    String why = reason(trip.repo, failure);
    boolean busy = cause(failure) instanceof LoadException e && e.reason() == Reason.BUSY;
    if (saved.isEmpty() || busy) {
      tell(player, trip, why);
      return;
    }
    player.sendSystemMessage(says(why + ". This is the city as it was last built"));
    ResourceKey<Level> world = CityWorlds.key(saved.get());
    if (!player.level().dimension().equals(world)) enter(player, saved.get());
  }

  private static Component says(String text) {
    return Component.literal(text);
  }

  /** Why someone stays where they are, also in the atlas if they still have it open. */
  private static void tell(ServerPlayer player, Trip trip, String why) {
    player.sendSystemMessage(says(why));
    send(player, new Atlas.Says(trip.repo.displayName(), why, true));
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

  private static CompletableFuture<CityStore.Entry> load(MinecraftServer server, Trip trip) {
    CodeCityMod.Services services = CodeCityMod.services(server);
    return services
        .loader()
        .load(
            trip.repo, trip.player,
            step ->
                server.execute(
                    () -> traveler(server, trip).ifPresent(p -> steps(p, trip, step))))
        .thenApplyAsync(loaded -> save(services.cities(), loaded), Util.ioPool());
  }

  private static void steps(ServerPlayer player, Trip trip, CityLoader.Step step) {
    player.sendOverlayMessage(says(step.says()));
    send(player, new Atlas.Says(trip.repo.displayName(), step.says(), false));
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
    CodeCityMod.Services services = CodeCityMod.services(player.level().getServer());
    enter(player, services.worlds().open(entry));
    Util.ioPool().execute(() -> visited(services.cities(), entry));
  }

  private static void visited(CityStore cities, CityStore.Entry entry) {
    try {
      cities.visited(entry.number());
    } catch (IOException e) {
      CodeCityMod.LOG.error("Can't put {} before the other cities", entry.name(), e);
    }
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

  /** Out of a city into the lobby. */
  static void goBack(ServerPlayer player) {
    enter(player, CityWorlds.home(player.level().getServer()));
  }

  /** Whether someone is under every island, where there is nothing more to see. */
  private static boolean hasFallen(ServerPlayer player) {
    return player.getY() < CityWorlds.MIN_Y && !player.isSpectator();
  }

  /**
   * Someone whose city was gone when they came back. Minecraft puts them at the same spot somewhere
   * else, which can be inside anything.
   */
  private static void returns(ServerPlayer player, CodeCityMod.Services services) {
    if (inCity(player) || player.removeAttached(AWAY) == null) return;
    if (!services.was().containsKey(player.getUUID())) goBack(player);
  }

  /** What changes for someone who has come to another place. */
  private static void settles(ServerPlayer player, CodeCityMod.Services services) {
    ResourceKey<Level> world = player.level().dimension();
    ResourceKey<Level> was = services.was().put(player.getUUID(), world);
    if (was == world) return;
    CityGuests.looksAround(player);
    CityMaps.takeBack(player);
    if (inCity(player)) {
      player.setAttached(AWAY, true);
      services
          .cities()
          .entry(CityWorlds.number(world))
          .ifPresent(e -> CityMaps.lend(player, CityMaps.id(world), e.name()));
      return;
    }
    CityGuests.welcome(player);
  }

  private static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw, float pitch) {
    p.resetFallDistance();
    p.stopFallFlying();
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
      returns(player, services);
      if (!isHere(player)) {
        services.shown().remove(player.getUUID());
        services.was().remove(player.getUUID());
        continue;
      }
      if (hasFallen(player) || inCity(player) && MapRoom.isWayBack(player)) goBack(player);
      settles(player, services);
      CityGuests.tick(player);
      if (server.getTickCount() % TELLS_EVERY == 0) tellFriends(player, services);
      showCity(player, services);
      if (server.getTickCount() % EXPLORES_EVERY == 0) explore(player, services);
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
    whenIn(
        player, "icons", found, city -> CityIcons.of(player.level(), city), CityTravel::send);
    whenIn(
        player, "forest", found, city -> CityForest.of(world, city), CityTravel::send);
    whenIn(
        player, "wall", found, city -> city.ground().land(), (p, land) -> CityWorlds.fence(p.level(), land));
    if (!inCity(player)) return;
    whenIn(
        player, "discoveries", found, Discoveries::of,
        (p, there) -> services.discoveries().put(world, there));
    var map = found.thenApplyAsync(f -> f.map(city -> CityMaps.of(world, city)), Util.ioPool());
    whenIn(
        player, "map", map, m -> m,
        (p, m) -> {
          send(p, m);
          var seen = services.explored().squares(p.getUUID(), number);
          send(p, new ExploredSent(world, seen, false));
        });
    map.thenAcceptAsync(
        m -> m.ifPresent(is -> Atlas.keep(services.cities(), number, is.map())), Util.ioPool());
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

  static void send(ServerPlayer player, CustomPacketPayload news) {
    if (ServerPlayNetworking.canSend(player, news.type())) ServerPlayNetworking.send(player, news);
  }

  private static boolean isHere(ServerPlayer player) {
    return CityWorlds.isOurs(player.level());
  }

  private static boolean inCity(ServerPlayer player) {
    return CityWorlds.isCity(player.level().dimension());
  }
}
