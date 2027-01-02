package io.codecity.studio;

import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack.Made;
import io.codecity.mod.pack.Held;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Finds what is likely wrong in a grown plot. A line that starts with "look" may be on purpose. */
final class Check {
  private Check() {}

  /** Stands for what fills a building, which is drawn in a block that is also used on purpose. */
  private static final Block FILLING = Blocks.BEDROCK;

  /** The same building with its filling marked, so it can be told from what is meant to be seen. */
  static Building marked(Building b) {
    Map<BlockPos, BlockState> blocks = new HashMap<>(b.blocks());
    blocks.replaceAll(
        (p, s) ->
            s.is(Blocks.CONCRETE.black()) && b.label(p).isEmpty() ? FILLING.defaultBlockState() : s);
    return new Building(b.size(), b.ground(), blocks, b.marks(), b.about());
  }

  /** What is wrong in the drawing itself, before it grows or wears. */
  static List<String> drawing(String name, Building b) {
    List<String> out = new ArrayList<>();
    for (BlockPos p : Held.unhung(b.blocks()))
      out.add(name + ": a lamp hangs from nothing at " + p.toShortString());
    if (b.use() == Building.Use.STREET || b.use() == Building.Use.MAIN)
      for (BlockPos p : Held.loose(b.blocks()))
        out.add(name + ": look, nothing holds " + b.blocks().get(p).getBlock() + " at " + p.toShortString());
    return out;
  }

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
    if (made == built) {
      Set<BlockPos> bare = bare(blocks);
      if (!bare.isEmpty())
        out.add(bare.size() + " of its filling shows, one at " + bare.iterator().next());
      Map<Block, List<BlockPos>> dark = dark(blocks);
      dark.forEach(
          (glass, all) ->
              out.add(
                  "look, " + all.size() + " dark " + glass + ", one at "
                      + all.getFirst().toShortString()));
    }
    if (!loose.isEmpty()) {
      BlockPos p = loose.iterator().next();
      out.add(
          (made == built ? "look, " : "") + loose.size() + " loose blocks, one at " + p + " "
              + blocks.get(p).getBlock());
    }
    return out;
  }

  /** Filling over the ground that someone outside could see, also past a step or half a slab. */
  private static Set<BlockPos> bare(Map<BlockPos, BlockState> blocks) {
    List<BlockPos> filling =
        blocks.keySet().stream().filter(p -> blocks.get(p).is(FILLING)).toList();
    if (filling.isEmpty()) return Set.of();
    BoundingBox all =
        BoundingBox.encapsulatingPositions(blocks.keySet()).orElseThrow().inflatedBy(1);
    Set<BlockPos> outside =
        reach(
            List.of(new BlockPos(all.minX(), all.maxY(), all.minZ())),
            p -> all.isInside(p) && !blocks.containsKey(p));
    return filling.stream()
        .filter(p -> Direction.stream().anyMatch(d -> shows(blocks, outside, p.relative(d), d)))
        .collect(Collectors.toSet());
  }

  private static boolean shows(
      Map<BlockPos, BlockState> blocks, Set<BlockPos> outside, BlockPos p, Direction away) {
    if (p.getY() < 0) return false;
    BlockState s = blocks.get(p);
    if (s == null) return outside.contains(p);
    return (s.getBlock() instanceof StairBlock || s.getBlock() instanceof SlabBlock)
        && !s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, away.getOpposite())
        && Direction.stream().anyMatch(d -> outside.contains(p.relative(d)));
  }

  /** Glass someone sees from outside with something solid right behind it, and no light by it. */
  private static Map<Block, List<BlockPos>> dark(Map<BlockPos, BlockState> blocks) {
    return blocks.keySet().stream()
        .filter(p -> glass(blocks.get(p)))
        .filter(p -> Arrays.stream(Direction.values()).noneMatch(d -> lit(blocks.get(p.relative(d)))))
        .filter(
            p ->
                Direction.Plane.HORIZONTAL.stream()
                    .anyMatch(
                        d -> {
                          BlockState behind = blocks.get(p.relative(d.getOpposite()));
                          return !blocks.containsKey(p.relative(d))
                              && behind != null
                              && !glass(behind)
                              && behind.canOcclude();
                        }))
        .sorted()
        .collect(Collectors.groupingBy(p -> blocks.get(p).getBlock()));
  }

  private static boolean lit(BlockState s) {
    return s != null && s.getLightEmission() > 0;
  }

  private static boolean glass(BlockState s) {
    return s.getBlock() instanceof TransparentBlock;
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
