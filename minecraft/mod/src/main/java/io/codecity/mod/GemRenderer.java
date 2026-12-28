package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** CodeCity's gem over the start of the city, with a light going up that shows from anywhere. */
@Environment(EnvType.CLIENT)
public final class GemRenderer {
  private static final Identifier WHITE = CodeCityMod.id("textures/white.png");
  private static final int SKY = BeaconRenderer.MAX_RENDER_Y;
  /** The game's own beams glow this much wider than they are. */
  private static final float GLOW =
      BeaconRenderer.BEAM_GLOW_RADIUS / BeaconRenderer.SOLID_BEAM_RADIUS;
  private static final double TICKS = 20;
  /** From this many blocks away beams stay as wide to the eye, as the game's own do. */
  private static final double WIDENS = 96;
  /** How solid each side of the plain beam is. */
  private static final double FAR = 0.45;
  private static final int[][] SIDES = {
    {-1, -1, 1, -1}, {1, -1, 1, 1}, {1, 1, -1, 1}, {-1, 1, -1, -1}
  };

  private static Supplier<List<CityIcons.Gem>> more = List::of;

  private GemRenderer() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(at -> Safely.run("The gem", () -> draw(at)));
  }

  /** Shows one in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Gem>> there) {
    more = there;
  }

  private static void draw(LevelSubmitContext frame) {
    CityIcons city = IconRenderer.here();
    if (city != null) draw(frame, city.gem());
    more.get().forEach(g -> draw(frame, g));
  }

  private static void draw(LevelSubmitContext frame, CityIcons.Gem gem) {
    GemLook look = SettingsLoader.gem();
    double now = Util.getMillis() / 1000.0;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    // The game draws nothing far away, but nearer and just as much smaller looks the same.
    double far = Math.hypot(gem.x() - eye.x, gem.z() - eye.z);
    double reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
    float nearer = (float) Math.min(1, reach / Math.max(1, far));
    pose.scale(nearer, nearer, nearer);
    pose.translate(gem.x() - eye.x, gem.y() - eye.y, gem.z() - eye.z);
    double radius = look.radius(gem.street());
    double bob = Math.sin(now * look.bobs()) * radius * look.bob();
    pose.translate(0, radius + gem.street() * look.lift() + bob, 0);
    if (look.beam() > 0) beam(frame, look, now, far, reach);
    pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(now * look.spin() % (2 * Math.PI)));
    pose.scale((float) radius, (float) radius, (float) radius);
    body(frame, look);
    shell(frame, look, look.inner(), look.light(now, 0));
    shell(frame, look, look.outer(), look.light(now, 0.5));
    pose.popPose();
    CityName.draw(frame, gem, look, now);
  }

  /** Fog hides the game's own beam from afar, so a plain one takes over there. */
  private static void beam(
      LevelSubmitContext frame, GemLook look, double now, double far, double reach) {
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    // The game puts its beams in the middle of a block.
    pose.translate(-0.5, 0, -0.5);
    float half = (float) (look.beam() / 2 * Math.max(1, far / WIDENS));
    int color = look.light(now, 0);
    BeaconRenderer.submitBeaconBeam(
        pose, frame.submitNodeCollector(), BeaconRenderer.BEAM_LOCATION, 1,
        (float) (now * TICKS % 800), 0, SKY, ARGB.opaque(color), half, half * GLOW);
    pose.popPose();
    double plain = Math.clamp(far / reach * 2 - 0.5, 0, 1);
    if (plain == 0) return;
    int shown = ARGB.color((int) Math.round(255 * FAR * plain), color);
    int none = ARGB.color(0, color);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            pose, RenderTypes.debugQuads(),
            (p, to) -> {
              for (int[] side : SIDES) {
                to.addVertex(p, side[0] * half, 0, side[1] * half).setColor(shown);
                to.addVertex(p, side[2] * half, 0, side[3] * half).setColor(shown);
                to.addVertex(p, side[2] * half, SKY, side[3] * half).setColor(none);
                to.addVertex(p, side[0] * half, SKY, side[1] * half).setColor(none);
              }
            });
  }

  private static void body(LevelSubmitContext frame, GemLook look) {
    GemShape shape = GemShape.sides(look.sides());
    int clear = (int) Math.round(255 * look.opacity());
    var out = frame.submitNodeCollector();
    // A solid one hides the beam inside it and the light behind it.
    out.submitCustomGeometry(
        frame.poseStack(), RenderTypes.beaconBeam(WHITE, clear < 255),
        (p, to) -> {
          for (int i = 0; i < shape.faces().size(); i++) {
            Vector3f[] f = shape.faces().get(i);
            if (!isBehind(p, f))
              side(p, to, f, ARGB.color(clear, look.faces().get(i % look.faces().size())));
          }
        });
    float line =
        Minecraft.getInstance()
            .gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    out.submitCustomGeometry(
        frame.poseStack(), RenderTypes.lines(),
        (p, to) -> {
          for (Vector3f[] e : shape.edges()) {
            Vector3f along = new Vector3f(e[1]).sub(e[0]).normalize();
            for (Vector3f at : e)
              to.addVertex(p, at)
                  .setColor(ARGB.opaque(look.edges()))
                  .setNormal(p, along)
                  .setLineWidth(line);
          }
        });
  }

  private static void side(PoseStack.Pose p, VertexConsumer to, Vector3f[] f, int color) {
    // Drawn in fours, so the last corner is there twice.
    for (Vector3f at : new Vector3f[] {f[0], f[1], f[2], f[2]})
      to.addVertex(p, at)
          .setColor(color)
          .setUv(0, 0)
          .setOverlay(OverlayTexture.NO_OVERLAY)
          .setLight(LightCoordsUtil.FULL_BRIGHT)
          .setNormal(p, 0, 1, 0);
  }

  /** Light around the gem, from its far sides alone so none of it lies over the gem. */
  private static void shell(
      LevelSubmitContext frame, GemLook look, GemLook.Halo halo, int color) {
    if (halo.strength() == 0) return;
    int light = ARGB.color((int) Math.round(255 * Math.min(1, halo.strength())), color);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    float wide = (float) halo.width() / 2;
    pose.scale(wide, wide, wide);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            pose, RenderTypes.beaconBeam(WHITE, true),
            (p, to) -> {
              for (Vector3f[] f : GemShape.sides(look.sides()).faces())
                // Turned around, since the game leaves out sides that face away.
                if (isBehind(p, f)) side(p, to, new Vector3f[] {f[2], f[1], f[0]}, light);
            });
    pose.popPose();
  }

  /** Whether a side faces away, so a clear gem never shows its own far sides through itself. */
  private static boolean isBehind(PoseStack.Pose p, Vector3f[] face) {
    Vector3f a = p.pose().transformPosition(new Vector3f(face[0]));
    Vector3f b = p.pose().transformPosition(new Vector3f(face[1]));
    Vector3f c = p.pose().transformPosition(new Vector3f(face[2]));
    Vector3f middle = p.pose().transformPosition(new Vector3f());
    Vector3f out = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
    if (out.dot(new Vector3f(a).sub(middle)) < 0) out.negate();
    return out.dot(a) >= 0;
  }
}
