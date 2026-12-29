package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.HoverLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.TreeForm;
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
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Lights up what someone looks at, before its card shows, only for whoever looks at it. */
@Environment(EnvType.CLIENT)
public final class Hover {
  /** Clear of the walls it goes around. */
  private static final float OUT = 0.06f;
  /** How high the line at its foot is, and how far its light falls, as a share of its height. */
  private static final float FOOT = 0.05f;
  private static final float FALLS = 0.8f;
  private static final double GLOW = 0.55;
  /** Into how many parts each side of it goes, so its colors run smoothly. */
  private static final int PARTS = 12;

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
          if (what instanceof CityIcons.Icon file)
            ring(frame, file.base(), file.doorY(), look.ring(), lit, eye);
          if (what instanceof CityForest.Standing t)
            ring(frame, trunk(t.tree()), t.foot() + 1, look.ring(), lit, eye);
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

  /** The ground its trunk and roots take. */
  private static BlockRect trunk(CityTree t) {
    TreeForm form = SettingsLoader.trees().form(t.grown(), t.when());
    int out = (int) Math.round(t.height() * form.trunk() / 2 * (1 + form.roots()));
    return new BlockRect(t.x() - out, t.z() - out, t.x() + out + 1, t.z() + out + 1);
  }

  /** Light standing around some ground, brightest at its foot, and falling outside it. */
  private static void ring(
      LevelSubmitContext frame, BlockRect r, double foot, HoverLook.Ring ring, double lit,
      Vec3 eye) {
    float ground = (float) (foot + ring.lift() - eye.y);
    float[] x = {(float) (r.minX() - OUT - eye.x), (float) (r.maxX() + OUT - eye.x)};
    float[] z = {(float) (r.minZ() - OUT - eye.z), (float) (r.maxZ() + OUT - eye.z)};
    double away =
        eye.distanceTo(
            new Vec3((r.minX() + r.maxX()) / 2.0, foot, (r.minZ() + r.maxZ()) / 2.0));
    double grown = ring.grown(away);
    double light = 255 * lit * ring.strength(away);
    GemLook gem = SettingsLoader.gem();
    float up = ground + FOOT * (float) grown;
    float top = up + (float) (ring.high() * grown);
    float out = (float) (ring.high() * grown) * FALLS;
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.debugQuads(),
            (p, to) -> {
              for (int i = 0; i < 4; i++) {
                float fromX = x[i == 1 || i == 2 ? 1 : 0];
                float fromZ = z[i / 2];
                float toX = x[i < 2 ? 1 : 0];
                float toZ = z[i == 1 || i == 2 ? 1 : 0];
                // Only its corners reach out both ways, or its light would be narrower between them.
                float sideX = i % 2 == 0 ? 0 : i == 1 ? out : -out;
                float sideZ = i % 2 == 1 ? 0 : i == 0 ? -out : out;
                for (int n = 0; n < PARTS; n++) {
                  float a = (float) n / PARTS;
                  float b = (n + 1f) / PARTS;
                  float ax = Mth.lerp(a, fromX, toX);
                  float az = Mth.lerp(a, fromZ, toZ);
                  float bx = Mth.lerp(b, fromX, toX);
                  float bz = Mth.lerp(b, fromZ, toZ);
                  int first = ring.at((i + a) / 4, last, gem);
                  int next = ring.at((i + b) / 4, last, gem);
                  int glowA = ARGB.color((int) (light * GLOW), first);
                  int glowB = ARGB.color((int) (light * GLOW), next);
                  wall(p, to, ax, az, bx, bz, ground, up, ARGB.color((int) light, first),
                      ARGB.color((int) light, next), 1);
                  wall(p, to, ax, az, bx, bz, up, top, glowA, glowB, 0);
                  float farA = n == 0 ? -1 : 0;
                  float farB = n == PARTS - 1 ? 1 : 0;
                  float alongX = out * Math.signum(toX - fromX);
                  float alongZ = out * Math.signum(toZ - fromZ);
                  at(p, to, ax, ground, az, ARGB.color((int) light, first));
                  at(p, to, bx, ground, bz, ARGB.color((int) light, next));
                  at(p, to, bx + sideX + farB * alongX, ground, bz + sideZ + farB * alongZ,
                      ARGB.color(0, next));
                  at(p, to, ax + sideX + farA * alongX, ground, az + sideZ + farA * alongZ,
                      ARGB.color(0, first));
                }
              }
            });
  }

  /** @param stays how much of the light there still is at the top, from 0 to 1 */
  private static void wall(
      PoseStack.Pose p, VertexConsumer to, float ax, float az, float bx, float bz, float low,
      float high, int a, int b, int stays) {
    at(p, to, ax, low, az, a);
    at(p, to, bx, low, bz, b);
    at(p, to, bx, high, bz, ARGB.color(ARGB.alpha(b) * stays, b));
    at(p, to, ax, high, az, ARGB.color(ARGB.alpha(a) * stays, a));
  }

  private static void at(
      PoseStack.Pose p, VertexConsumer to, float x, float y, float z, int color) {
    to.addVertex(p, x, y, z).setColor(color);
  }
}
