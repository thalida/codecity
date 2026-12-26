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
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Finds what is likely wrong in a grown plot. A line that starts with "look" may be on purpose. */
final class Check {
  private static final BlockState AIR = Blocks.AIR.defaultBlockState();

  private Check() {}

  /** @param built the same plot when new: a hole that age made inside a thick wall is no room */
  static List<String> plot(Made made, Made built) {
    List<String> out = new ArrayList<>();
    Map<BlockPos, BlockState> blocks = new HashMap<>(made.blocks());
    blocks.values().removeIf(BlockState::isAir);
    Set<BlockPos> dark = dark(made, blocks);
    dark.removeIf(p -> !built.blocks().getOrDefault(p, AIR).isAir());
    if (!dark.isEmpty()) out.add(dark.size() + " dark spots inside, one at " + dark.iterator().next());
    if (made == built && blocks.values().stream().noneMatch(s -> s.getBlock() instanceof DoorBlock))
      out.add("look, no door");
    blocks.values().removeIf(s -> s.is(Blocks.LIGHT));
    long bare = made.yard().isEmpty() ? 0 : bare(blocks.keySet());
    if (bare > 0) out.add("look, " + bare + " spots of the plot have no ground");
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

  private static long bare(Set<BlockPos> blocks) {
    BoundingBox plot = BoundingBox.encapsulatingPositions(blocks).orElseThrow();
    long all = (long) plot.getXSpan() * plot.getZSpan();
    return all - blocks.stream().filter(p -> p.getY() <= 0).map(p -> p.atY(0)).distinct().count();
  }

  /** Where something could stand that is shut off from outside and gets no light. */
  private static Set<BlockPos> dark(Made made, Map<BlockPos, BlockState> blocks) {
    // The way out of a corner by the wall can lead through the yard, so all of the plot counts.
    BoundingBox plot = BoundingBox.encapsulatingPositions(blocks.keySet()).orElseThrow();
    BlockPos low = new BlockPos(plot.minX() - 1, plot.minY(), plot.minZ() - 1);
    BlockPos high = new BlockPos(plot.maxX() + 1, plot.maxY() + 1, plot.maxZ() + 1);
    Predicate<BlockPos> near =
        p ->
            p.getX() >= low.getX() && p.getX() <= high.getX()
                && p.getY() >= low.getY() && p.getY() <= high.getY()
                && p.getZ() >= low.getZ() && p.getZ() <= high.getZ();
    Predicate<BlockPos> air =
        p ->
            !blocks.containsKey(p)
                || blocks.get(p).getCollisionShape(EmptyBlockGetter.INSTANCE, p).isEmpty();
    Set<BlockPos> outside = new HashSet<>();
    for (int y = low.getY(); y <= high.getY(); y++) outside.add(low.atY(y));
    outside = reach(outside.stream().filter(air).toList(), p -> near.test(p) && air.test(p));
    Map<BlockPos, Integer> light = new HashMap<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    blocks.forEach(
        (p, s) -> {
          if (s.getLightEmission() > 0 && near.test(p)) {
            light.put(p, s.getLightEmission());
            next.add(p);
          }
        });
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      int left = light.get(p) - 1;
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        if (left <= light.getOrDefault(to, 0) || !near.test(to)) continue;
        if (blocks.containsKey(to) && blocks.get(to).getLightDampening() >= 15) continue;
        light.put(to, left);
        next.add(to);
      }
    }
    Set<BlockPos> out = new HashSet<>();
    BlockPos corner = BlockPos.ZERO.offset(made.at());
    for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(made.size())))
      if (air.test(p) && air.test(p.above()) && !air.test(p.below())
          && !outside.contains(p) && !light.containsKey(p)) out.add(p.immutable());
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
