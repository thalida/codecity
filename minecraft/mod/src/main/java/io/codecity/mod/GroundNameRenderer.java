package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.GroundName;
import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lays the name of the street someone is on flat on its road, a little ahead of them. On foot it
 * turns with them; from the sky it runs along the street, as on a map.
 */
@Environment(EnvType.CLIENT)
public final class GroundNameRenderer {
  /** Over carpets and slabs of moss, but under every curb. */
  private static final double OVER = 0.13;
  /** From the sky it lies over the plants in the middle of a road. */
  private static final double OVER_PLANTS = 1.3;
  /** How far it moves at a time to find room between plants, in blocks. */
  private static final double STEP = 0.5;
  /** How fast it gets there, in shares of the way a second. */
  private static final double SLIDES = 6;
  /** How long a new name takes to show, in seconds. */
  private static final double SHOWS = 0.3;
  /** The name over the entrance does instead from this share of its size to the eye. */
  private static final double AS_BIG = 0.3;
  private static final double NOWHERE = Double.NEGATIVE_INFINITY;
  /** What a curb takes on each side of a road. */
  private static final double CURB = 1;

  private static CityIcons.Street on;
  private static boolean above;
  /** When someone came onto it. */
  private static double since;
  /** Whether someone on foot looks down at it now. */
  private static boolean reads;
  /** How much of it shows, from 0 to 1. */
  private static double clear;
  /** How far ahead it lies, and when that was. */
  private static double lies = NOWHERE;
  private static double last;

