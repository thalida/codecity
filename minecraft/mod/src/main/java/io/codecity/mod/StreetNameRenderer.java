package io.codecity.mod;

import io.codecity.core.city.FileIcons;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Floats a street's name in front of its entrance, on whichever side you are. From on the street,
 * the one it comes out on is named under it, with arrows to where that goes.
 */
@Environment(EnvType.CLIENT)
public final class StreetNameRenderer {
  /** Within this many blocks of an entrance's middle a name goes over to its other side. */
  private static final double CROSSES = 2;
  /** Over this many blocks a name shows, once someone is no longer right under it. */
  private static final double SHOWS = 3;

  /** Room between a street's name and the one under it, as a share of the lower one's height. */
  private static final double UNDER = 0.35;
  /** Within this many blocks of an entrance the street it comes out on starts. */
  private static final int COMES_OUT = 8;

  private static Supplier<List<CityIcons.Street>> more = List::of;

  private StreetNameRenderer() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(
        at -> Safely.run("Street names", () -> draw(at)));
  }

  /** Shows names in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  /**
   * A name as someone sees it from where they are.
   *
   * @param height in blocks. A long one is smaller, so it stays over its own street
   * @param clear from 0, not there for someone right under it, to 1
   */
  private record Shown(
      CityIcons.Street street, String name, double height, Vec3 middle, double clear) {
    private static Shown of(CityIcons.Street s, Vec3 eye) {
      String name = s.name();
      double height =
          FloatingLabel.height(
              name,
              s.width() * SettingsLoader.streetNameSize(),
              s.width() * SettingsLoader.streetNameRoom());
      Font font = Minecraft.getInstance().font;
      double half = height * font.width(name) / font.lineHeight / 2;
      double x = eye.x - s.x();
      double z = eye.z - s.z();
      double away = Math.hypot(x, z);
      double ahead = x * Math.sin(s.way()) + z * Math.cos(s.way());
      double aside = away == 0 ? 0 : Math.sqrt(Math.max(0, 1 - ahead * ahead / (away * away)));
      // It faces whoever looks, so from the side it needs its own width to stay clear of the stones.
      double front = s.deep() + SettingsLoader.streetNameFront() + half * aside;
      double out = front * Math.clamp(ahead / CROSSES, -1, 1);
      // One without anything built there counts as tall as its street is wide.
      double tall = s.y() > s.ground() ? s.y() - s.ground() : s.width();
      double up = Math.max(tall * SettingsLoader.streetNameHeight(), height);
      return new Shown(
          s, name, height,
          new Vec3(
              s.x() + out * Math.sin(s.way()), s.ground() + up, s.z() + out * Math.cos(s.way())),
          Math.clamp((away - front) / SHOWS, 0, 1));
    }

    /** Room for the name whichever way it faces. */
    private AABB space(Font font) {
      double wide = height * font.width(name) / font.lineHeight;
      return AABB.ofSize(middle, wide, height, wide);
    }
  }

  /** Whether it has a name of its own: the main street's is over the gem already. */
  private static boolean isNamed(CityIcons.Street s) {
    return !s.path().equals(LayoutEngine.ROOT_PATH);
  }

  /** Whether someone looks at its name. */
  static boolean isSeen(CityIcons.Street s, Vec3 eye, Vec3 to) {
    return isNamed(s) && sign(s, eye).clip(eye, to).isPresent();
  }

  private static AABB sign(CityIcons.Street s, Vec3 eye) {
    return Shown.of(s, eye).space(Minecraft.getInstance().font);
  }

  private static void draw(LevelSubmitContext frame) {
    int most = SettingsLoader.mostStreetNames();
    if (most == 0) return;
    var camera = frame.levelState().cameraRenderState;
    List<Shown> all =
        Stream.concat(IconRenderer.streets().stream(), more.get().stream())
            .filter(StreetNameRenderer::isNamed)
            .map(s -> Shown.of(s, camera.pos))
            .filter(s -> s.clear > 0)
            .toList();
    if (all.isEmpty()) return;
    Font font = Minecraft.getInstance().font;
    var near =
        Nearest.of(
            all, Shown::middle, s -> camera.cullFrustum.isVisible(s.space(font)), camera.pos, most);
    int fill = SettingsLoader.streetNameColor();
    int outline = SettingsLoader.streetNameOutline();
    double symbol = SettingsLoader.streetSymbol();
    for (Nearest<Shown> n : near) {
      double size =
          n.what().height() * SettingsLoader.hover().size(Hover.of(n.what().street));
      new FloatingLabel(
              FileIcons.FOLDER, ARGB.opaque(fill), size * symbol, n.what().name, size, fill, outline)
          .draw(frame, n.at(), n.clear() * n.what().clear);
      crossing(frame, n, size, fill, outline);
    }
  }

  /** The street ahead of someone about to leave theirs, like the lower sign on a real corner. */
  private static void crossing(
      LevelSubmitContext frame, Nearest<Shown> n, double above, int fill, int outline) {
    CityIcons.Street s = n.what().street;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    boolean on = s.road().contains((int) Math.floor(eye.x), (int) Math.floor(eye.z));
    double share = SettingsLoader.crossingName();
    if (share == 0 || !on || !s.isIn(eye) || s.isOver(eye)) return;
    String name = arrows(s);
    double size =
        FloatingLabel.height(
            name, above * share, s.width() * SettingsLoader.streetNameRoom());
    float down = (float) (above / 2 + size * (UNDER + 0.5));
    new FloatingLabel("", 0, 0, name, size, fill, outline)
        .draw(frame, n.at().sub(0, down, 0, new Vector3f()), n.clear() * n.what().clear);
  }

  /** The name of the street this one comes out on, with an arrow to each side it goes on to. */
  private static String arrows(CityIcons.Street s) {
    double rightX = -Math.cos(s.way());
    double rightZ = Math.sin(s.way());
    return IconRenderer.streets().stream()
        .filter(o -> !o.equals(s) && isBefore(o, s))
        .findFirst()
        .map(
            o -> {
              boolean left = goesOn(o, s, -rightX, -rightZ);
              boolean right = goesOn(o, s, rightX, rightZ);
              return (left ? "← " : "") + s.out() + (right ? " →" : "");
            })
        .orElse("← " + s.out() + " →");
  }

  /** Whether a street is the one right outside another's entrance. */
  private static boolean isBefore(CityIcons.Street o, CityIcons.Street s) {
    if (!o.name().equals(s.out())) return false;
    for (int out = 0; out <= COMES_OUT + s.deep(); out++) {
      double x = s.x() + out * Math.sin(s.way());
      double z = s.z() + out * Math.cos(s.way());
      if (o.road().contains((int) Math.floor(x), (int) Math.floor(z))) return true;
    }
    return false;
  }

  /** Whether there is more of a street this way than the crossing itself. */
  private static boolean goesOn(CityIcons.Street o, CityIcons.Street s, double x, double z) {
    BlockRect r = o.road();
    double far = Math.abs(x) > Math.abs(z)
        ? (x > 0 ? r.maxX() - s.x() : s.x() - r.minX())
        : (z > 0 ? r.maxZ() - s.z() : s.z() - r.minZ());
    return far > s.width();
  }

  /**
   * Whether someone can read a street's name over its entrance from here.
   *
   * @param least how big it has to be to the eye, as its height by how far away it is
   */
  static boolean isRead(CityIcons.Street s, CameraRenderState camera, double least) {
    Minecraft mc = Minecraft.getInstance();
    if (SettingsLoader.mostStreetNames() == 0 || !isNamed(s)) return false;
    Shown name = Shown.of(s, camera.pos);
    return name.clear == 1
        && name.height / camera.pos.distanceTo(name.middle) >= least
        && camera.cullFrustum.isVisible(name.space(mc.font))
        && mc.level
                .clip(
                    new ClipContext(
                        camera.pos, name.middle, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                        mc.player))
                .getType()
            == HitResult.Type.MISS;
  }
}
