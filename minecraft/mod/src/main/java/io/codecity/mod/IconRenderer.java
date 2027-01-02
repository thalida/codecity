package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.FileIcons;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.settings.FileLabels;
import io.codecity.core.settings.NameFade;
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
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Floats each file's icon above its building, and its icon and name at its door. */
@Environment(EnvType.CLIENT)
public final class IconRenderer {
  static final Identifier SHEET = CodeCityMod.id("textures/file-icons.png");
  /** How often the sheet is halved, so faraway icons don't shimmer. */
  private static final int HALVINGS = 4;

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
    // Another world's cities have the same numbers.
    ClientPlayConnectionEvents.DISCONNECT.register(
        (connection, mc) -> mc.execute(() -> city = null));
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
    roofs(frame, all);
    doors(frame, all, SettingsLoader.doorLabels());
  }

  /** An icon over each building. */
  private static void roofs(LevelSubmitContext frame, List<CityIcons.Icon> all) {
    double size = SettingsLoader.iconSize();
    if (size == 0) return;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double up = SettingsLoader.iconHeight() + size / 2;
    Function<CityIcons.Icon, Vec3> place = i -> new Vec3(i.x(), i.y() + up, i.z());
    var near =
        Nearest.of(
            all, i -> AABB.ofSize(place.apply(i), size, size, size), eye,
            frame.levelState().cameraRenderState.cullFrustum);
    var shown = Hover.with(near, CityIcons.Icon.class, place, eye);
    if (!shown.isEmpty()) icons(frame, shown, (float) size / 2, eye.y);
  }

  /** The icon and name of each file where the way to its door meets the street. */
  private static void doors(LevelSubmitContext frame, List<CityIcons.Icon> all, FileLabels as) {
    if (as.nameSize() == 0) return;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double up = as.height() + as.nameSize() / 2;
    Function<CityIcons.Icon, Vec3> place = i -> new Vec3(i.doorX(), i.doorY() + up, i.doorZ());
    var near =
        Nearest.of(
            all, i -> label(i, place.apply(i), as), eye,
            frame.levelState().cameraRenderState.cullFrustum);
    for (Nearest<CityIcons.Icon> n : Hover.with(near, CityIcons.Icon.class, place, eye)) {
      CityIcons.Icon i = n.what();
      named(i, as.iconSize(), as.nameSize(), n.at().length()).draw(frame, n.at(), clear(n));
    }
  }

  /** Room for the widest its name gets, whichever way it faces. */
  private static AABB label(CityIcons.Icon i, Vec3 middle, FileLabels as) {
    double wide = Math.max(i.base().maxX() - i.base().minX(), i.base().maxZ() - i.base().minZ());
    return AABB.ofSize(middle, wide, as.iconSize() + as.nameSize(), wide);
  }

  private static double clear(Nearest<CityIcons.Icon> n) {
    return n.clear() * SettingsLoader.doorNameFade().clear(n.away(), Hover.of(n.what()));
  }

  /** @param away how far it is from the eye, in blocks */
  private static FloatingLabel named(CityIcons.Icon i, double iconSize, double size, double away) {
    int color = lit(i);
    int outline = SettingsLoader.streetNameOutline();
    double front = Math.max(i.base().maxX() - i.base().minX(), i.base().maxZ() - i.base().minZ());
    // It turns to whoever looks, so it has to fit across the street as well.
    double street = widths.getOrDefault(LayoutEngine.parentPath(i.path()), (float) front);
    double room = Math.min(front, street) * SettingsLoader.doorLabelRoom();
    String file =
        Hover.of(i) > 0 && SettingsLoader.doorLabelIsFull()
            ? i.file()
            : FloatingLabel.shortened(i.file(), iconSize, size, room);
    double most = SettingsLoader.doorLabelScreen() * CityName.screenWide() * away;
    double wide = FloatingLabel.wide(file, iconSize / size) * size;
    double fits = Math.min(1, most / wide);
    return new FloatingLabel(
        i.name(), color, iconSize * fits, file, size * fits, color, outline);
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
    NameFade fade = SettingsLoader.iconFade();
    Vector3f across = camera.orientation.transform(new Vector3f(half, 0, 0));
    Vector3f upward = camera.orientation.transform(new Vector3f(0, half, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(),
            RenderTypes.text(SHEET),
            (pose, out) -> {
              for (Nearest<CityIcons.Icon> n : shown) {
                double clear = n.clear() * fade.clear(n.away(), Hover.of(n.what()));
                float grown = (float) risen(n.what(), eye + n.at().y, eye);
                Vector3f right = new Vector3f(across).mul(grown);
                Vector3f up = new Vector3f(upward).mul(grown);
                if (badge > 0)
                  square(
                      out, pose, n.at(), FileIcons.BADGE, WHITE, clear * badge, right, up);
                Vector3f nearer = new Vector3f(n.at()).mul(1 - Layers.APART);
                FileIcons.Spot icon = FileIcons.spot(n.what().name());
                square(out, pose, nearer, icon, lit(n.what()), clear, right, up);
              }
            });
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
