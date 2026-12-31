package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Gives everyone in a city one nautilus to ride. It waits where they arrive, stays where they
 * leave it, and comes when they call it.
 */
public final class CityRides {
  private static final int LOOKS_EVERY = 10;
  /** How far ahead of someone it waits, how far beside them, and how high over the ground. */
  private static final double AHEAD = 2.5;
  private static final double ASIDE = 1.2;
  private static final double HOVERS = 0.3;
  private static final double CLEAR = 0.1;
  /** How far from there another place is looked for. */
  private static final int SEARCHES = 5;
  /** How far away it comes into sight from. */
  private static final double COMES_FROM = 24;

  private final Set<Ride> all = new HashSet<>();
  private final Map<UUID, Ride> owned = new HashMap<>();

  static void register() {
    Ride.register();
    PayloadTypeRegistry.serverboundPlay().register(RideCall.TYPE, RideCall.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        RideCall.TYPE,
        (sent, context) ->
            CodeCityMod.services(context.server()).rides().call(context.player()));
  }

  /** Whether someone looks at the city from the air, on their own or on what they ride. */
  static boolean isAloft(Player player) {
    return player.getAbilities().flying || player.getVehicle() instanceof Ride;
  }

  void tick(ServerLevel city) {
    for (ServerPlayer p : city.players()) if (p.getVehicle() instanceof Ride on) own(p, on);
    if (city.getServer().getTickCount() % LOOKS_EVERY != 0) return;
    all.removeIf(Entity::isRemoved);
    owned.values().removeIf(Entity::isRemoved);
    boolean any = SettingsLoader.ridesShown();
    for (Ride r : in(city)) {
      r.resize();
      if (!any || !r.isVehicle() && owner(r).filter(city.players()::contains).isEmpty())
        r.discard();
    }
    if (!any) return;
    CityTravel.Arrival arrival = CityTravel.arrival(city);
    // Without its blocks there every place would seem free.
    if (!city.isPositionEntityTicking(BlockPos.containing(arrival.at()))) return;
    for (ServerPlayer p : city.players())
      if (!p.isSpectator() && of(p).isEmpty()) {
        Vec3 at = place(city, arrival.at(), arrival.yaw()).orElse(arrival.at());
        add(p, at, arrival.yaw());
      }
  }

  /** Sends for the one someone has, wherever in the city either is. */
  void call(ServerPlayer player) {
    ServerLevel city = player.level();
    if (!CityWorlds.isCity(city.dimension()) || !SettingsLoader.ridesShown()) return;
    if (player.isSpectator() || player.getVehicle() instanceof Ride) return;
    float yaw = player.getYRot();
    Vec3 to = place(city, player.position(), yaw).orElse(player.position());
    Optional<Ride> has = of(player);
    boolean near =
        has.filter(r -> r.position().closerThan(to, COMES_FROM) && isClear(city, r.position(), to))
            .isPresent();
    Ride ride = has.orElseGet(() -> add(player, to, yaw));
    if (ride == null) return;
    if (!near) ride.snapTo(from(city, to, yaw));
    ride.comeTo(to, yaw);
  }

  /** The ones in a city now. */
  List<Ride> in(ServerLevel city) {
    return all.stream().filter(r -> r.level() == city && !r.isRemoved()).toList();
  }

  /** The one someone has where they are. */
  Optional<Ride> of(ServerPlayer player) {
    return Optional.ofNullable(owned.get(player.getUUID()))
        .filter(r -> !r.isRemoved() && r.level() == player.level());
  }

  /** Also one that comes back with whoever quit while riding it. */
  void loaded(Entity entity) {
    if (!(entity instanceof Ride ride)) return;
    all.add(ride);
    if (!CityWorlds.isCity(ride.level().dimension()))
      ride.level().getServer().execute(ride::discard);
  }

  /** Whoever gets on one that is free has it from then on, instead of their own. */
  private void own(ServerPlayer player, Ride ride) {
    Ride had = owned.put(player.getUUID(), ride);
    if (had == ride) return;
    owned.entrySet().removeIf(e -> e.getValue() == ride && !e.getKey().equals(player.getUUID()));
    if (had != null && !had.isVehicle()) had.discard();
  }

  private Optional<ServerPlayer> owner(Ride ride) {
    return owned.entrySet().stream()
        .filter(e -> e.getValue() == ride)
        .findFirst()
        .map(e -> ride.level().getServer().getPlayerList().getPlayer(e.getKey()));
  }

  private Ride add(ServerPlayer player, Vec3 at, float yaw) {
    ServerLevel city = player.level();
    Ride ride = Ride.TYPE.create(city, EntitySpawnReason.EVENT);
    if (ride == null) return null;
    ride.resize();
    ride.snapTo(at.x, at.y, at.z, yaw, 0);
    ride.setYBodyRot(yaw);
    ride.setYHeadRot(yaw);
    if (!city.addFreshEntity(ride)) return null;
    own(player, ride);
    return ride;
  }

  /** The free place in sight that is closest to a bit ahead of someone and beside them. */
  private Optional<Vec3> place(ServerLevel city, Vec3 feet, float yaw) {
    double half = Ride.TYPE.getWidth() * SettingsLoader.rideSize() / 2;
    double high = Ride.TYPE.getHeight() * SettingsLoader.rideSize();
    Vec3 ahead = Vec3.directionFromRotation(0, yaw);
    Vec3 aside = new Vec3(-ahead.z, 0, ahead.x);
    Vec3 best = feet.add(ahead.scale(AHEAD)).add(aside.scale(half + ASIDE)).add(0, HOVERS, 0);
    Vec3 eyes = feet.add(0, Player.DEFAULT_EYE_HEIGHT, 0);
    AABB self = AABB.ofSize(eyes, ASIDE, 2 * Player.DEFAULT_EYE_HEIGHT, ASIDE);
    return steps()
        .flatMap(x -> steps().flatMap(z -> Stream.of(0, 1, 2).map(y -> best.add(x, y, z))))
        .sorted(Comparator.comparingDouble(best::distanceToSqr))
        .filter(
            at -> {
              AABB body = new AABB(at, at).inflate(half, 0, half).expandTowards(0, high, 0);
              return !body.intersects(self)
                  && city.noCollision(body.inflate(CLEAR))
                  && in(city).stream().noneMatch(r -> r.getBoundingBox().intersects(body))
                  && isClear(city, eyes, body.getCenter());
            })
        .findFirst();
  }

  private static Stream<Integer> steps() {
    return IntStream.rangeClosed(-SEARCHES, SEARCHES).boxed();
  }

  /** Somewhere in the air with a clear way to a place, in front of whoever looks if it can be. */
  private static Vec3 from(ServerLevel city, Vec3 to, float yaw) {
    return Stream.of(-25, -45, -65, -90)
        .flatMap(
            up ->
                Stream.of(0, 40, -40, 80, -80, 130, -130, 180)
                    .map(turn -> Vec3.directionFromRotation(up, yaw + turn)))
        .map(way -> to.add(way.scale(COMES_FROM)))
        // Where nothing runs it would stay in the air.
        .filter(at -> city.isPositionEntityTicking(BlockPos.containing(at)))
        .filter(at -> isClear(city, at, to))
        .findFirst()
        .orElse(to);
  }

  private static boolean isClear(ServerLevel city, Vec3 from, Vec3 to) {
    ClipContext.Block solid = ClipContext.Block.COLLIDER;
    ClipContext way =
        new ClipContext(
            from, to, solid, ClipContext.Fluid.NONE, CollisionContext.empty());
    return city.clip(way).getType() == HitResult.Type.MISS;
  }
}
