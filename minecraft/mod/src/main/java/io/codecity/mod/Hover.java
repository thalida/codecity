package io.codecity.mod;

import io.codecity.core.settings.HoverLook;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Lights up what someone looks at, before its card shows, only for whoever looks at it. */
@Environment(EnvType.CLIENT)
public final class Hover {
  /** How lit each is, from 0 to 1. */
  private static final Map<Object, Double> LIT = new HashMap<>();
  private static Supplier<? extends List<?>> more = List::of;
  private static double last;

  private Hover() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(at -> Safely.run("The outline", () -> draw(at)));
  }

  /** Lights up more than what someone looks at in a city. */
  public static void alsoOn(Supplier<? extends List<?>> there) {
    more = there;
  }

  public static boolean isLit() {
    return !LIT.isEmpty();
  }

  static double of(Object what) {
    return LIT.isEmpty() ? 0 : LIT.getOrDefault(what, 0.0);
  }

  /** Adds what is lit where it was too far to be one of the nearest. */
  static <T> List<Nearest<T>> with(
      List<Nearest<T>> near, Class<T> kind, Function<T, Vec3> place, Vec3 eye) {
    if (LIT.isEmpty()) return near;
    List<Nearest<T>> all = new ArrayList<>(near);
    all.removeIf(n -> of(n.what()) > n.clear());
    LIT.forEach(
        (what, lit) -> {
          if (!kind.isInstance(what) || all.stream().anyMatch(n -> n.what().equals(what))) return;
          Vec3 from = place.apply(kind.cast(what)).subtract(eye);
          all.add(new Nearest<>(kind.cast(what), from.toVector3f(), from.length(), lit));
        });
    return all;
  }

  private static void draw(LevelSubmitContext frame) {
    double now = Util.getMillis() / 1000.0;
    HoverLook look = SettingsLoader.hover();
    step(look, now - last);
    last = now;
    if (LIT.isEmpty()) return;
    if (!look.outline()) return;
    Outline.keepOnly(LIT.keySet());
    // The game's own line can't fade, so it comes and goes halfway.
    LIT.forEach(
        (what, lit) -> {
          if (lit >= 0.5) Outline.draw(frame, what, look.color());
        });
  }

  private static void step(HoverLook look, double passed) {
    List<Object> on = new ArrayList<>(more.get());
    if (FileCard.lookedAt() != null) on.add(FileCard.lookedAt());
    if (!look.shown()) on.clear();
    if (on.isEmpty() && IconRenderer.here() == null) LIT.clear();
    on.forEach(what -> LIT.putIfAbsent(what, 0.0));
    double brighter = look.comes() == 0 ? 1 : passed / look.comes();
    double dimmer = look.goes() == 0 ? 1 : passed / look.goes();
    LIT.replaceAll((what, lit) -> Math.clamp(lit + (on.contains(what) ? brighter : -dimmer), 0, 1));
    LIT.entrySet().removeIf(e -> e.getValue() == 0 && !on.contains(e.getKey()));
  }
}
