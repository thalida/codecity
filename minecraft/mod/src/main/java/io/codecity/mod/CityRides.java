package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ghasts people ride through a city. One always waits where they arrive. One that is left
 * behind floats down to the ground and is gone once everybody is far away from it.
 */
public final class CityRides {
  /** What theirs wear. It is how the game knows one from any other ghast, on both sides. */
  private static final ResourceKey<EquipmentAsset> HARNESS =
      ResourceKey.create(EquipmentAssets.ROOT_ID, CodeCityMod.id("ride"));
  private static final String OURS = "codecity.ride";
  private static final int LOOKS_EVERY = 20;
  /** How far ahead of someone arriving one waits, and how much room it has to them and to walls. */
  private static final double AHEAD = 4;
  private static final double ROOM = 1.5;
  private static final double CLEAR = 0.3;
  /** How far from there a place for it is looked for, and still counts as waiting. */
  private static final int SEARCHES = 10;
  private static final double HOVERS = 0.6;
  private static final double SINKS = 0.2;
  /** The size of a grown ghast in blocks. */
  private static final double GROWN = 4;
  // From the game's own way of moving one: what a rider steers by, what that turns into, and what
  // the air takes away again every tick.
  private static final double STEERS = 0.98 * 3.9;
  private static final double PUSHES = 5 / 3.0;
  private static final double SLOWS = 1 - 0.91;
  private static final int TICKS = 20;

  private final Set<HappyGhast> all = new HashSet<>();
  private final Map<ResourceKey<Level>, Optional<Vec3>> places = new HashMap<>();

  static void register() {
    // Before the game's own way, where a held thing would come first: food, a lead or shears.
    UseEntityCallback.EVENT.register(
        (player, level, hand, entity, hit) -> {
          if (!isOne(entity) || player.isSpectator()) return InteractionResult.PASS;
          if (!level.isClientSide()) player.startRiding(entity);
          return InteractionResult.SUCCESS;
        });
  }

  /** Whether this is a city's own, and not a ghast from anywhere else. */
  static boolean isOne(Entity entity) {
    return entity instanceof HappyGhast ghast && isHarness(ghast.getBodyArmorItem());
  }

  public static boolean isHarness(ItemStack item) {
    Equippable worn = item.get(DataComponents.EQUIPPABLE);
    return worn != null && worn.assetId().filter(HARNESS::equals).isPresent();
  }

  /** Whether someone looks at the city from the air, on their own or on a ghast. */
  static boolean isAloft(Player player) {
    return player.getAbilities().flying || isOne(player.getVehicle());
  }

  void tick(ServerLevel city) {
    all.removeIf(Entity::isRemoved);
    List<HappyGhast> free =
        all.stream().filter(g -> g.level() == city && !g.isVehicle()).toList();
    free.forEach(g -> settle(city, g));
    if (city.getServer().getTickCount() % LOOKS_EVERY != 0 || city.players().isEmpty()) return;
    all.stream().filter(g -> g.level() == city).forEach(CityRides::dress);
    Vec3 arrival = CityTravel.arrival(city).at();
    // Without its blocks there every place would seem free.
    boolean built = city.isPositionEntityTicking(BlockPos.containing(arrival));
    if (built) places.computeIfAbsent(city.dimension(), w -> place(city));
    Optional<Vec3> place = places.getOrDefault(city.dimension(), Optional.empty());
    Optional<HappyGhast> waiting =
        place.flatMap(
            at ->
                free.stream()
                    .filter(g -> g.position().closerThan(at, SEARCHES))
                    .min(Comparator.comparingDouble(g -> g.distanceToSqr(at))));
    boolean any = SettingsLoader.ridesShown();
    for (HappyGhast g : free) {
      boolean kept = waiting.filter(g::equals).isPresent();
      if (!any || !kept && isLeft(city, g)) g.discard();
    }
    if (any && built && waiting.isEmpty()) place.ifPresent(at -> add(city, at));
  }

  /** The ones in a city now. */
  List<HappyGhast> in(ServerLevel city) {
    return all.stream().filter(g -> g.level() == city && !g.isRemoved()).toList();
  }

  /** One saved with the city, or with whoever quit while riding it. */
  void loaded(Entity entity) {
    if (!(entity instanceof HappyGhast ghast) || !ghast.entityTags().contains(OURS)) return;
    if (!all.add(ghast)) return;
    if (CityWorlds.isCity(ghast.level().dimension())) ready(ghast);
    else ghast.level().getServer().execute(ghast::discard);
  }

