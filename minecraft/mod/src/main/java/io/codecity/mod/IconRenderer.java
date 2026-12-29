package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.FileIcons;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.settings.FileLabels;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Floats each file's icon above its building, and its icon and name at its door. */
@Environment(EnvType.CLIENT)
public final class IconRenderer {
  static final Identifier SHEET = CodeCityMod.id("textures/file-icons.png");
  /** How often the sheet is halved, so faraway icons don't shimmer. */
  private static final int HALVINGS = 4;

  /** How much nearer an icon is than its badge, so the badge is always the one behind. */
  private static final float IN_FRONT = 0.002f;

  private static final int WHITE = 0xFFFFFFFF;

  /** The last one a server told of, or null. */
  private static CityIcons city;
  /** How wide its streets are, by their folder. */
  private static Map<String, Float> widths = Map.of();
  private static Supplier<List<CityIcons.Icon>> more = List::of;

  private IconRenderer() {}

  static void start() {
    ClientLifecycleEvents.CLIENT_STARTED.register(
        mc ->
            mc.getTextureManager()
                .registerProvider(SHEET, new TextureProviderMipped2d(HALVINGS)));
    ClientPlayNetworking.registerGlobalReceiver(
        CityIcons.TYPE,
        (icons, context) -> {
          city = icons;
          widths = new HashMap<>();
          icons.streets().forEach(s -> widths.put(s.path(), s.width()));
          CityTitle.arrivedIn(icons);
          ArrivalShimmer.arrivedIn(icons);
        });
    LevelRenderEvents.COLLECT_SUBMITS.register(
        at -> Safely.run("File names and icons", () -> draw(at)));
  }

  /** Shows icons in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Icon>> there) {
    more = there;
  }

  /** What the city the player is in has, empty until its server has said so. */
  static List<CityIcons.Icon> inCity() {
    return isHere() ? city.icons() : List.of();
  }

  /** The city the player is in, or null. */
  static CityIcons here() {
    return isHere() ? city : null;
  }

  static List<CityIcons.Street> streets() {
    return isHere() ? city.streets() : List.of();
  }

  private static boolean isHere() {
    Level level = Minecraft.getInstance().level;
    return level != null && city != null && level.dimension() == city.world();
  }

  private static void draw(LevelSubmitContext frame) {
    List<CityIcons.Icon> all = new ArrayList<>(inCity());
    all.addAll(more.get());
    if (all.isEmpty()) return;
    roofs(frame, all, SettingsLoader.roofLabels());
    doors(frame, all, SettingsLoader.doorLabels());
  }

  /** An icon over each building, with the file's name under it if that is on. */
  private static void roofs(LevelSubmitContext frame, List<CityIcons.Icon> all, FileLabels as) {
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double middle = as.height() + as.nameSize() + as.iconSize() / 2;
    if (as.iconSize() > 0) {
      var shown =
          Nearest.of(
              all, over(middle), i -> true, eye, as.mostIcons());
      shown = Hover.with(shown, CityIcons.Icon.class, over(middle), eye);
      if (!shown.isEmpty()) icons(frame, shown, (float) as.iconSize() / 2, eye.y);
    }
    if (as.nameSize() == 0) return;
    double low = as.height() + as.nameSize() / 2;
    for (Nearest<CityIcons.Icon> n :
        Nearest.of(all, over(low), i -> true, eye, as.mostNames()))
      named(n.what(), 0, as.nameSize(), n.at().length()).draw(frame, n.at(), n.clear());
  }

  private static Function<CityIcons.Icon, Vec3> over(double up) {
    return i -> new Vec3(i.x(), i.y() + up, i.z());
  }

  /** The icon and name of each file where the way to its door meets the street. */
  private static void doors(LevelSubmitContext frame, List<CityIcons.Icon> all, FileLabels as) {
    if (as.nameSize() == 0) return;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double up = as.height() + as.nameSize() / 2;
    Function<CityIcons.Icon, Vec3> place = i -> new Vec3(i.doorX(), i.doorY() + up, i.doorZ());
    var near = Nearest.of(all, place, i -> true, eye, as.mostNames());
    for (Nearest<CityIcons.Icon> n : Hover.with(near, CityIcons.Icon.class, place, eye))
      named(n.what(), as.iconSize(), as.nameSize(), n.at().length())
          .draw(frame, n.at(), n.clear());
  }

