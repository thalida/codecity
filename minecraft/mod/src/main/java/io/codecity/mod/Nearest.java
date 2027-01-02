package io.codecity.mod;

import io.codecity.core.amount.Fade;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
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

  /**
   * The nearest ones, as many as the setting says. They come farthest first, so whatever is nearer
   * is drawn over what's behind it.
   *
   * @param space the room each takes up, which it is in the middle of
   * @param view what can be seen, so nothing behind someone counts, or null for all around them
   */
  static <T> List<Nearest<T>> of(List<T> all, Function<T, AABB> space, Vec3 eye, Frustum view) {
    int most = SettingsLoader.mostShown();
    double limit = Minecraft.getInstance().options.getEffectiveRenderDistance() * CHUNK;
    List<Nearest<T>> seen = new ArrayList<>();
    for (T one : all) {
      AABB room = space.apply(one);
      Vec3 from = room.getCenter().subtract(eye);
      // The way the game's own fog measures it, so an icon goes when its building does.
      double away = Math.max(Math.hypot(from.x, from.z), Math.abs(from.y));
      if (away < limit && (view == null || view.isVisible(room)))
        seen.add(new Nearest<>(one, from.toVector3f(), away, 1));
    }
    seen.sort(Comparator.comparingDouble(Nearest::away));
    // With too many, the first one left out marks where they end, so they fade towards it.
    double end = seen.size() > most ? seen.get(most).away : limit;
    return seen.stream().limit(most).map(n -> n.fadedBy(end)).toList().reversed();
  }

  private Nearest<T> fadedBy(double end) {
    return new Nearest<>(what, at, away, Fade.far(away, end * (1 - FADES_OVER), end));
  }
}
