package io.codecity.mod.pack;

import io.codecity.core.pack.Choose;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.pack.Shape.Grown;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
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

  /** One file's building, counted from its own lowest left corner at the back. */
  public record Made(
      String building, String palette, Vec3i size, Map<BlockPos, BlockState> blocks) {}

  /** Names of the buildings that can be this size and fill the plot, in a steady order. */
  public List<String> fitting(Wanted w) {
    return new TreeMap<>(buildings)
        .entrySet().stream()
            .filter(e -> fits(e.getValue(), w))
            .map(Map.Entry::getKey)
            .toList();
  }

  private boolean fits(Building b, Wanted w) {
    return b.shape()
        .on(w.plot, w.floors, w.file)
        .filter(g -> draft.yard().map(yard -> g.leavesAtMost(yard, w.plot)).orElse(true))
        .isPresent();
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
    Building b = buildings.get(name);
    Grown grown = b.shape().on(w.plot, w.floors, w.file).orElseThrow();
    Map<BlockPos, BlockState> blocks =
        builder.build(
            b, grown,
            palette
                .map(p -> new Palette(draft, p, w.color, w.age))
                .orElseGet(() -> Palette.plain(w.color, w.age)),
            w.file);
    Vec3i size = new Vec3i(grown.x().length, grown.y().length, grown.z().length);
    return new Made(name, palette.orElse(""), size, blocks);
  }
}
