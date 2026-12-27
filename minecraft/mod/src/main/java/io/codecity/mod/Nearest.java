package io.codecity.mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * One of the things floating in a city that are near enough to draw.
 *
 * @param at from the player's eye
 * @param clear from 0, faded away, to 1
 */
@Environment(EnvType.CLIENT)
record Nearest<T>(T what, Vector3f at, double away, double clear) {
  private static final int CHUNK = 16;
  /** A share of how far away the last one is. */
  private static final double FADES_OVER = 0.1;

  /** The nearest ones, farthest first, so whatever is nearer is drawn over what's behind it. */
  static <T> List<Nearest<T>> of(
      List<T> all, Function<T, Vec3> place, Predicate<T> inView, Vec3 eye, int most) {
    double limit = Minecraft.getInstance().options.getEffectiveRenderDistance() * CHUNK;
    List<Nearest<T>> seen = new ArrayList<>();
    for (T one : all) {
      Vec3 from = place.apply(one).subtract(eye);
      // The way the game's own fog measures it, so an icon goes when its building does.
      double away = Math.max(Math.hypot(from.x, from.z), Math.abs(from.y));
      if (away < limit && inView.test(one))
        seen.add(new Nearest<>(one, from.toVector3f(), away, 1));
    }
    seen.sort(Comparator.comparingDouble(Nearest::away));
    // With too many, the first one left out marks where they end, so they fade towards it.
    double end = seen.size() > most ? seen.get(most).away : limit;
    return seen.stream().limit(most).map(n -> n.fadedBy(end)).toList().reversed();
  }

  private Nearest<T> fadedBy(double end) {
    return new Nearest<>(what, at, away, Math.min(1, (end - away) / (end * FADES_OVER)));
  }
}
