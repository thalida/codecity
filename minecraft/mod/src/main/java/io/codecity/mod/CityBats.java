package io.codecity.mod;

import io.codecity.core.amount.Amount;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.pack.Palette;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** More and more bats over a building as it wears, while someone is near to see them. */
final class CityBats {
  private static final int LOOKS_EVERY = 20;
  /** How many times farther off than where one shows up it is gone again. */
  private static final double FAR = 1.6;
  private static final int OVER = 3;
  /** How far from any wall it aims, or its wings would go into them. */
  private static final int CLEAR = 1;
  /** How far a bat looks for its next spot, as in the game, and how often. */
  private static final int REACH = 6;
  private static final int TRIES = 10;
  private static final String OURS = "codecity.bat";

  private final Map<Bat, CityBuilding> homes = new HashMap<>();

  void tick(ServerLevel city) {
    homes.keySet().removeIf(Entity::isRemoved);
    boolean shown = SettingsLoader.showsBats();
    for (Map.Entry<Bat, CityBuilding> e : Map.copyOf(homes).entrySet()) {
      Bat bat = e.getKey();
      if (bat.level() != city) continue;
      double far = FAR * SettingsLoader.batsNear();
      if (!shown || city.players().stream().noneMatch(p -> away(e.getValue(), p) < far))
        bat.discard();
    }
    if (!shown || city.getServer().getTickCount() % LOOKS_EVERY != 0) return;
    if (!(city.getChunkSource().getGenerator() instanceof CityChunkGenerator made)) return;
    Map<CityBuilding, Integer> old = new LinkedHashMap<>();
    made.drawing()
        .ifPresent(
            d ->
                d.city().buildings().stream()
                    .filter(b -> many(d.city().file(b)) > 0)
                    .forEach(b -> old.put(b, many(d.city().file(b)))));
    for (ServerPlayer p : city.players()) {
      List<CityBuilding> spots =
          old.keySet().stream()
              .filter(b -> away(b, p) < SettingsLoader.batsNear())
              .sorted(
                  Comparator.comparing((CityBuilding b) -> isBehind(b, p))
                      .thenComparingDouble(b -> away(b, p)))
              .flatMap(b -> Collections.nCopies(old.get(b), b).stream())
              .limit(SettingsLoader.mostShown())
              .toList();
      for (CityBuilding b : new LinkedHashSet<>(spots)) {
        int here = Collections.frequency(homes.values(), b);
        for (int n = here; n < Collections.frequency(spots, b); n++) add(city, b);
      }
    }
  }

  /** How many live there by now. More wear never drives one out. */
  static int many(FileFacts f) {
    double luck = Palette.part(f.path().hashCode(), 1);
    return f.isEmpty() ? 0 : new Amount(f.work().wear()).whole(SettingsLoader.mostBats(), luck);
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

  /** Those never take the place of one in front, but still have theirs for when someone turns. */
  private static boolean isBehind(CityBuilding b, ServerPlayer p) {
    BlockRect r = b.base();
    Vec3 to = new Vec3(middle(r.minX(), r.maxX()), p.getY(), middle(r.minZ(), r.maxZ()));
    return to.subtract(p.position()).dot(p.getLookAngle()) < 0;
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

  /** Where a bat flies next: near where it lives, with no wall in between if there is such a spot. */
  BlockPos around(Bat bat, BlockPos picked) {
    CityBuilding home = homes.get(bat);
    if (home == null) return picked;
    BlockPos to = near(home, bat, picked);
    for (int i = 0; i < TRIES && !clear(bat, to); i++)
      to = near(home, bat, some(bat));
    return to;
  }

  private static BlockPos some(Bat bat) {
    return BlockPos.randomInCube(bat.getRandom(), 1, bat.blockPosition(), REACH).iterator().next();
  }

  private static boolean clear(Bat bat, BlockPos to) {
    ClipContext way =
        new ClipContext(
            bat.position(),
            Vec3.atCenterOf(to),
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            bat);
    return bat.level().clip(way).getType() == HitResult.Type.MISS
        && bat.level().noCollision(bat, new AABB(to).inflate(CLEAR));
  }

  /** The nearest place to this that is close enough to the building and not inside it. */
  private static BlockPos near(CityBuilding home, Bat bat, BlockPos picked) {
    BlockRect b = home.base().grow(CLEAR);
    int roams = (int) SettingsLoader.batsRoam();
    int roof = CityBuildings.STREET + home.height() + CLEAR;
    int x = Math.clamp(picked.getX(), b.minX() - roams, b.maxX() + roams);
    int y = Math.clamp(picked.getY(), CityBuildings.STREET + OVER, roof + roams);
    int z = Math.clamp(picked.getZ(), b.minZ() - roams, b.maxZ() + roams);
    // A spot inside the building would only make it bump into the wall.
    if (y > roof || !b.contains(x, z)) return new BlockPos(x, y, z);
    int west = x - b.minX();
    int east = b.maxX() - x;
    int north = z - b.minZ();
    int south = b.maxZ() - z;
    int out = 1 + bat.getRandom().nextInt(Math.max(1, roams));
    int least = Math.min(Math.min(west, east), Math.min(north, south));
    if (least == west) x = b.minX() - out;
    else if (least == east) x = b.maxX() + out;
    else if (least == north) z = b.minZ() - out;
    else z = b.maxZ() + out;
    return new BlockPos(x, y, z);
  }
}
