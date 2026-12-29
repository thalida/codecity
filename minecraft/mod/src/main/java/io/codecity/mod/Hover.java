package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.render.BlockRect;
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
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Lights up what someone looks at, before its card shows, only for whoever looks at it. */
@Environment(EnvType.CLIENT)
public final class Hover {
  /** Clear of the walls it goes around. */
  private static final float OUT = 0.06f;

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
    if (look.ring().thick() == 0 || LIT.isEmpty()) return;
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

  /** A solid line around some ground. */
  private static void ring(
      LevelSubmitContext frame, BlockRect r, double foot, HoverLook.Ring ring, double lit,
      Vec3 eye) {
    Vec3 middle = new Vec3((r.minX() + r.maxX()) / 2.0, foot, (r.minZ() + r.maxZ()) / 2.0);
    float thick = (float) ring.thick(eye.distanceTo(middle));
    int color = ARGB.color((int) (255 * lit * ring.light()), ring.color());
    float low = (float) (foot + ring.lift() - eye.y);
    float high = low + thick;
    float west = (float) (r.minX() - OUT - eye.x);
    float east = (float) (r.maxX() + OUT - eye.x);
    float north = (float) (r.minZ() - OUT - eye.z);
    float south = (float) (r.maxZ() + OUT - eye.z);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.debugQuads(),
            (p, to) -> {
              bar(p, to, west - thick, low, north - thick, east + thick, high, north, color);
              bar(p, to, west - thick, low, south, east + thick, high, south + thick, color);
              bar(p, to, west - thick, low, north, west, high, south, color);
              bar(p, to, east, low, north, east + thick, high, south, color);
            });
  }

  private static void bar(
      PoseStack.Pose p, VertexConsumer to, float x0, float y0, float z0, float x1, float y1,
      float z1, int color) {
    for (float y : new float[] {y0, y1})
      side(p, to, color, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    for (float x : new float[] {x0, x1})
      side(p, to, color, x, y0, z0, x, y0, z1, x, y1, z1, x, y1, z0);
    for (float z : new float[] {z0, z1})
      side(p, to, color, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z);
  }

  private static void side(PoseStack.Pose p, VertexConsumer to, int color, float... corners) {
    for (int i = 0; i < corners.length; i += 3)
      to.addVertex(p, corners[i], corners[i + 1], corners[i + 2]).setColor(color);
  }
}
