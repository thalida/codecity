package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Finds players shut inside a building, where there is nothing to see and no door opens. Being under
 * its porch or roof is fine, as long as there is a way out through the air.
 */
final class WayOut {
  /** From the edge of the plot, onto the street. */
  private static final double ONTO_STREET = 1.5;

  private WayOut() {}

  /** In front of the building's door, facing it. Empty for anyone who can get out themselves. */
  static Optional<CityTravel.Arrival> from(ServerPlayer player) {
    if (player.isSpectator()) return Optional.empty();
    ServerLevel level = player.level();
    BlockPos at = player.blockPosition();
    if (isUnderSky(level, at)
        || !(level.getChunkSource().getGenerator() instanceof CityChunkGenerator made))
      return Optional.empty();
    CityDrawing city = made.drawing().orElse(null);
    if (city == null) return Optional.empty();
    return city.city().buildings().stream()
        .filter(b -> b.base().contains(at.getX(), at.getZ()) && city.buildings().has(b))
        .findFirst()
        .filter(b -> isShutIn(level, player.getBoundingBox(), b.base()))
        .map(b -> before(b, city.buildings().door(b)));
  }

  private static CityTravel.Arrival before(CityBuilding b, Vec3 door) {
    Direction out = towards(b.door());
    Vec3 at = door.add(Vec3.atLowerCornerOf(out.getUnitVec3i()).scale(ONTO_STREET));
    return new CityTravel.Arrival(at, out.getOpposite().toYRot());
  }

  private static Direction towards(Facing side) {
    return Direction.valueOf(side.name());
  }

  private static boolean isUnderSky(ServerLevel level, BlockPos at) {
    return level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) <= at.getY();
  }

  /** Looks through all the air around the player for a way off the plot or up to the sky. */
  private static boolean isShutIn(ServerLevel level, AABB player, BlockRect plot) {
    Deque<BlockPos> next = new ArrayDeque<>();
    BlockPos.betweenClosedStream(player.deflate(0.01)).map(BlockPos::immutable).forEach(next::add);
    Set<BlockPos> seen = new HashSet<>(next);
    while (!next.isEmpty()) {
      BlockPos at = next.remove();
      if (!plot.contains(at.getX(), at.getZ()) || isUnderSky(level, at)) return false;
      for (Direction way : Direction.values()) {
        BlockPos to = at.relative(way);
        if (!seen.contains(to) && isOpen(level, at, to)) {
          seen.add(to);
          next.add(to);
        }
      }
    }
    return true;
  }

  private static boolean isOpen(ServerLevel level, BlockPos a, BlockPos b) {
    Vec3 from = Vec3.atCenterOf(a);
    Vec3 to = Vec3.atCenterOf(b);
    return level.getBlockState(a).getCollisionShape(level, a).clip(from, to, a) == null
        && level.getBlockState(b).getCollisionShape(level, b).clip(from, to, b) == null;
  }
}
