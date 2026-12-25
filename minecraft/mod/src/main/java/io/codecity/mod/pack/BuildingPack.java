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
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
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
   * One file's building in its yard, counted from the plot's left corner at the back. Row 0 stands on
   * the street's ground, and the rows below it replace that ground.
   *
   * @param at where on the plot the building stands
   * @param size of the building alone
   */
  public record Made(
      String building, String yard, String palette, Vec3i at, Vec3i size,
      Map<BlockPos, BlockState> blocks) {}

  /**
   * Names of the buildings that can be this size and fill the plot from side to side, in a steady
   * order. If none does, the ones that come closest, so a file is only left out when nothing fits.
   */
  public List<String> fitting(Wanted w) {
    TreeMap<String, Integer> beside = new TreeMap<>();
    buildings.forEach(
        (name, b) -> {
          if (b.isYard()) return;
          b.shape()
              .on(w.plot, w.floors, w.file)
              .ifPresent(g -> beside.put(name, g.beside(w.plot)));
        });
    if (beside.isEmpty()) return List.of();
    int most = Math.max(draft.mostBeside().orElse(w.plot), Collections.min(beside.values()));
    beside.values().removeIf(empty -> empty > most);
    return List.copyOf(beside.keySet());
  }

  /** The file's building, or empty if the pack has none that fits. */
  public Optional<Made> make(Wanted w, Builder builder) {
    return Choose.one(fitting(w), n -> buildings.get(n).frequency(), w.file, 1)
        .map(n -> make(w, n, palette(w), builder));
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
    Vec3i at = new Vec3i((w.plot - size.getX()) / 2, -b.ground(), (w.plot - size.getZ()) / 2);
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    builder.build(b, grown, paint, w.file).forEach((p, s) -> blocks.put(p.offset(at), s));

    OptionalInt door = Building.door(blocks);
    Map<String, Grown> yards = new TreeMap<>();
    buildings.forEach(
        (n, y) -> {
          if (y.isYard())
            y.shape()
                .over(w.plot, w.floors, w.file, Building.gate(y.blocks()), door)
                .ifPresent(g -> yards.put(n, g));
        });
    Optional<String> yard =
        Choose.one(List.copyOf(yards.keySet()), n -> buildings.get(n).frequency(), w.file, 3);
    yard.ifPresent(
        n -> {
          Building y = buildings.get(n);
          BlockPos down = new BlockPos(0, -y.ground(), 0);
          Map<BlockPos, BlockState> own = new HashMap<>();
          builder.build(y, yards.get(n), paint, w.file)
              .forEach((p, s) -> own.put(p.offset(down), s));
          around(blocks, own, w.plot);
        });
    return new Made(name, yard.orElse(""), palette.orElse(""), at, size, blocks);
  }

  /** Adds the yard wherever the street's ground is reached from the plot's edge, under jetties too. */
  private static void around(
      Map<BlockPos, BlockState> building, Map<BlockPos, BlockState> yard, int plot) {
    Set<BlockPos> seen = new HashSet<>();
    for (BlockPos p : building.keySet()) if (p.getY() == 0) seen.add(p);
    Set<BlockPos> open = new HashSet<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    for (int i = 0; i < plot; i++)
      for (int edge : new int[] {0, plot - 1})
        for (BlockPos p : List.of(new BlockPos(i, 0, edge), new BlockPos(edge, 0, i)))
          if (seen.add(p)) next.add(p);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      open.add(p);
      for (Direction d : Direction.Plane.HORIZONTAL) {
        BlockPos to = p.relative(d);
        boolean inside = Math.min(to.getX(), to.getZ()) >= 0 && Math.max(to.getX(), to.getZ()) < plot;
        if (inside && seen.add(to)) next.add(to);
      }
    }
    yard.forEach(
        (p, s) -> {
          if (open.contains(p.atY(0))) building.putIfAbsent(p, s);
        });
  }
}
