package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.FileIcons;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureProviderMipped2d;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Floats each file's icon above its building, always facing whoever looks. */
@Environment(EnvType.CLIENT)
public final class IconRenderer {
  private static final Identifier SHEET = CodeCityMod.id("textures/file-icons.png");
  /** How often the sheet is halved, so faraway icons don't shimmer. */
  private static final int HALVINGS = 4;
  private static final int CHUNK = 16;
  /** A share of how far away the last icon is. */
  private static final double FADES_OVER = 0.1;

  /** How much nearer an icon is than its badge, so the badge is always the one behind. */
  private static final float IN_FRONT = 0.002f;

  private static final int WHITE = 0xFFFFFFFF;

  private record Placed(Vector3f at, FileIcons.Spot spot, int color, double away) {}

  private static CityIcons city = new CityIcons(Level.OVERWORLD, List.of());
  private static Supplier<List<CityIcons.Icon>> more = List::of;

  private IconRenderer() {}

  static void start() {
    ClientLifecycleEvents.CLIENT_STARTED.register(
        mc ->
            mc.getTextureManager()
                .registerProvider(SHEET, new TextureProviderMipped2d(HALVINGS)));
    ClientPlayNetworking.registerGlobalReceiver(CityIcons.TYPE, (icons, context) -> city = icons);
    LevelRenderEvents.COLLECT_SUBMITS.register(IconRenderer::draw);
  }

  /** Shows icons in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Icon>> there) {
    more = there;
  }

  /** What the city the player is in has, empty until its server has said so. */
  static List<CityIcons.Icon> inCity() {
    Level level = Minecraft.getInstance().level;
    return level != null && level.dimension() == city.world() ? city.icons() : List.of();
  }

  private static void draw(LevelSubmitContext frame) {
    double size = SettingsLoader.iconSize();
    if (size == 0) return;
    var camera = frame.levelState().cameraRenderState;
    double limit = Minecraft.getInstance().options.getEffectiveRenderDistance() * CHUNK;
    double rise = SettingsLoader.iconHeight() + size / 2;
    List<Placed> seen = new ArrayList<>();
    place(inCity(), camera.pos, rise, limit, seen);
    place(more.get(), camera.pos, rise, limit, seen);
    if (seen.isEmpty()) return;
    // With too many, the first one left out marks where icons end, so they fade towards it.
    int most = SettingsLoader.mostIcons();
    seen.sort(Comparator.comparingDouble(Placed::away));
    double end = seen.size() > most ? seen.get(most).away : limit;
    List<Placed> shown = seen.subList(0, Math.min(most, seen.size()));

    double badge = SettingsLoader.badgeDarkness();
    float colored = (float) SettingsLoader.iconColor();
    float half = (float) size / 2;
    Vector3f right = camera.orientation.transform(new Vector3f(half, 0, 0));
    Vector3f up = camera.orientation.transform(new Vector3f(0, half, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(),
            RenderTypes.text(SHEET),
            (pose, out) -> {
              // Farthest first, so a near badge darkens what is behind it.
              for (Placed p : shown.reversed()) {
                double clear = Math.min(1, (end - p.away) / (end * FADES_OVER));
                if (badge > 0)
                  square(out, pose, p.at, FileIcons.BADGE, WHITE, clear * badge, right, up);
                Vector3f nearer = new Vector3f(p.at).mul(1 - IN_FRONT);
                int color = ARGB.srgbLerp(colored, WHITE, p.color);
                square(out, pose, nearer, p.spot, color, clear, right, up);
              }
            });
  }

  private static void place(
      List<CityIcons.Icon> icons, Vec3 eye, double rise, double limit, List<Placed> out) {
    for (CityIcons.Icon icon : icons) {
      double x = icon.x() - eye.x;
      double y = icon.y() + rise - eye.y;
      double z = icon.z() - eye.z;
      // The way the game's own fog measures it, so an icon goes when its building does.
      double away = Math.max(Math.hypot(x, z), Math.abs(y));
      if (away >= limit) continue;
      out.add(
          new Placed(
              new Vector3f((float) x, (float) y, (float) z),
              FileIcons.spot(icon.name()),
              ARGB.opaque(BuildingColors.ofIcon(icon.color())),
              away));
    }
  }

  private static void square(
      VertexConsumer out, PoseStack.Pose pose, Vector3f at, FileIcons.Spot s, int color,
      double shown, Vector3f right, Vector3f up) {
    int tint = ARGB.color((int) Math.round(255 * shown), color);
    corner(out, pose, new Vector3f(at).sub(right).add(up), tint, s.left(), s.top());
    corner(out, pose, new Vector3f(at).sub(right).sub(up), tint, s.left(), s.bottom());
    corner(out, pose, new Vector3f(at).add(right).sub(up), tint, s.right(), s.bottom());
    corner(out, pose, new Vector3f(at).add(right).add(up), tint, s.right(), s.top());
  }

  private static void corner(
      VertexConsumer out, PoseStack.Pose pose, Vector3f at, int color, float u, float v) {
    out.addVertex(pose, at.x, at.y, at.z)
        .setColor(color)
        .setUv(u, v)
        .setLight(LightCoordsUtil.FULL_BRIGHT);
  }
}
