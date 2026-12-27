package io.codecity.mod;

import io.codecity.core.render.BlockRect;
import io.codecity.core.render.WallSpace;
import io.codecity.core.render.WallSpace.Place;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Looks at the blocks of a building for where its picture can hang, one side at a time. */
@Environment(EnvType.CLIENT)
final class PictureWalls {
  private static final int CHUNK = 16;

  /**
   * One side of a plot, seen from outside.
   *
   * @param corner its lower left end
   * @param right along it, one block long
   * @param out away from the building
   */
  record Side(Vec3 corner, Vec3 right, Vec3 out, int wide, int deep) {
    static Side of(BlockRect r, double y, Direction way) {
      Vec3 out = new Vec3(way.getStepX(), 0, way.getStepZ());
      Vec3 right = new Vec3(way.getStepZ(), 0, -way.getStepX());
      double x = right.x > 0 || out.x < 0 ? r.minX() : r.maxX();
      double z = right.z > 0 || out.z < 0 ? r.minZ() : r.maxZ();
      int alongX = r.maxX() - r.minX();
      int alongZ = r.maxZ() - r.minZ();
      return way.getAxis() == Direction.Axis.Z
          ? new Side(new Vec3(x, y, z), right, out, alongX, alongZ)
          : new Side(new Vec3(x, y, z), right, out, alongZ, alongX);
    }

    Vec3 at(double along, double up, double depth) {
      return corner.add(right.scale(along)).add(0, up, 0).subtract(out.scale(depth));
    }
  }

  /** Room for a picture on a side. */
  record Spot(Side side, Place place) {}

  private PictureWalls() {}

  static List<Side> sides(BlockRect base, double y) {
    List<Side> out = new ArrayList<>();
    for (Direction way : Direction.Plane.HORIZONTAL) out.add(Side.of(base, y, way));
    return out;
  }

  /** Whether the player's game has all of the building yet. */
  static boolean isLoaded(ClientLevel level, BlockRect r) {
    for (int x = Math.floorDiv(r.minX(), CHUNK); x <= Math.floorDiv(r.maxX() - 1, CHUNK); x++)
      for (int z = Math.floorDiv(r.minZ(), CHUNK); z <= Math.floorDiv(r.maxZ() - 1, CHUNK); z++)
        if (!level.getChunkSource().hasChunk(x, z)) return false;
    return true;
  }

  /**
   * How far in the first block is that a picture can't go through, up to the middle. Where there is
   * none it says the whole way through, so a picture never hangs in the air beside a spire.
   */
  static int[][] depths(ClientLevel level, Side side, int tall) {
    int middle = side.deep / 2;
    int[][] out = new int[side.wide][tall];
    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
    for (int a = 0; a < side.wide; a++)
      for (int u = 0; u < tall; u++) {
        int d = 0;
        Vec3 from = side.at(a + 0.5, u + 0.5, 0.5);
        while (d < middle && !stops(level, at.set(
            from.x - d * side.out.x, from.y, from.z - d * side.out.z))) d++;
        out[a][u] = d < middle ? d : side.deep;
      }
    return out;
  }

  /** Not plants or cobwebs, which may poke out in front of one. */
  private static boolean stops(ClientLevel level, BlockPos at) {
    BlockState state = level.getBlockState(at);
    return !state.isAir() && !state.getCollisionShape(level, at).isEmpty();
  }

  static Optional<Spot> spot(
      Side side, int[][] depths, double wide, double high, int bottom, double uneven) {
    return WallSpace.find(depths, side.deep, wide, high, bottom, uneven)
        .map(p -> new Spot(side, p));
  }
}
