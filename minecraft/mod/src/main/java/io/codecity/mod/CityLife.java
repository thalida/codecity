package io.codecity.mod;

import io.codecity.core.city.Ranks;
import io.codecity.core.pack.Air;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Brings streets to life: each style has its own air, and forgotten ones have fog and creaks. */
@Environment(EnvType.CLIENT)
public final class CityLife {
  /** The oldest anything gets. */
  private static final double OLDEST = 100;

  /** The game puts particles no farther from the player than this. */
  private static final double SEEN_FROM = 32;
  /** What is left of a change when it counts as done. */
  private static final double DONE = 0.05;

  /** By what a pack calls them, or empty where the game has nothing like it. */
  private static final Function<String, Optional<ParticleOptions>> PARTICLES =
      Util.memoize(says -> found(says, AirNames::particle));

  private static final Function<String, Optional<BackgroundMusic>> MUSIC =
      Util.memoize(says -> found(says, name -> new BackgroundMusic(AirNames.sound(name))));

  private static Supplier<List<CityIcons.Street>> more = List::of;

  private static List<CityIcons.Street> city = List.of();
  /** From 0, its newest street, to 1, its most forgotten one. */
  private static double[] ranks = {};

  /** The streets whose air can be seen from here. */
  private static List<Breath> near = List.of();

  private static double fog;

  /** The light of the streets around the player, and how much of it there is, from 0 to 1. */
  private static final Vector3f LIGHT = new Vector3f(1);
  private static double lit;

  /**
   * A street, and how it compares with the others.
   *
   * @param rank from 0, the newest, to 1, the most forgotten
   */
  record Living(CityIcons.Street street, double rank) {
    /** From 1 on the most forgotten street to the least where the ones with fog end, or 0. */
    double fog() {
      double streets = SettingsLoader.foggyStreets();
      double newer = 1 - rank;
      if (streets == 0 || newer > streets) return 0;
      return Mth.lerp(newer / streets, 1, SettingsLoader.streetFogLeast());
    }

    double away(Vec3 from) {
      BlockRect r = street.road();
      double x = Math.clamp(from.x, r.minX(), r.maxX());
      double z = Math.clamp(from.z, r.minZ(), r.maxZ());
      return from.distanceTo(new Vec3(x, street.ground(), z));
    }
  }

  private record Breath(
      Living street, List<AmbientParticle> particles, Optional<BackgroundMusic> music) {}

  private CityLife() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> Safely.run("Street life", () -> tick(mc)));
  }

  /** Shows them in more places than cities. */
  public static void alsoOn(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  /** How thick the fog of the street the player is on is, from 0 to 1. */
  public static double fog() {
    return fog;
  }

  /** What the game makes of lamps' light, in the colors of the streets around the player. */
  static Vector3fc light(Vector3fc was) {
    return new Vector3f(was).lerp(LIGHT, (float) (lit * SettingsLoader.streetLight()));
  }

  private static void shine(Vec3 eye, double reach) {
    Vector3f sum = new Vector3f();
    double all = 0;
    for (Breath b : near) {
      String color = b.street.street.air().light();
      double away = b.street.away(eye);
      double here = color.isEmpty() || away >= reach ? 0 : 1 - away / reach;
      all += here;
      if (here > 0)
        sum.add(
            ARGB.vector3fFromRGB24(Integer.parseInt(color.substring(1), 16)).mul((float) here));
    }
    double ease = ease(SettingsLoader.streetLightFade());
    if (all > 0) LIGHT.lerp(sum.div((float) all), lit == 0 ? 1 : (float) ease);
    lit = Mth.lerp(ease, lit, Math.min(1, all));
  }

  /** What drifts through the air here. Where streets meet it is some of each, by how near they are. */
  static List<AmbientParticle> particles(Vec3 at) {
    double reach = SettingsLoader.streetAirReach();
    double[] here = new double[near.size()];
    double all = 0;
    for (int i = 0; i < here.length; i++) {
      double away = near.get(i).street.away(at);
      here[i] = away < reach ? 1 - away / reach : away == 0 ? 1 : 0;
      all += here[i];
    }
    if (all == 0) return List.of();
    List<AmbientParticle> out = new ArrayList<>();
    for (int i = 0; i < here.length; i++) {
      // Shared out where streets overlap, so a crossing has no more than either of them.
      float share = (float) (here[i] / Math.max(1, all));
      if (share > 0)
        for (AmbientParticle p : near.get(i).particles)
          out.add(new AmbientParticle(p.particle(), p.probability() * share));
    }
    return out;
  }

  static Optional<BackgroundMusic> music(Vec3 at) {
    return breath(at).flatMap(Breath::music);
  }

  private static Optional<Breath> breath(Vec3 at) {
    return near.stream()
        .min(Comparator.comparingDouble(b -> b.street.away(at)))
        .filter(b -> b.street.away(at) <= SettingsLoader.streetAirReach());
  }

  /** How a street compares with the others. */
  static Living living(CityIcons.Street s) {
    int i = city.indexOf(s);
    return new Living(s, i < 0 ? s.facts().age() / OLDEST : ranks[i]);
  }

  private static void tick(Minecraft mc) {
    if (mc.level == null) near = List.of();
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
    double reach = SettingsLoader.streetAirReach();
    // Any corner of the box the game fills, which is farther than its sides.
    double seen = reach + SEEN_FROM * Math.sqrt(3);
    near = streets.stream().filter(s -> s.away(eye) <= seen).map(CityLife::breath).toList();
    shine(eye, reach);
    ArchSounds.tick(mc, streets);
    CityTouch.tick(mc, breath(eye).map(b -> b.street.street.air()));
    // Only the street someone is on, or a forgotten one would fill a busy one beside it with fog.
    double thickest =
        reach == 0
            ? 0
            : breath(eye).map(b -> b.street.fog() * (1 - b.street.away(eye) / reach)).orElse(0.0);
    fog =
        Mth.lerp(
            ease(SettingsLoader.streetFogFade()), fog, thickest * SettingsLoader.streetFog());
  }

  /** How much of what is left of a change happens each tick, for one that takes this long. */
  static double ease(double seconds) {
    double ticks = seconds * SharedConstants.TICKS_PER_SECOND;
    return ticks == 0 ? 1 : 1 - Math.pow(DONE, 1 / ticks);
  }

  private static Breath breath(Living s) {
    Air air = s.street.air();
    double many = SettingsLoader.streetParticles() / 100;
    List<AmbientParticle> particles = new ArrayList<>();
    for (Air.Drift d : air.drifts()) {
      double much = Math.min(1, d.percent(s.street.facts().age() / OLDEST) * many);
      if (much > 0)
        PARTICLES
            .apply(d.particle())
            .ifPresent(p -> particles.add(new AmbientParticle(p, (float) much)));
    }
    boolean plays = SettingsLoader.streetMusic() && !air.music().isBlank();
    return new Breath(s, particles, plays ? MUSIC.apply(air.music()) : Optional.empty());
  }

  static <S, T> Optional<T> found(S says, Function<S, T> find) {
    try {
      return Optional.of(find.apply(says));
    } catch (IllegalArgumentException e) {
      CodeCityMod.LOG.error("A pack's air is left out: {}", e.getMessage());
      return Optional.empty();
    }
  }
}
