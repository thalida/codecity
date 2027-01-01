package io.codecity.mod;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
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

  /** Colors nothing, but hides what is drawn after it and is further away. */
  private static final RenderType COVER =
      RenderType.create(
          "codecity_gem_cover",
          RenderSetup.nonOitBuilder(
                  RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                      .withLocation(CodeCityMod.id("pipeline/gem_cover"))
                      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                      .withVertexShader("core/position_color")
                      .withFragmentShader("core/position_color")
                      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                      .withPrimitiveTopology(PrimitiveTopology.QUADS)
                      .withCull(false)
                      .withColorTargetState(
                          new ColorTargetState(
                              Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.WRITE_NONE))
                      .withDepthStencilState(DepthStencilState.DEFAULT)
                      .build())
              .createRenderSetup());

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
    if (look.form() == GemLook.Form.PLAIN) {
      body(frame, look);
      List<Vector3f> corners = shape(look).faces().stream().flatMap(Arrays::stream).toList();
      shell(frame, corners, look.inner(), look.light(now, 0));
      shell(frame, corners, look.outer(), look.light(now, 0.5));
    } else tesseract(frame, look, Tesseract.of(shape(look), look, now), now);
    pose.popPose();
    CityName.draw(frame, gem, look, now);
  }

  /** How far its beam's light reaches to each side, for someone this far away. */
  static double beamReach(GemLook look, double far) {
    return look.beam() / 2 * Math.max(1, far / WIDENS) * GLOW;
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

  /** As bright as it should look: shader packs make whatever is drawn like a beam far brighter. */
  private static int shaded(int color) {
    return Shaders.isOn() ? ARGB.scaleRGB(color, (float) SettingsLoader.gemShaded()) : color;
  }

  private static GemShape shape(GemLook look) {
    return look.form() == GemLook.Form.CUBE ? GemShape.CUBE : GemShape.sides(look.sides());
  }

  /** @param near from 0 for the far, inner half of a tesseract to 1 for the outer one around it */
  private record Side(Vector3f[] at, int color, double near) {}

  /** As solid and as colorful as the plain gem, but the half on the outside is stained glass. */
  private static void tesseract(
      LevelSubmitContext frame, GemLook look, Tesseract shape, double now) {
    var corners = shape.corners();
    double least = corners.stream().mapToDouble(Tesseract.Corner::near).min().orElseThrow();
    double most = corners.stream().mapToDouble(Tesseract.Corner::near).max().orElseThrow();
    List<Side> sides = new ArrayList<>();
    for (int[] f : shape.faces()) {
      double near = Arrays.stream(f).mapToDouble(i -> corners.get(i).near()).average().orElseThrow();
      sides.add(
          new Side(
              Arrays.stream(f).mapToObj(i -> corners.get(i).at()).toArray(Vector3f[]::new),
              look.faces().get(sides.size() % look.faces().size()),
              (near - least) / Math.max(1e-6, most - least)));
    }
    // Clear sides don't hide what is drawn after them, so the light around it comes first.
    List<Vector3f> outline = corners.stream().map(Tesseract.Corner::at).toList();
    shell(frame, outline, look.outer(), look.light(now, 0.5));
    shell(frame, outline, look.inner(), look.light(now, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.beaconBeam(WHITE, true),
            (p, to) ->
                sides.stream()
                    .sorted(Comparator.comparingDouble((Side f) -> away(p, f.at())).reversed())
                    .forEach(
                        f -> {
                          double solid = Math.max(0, 1 - 2 * f.near());
                          double shown = look.clear() + (1 - look.clear()) * solid;
                          int color = ARGB.color((int) Math.round(255 * shown), f.color());
                          side(p, to, isBehind(p, f.at()) ? turned(f.at()) : f.at(), color);
                          side(p, to, isBehind(p, f.at()) ? f.at() : turned(f.at()), color);
                        }));
    lines(
        frame, look,
        shape.edges().stream()
            .map(e -> new Vector3f[] {corners.get(e[0]).at(), corners.get(e[1]).at()})
            .toList());
    cover(frame, sides.stream().map(Side::at).toList());
  }

  /** The game draws glass after the gem, so the frames of panes behind it would show on top of it. */
  private static void cover(LevelSubmitContext frame, List<Vector3f[]> sides) {
    // With this on, the game sorts everything clear by itself.
    if (Minecraft.getInstance().gameRenderer.useImprovedTransparency()) return;
    frame
        .submitNodeCollector()
        .order(1)
        .submitCustomGeometry(
            frame.poseStack(), COVER,
            (p, to) -> {
              for (Vector3f[] f : sides)
                for (int i = 0; i < 4; i++)
                  to.addVertex(p, f[Math.min(i, f.length - 1)]).setColor(ARGB.opaque(0));
            });
  }

  /** How far the middle of a side is from the eye. */
  private static double away(PoseStack.Pose p, Vector3f[] side) {
    Vector3f middle = new Vector3f();
    for (Vector3f at : side) middle.add(at);
    return p.pose().transformPosition(middle.div(side.length)).length();
  }

  /** The same side seen from behind, since the game leaves out sides that face away. */
  private static Vector3f[] turned(Vector3f[] side) {
    return List.of(side).reversed().toArray(Vector3f[]::new);
  }

  private static void corner(PoseStack.Pose p, VertexConsumer to, Vector3f at, int color) {
    lit(p, to.addVertex(p, at), color);
  }

  private static void lit(PoseStack.Pose p, VertexConsumer to, int color) {
    to.setColor(color)
        .setUv(0, 0)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightCoordsUtil.FULL_BRIGHT)
        .setNormal(p, 0, 1, 0);
  }

  private static void body(LevelSubmitContext frame, GemLook look) {
    GemShape shape = shape(look);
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
    lines(frame, look, shape.edges());
    if (clear < 255) cover(frame, shape.faces());
  }

  private static void lines(LevelSubmitContext frame, GemLook look, List<Vector3f[]> edges) {
    float line =
        Minecraft.getInstance()
            .gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    frame.submitNodeCollector().submitCustomGeometry(
        frame.poseStack(), RenderTypes.lines(),
        (p, to) -> {
          for (Vector3f[] e : edges) {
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
    // Drawn in fours, so the last corner of three is there twice.
    for (int i = 0; i < 4; i++) corner(p, to, f[Math.min(i, f.length - 1)], shaded(color));
  }

  /** One even light behind the gem, in its outline as it looks from here. */
  private static void shell(
      LevelSubmitContext frame, List<Vector3f> corners, GemLook.Halo halo, int color) {
    if (halo.strength() == 0) return;
    int light = ARGB.color((int) Math.round(255 * Math.min(1, halo.strength())), shaded(color));
    float wide = (float) halo.width() / 2;
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.beaconBeam(WHITE, true),
            (p, to) -> {
              Vector3f middle = p.pose().transformPosition(new Vector3f());
              Vector3f ahead = new Vector3f(middle).normalize();
              Vector3f right = new Vector3f(ahead).cross(0, 1, 0);
              if (right.length() < 1e-3) right.set(1, 0, 0);
              right.normalize();
              Vector3f up = new Vector3f(right).cross(ahead);
              List<Vector3f> places =
                  corners.stream()
                      .map(c -> p.pose().transformPosition(new Vector3f(c).mul(wide)))
                      .toList();
              // Behind all of it, and as much bigger, so it looks the same without covering any.
              float back = (float) places.stream().mapToDouble(middle::distance).max().orElse(0);
              Vector3f behind = new Vector3f(ahead).mul(middle.length() + back);
              List<Vector2f> seen = new ArrayList<>();
              for (Vector3f at : places) {
                float deep = at.dot(ahead);
                // Right beside it, some of its light would be behind the eye.
                if (deep <= 0.1f) return;
                at.mul(behind.length() / deep);
                seen.add(new Vector2f(at.dot(right), at.dot(up)));
              }
              List<Vector3f> around =
                  outline(seen).stream()
                      .map(c -> new Vector3f(behind).fma(c.x, right).fma(c.y, up))
                      .toList();
              for (int i = 1; i + 1 < around.size(); i++)
                for (int at : new int[] {0, i, i + 1, i + 1}) {
                  Vector3f c = around.get(at);
                  lit(p, to.addVertex(c.x, c.y, c.z), light);
                }
            });
  }

  /** The points around the outside of these, counterclockwise. */
  private static List<Vector2f> outline(List<Vector2f> points) {
    List<Vector2f> sorted =
        points.stream()
            .distinct()
            .sorted(Comparator.comparingDouble((Vector2f c) -> c.x).thenComparingDouble(c -> c.y))
            .toList();
    List<Vector2f> out = new ArrayList<>();
    for (List<Vector2f> half : List.of(sorted, sorted.reversed())) {
      int from = out.size();
      for (Vector2f c : half) {
        while (out.size() >= from + 2 && !turnsLeft(out.get(out.size() - 2), out.getLast(), c))
          out.removeLast();
        out.add(c);
      }
      out.removeLast();
    }
    return out;
  }

  private static boolean turnsLeft(Vector2f a, Vector2f b, Vector2f c) {
    return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x) > 0;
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
