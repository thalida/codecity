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
  /** How bright a halo is from its middle to its rim, as online. */
  private static final float[][] FADE = {
    {0, 0.85f}, {0.08f, 0.55f}, {0.2f, 0.3f}, {0.4f, 0.12f}, {0.65f, 0.04f}, {0.85f, 0.01f}, {1, 0}
  };
  private static final Identifier WHITE = CodeCityMod.id("textures/white.png");
  private static final int ROUND = 32;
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
    halo(frame, look.outer(), radius, look.light(now, 0.5));
    halo(frame, look.inner(), radius, look.light(now, 0));
    pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(now * look.spin() % (2 * Math.PI)));
    pose.scale((float) radius, (float) radius, (float) radius);
    body(frame, look);
    pose.popPose();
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
    out.submitCustomGeometry(
        frame.poseStack(), RenderTypes.debugQuads(),
        (p, to) -> {
          for (int i = 0; i < shape.faces().size(); i++) {
            Vector3f[] f = shape.faces().get(i);
            int color = ARGB.color(clear, look.faces().get(i % look.faces().size()));
            // Drawn in fours, so the last corner is there twice.
            for (Vector3f at : new Vector3f[] {f[0], f[1], f[2], f[2]})
              to.addVertex(p, at).setColor(color);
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

  /** Rings around the middle, facing whoever looks. As the game draws beams, they hide nothing. */
  private static void halo(LevelSubmitContext frame, GemLook.Halo halo, double radius, int color) {
    if (halo.strength() == 0) return;
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.rotate(frame.levelState().cameraRenderState.orientation);
    float wide = (float) (radius * halo.width() / 2);
    pose.scale(wide, wide, wide);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            pose, RenderTypes.beaconBeam(WHITE, true),
            (p, to) -> {
              for (int ring = 1; ring < FADE.length; ring++)
                for (int i = 0; i < ROUND; i++) {
                  corner(to, p, FADE[ring - 1], i, halo, color);
                  corner(to, p, FADE[ring], i, halo, color);
                  corner(to, p, FADE[ring], i + 1, halo, color);
                  corner(to, p, FADE[ring - 1], i + 1, halo, color);
                }
            });
    pose.popPose();
  }

  private static void corner(
      VertexConsumer to, PoseStack.Pose p, float[] fade, int i, GemLook.Halo halo, int color) {
    double angle = 2 * Math.PI * i / ROUND;
    int light = (int) Math.round(255 * Math.min(1, fade[1] * halo.strength()));
    to.addVertex(p, (float) Math.cos(angle) * fade[0], (float) Math.sin(angle) * fade[0], 0)
        .setColor(ARGB.color(light, color))
        .setUv(0, 0)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightCoordsUtil.FULL_BRIGHT)
        .setNormal(p, 0, 0, 1);
  }
}
