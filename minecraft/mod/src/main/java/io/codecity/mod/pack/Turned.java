package io.codecity.mod.pack;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

/**
 * A piece of the city with a front. Everything in a pack has its front to the south, so its places,
 * counted from the left corner at the back, have to be turned to where they are in the city.
 */
public record Turned(BlockRect at, Facing front) {
  private boolean sideways() {
    return front == Facing.WEST || front == Facing.EAST;
  }

  /** From side to side, seen from the front. */
  public int wide() {
    return sideways() ? at.maxZ() - at.minZ() : at.maxX() - at.minX();
  }

  public int deep() {
    return sideways() ? at.maxX() - at.minX() : at.maxZ() - at.minZ();
  }

  public Rotation turn() {
    return switch (front) {
      case SOUTH -> Rotation.NONE;
      case WEST -> Rotation.CLOCKWISE_90;
      case NORTH -> Rotation.CLOCKWISE_180;
      case EAST -> Rotation.COUNTERCLOCKWISE_90;
    };
  }

  public Vec3 place(double x, double y, double z) {
    return switch (front) {
      case SOUTH -> new Vec3(at.minX() + x, y, at.minZ() + z);
      case WEST -> new Vec3(at.maxX() - z, y, at.minZ() + x);
      case NORTH -> new Vec3(at.maxX() - x, y, at.maxZ() - z);
      case EAST -> new Vec3(at.minX() + z, y, at.maxZ() - x);
    };
  }

  public BlockPos place(BlockPos p) {
    // Through the middle of the block, whose corner is another one once turned.
    return BlockPos.containing(place(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
  }

  /** The same ground, seen from its left or right side: what was that side is now the back. */
  public Turned from(boolean left) {
    Facing in =
        switch (front) {
          case SOUTH -> left ? Facing.EAST : Facing.WEST;
          case WEST -> left ? Facing.SOUTH : Facing.NORTH;
          case NORTH -> left ? Facing.WEST : Facing.EAST;
          case EAST -> left ? Facing.NORTH : Facing.SOUTH;
        };
    return new Turned(at, in);
  }

  /** A part of this, or beside it, with the same front. */
  public Turned part(int x, int z, int wide, int deep) {
    Vec3 a = place(x, 0, z);
    Vec3 b = place(x + wide, 0, z + deep);
    return new Turned(
        new BlockRect(
            (int) Math.min(a.x, b.x), (int) Math.min(a.z, b.z),
            (int) Math.max(a.x, b.x), (int) Math.max(a.z, b.z)),
        front);
  }
}
