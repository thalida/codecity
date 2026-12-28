package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.render.BlockRect;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Lights up what someone looks at, before its card shows, only for whoever looks at it. */
@Environment(EnvType.CLIENT)
public final class Hover {
  /** Clear of the ground cover, and of the walls it goes around. */
  private static final float OVER = 0.13f;
  private static final float OUT = 0.06f;
  /** How high the line at its foot is, and how far its light falls, as a share of its height. */
  private static final float FOOT = 0.05f;
  private static final float FALLS = 0.8f;
  private static final double GLOW = 0.55;

  /** How lit each is, from 0 to 1. */
  private static final Map<Object, Double> LIT = new HashMap<>();
  private static Supplier<? extends List<?>> more = List::of;
  private static double last;

  private Hover() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(at -> Safely.run("The glow", () -> draw(at)));
  }

  /** Lights up more than what someone looks at in a city. */
  public static void alsoOn(Supplier<? extends List<?>> there) {
    more = there;
  }

  static boolean isLit() {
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
    if (look.ring().high() == 0 || LIT.isEmpty()) return;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    LIT.forEach(
        (what, lit) -> {
          if (what instanceof CityIcons.Icon file) ring(frame, file, look.ring(), lit, eye);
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

  /** Light standing around a plot, brightest at its foot, and falling on the ground outside it. */
  private static void ring(
      LevelSubmitContext frame, CityIcons.Icon file, HoverLook.Ring ring, double lit, Vec3 eye) {
    BlockRect r = file.base();
    float ground = (float) (file.doorY() + OVER - eye.y);
    float[] x = {(float) (r.minX() - OUT - eye.x), (float) (r.maxX() + OUT - eye.x)};
    float[] z = {(float) (r.minZ() - OUT - eye.z), (float) (r.maxZ() + OUT - eye.z)};
    double light = 255 * lit * ring.light();
    int foot = ARGB.color((int) light, ring.color());
    int glow = ARGB.color((int) (light * GLOW), ring.color());
    int none = ARGB.color(0, ring.color());
    float up = ground + FOOT;
    float top = up + (float) ring.high();
    float out = (float) ring.high() * FALLS;
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.debugQuads(),
            (p, to) -> {
              for (int i = 0; i < 4; i++) {
                float ax = x[i == 1 || i == 2 ? 1 : 0];
                float az = z[i / 2];
                float bx = x[i < 2 ? 1 : 0];
                float bz = z[i == 1 || i == 2 ? 1 : 0];
                wall(p, to, ax, az, bx, bz, ground, foot, up, foot);
                wall(p, to, ax, az, bx, bz, up, glow, top, none);
                float cx = x[0] + x[1];
                float cz = z[0] + z[1];
                at(p, to, ax, ground, az, glow);
                at(p, to, bx, ground, bz, glow);
                at(p, to, bx + out * Math.signum(2 * bx - cx), ground,
                    bz + out * Math.signum(2 * bz - cz), none);
                at(p, to, ax + out * Math.signum(2 * ax - cx), ground,
                    az + out * Math.signum(2 * az - cz), none);
              }
            });
  }

  private static void wall(
      PoseStack.Pose p, VertexConsumer to, float ax, float az, float bx, float bz, float low,
      int from, float high, int into) {
    at(p, to, ax, low, az, from);
    at(p, to, bx, low, bz, from);
    at(p, to, bx, high, bz, into);
    at(p, to, ax, high, az, into);
  }

  private static void at(
      PoseStack.Pose p, VertexConsumer to, float x, float y, float z, int color) {
    to.addVertex(p, x, y, z).setColor(color);
  }
}
