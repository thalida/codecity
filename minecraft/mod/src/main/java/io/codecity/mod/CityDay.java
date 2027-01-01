package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyDay;
import io.codecity.core.settings.SkyLook;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.MoonPhase;

/** What time it is in a city, and how its sky and light look then. */
@Environment(EnvType.CLIENT)
public final class CityDay {
  private static final double TICKS = 24_000;

  /** How high the sun or the moon is once all of it shows, as the sine of the angle. */
  private static final double UP = 0.05;

  private static Supplier<Optional<Shown>> asked = Optional::empty;

  private CityDay() {}

  /** @param turn how much of the day is over, from sunrise */
  public record Shown(double turn, double rain) {}

  /** Shows another time and weather than the world's own. */
  public static void show(Supplier<Optional<Shown>> what) {
    asked = what;
  }

  private static double days() {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null) return SkyDay.MIDNIGHT;
    var clock =
        level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CityWorlds.CLOCK);
    return level.clockManager().getInstance(clock).totalTicks() / TICKS;
  }

  private static double turn() {
    if (!SettingsLoader.skyDay().changes()) return SkyDay.MIDNIGHT;
    double now = asked.get().map(Shown::turn).orElseGet(CityDay::days);
    return now - Math.floor(now);
  }

  /** Minecraft's own count, with the time that shows. */
  public static long ticks() {
    return Math.round((Math.floor(days()) + turn()) * TICKS);
  }

  private static double rain() {
    ClientLevel level = Minecraft.getInstance().level;
    return asked.get().map(Shown::rain).orElseGet(
        () -> level == null ? 0.0 : (double) level.getRainLevel(1));
  }

  private static double thunder() {
    ClientLevel level = Minecraft.getInstance().level;
    return level == null || asked.get().isPresent() ? 0 : level.getThunderLevel(1);
  }

  static SkyLook look() {
    SkyLook clear = SettingsLoader.skyDay().at(turn());
    return SettingsLoader.rainSky().over(clear, rain(), thunder());
  }

  /** How high the sun is: 0 where it comes up, a quarter turn at noon. */
  public static float angle() {
    return (float) (2 * Math.PI * turn());
  }

  /** The same as Minecraft counts it: in degrees, with 0 at noon. */
  static float sunAngle() {
    return (float) Math.toDegrees(angle()) - 90;
  }

  public static float sun() {
    return shows(Math.sin(angle()));
  }

  /** Across from the sun. */
  public static float moon() {
    return shows(-Math.sin(angle()));
  }

  /** Neither of them shows under the city, or through rain. */
  private static float shows(double high) {
    return (float) (Math.clamp((high + UP) / (2 * UP), 0, 1) * (1 - rain()));
  }

  public static MoonPhase phase() {
    MoonPhase[] all = MoonPhase.values();
    return all[Math.floorMod((long) Math.floor(days()), all.length)];
  }
}
