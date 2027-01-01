package io.codecity.mod.pack;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Where rain and damp get to first: along the ground, under windows and ledges, at the edges of
 * roofs, and on a road beside whatever stands there. It goes by shape, so it works for any pack.
 *
 * @param open whether someone could see through a spot, as all around a building
 * @param ground the lowest row above the ground
 */
record Exposed(
    Predicate<BlockPos> open, Predicate<BlockPos> window, int ground) {
  boolean at(BlockPos p) {
    if (p.getY() < ground) return onGround(p);
    return isDamp(p);
  }

  private boolean onGround(BlockPos p) {
    return open.test(p.above())
        && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> !open.test(p.above().relative(d)));
  }

  private boolean isDamp(BlockPos p) {
    return Direction.Plane.HORIZONTAL.stream()
        .map(p::relative)
        .filter(open)
        .anyMatch(
            out ->
                p.getY() == ground
                    || window.test(p.above())
                    || !open.test(out.above())
                    || open.test(p.above()) && open.test(out.below()));
  }
}
