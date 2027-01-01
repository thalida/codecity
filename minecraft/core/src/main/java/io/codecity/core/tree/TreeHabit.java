package io.codecity.core.tree;

import io.codecity.core.pack.Palette;
import java.util.List;

/**
 * One way any kind of tree can grow. Most of it is how many times as much of something a tree has as
 * is usual for its season.
 *
 * @param often how many trees grow like this, next to the other habits
 * @param rise how many degrees steeper its big branches climb
 * @param widest how much farther up its crown is widest, as a share of it
 * @param stems how many trunks it has, which part somewhere below its crown
 * @param dead how much of its crown, from below, only has short branches without leaves
 */
public record TreeHabit(
    double often, double lean, double twist, double bare, double trunk, double branches,
    double rise, double widest, double roots, int stems, double dead) {
  /** No crown is higher up than this, as a share of the tree. */
  private static final double HIGHEST = 0.75;
  private static final double STEEPEST = 75;

  /**
   * A season's shape for one tree.
   *
   * @param vary how far its numbers can be from those of any other tree, where 0 is not at all
   */
  public TreeForm of(TreeForm f, long seed, double vary) {
    return new TreeForm(
        f.lean() * lean * luck(seed, 1, vary),
        f.twist() * twist * luck(seed, 2, vary),
        Math.min(HIGHEST, f.bare() * bare * luck(seed, 3, vary)),
        f.trunk() * trunk * luck(seed, 4, vary),
        f.limbsPerBlock() * branches * luck(seed, 5, vary),
        Math.clamp(f.rise() + rise * luck(seed, 6, vary), -STEEPEST, STEEPEST),
        f.clump() * luck(seed, 7, vary),
        f.ragged(),
        Math.clamp(f.widest() + widest * luck(seed, 8, vary), 0, 1),
        f.round(),
        f.flat() * luck(seed, 9, vary),
        f.drape(), f.strands(),
        f.roots() * roots * luck(seed, 10, vary),
        f.layers() * luck(seed, 11, vary),
        f.snow(), stems, Palette.part(seed, 12), dead);
  }

  private static double luck(long seed, int which, double vary) {
    return 1 + vary * (2 * Palette.part(seed, which) - 1);
  }

  /** The habit of one commit's tree, but none of those to avoid if there are others. */
  static int pick(List<TreeHabit> all, long seed, List<Integer> avoid) {
    double sum = 0;
    for (int i = 0; i < all.size(); i++) if (!avoid.contains(i)) sum += all.get(i).often;
    if (sum == 0) return avoid.isEmpty() ? 0 : pick(all, seed, List.of());
    double left = Palette.part(seed, 13) * sum;
    int last = 0;
    for (int i = 0; i < all.size(); i++) {
      if (avoid.contains(i) || all.get(i).often == 0) continue;
      last = i;
      left -= all.get(i).often;
      if (left < 0) break;
    }
    return last;
  }
}
