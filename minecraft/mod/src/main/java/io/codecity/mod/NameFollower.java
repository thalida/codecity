package io.codecity.mod;

import io.codecity.core.render.NameSpot;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Keeps the name of the building someone looks at near where they look, and takes it back to its
 * door afterwards.
 */
@Environment(EnvType.CLIENT)
final class NameFollower {
  /** Close enough to its door to be there, in blocks. */
  private static final double THERE = 0.02;

  /** Where the names are that aren't at their door. */
  private static final Map<CityIcons.Icon, Vec3> AWAY = new HashMap<>();
  private static double last;
  /** How much of the way names go in this frame, from 0 to 1. */
  private static double step;

  private NameFollower() {}

  /** Starts another frame. */
  static void next() {
    double now = Util.getMillis() / 1000.0;
    double time = SettingsLoader.doorLabelFollowTime();
    step = time == 0 ? 1 : 1 - Math.exp((last - now) / time * 3);
    last = now;
    if (IconRenderer.here() == null) AWAY.clear();
  }

  /**
   * Where a building's name is in this frame.
   *
   * @param door where it is while nobody looks
   * @param length how long it is, in blocks
   */
  static Vec3 place(CityIcons.Icon file, Vec3 door, double length, LevelSubmitContext frame) {
    boolean looks = file.equals(FileCard.file()) && SettingsLoader.doorLabelFollows();
    Vec3 at = AWAY.get(file);
    if (!looks && at == null) return door;
    if (at == null) at = door;
    Vec3 to = looks ? spot(file, door, length, frame) : door;
    // With nowhere to be, as right in front of a wall, it stays where it was.
    if (to == null) to = at;
    at = at.lerp(to, step);
    if (!looks && at.distanceTo(door) < THERE) AWAY.remove(file);
    else AWAY.put(file, at);
    return at;
  }

  private static Vec3 spot(
      CityIcons.Icon file, Vec3 door, double length, LevelSubmitContext frame) {
    var camera = frame.levelState().cameraRenderState;
    Vector3f way = camera.orientation.transform(new Vector3f(0, 0, -1));
    NameSpot spot =
        NameSpot.of(
            new NameSpot.Walls(file.base(), door.y, Math.max(door.y, file.y())),
            new NameSpot.Look(camera.pos.x, camera.pos.y, camera.pos.z, way.x, way.y, way.z),
            length / 2, SettingsLoader.doorLabelAbove());
    return spot == null ? null : new Vec3(spot.x(), spot.y(), spot.z());
  }
}
