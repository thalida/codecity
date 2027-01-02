package io.codecity.mod;

import io.codecity.core.amount.Fade;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Streets edited lately hum, and ones left alone creak and drip. Which sounds, sounds.json says. */
@Environment(EnvType.CLIENT)
final class StreetSounds {
  private static final SoundEvent HUM =
      SoundEvent.createVariableRangeEvent(CodeCityMod.id("street.hum"));
  private static final SoundEvent CREAK =
      SoundEvent.createVariableRangeEvent(CodeCityMod.id("street.old"));

  private static final int TICKS = 20;

  private static Hum hum;
  private static int creaks;

  private StreetSounds() {}

  /** One hum that follows the player, so passing from street to street has no gaps. */
  private static final class Hum extends AbstractTickableSoundInstance {
    private float wanted;

    Hum() {
      super(HUM, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
      looping = true;
      relative = true;
      attenuation = Attenuation.NONE;
      // The game doesn't start a silent sound.
      volume = 0.01f;
    }

    @Override
    public void tick() {
      volume =
          (float) Fade.near(volume, wanted, SettingsLoader.streetSoundFade(), CityLife.TICK);
    }
  }

  static float humming() {
    return hum == null ? 0 : hum.wanted;
  }

  /** How many creaks and drips have played. */
  static int creaks() {
    return creaks;
  }

  /** Whether one of a city's sounds that go on is playing. */
  static boolean isHeard() {
    return hum != null && Minecraft.getInstance().getSoundManager().isActive(hum);
  }

  /** @param here the street around the player, or empty away from any */
  static void tick(Minecraft mc, Vec3 eye, boolean inCity, Optional<CityLife.Living> here) {
    if (!inCity) {
      // At once, so it never follows anyone out of a city.
      if (hum != null) mc.getSoundManager().stop(hum);
      hum = null;
      return;
    }
    RandomSource random = mc.level.getRandom();
    double every = SettingsLoader.streetCreaksEvery() * TICKS;
    float loud = (float) SettingsLoader.streetCreaks();
    here.filter(s -> loud > 0 && random.nextDouble() * every < s.worn().share())
        .ifPresent(s -> creak(mc, eye, s, loud, random));
    double hums = here.map(s -> s.worn().between(1, 0) * s.street().near(eye)).orElse(0.0);
    hum(mc, (float) (hums * SettingsLoader.streetHum()));
  }

  private static void hum(Minecraft mc, float wanted) {
    if (hum == null || !mc.getSoundManager().isActive(hum)) {
      if (wanted == 0) return;
      hum = new Hum();
      mc.getSoundManager().play(hum);
    }
    hum.wanted = wanted;
  }

  /** Somewhere on the street near the player. */
  private static void creak(
      Minecraft mc, Vec3 eye, CityLife.Living s, float loud, RandomSource random) {
    BlockRect r = s.street().grounds().closest(eye.x, eye.z);
    double x = near(eye.x, r.minX(), r.maxX(), random);
    double z = near(eye.z, r.minZ(), r.maxZ(), random);
    float pitch = Mth.randomBetween(random, 0.8f, 1.1f);
    mc.getSoundManager()
        .play(
            new SimpleSoundInstance(
                CREAK, SoundSource.AMBIENT, loud, pitch, random, x, s.street().ground() + 1, z));
    creaks++;
  }

  private static double near(double eye, double least, double most, RandomSource random) {
    double half = SettingsLoader.streetAirReach() / 2;
    double from = Math.max(least, eye - half);
    double to = Math.min(most, eye + half);
    return from >= to ? Math.clamp(eye, least, most) : from + random.nextDouble() * (to - from);
  }
}