  /** @param away how far it is from the eye, in blocks */
  private static FloatingLabel named(CityIcons.Icon i, double iconSize, double size, double away) {
    int color = lit(i);
    int outline = SettingsLoader.streetNameOutline();
    double front = Math.max(i.base().maxX() - i.base().minX(), i.base().maxZ() - i.base().minZ());
    // It turns to whoever looks, so it has to fit across the street as well.
    double street = widths.getOrDefault(LayoutEngine.parentPath(i.path()), (float) front);
    HoverLook hover = SettingsLoader.hover();
    double room = Math.min(front, street) * SettingsLoader.doorLabelRoom() / hover.size(1);
    double lit = Hover.of(i);
    String file =
        lit > 0 && SettingsLoader.doorLabelIsFull()
            ? i.file()
            : FloatingLabel.shortened(i.file(), iconSize, size, room);
    double most = SettingsLoader.doorLabelScreen() * CityName.screenWide() * away;
    double wide = FloatingLabel.wide(file, iconSize / size) * size;
    double grown = Math.min(hover.size(lit), most / wide);
    return new FloatingLabel(
        i.name(), color, iconSize * grown, file, size * grown, color, outline);
  }

  static int color(CityIcons.Icon icon) {
    int own = ARGB.opaque(BuildingColors.ofIcon(icon.color()));
    return ARGB.srgbLerp((float) SettingsLoader.iconColor(), WHITE, own);
  }

  /** Brighter while someone looks at its building. */
  private static int lit(CityIcons.Icon icon) {
    double much = Hover.of(icon) * SettingsLoader.hover().bright();
    return ARGB.srgbLerp((float) much, color(icon), WHITE);
  }

  private static void icons(
      LevelSubmitContext frame, List<Nearest<CityIcons.Icon>> shown, float half, double eye) {
    var camera = frame.levelState().cameraRenderState;
    double badge = SettingsLoader.badgeDarkness();
    Vector3f across = camera.orientation.transform(new Vector3f(half, 0, 0));
    Vector3f upward = camera.orientation.transform(new Vector3f(0, half, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(),
            RenderTypes.text(SHEET),
            (pose, out) -> {
              for (Nearest<CityIcons.Icon> n : shown) {
                float grown = grown(n, eye);
                Vector3f right = new Vector3f(across).mul(grown);
                Vector3f up = new Vector3f(upward).mul(grown);
                if (badge > 0)
                  square(
                      out, pose, n.at(), FileIcons.BADGE, WHITE, n.clear() * badge, right, up);
                Vector3f nearer = new Vector3f(n.at()).mul(1 - IN_FRONT);
                FileIcons.Spot icon = FileIcons.spot(n.what().name());
                square(out, pose, nearer, icon, lit(n.what()), n.clear(), right, up);
              }
            });
    for (Nearest<CityIcons.Icon> n : shown) {
      float size = grown(n, eye);
      outlined(
          frame, n.what(), n.at(), new Vector3f(across).mul(size), new Vector3f(upward).mul(size));
    }
  }

  private static float grown(Nearest<CityIcons.Icon> n, double eye) {
    double bigger = SettingsLoader.hover().size(Hover.of(n.what()));
    return (float) (bigger * risen(n.what(), eye + n.at().y, eye));
  }

  /** A line around the icon looked at from above, where it can hide the one around its building. */
  private static void outlined(
      LevelSubmitContext frame, CityIcons.Icon icon, Vector3f at, Vector3f right, Vector3f up) {
    HoverLook.Ring ring = SettingsLoader.hover().ring();
    if (at.y > 0 || Hover.of(icon) < 0.5 || ring.thick() == 0) return;
    int color = ARGB.opaque(ring.color());
    FileIcons.Spot s = FileIcons.BADGE;
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(),
            RenderTypes.outline(SHEET),
            (pose, out) -> square(out, pose, at, s, color, 1, right, up));
  }

  /** Smaller for someone on the ground, and all of its size once they are as high up as it is. */
  private static double risen(CityIcons.Icon icon, double at, double eye) {
    double ground = icon.doorY() + Player.DEFAULT_EYE_HEIGHT;
    double high = Math.max(1, at - ground);
    return Mth.lerp(Math.clamp((eye - ground) / high, 0, 1), SettingsLoader.iconOnStreet(), 1);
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
