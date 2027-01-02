package io.codecity.mod;

import io.codecity.core.pack.Air;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Plays the notes of a street's own style as someone walks in under its arch, for them alone. */
@Environment(EnvType.CLIENT)
final class ArchSounds {
  /** Farther in one tick is no step but a jump to somewhere else. */
  private static final double STEP = 4;
  private static final double OCTAVE = 12;

  private static final Function<String, Optional<Holder<SoundEvent>>> SOUNDS =
      Util.memoize(name -> CityLife.found(name, AirNames::sound));

  private static ClientLevel level;
  private static Vec3 before;
  private static List<Note> next = List.of();
  /** When each last played, by its folder. */
  private static final Map<String, Long> played = new HashMap<>();
  private static int heard;

  private record Note(long at, SoundEvent sound, float loud, float pitch) {}

  private ArchSounds() {}

  /** How many arches have sounded so far. */
  static int heard() {
    return heard;
  }

  static boolean isPlaying() {
    return !next.isEmpty();
  }

  static void tick(Minecraft mc, List<CityLife.Living> streets) {
    if (mc.level != level) {
      level = mc.level;
      before = null;
      next = List.of();
      played.clear();
    }
    if (mc.player == null) return;
    Vec3 at = mc.player.position();
    long now = level.getGameTime();
    if (before != null && !at.equals(before) && at.distanceTo(before) < STEP)
      for (CityLife.Living s : streets)
        if (!s.street().isIn(before) && s.street().isIn(at) && s.street().isUnder(at))
          arrive(s, now);
    before = at;
    List<Note> left = new ArrayList<>();
    for (Note n : next)
      if (n.at > now) left.add(n);
      else
        level.playLocalSound(
            at.x, at.y, at.z, n.sound, SoundSource.AMBIENT, n.loud, n.pitch, false);
    next = left;
  }

  /**
   * On a worn street the tune is quieter, and runs down like an old music box: slower, and lower
   * until on a full ruin its lowest note is the lowest the game can play.
   */
  private static void arrive(CityLife.Living living, long now) {
    CityIcons.Street s = living.street();
    double left = living.left();
    Air.Arrival a = s.air().arrival();
    double down = (OCTAVE + Collections.min(a.notes())) * living.worn();
    double loud = a.loud() * left * SettingsLoader.archLoudness();
    long again = ticks(SettingsLoader.archAgain());
    Long last = played.get(s.path());
    if (a.sound().isBlank() || loud == 0 || last != null && now - last < again) return;
    played.put(s.path(), now);
    Optional<Holder<SoundEvent>> sound = SOUNDS.apply(a.sound());
    if (sound.isEmpty()) return;
    heard++;
    List<Note> all = new ArrayList<>();
    for (int i = 0; i < a.notes().size(); i++)
      all.add(
          new Note(
              now + ticks(i * a.apart() * Math.pow(2, down / OCTAVE)), sound.get().value(),
              (float) (loud * Math.pow(a.fades(), i)),
              (float) Math.pow(2, (a.notes().get(i) - down) / OCTAVE)));
    next = all;
  }

  private static long ticks(double seconds) {
    return Math.round(seconds * SharedConstants.TICKS_PER_SECOND);
  }
}
