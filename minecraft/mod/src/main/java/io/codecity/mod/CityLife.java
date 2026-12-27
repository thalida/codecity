package io.codecity.mod;

import io.codecity.core.city.Ranks;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Brings streets to life: the newest have fireflies and hum, forgotten ones fog and creaks. */
@Environment(EnvType.CLIENT)
public final class CityLife {
  /** Nobody makes fireflies out from farther away. */
  private static final int SEEN_FROM = 48;
  /** The oldest anything gets. */
  private static final double OLDEST = 100;

  private static final double PER_BLOCKS = 100;
  private static final double FIREFLIES_UP_TO = 6;
  /** How many ticks the game's fireflies last, on average. */
  private static final double FIREFLY_LASTS = 250;
  /** How far from a street its fog is gone, in blocks. */
  private static final double FOG_REACHES = 16;
  /** How much of the way to its new thickness the fog gets each tick. */
  private static final double EASE = 0.03;

  private static Supplier<List<CityIcons.Street>> more = List::of;

  private static List<CityIcons.Street> city = List.of();
  /** From 0, its newest street, to 1, its most forgotten one. */
  private static double[] ranks = {};

  private static double fog;

  /**
   * A street, and how it compares with the others.
   *
   * @param rank from 0, the newest, to 1, the most forgotten
   */
  record Living(CityIcons.Street street, double rank) {
    /** From 1 on the newest street to 0 where the ones with fireflies end. */
    double fireflies() {
      return share(rank, SettingsLoader.fireflyStreets());
    }

    /** From 1 on the most forgotten street to 0 where the ones with fog end. */
    double fog() {
      return share(1 - rank, SettingsLoader.foggyStreets());
    }

    double away(Vec3 eye) {
      BlockRect r = street.road();
      double x = Math.clamp(eye.x, r.minX(), r.maxX());
      double z = Math.clamp(eye.z, r.minZ(), r.maxZ());
      return eye.distanceTo(new Vec3(x, street.ground(), z));
    }

    private static double share(double from, double streets) {
      return streets == 0 ? 0 : Math.max(0, 1 - from / streets);
    }
  }

  private CityLife() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> Safely.run("Street life", () -> tick(mc)));
  }

  /** Shows them in more places than cities. */
  public static void alsoOn(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  /** How thick the fog of the streets around the player is, from 0 to 1. */
  public static double fog() {
    return fog;
  }

  /** How a street compares with the others. */
  static Living living(CityIcons.Street s) {
    int i = city.indexOf(s);
    return new Living(s, i < 0 ? s.facts().age() / OLDEST : ranks[i]);
  }

  private static void tick(Minecraft mc) {
    if (mc.level == null || mc.isPaused()) return;
    Vec3 eye = mc.gameRenderer.mainCamera().position();
    if (city != IconRenderer.streets()) {
      city = IconRenderer.streets();
      ranks = Ranks.of(city.stream().mapToDouble(s -> s.facts().age()).toArray());
    }
    List<Living> streets = new ArrayList<>();
    for (int i = 0; i < ranks.length; i++) streets.add(new Living(city.get(i), ranks[i]));
    for (CityIcons.Street s : more.get())
      streets.add(new Living(s, s.facts().age() / OLDEST));
    StreetSounds.tick(mc, eye, streets);
    double thickest = 0;
    for (Living s : streets)
      if (s.fog() > 0)
        thickest = Math.max(thickest, s.fog() * Math.max(0, 1 - s.away(eye) / FOG_REACHES));
    fog = Mth.lerp(EASE, fog, thickest * SettingsLoader.streetFog());
    if (mc.options.particles().get() == ParticleStatus.MINIMAL) return;
    for (Living s : streets) if (s.fireflies() > 0) fireflies(mc, s, eye);
  }

  /** Adds some over the part of a street that is near. */
  private static void fireflies(Minecraft mc, Living s, Vec3 eye) {
    BlockRect r = s.street().road();
    double x0 = Math.max(r.minX(), eye.x - SEEN_FROM);
    double z0 = Math.max(r.minZ(), eye.z - SEEN_FROM);
    double wide = Math.min(r.maxX(), eye.x + SEEN_FROM) - x0;
    double deep = Math.min(r.maxZ(), eye.z + SEEN_FROM) - z0;
    if (wide <= 0 || deep <= 0) return;
    ClientLevel level = mc.level;
    RandomSource random = level.getRandom();
    double each = s.fireflies() * SettingsLoader.fireflies() / PER_BLOCKS / FIREFLY_LASTS;
    int color = SettingsLoader.fireflyColor();
    for (int n = (int) (wide * deep * each + random.nextDouble()); n > 0; n--) {
      double x = x0 + random.nextDouble() * wide;
      double y = s.street().ground() + random.nextDouble() * FIREFLIES_UP_TO;
      double z = z0 + random.nextDouble() * deep;
      if (level.getBlockState(BlockPos.containing(x, y, z)).isSolidRender()) continue;
      Particle p = mc.particleEngine.createParticle(ParticleTypes.FIREFLY, x, y, z, 0, 0, 0);
      if (p instanceof SingleQuadParticle firefly) {
        firefly.scale((float) SettingsLoader.fireflySize());
        firefly.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
      }
    }
  }
}
