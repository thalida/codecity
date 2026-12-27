package io.codecity.studio;

import io.codecity.mod.pack.BuildingPack.Made;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Finds what is likely wrong in a grown plot. A line that starts with "look" may be on purpose. */
final class Check {
  private Check() {}

  /** @param built the same plot when new: what was loose already is not age's doing */
  static List<String> plot(Made made, Made built) {
    List<String> out = new ArrayList<>();
    Map<BlockPos, BlockState> blocks = new HashMap<>(made.blocks());
    blocks.values().removeIf(BlockState::isAir);
    if (made == built && blocks.values().stream().noneMatch(s -> s.getBlock() instanceof DoorBlock))
      out.add("look, no door");
    blocks.values().removeIf(s -> s.is(Blocks.LIGHT));
    Set<BlockPos> loose = loose(blocks);
    Map<BlockPos, BlockState> young = new HashMap<>(built.blocks());
    young.values().removeIf(s -> s.isAir() || s.is(Blocks.LIGHT));
    if (made != built) loose.removeAll(loose(young));
    if (!loose.isEmpty()) {
      BlockPos p = loose.iterator().next();
      out.add(
          (made == built ? "look, " : "") + loose.size() + " loose blocks, one at " + p + " "
              + blocks.get(p).getBlock());
    }
    return out;
  }

  private static Set<BlockPos> loose(Map<BlockPos, BlockState> blocks) {
    Set<BlockPos> out = new HashSet<>(blocks.keySet());
    out.removeAll(
        reach(blocks.keySet().stream().filter(p -> p.getY() <= 0).toList(), blocks::containsKey));
    return out;
  }

  private static Set<BlockPos> reach(Collection<BlockPos> from, Predicate<BlockPos> open) {
    Set<BlockPos> seen = new HashSet<>(from);
    Deque<BlockPos> next = new ArrayDeque<>(from);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        if (open.test(to) && seen.add(to)) next.add(to);
      }
    }
    return seen;
  }
}
