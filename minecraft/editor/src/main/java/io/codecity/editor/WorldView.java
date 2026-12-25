package io.codecity.editor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Looks at one thing in the world through the open middle of the menus, from any side. */
final class WorldView {
  private static final float FRONT = 180;
  private static final float ABOVE = 14;
  /** Past the tallest thing the world has room for. */
  private static final double FAR = 1000;

  private final EditorScreen ui;
  private AABB on;
  private float yaw = FRONT;
  private float pitch = ABOVE;
  private double away;

  WorldView(EditorScreen ui) {
    this.ui = ui;
  }

  /** Looks at all of it from the front. */
  void show(AABB thing) {
    boolean first = on == null;
    boolean elsewhere = first || !on.getCenter().closerThan(thing.getCenter(), 1);
    if (!first && on.equals(thing)) return;
    on = thing;
    if (!elsewhere) return;
    yaw = FRONT;
    pitch = ABOVE;
    away = 0;
  }

  private double tan() {
    return Math.tan(Math.toRadians(Minecraft.getInstance().options.fov().get() / 2.0));
  }

  /** The open part is off the screen's middle, so the camera stands to one side by this much. */
  private double aside() {
    double middle = (ui.middle() + ui.width - EditorScreen.SIDE) / 2.0;
    return (middle / ui.width - .5) * 2 * tan() * ui.width / ui.height;
  }

  private double enough() {
    double open = (double) (ui.width - EditorScreen.SIDE - ui.middle()) / ui.height;
    double half = Math.max(on.getYsize(), on.getXsize() / open) / 2;
    return half / tan() * 1.7 + on.getZsize() / 2 + 1;
  }

  void turn(double dx, double dy) {
    yaw += (float) dx * .8f;
    pitch = Math.clamp(pitch + (float) dy * .8f, -80, 89);
  }

  void zoom(double up) {
    away = Math.clamp((away == 0 ? enough() : away) * Math.pow(.88, up), 2, FAR / 2);
  }

  void hold(LocalPlayer me) {
    if (on == null) return;
    double far = away == 0 ? enough() : away;
    Vec3 ahead = Vec3.directionFromRotation(pitch, yaw);
    Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
    Vec3 eye = on.getCenter().subtract(ahead.scale(far)).subtract(right.scale(aside() * far));
    double y = Math.max(eye.y, Workshop.GROUND + 1.2);
    me.snapTo(eye.x, y - me.getEyeHeight(), eye.z, yaw, pitch);
  }

  /** The block at a place on the screen. */
  BlockPos under(double x, double y) {
    Minecraft mc = Minecraft.getInstance();
    var camera = mc.gameRenderer.mainCamera();
    double tan = Math.tan(Math.toRadians(camera.getFov() / 2));
    double across = (x / ui.width * 2 - 1) * tan * ui.width / ui.height;
    double up = (1 - y / ui.height * 2) * tan;
    Vector3f way =
        new Vector3f(camera.forwardVector())
            .add(new Vector3f(camera.leftVector()).mul((float) -across))
            .add(new Vector3f(camera.upVector()).mul((float) up));
    Vec3 from = camera.position();
    Vec3 to = from.add(new Vec3(way.x, way.y, way.z).normalize().scale(FAR));
    BlockHitResult hit =
        mc.level.clip(
            new ClipContext(
                from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
    return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos().immutable();
  }
}
