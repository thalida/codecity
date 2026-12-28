package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A bat over each building nobody has touched for the longest, while someone is near to see it. */
final class CityBats {
  private static final int LOOKS_EVERY = 20;
  /** From a player to its building, along the ground, where one shows up and where it's gone again. */
  private static final double NEAR = 40;
  private static final double FAR = 64;
  /** How far past its building one flies before it turns back. */
  private static final double ROAMS = 6;
  private static final double OVER = 3;
  private static final double TURNS = 0.06;
  private static final String OURS = "codecity.bat";

  private final Map<Bat, CityBuilding> homes = new HashMap<>();

  void tick(ServerLevel city) {
    homes.keySet().removeIf(Entity::isRemoved);
    int most = SettingsLoader.mostBats();
    for (Map.Entry<Bat, CityBuilding> e : Map.copyOf(homes).entrySet()) {
      Bat bat = e.getKey();
      if (bat.level() != city) continue;
      if (most == 0 || city.players().stream().noneMatch(p -> away(e.getValue(), p) < FAR))
        bat.discard();
      else stay(bat, e.getValue());
    }
    if (most == 0 || city.getServer().getTickCount() % LOOKS_EVERY != 0) return;
    if (!(city.getChunkSource().getGenerator() instanceof CityChunkGenerator made)) return;
    List<CityBuilding> old =
        made.drawing().stream()
            .flatMap(d -> d.city().buildings().stream())
            .filter(b -> !b.lot() && b.age() >= SettingsLoader.batsFrom())
            .toList();
    for (ServerPlayer p : city.players())
      old.stream()
          .filter(b -> away(b, p) < NEAR)
          .sorted(Comparator.comparingDouble(b -> away(b, p)))
          .limit(most)
          .filter(b -> !homes.containsValue(b))
          .forEach(b -> add(city, b));
  }

  /** The buildings in a city that have one now. */
  List<CityBuilding> homes(ServerLevel city) {
    return homes.entrySet().stream()
        .filter(e -> e.getKey().level() == city && !e.getKey().isRemoved())
        .map(Map.Entry::getValue)
        .toList();
  }

  /** One left from before the game was last closed has no home anymore. */
  void loaded(Entity entity) {
    if (entity instanceof Bat bat && bat.entityTags().contains(OURS) && !homes.containsKey(bat))
      bat.level().getServer().execute(bat::discard);
  }

  private static double away(CityBuilding b, ServerPlayer p) {
    return b.base().distance(p.getBlockX(), p.getBlockZ());
  }

  private void add(ServerLevel city, CityBuilding home) {
    Bat bat = EntityTypes.BAT.create(city, EntitySpawnReason.EVENT);
    if (bat == null) return;
    int x = middle(home.base().minX(), home.base().maxX());
    int z = middle(home.base().minZ(), home.base().maxZ());
    // Some buildings are open in the middle.
    int top =
        Math.max(
            city.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z),
            CityBuildings.STREET + home.height());
    bat.snapTo(x + 0.5, top + 1, z + 0.5);
    bat.setSilent(true);
    bat.setPermanentlyInvulnerable(true);
    bat.setPersistenceRequired();
    bat.addTag(OURS);
    homes.put(bat, home);
    if (!city.addFreshEntity(bat)) homes.remove(bat);
  }

  private static int middle(int from, int to) {
    return (from + to) / 2;
  }

  /** The game's bats fly anywhere. This turns one around when it gets too far from its building. */
  private static void stay(Bat bat, CityBuilding home) {
    BlockRect b = home.base();
    double top = CityBuildings.STREET + home.height() + ROAMS;
    double low = CityBuildings.STREET + OVER;
    Vec3 to =
        new Vec3(
            Math.clamp(bat.getX(), b.minX() - ROAMS, b.maxX() + ROAMS),
            Math.clamp(bat.getY(), Math.min(low, top), top),
            Math.clamp(bat.getZ(), b.minZ() - ROAMS, b.maxZ() + ROAMS));
    Vec3 back = to.subtract(bat.position());
    if (back.lengthSqr() == 0) return;
    if (bat.isResting()) bat.setResting(false);
    bat.setDeltaMovement(bat.getDeltaMovement().add(back.normalize().scale(TURNS)));
  }
}
