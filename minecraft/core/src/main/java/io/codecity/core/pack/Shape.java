package io.codecity.core.pack;

import io.codecity.core.pack.Grow.Span;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * How big a building is as drawn, and how it may grow.
 *
 * @param floors the lowest row of each floor, from the ground up
 * @param across the parts that repeat to make it wider
 * @param back the parts that repeat to make it deeper
 * @param up the parts that repeat to make it taller
 * @param most the most floors it still looks right with, if it can't grow for ever
 */
public record Shape(
    int wide, int tall, int deep, List<Integer> floors, List<Span> across, List<Span> back,
    List<Span> up, OptionalInt most) {

  /** For each column, row and level of the finished building, the one it's a copy of. */
  public record Grown(int[] x, int[] y, int[] z) {
    /** How many blocks of a plot stay empty beside it, both sides together. */
    public int beside(int plot) {
      return plot - x.length;
    }
  }

  public Shape {
    floors = floors.stream().sorted().distinct().toList();
    across = List.copyOf(across);
    back = List.copyOf(back);
    up = List.copyOf(up);
  }

  /** This building on a file's square plot, or empty if it can't be. */
  public Optional<Grown> on(int plot, int wanted, long file) {
    return on(plot, 0, wanted, file);
  }

  /** The same, with this many blocks of the plot left free on each side. */
  public Optional<Grown> on(int plot, int free, int wanted, long file) {
    if (wanted > most.orElse(wanted)) return Optional.empty();
    Optional<int[]> x = Grow.across(wide, across, plot - 2 * free, file);
    Optional<int[]> y = Grow.up(tall, floors, up, wanted, file);
    Optional<int[]> z = Grow.across(deep, back, plot - 2 * free, file);
    if (x.isEmpty() || y.isEmpty() || z.isEmpty()) return Optional.empty();
    return Optional.of(new Grown(x.get(), y.get(), z.get()));
  }

  /**
   * This yard over a whole plot, or empty if it can't be.
   *
   * @param gate the column with its gate, and where that has to go; in the middle without one
   */
  public Optional<Grown> over(int plot, long file, OptionalInt gate, OptionalInt door) {
    Optional<int[]> middle = filled(wide, across, plot, file);
    Optional<int[]> x =
        gate.isEmpty() || door.isEmpty()
            ? middle
            : Grow.around(wide, across, plot, file, gate.getAsInt(), door.getAsInt()).or(() -> middle);
    Optional<int[]> z = filled(deep, back, plot, file);
    if (x.isEmpty() || z.isEmpty()) return Optional.empty();
    return Optional.of(new Grown(x.get(), IntStream.range(0, tall).toArray(), z.get()));
  }

  /** Keeps the middle in the middle, unless only repeating more on one side fills the plot. */
  private static Optional<int[]> filled(int size, List<Span> repeats, int plot, long file) {
    Optional<int[]> even = Grow.around(size, repeats, plot, file, size / 2, plot / 2);
    if (even.isPresent() && Arrays.stream(even.get()).noneMatch(i -> i < 0)) return even;
    return Grow.across(size, repeats, plot, file).filter(all -> all.length == plot).or(() -> even);
  }

  /** Every number of floors it can have, up to a highest one, as runs without a gap. */
  public List<Span> floorsItCanHave(int highest) {
    List<Span> out = new ArrayList<>();
    for (int n = 1; n <= Math.min(highest, most.orElse(highest)); n++) {
      if (Grow.up(tall, floors, up, n, 0).isEmpty()) continue;
      if (!out.isEmpty() && out.getLast().to() == n - 1)
        out.set(out.size() - 1, new Span(out.getLast().from(), n));
      else out.add(new Span(n, n));
    }
    return out;
  }
}