  private GroundNameRenderer() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(
        at -> Safely.run("The street's name on the ground", () -> draw(at)));
  }

  /** The street whose name someone on foot reads as they look down, or null. */
  static CityIcons.Street readOnFoot() {
    return reads ? on : null;
  }

  /** The street whose name lies there now, or null. */
  static CityIcons.Street shown() {
    return on;
  }

  private static void draw(LevelSubmitContext frame) {
    CameraRenderState camera = frame.levelState().cameraRenderState;
    GroundName look = SettingsLoader.groundName();
    CityIcons.Street now = look.size() == 0 ? null : under(camera.pos, look.off());
    boolean high = now != null && now.isOver(camera.pos);
    double time = Util.getMillis() / 1000.0;
    if (now != on) since = time;
    if (now != on || high != above) {
      clear = 0;
      last = time;
      lies = NOWHERE;
    }
    on = now;
    above = high;
    reads = false;
    if (on != null) lay(frame, look, camera, time);
  }

  /** The street someone is on or over, or else the nearest that is near enough. */
  private static CityIcons.Street under(Vec3 eye, double off) {
    if (on != null && IconRenderer.streets().contains(on) && away(on, eye) == 0) return on;
    CityIcons.Street best = null;
    double nearest = off;
    for (CityIcons.Street s : IconRenderer.streets()) {
      double away = away(s, eye);
      if (away > nearest || best != null && away == nearest && s.width() >= best.width()) continue;
      best = s;
      nearest = away;
    }
    return best;
  }

  private static double away(CityIcons.Street s, Vec3 eye) {
    BlockRect r = s.road();
    double x = Math.max(0, Math.max(r.minX() - eye.x, eye.x - r.maxX()));
    double z = Math.max(0, Math.max(r.minZ() - eye.z, eye.z - r.maxZ()));
    return Math.hypot(x, z);
  }

  private static void lay(
      LevelSubmitContext frame, GroundName look, CameraRenderState camera, double time) {
    Vec3 eye = camera.pos;
    double yaw = camera.yRot;
    BlockRect r = on.road();
    boolean alongX = Math.abs(Math.sin(on.way())) > 0.5;
    double across = (alongX ? r.maxZ() - r.minZ() : r.maxX() - r.minX()) - 2 * CURB;
    double length = alongX ? r.maxX() - r.minX() : r.maxZ() - r.minZ();
    double symbol = SettingsLoader.streetSymbol();
    double wide = FloatingLabel.wide(on.name(), symbol);
    double up = eye.y - on.ground();
    double ahead = look.ahead(up, camera.xRot, above);
    double away = Math.hypot(up, lies == NOWHERE ? ahead : lies);
    double most = Math.min(look.seenFrom(up), look.screen() * CityName.screenWide() * away / wide);
    double size =
        above
            ? Math.min(Math.min(across * look.room(), most), length * look.room() / wide)
            : Math.min(most, across * look.room() / wide);
    double half = size * wide / 2;
    // Along the street it can only be turned one way or the other: the one nearer to upright.
    double turn = Math.toRadians(yaw);
    if (above) {
      double upright = alongX ? 0 : Math.PI / 2;
      turn = Math.cos(turn - upright) < 0 ? upright + Math.PI : upright;
    }
    double side = above ? size / 2 : half;
    double sideX = alongX ? half : side + CURB;
    double sideZ = alongX ? side + CURB : half;
    if (!above) {
      double from = ahead;
      while (from > 0 && !isFree(place(eye, yaw, from, r, sideX, sideZ), yaw, half)) from -= STEP;
      if (from > 0) ahead = from;
    }
    double passed = time - last;
    last = time;
    lies = lies == NOWHERE ? ahead : lies + (ahead - lies) * Math.min(1, passed * SLIDES);
    // The same name twice in view is once too often.
    boolean shows =
        look.isShown(time - since, camera.xRot, above)
            && !StreetNameRenderer.isRead(on, camera, size / away * AS_BIG);
    reads = shows && !above && look.isLookedAt(camera.xRot);
    clear = Math.clamp(clear + (shows ? passed : -passed) / SHOWS, 0, 1);
    if (clear == 0) return;
    Vec3 at = place(eye, yaw, lies, r, sideX, sideZ);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    double over = above ? OVER_PLANTS : OVER;
    pose.translate(at.x - eye.x, on.ground() + over - eye.y, at.z - eye.z);
    pose.rotate(Axis.YP.rotation((float) (Math.PI - turn)));
    pose.rotate(Axis.XP.rotation((float) (-Math.PI / 2)));
    int fill = SettingsLoader.streetNameColor();
    new FloatingLabel(
            FileIcons.FOLDER, ARGB.opaque(fill), size * symbol, on.name(), size, fill,
            SettingsLoader.streetNameOutline())
        .write(frame, look.opacity() * clear);
    pose.popPose();
  }

  /** This far in front of someone, but on the road. */
  private static Vec3 place(
      Vec3 eye, double yaw, double ahead, BlockRect road, double sideX, double sideZ) {
    double x = eye.x - Math.sin(Math.toRadians(yaw)) * ahead;
    double z = eye.z + Math.cos(Math.toRadians(yaw)) * ahead;
    return new Vec3(
        within(x, road.minX(), road.maxX(), sideX), on.ground(),
        within(z, road.minZ(), road.maxZ(), sideZ));
  }

  /** Whether nothing stands where the name would lie. */
  private static boolean isFree(Vec3 middle, double yaw, double half) {
    Level level = Minecraft.getInstance().level;
    for (double along = -half; along <= half; along += STEP) {
      BlockPos at =
          BlockPos.containing(
              middle.x + Math.cos(Math.toRadians(yaw)) * along, middle.y + OVER,
              middle.z + Math.sin(Math.toRadians(yaw)) * along);
      var shape = level.getBlockState(at).getCollisionShape(level, at);
      if (!shape.isEmpty() && shape.max(Direction.Axis.Y) > OVER) return false;
    }
    return true;
  }

  /** As near as it can be with room on both sides, or in the middle without. */
  private static double within(double at, double from, double to, double room) {
    double middle = (from + to) / 2;
    return Math.clamp(at, Math.min(middle, from + room), Math.max(middle, to - room));
  }
}
