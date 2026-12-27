package io.codecity.mod.pack;

import io.codecity.core.pack.Choose;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.pack.Shape.Grown;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The buildings and palettes of one pack, and which of them a file gets. */
public record BuildingPack(Map<String, Building> buildings, PackDraft draft) {
  /**
   * What CodeCity knows about a file.
   *
   * @param age from 0 (just edited) to 100 (oldest)
   * @param file a number of its own, so it always gets the same building
   */
  public record Wanted(int plot, int floors, String color, double age, long file) {}

  /**
   * One file's building, counted from its plot's left corner at the back. Row 0 stands on the
   * street's ground, and the rows below it replace that ground.
   *
   * @param at where on the plot the building stands
   * @param size of the building alone
   */
  public record Made(
      String building, String palette, Vec3i at, Vec3i size, Map<BlockPos, BlockState> blocks) {}

  /**
   * Names of the buildings that can be this size and fill the plot from side to side, in a steady
   * order. If none does, the ones that come closest, so a file is only left out when nothing fits.
   */
  public List<String> fitting(Wanted w) {
    TreeMap<String, Integer> beside = beside(w);
    if (beside.isEmpty()) return List.of();
    int most = Math.max(draft.mostBeside().orElse(w.plot), Collections.min(beside.values()));
    beside.values().removeIf(empty -> empty > most);
    return List.copyOf(beside.keySet());
  }

  /** How much of the plot each building that fits leaves empty beside it. */
  private TreeMap<String, Integer> beside(Wanted w) {
    TreeMap<String, Integer> out = new TreeMap<>();
    buildings.forEach(
        (name, b) ->
            b.shape()
                .on(w.plot, w.floors, w.file)
                .ifPresent(g -> out.put(name, g.beside(w.plot))));
    return out;
  }

  /** The name of the file's building, or empty if the pack has none that fits. */
  public Optional<String> pick(Wanted w) {
    return Choose.one(fitting(w), n -> buildings.get(n).frequency(), w.file, 1);
  }

  /** How many rows a fitting building reaches above the street. */
  public int top(Wanted w, String name) {
    Building b = buildings.get(name);
    return b.shape().on(w.plot, w.floors, w.file).orElseThrow().y().length - b.ground();
  }

  /**
   * How far from the plot's left the door's middle is once the building has grown.
   *
   * @param built where the door is on the building as it was built
   */
  public OptionalDouble door(Wanted w, String name, OptionalInt built) {
    int[] x = buildings.get(name).shape().on(w.plot, w.floors, w.file).orElseThrow().x();
    return IntStream.range(0, x.length)
        .filter(i -> built.isPresent() && x[i] == built.getAsInt())
        .mapToDouble(i -> (w.plot - x.length) / 2 + i + 0.5)
        .findFirst();
  }

  /** The palette a file gets, or empty if the pack has none. */
  public Optional<String> palette(Wanted w) {
    return Choose.one(draft.palettes(), draft::frequency, w.file, 2);
  }

  /** One of the fitting buildings, in a palette of choice. Without one, only the file's color. */
  public Made make(Wanted w, String name, Optional<String> palette, Builder builder) {
    Palette paint =
        palette
            .map(p -> new Palette(draft, p, w.color, w.age))
            .orElseGet(() -> Palette.plain(w.color, w.age));
    Building b = buildings.get(name);
    Grown grown = b.shape().on(w.plot, w.floors, w.file).orElseThrow();
    Vec3i size = new Vec3i(grown.x().length, grown.y().length, grown.z().length);
    // Right at the street, with any room left behind it.
    Vec3i at = new Vec3i((w.plot - size.getX()) / 2, -b.ground(), w.plot - size.getZ());
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    builder.build(b, grown, paint, w.file).forEach((p, s) -> blocks.put(p.offset(at), s));
    Map<BlockPos, BlockState> built = asBuilt(b, grown, at);
    dropHanging(blocks, built);
    return new Made(name, palette.orElse(""), at, size, blocks);
  }

  /** The building at its size with its own blocks, before a palette or age changes any. */
  private static Map<BlockPos, BlockState> asBuilt(Building b, Grown grown, Vec3i at) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    Builder.grow(b, grown).forEach((to, from) -> out.put(to.offset(at), b.blocks().get(from)));
    return out;
  }

  /** Takes away what was held up as built, once what held it is gone. */
  private static void dropHanging(
      Map<BlockPos, BlockState> blocks, Map<BlockPos, BlockState> built) {
    Set<BlockPos> left = solid(blocks);
    Set<BlockPos> hanging = held(solid(built));
    hanging.retainAll(left);
    hanging.removeAll(held(left));
    hanging.forEach(p -> blocks.put(p, Blocks.AIR.defaultBlockState()));
  }

  /** Where there is something to stand on. Invisible light carries nothing. */
  private static Set<BlockPos> solid(Map<BlockPos, BlockState> blocks) {
    Set<BlockPos> out = new HashSet<>();
    blocks.forEach(
        (p, s) -> {
          if (!s.isAir() && !s.is(Blocks.LIGHT)) out.add(p);
        });
    return out;
  }

  /** The blocks that something carries, down to the ones on the ground. */
  private static Set<BlockPos> held(Set<BlockPos> blocks) {
    Set<BlockPos> out = new HashSet<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    for (BlockPos p : blocks) if (p.getY() == 0 && out.add(p)) next.add(p);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        if (blocks.contains(to) && out.add(to)) next.add(to);
      }
    }
    return out;
  }
}
