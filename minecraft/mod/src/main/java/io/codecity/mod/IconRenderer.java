package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.FileIcons;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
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

  /** How much nearer an icon is than its badge, so the badge is always the one behind. */
  private static final float IN_FRONT = 0.002f;

  private static final int WHITE = 0xFFFFFFFF;

  private static CityIcons city = new CityIcons(Level.OVERWORLD, List.of(), List.of());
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
    return isHere() ? city.icons() : List.of();
  }

  static List<CityIcons.Street> streets() {
    return isHere() ? city.streets() : List.of();
  }

  private static boolean isHere() {
    Level level = Minecraft.getInstance().level;
    return level != null && level.dimension() == city.world();
  }

  private static void draw(LevelSubmitContext frame) {
    double size = SettingsLoader.iconSize();
    if (size == 0) return;
    var camera = frame.levelState().cameraRenderState;
    double rise = SettingsLoader.iconHeight() + size / 2;
    List<CityIcons.Icon> all = new ArrayList<>(inCity());
    all.addAll(more.get());
    var shown =
        Nearest.of(
            all,
            i -> new Vec3(i.x(), i.y() + rise, i.z()),
            i -> true,
            camera.pos,
            SettingsLoader.mostIcons());
    if (shown.isEmpty()) return;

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
              for (Nearest<CityIcons.Icon> n : shown) {
                if (badge > 0)
                  square(
                      out, pose, n.at(), FileIcons.BADGE, WHITE, n.clear() * badge, right, up);
                Vector3f nearer = new Vector3f(n.at()).mul(1 - IN_FRONT);
                int own = ARGB.opaque(BuildingColors.ofIcon(n.what().color()));
                int color = ARGB.srgbLerp(colored, WHITE, own);
                FileIcons.Spot icon = FileIcons.spot(n.what().name());
                square(out, pose, nearer, icon, color, n.clear(), right, up);
              }
            });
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