  private void add(ServerLevel city, Vec3 at) {
    HappyGhast ghast = EntityTypes.HAPPY_GHAST.create(city, EntitySpawnReason.EVENT);
    if (ghast == null) return;
    CityTravel.Arrival arrival = CityTravel.arrival(city);
    Vec3 to = arrival.at().subtract(at);
    float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
    ghast.snapTo(at.x, at.y, at.z, yaw, 0);
    ghast.setYBodyRot(yaw);
    ghast.setYHeadRot(yaw);
    ghast.addTag(OURS);
    ready(ghast);
    all.add(ghast);
    if (!city.addFreshEntity(ghast)) all.remove(ghast);
  }

  private static void ready(HappyGhast ghast) {
    // It waits where it is left, and never wanders off.
    ghast.removeAllGoals(g -> true);
    ghast.setPermanentlyInvulnerable(true);
    ghast.setPersistenceRequired();
    ghast.setDropChance(EquipmentSlot.BODY, 0);
    dress(ghast);
  }

  /** Gives one the size, speed and color from the settings, which can change at any time. */
  private static void dress(HappyGhast ghast) {
    ghast.getAttribute(Attributes.SCALE).setBaseValue(SettingsLoader.rideSize());
    ghast.getAttribute(Attributes.FLYING_SPEED).setBaseValue(flies(SettingsLoader.rideSpeed()));
    ItemStack harness = harness(SettingsLoader.rideColor());
    if (!ItemStack.matches(harness, ghast.getBodyArmorItem()))
      ghast.setItemSlot(EquipmentSlot.BODY, harness);
  }

  /** What the game wants for a speed in blocks per second. It uses the number twice. */
  private static double flies(double speed) {
    return Math.sqrt(speed / TICKS * SLOWS / (STEERS * PUSHES));
  }

  private static ItemStack harness(int color) {
    ItemStack made = new ItemStack(Items.HARNESS.white());
    made.set(
        DataComponents.EQUIPPABLE,
        Equippable.builder(EquipmentSlot.BODY)
            .setAsset(HARNESS)
            .setAllowedEntities(EntityTypes.HAPPY_GHAST)
            .setCanBeSheared(false)
            .setEquipOnInteract(false)
            .build());
    made.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
    return made;
  }

  private static boolean isLeft(ServerLevel city, HappyGhast ghast) {
    double far = SettingsLoader.rideStays();
    return city.players().stream().noneMatch(p -> p.distanceToSqr(ghast) < far * far);
  }

  /** Lets one nobody is on down to where it can be climbed on again. */
  private static void settle(ServerLevel city, HappyGhast ghast) {
    // Someone stands on it.
    if (ghast.isOnStillTimeout()) return;
    if (ghast.getY() < city.getMinY()) ghast.discard();
    else if (city.noCollision(ghast, ghast.getBoundingBox().expandTowards(0, -HOVERS, 0)))
      ghast.setDeltaMovement(0, -SINKS, 0);
  }

  /** The free place closest to the side of where someone arriving looks. */
  private static Optional<Vec3> place(ServerLevel city) {
    CityTravel.Arrival arrival = CityTravel.arrival(city);
    double half = GROWN * SettingsLoader.rideSize() / 2;
    Vec3 ahead = Vec3.directionFromRotation(0, arrival.yaw());
    Vec3 aside = new Vec3(-ahead.z, 0, ahead.x);
    Vec3 best =
        arrival.at().add(ahead.scale(AHEAD)).add(aside.scale(half + ROOM)).add(0, HOVERS, 0);
    AABB path = new AABB(arrival.at(), arrival.at().add(ahead.scale(2 * SEARCHES))).inflate(ROOM);
    return Stream.iterate(-SEARCHES, x -> x <= SEARCHES, x -> x + 1)
        .flatMap(
            x ->
                Stream.iterate(-SEARCHES, z -> z <= SEARCHES, z -> z + 1)
                    .map(z -> best.add(x, 0, z)))
        .filter(
            at -> {
              AABB body = new AABB(at, at).inflate(half, 0, half).expandTowards(0, 2 * half, 0);
              return !body.intersects(path) && city.noCollision(body.inflate(CLEAR));
            })
        .min(Comparator.comparingDouble(best::distanceToSqr));
  }
}
