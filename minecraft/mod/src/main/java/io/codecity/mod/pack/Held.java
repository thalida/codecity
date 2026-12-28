package io.codecity.mod.pack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What carries what among blocks that are not in a world yet. */
public final class Held {
  private Held() {}

  /** The blocks that something carries, down to the ones that stand on the ground. */
  public static Set<BlockPos> up(Map<BlockPos, BlockState> blocks, Predicate<BlockPos> onGround) {
    Set<BlockPos> out = new HashSet<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    blocks.forEach(
        (p, s) -> {
          if (solid(s) && onGround.test(p) && out.add(p)) next.add(p);
        });
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      BlockState s = blocks.get(p);
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        BlockState other = blocks.get(to);
        if (other == null || out.contains(to) || !solid(other) || !touch(s, other, d)) continue;
        out.add(to);
        next.add(to);
      }
    }
    return out;
  }

  /** Takes away what nothing holds, except what was meant to hang. Row 0 is on the ground. */
  public static void drop(Map<BlockPos, BlockState> blocks, Set<BlockPos> meant) {
    Set<BlockPos> hanging = loose(blocks);
    hanging.removeAll(meant);
    hanging.forEach(p -> blocks.put(p, Blocks.AIR.defaultBlockState()));
  }

  /** What nothing holds. Row 0 is on the ground. */
  public static Set<BlockPos> loose(Map<BlockPos, BlockState> blocks) {
    Set<BlockPos> out = new HashSet<>(blocks.keySet());
    out.removeIf(p -> !solid(blocks.get(p)));
    out.removeAll(up(blocks, p -> p.getY() == 0));
    return out;
  }

  /** Whether there is something to hold on to. Invisible light carries nothing. */
  public static boolean solid(BlockState s) {
    return !s.isAir() && !s.is(Blocks.LIGHT);
  }

  /** Whether it reaches down to what is under it. */
  public static boolean stands(BlockState s) {
    return reaches(s, Direction.DOWN) || !face(s, Direction.DOWN).isEmpty();
  }

  /** Whether two blocks beside each other meet, so not a full block over a low slab. */
  private static boolean touch(BlockState a, BlockState b, Direction way) {
    if (reaches(a, way) || reaches(b, way)) return true;
    return Shapes.joinIsNotEmpty(
        face(a, way), face(b, way.getOpposite()), BooleanOp.AND);
  }

  /** Fences, walls and panes only join their neighbors once they are in a world. */
  private static boolean reaches(BlockState s, Direction way) {
    if (s.getBlock() instanceof LanternBlock) return way.getAxis().isVertical();
    return way.getAxis().isHorizontal()
        && (s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock);
  }

  private static VoxelShape face(BlockState s, Direction way) {
    return s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(way);
  }
}
