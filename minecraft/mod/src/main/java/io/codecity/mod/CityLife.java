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
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Brings streets to life: the newest have fireflies and hum, forgotten ones mist and creaks. */
@Environment(EnvType.CLIENT)
public final class CityLife {
  /** Nobody makes them out from farther away. */
  private static final int SEEN_FROM = 48;
  /** The oldest anything gets. */
  private static final double OLDEST = 100;

  private static final double PER_BLOCKS = 100;
  private static final double FIREFLIES_UP_TO = 6;
  private static final double MIST_UP_TO = 1;
  /** How many ticks the game's fireflies last, on average. */
  private static final double FIREFLY_LASTS = 250;

  private static Supplier<List<CityIcons.Street>> more = List::of;

  private static List<CityIcons.Street> city = List.of();
  /** From 0, its newest street, to 1, its most forgotten one. */
  private static double[] ranks = {};

  /**
   * A street, and how it compares with the others.
   *
   * @param old from -1, the newest, to 1, the most forgotten
   */
  record Living(CityIcons.Road road, double old) {}

  private CityLife() {}

  static void start() {
    ParticleProviderRegistry.getInstance()
        .register(
            CodeCityMod.MIST,
            sprites ->
                (type, level, x, y, z, xd, yd, zd, random) ->
                    new MistParticle(level, x, y, z, sprites.get(random)));
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> Safely.run("Street life", () -> tick(mc)));
  }

  /** Shows them in more places than cities. */
  public static void alsoOn(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  private static void tick(Minecraft mc) {
    if (mc.level == null || mc.isPaused()) return;
    Vec3 eye = mc.gameRenderer.mainCamera().position();
    if (city != IconRenderer.streets()) {
      city = IconRenderer.streets();
      ranks = Ranks.of(city.stream().mapToDouble(s -> s.road().age()).toArray());
    }
    List<Living> streets = new ArrayList<>();
    for (int i = 0; i < ranks.length; i++)
      streets.add(new Living(city.get(i).road(), 2 * ranks[i] - 1));
    for (CityIcons.Street s : more.get())
      streets.add(new Living(s.road(), 2 * s.road().age() / OLDEST - 1));
    StreetSounds.tick(mc, eye, streets);
    if (mc.options.particles().get() == ParticleStatus.MINIMAL) return;
    for (Living s : streets) on(mc, eye, s.road(), s.old());
  }

  /** Newer streets have fireflies, fewer the older they are, and from halfway on there's mist. */
  private static void on(Minecraft mc, Vec3 eye, CityIcons.Road road, double old) {
    double fireflies = SettingsLoader.fireflies() / PER_BLOCKS / FIREFLY_LASTS;
    double mist = SettingsLoader.mist() / PER_BLOCKS / MistParticle.LASTS;
    if (old < 0) over(mc, road, eye, ParticleTypes.FIREFLY, -old * fireflies, FIREFLIES_UP_TO);
    else over(mc, road, eye, CodeCityMod.MIST, old * mist, MIST_UP_TO);
  }

  /**
   * Adds some over the part of a road that is near.
   *
   * @param often how many a tick each block gets, on average
   */
  private static void over(
      Minecraft mc, CityIcons.Road road, Vec3 eye, ParticleOptions what, double often,
      double upTo) {
    BlockRect r = road.base();
    double x0 = Math.max(r.minX(), eye.x - SEEN_FROM);
    double z0 = Math.max(r.minZ(), eye.z - SEEN_FROM);
    double wide = Math.min(r.maxX(), eye.x + SEEN_FROM) - x0;
    double deep = Math.min(r.maxZ(), eye.z + SEEN_FROM) - z0;
    if (wide <= 0 || deep <= 0) return;
    ClientLevel level = mc.level;
    RandomSource random = level.getRandom();
    double due = wide * deep * often;
    for (int n = (int) (due + random.nextDouble()); n > 0; n--) {
      double x = x0 + random.nextDouble() * wide;
      double y = road.y() + random.nextDouble() * upTo;
      double z = z0 + random.nextDouble() * deep;
      if (level.getBlockState(BlockPos.containing(x, y, z)).isSolidRender()) continue;
      Particle p = mc.particleEngine.createParticle(what, x, y, z, 0, 0, 0);
      if (what == ParticleTypes.FIREFLY && p instanceof SingleQuadParticle firefly) {
        int color = SettingsLoader.fireflyColor();
        firefly.scale((float) SettingsLoader.fireflySize());
        firefly.setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
      }
    }
  }
}
