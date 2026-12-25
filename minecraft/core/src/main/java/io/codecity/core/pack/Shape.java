package io.codecity.core.pack;

import io.codecity.core.pack.Grow.Span;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * How big a building is as drawn, how it may grow, and which files it's meant for.
 *
 * @param floors the lowest row of each floor, from the ground up
 * @param across the parts that repeat to make it wider
 * @param back the parts that repeat to make it deeper
 * @param up the parts that repeat to make it taller
 */
public record Shape(
    int wide, int tall, int deep, List<Integer> floors, List<Span> across, List<Span> back,
    List<Span> up, Limit forFloors, Limit forWidth) {

  /** The files something is meant for, both ends included. No end means no limit. */
  public record Limit(Optional<Integer> from, Optional<Integer> to) {
    public static final Limit NONE = new Limit(Optional.empty(), Optional.empty());

    boolean allows(int n) {
      return from.map(f -> n >= f).orElse(true) && to.map(t -> n <= t).orElse(true);
    }
  }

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

  /** This building on a file's square plot, or empty if it can't be, or isn't meant to be. */
  public Optional<Grown> on(int plot, int wanted, long file) {
    return on(plot, 0, wanted, file);
  }

  /** The same, with this many blocks of the plot left free on each side. */
  public Optional<Grown> on(int plot, int free, int wanted, long file) {
    if (!forWidth.allows(plot) || !forFloors.allows(wanted)) return Optional.empty();
    Optional<int[]> x = Grow.across(wide, across, plot - 2 * free, file);
    Optional<int[]> y = Grow.up(tall, floors, up, wanted, file);
    Optional<int[]> z = Grow.across(deep, back, plot - 2 * free, file);
    if (x.isEmpty() || y.isEmpty() || z.isEmpty()) return Optional.empty();
    return Optional.of(new Grown(x.get(), y.get(), z.get()));
  }

  /**
   * This yard over a whole plot, or empty if it can't be, or isn't meant to be.
   *
   * @param gate the column with its gate, and where that has to go; in the middle without one
   */
  public Optional<Grown> over(int plot, int wanted, long file, OptionalInt gate, OptionalInt door) {
    if (!forWidth.allows(plot) || !forFloors.allows(wanted)) return Optional.empty();
    Optional<int[]> middle = Grow.around(wide, across, plot, file, wide / 2, plot / 2);
    Optional<int[]> x =
        gate.isEmpty() || door.isEmpty()
            ? middle
            : Grow.around(wide, across, plot, file, gate.getAsInt(), door.getAsInt()).or(() -> middle);
    Optional<int[]> z = Grow.around(deep, back, plot, file, deep / 2, plot / 2);
    if (x.isEmpty() || z.isEmpty()) return Optional.empty();
    return Optional.of(new Grown(x.get(), IntStream.range(0, tall).toArray(), z.get()));
  }

  /** Every number of floors it can have, up to a highest one, as runs without a gap. */
  public List<Span> floorsItCanHave(int most) {
    List<Span> out = new ArrayList<>();
    for (int n = 1; n <= most; n++) {
      if (!forFloors.allows(n) || Grow.up(tall, floors, up, n, 0).isEmpty()) continue;
      if (!out.isEmpty() && out.getLast().to() == n - 1)
        out.set(out.size() - 1, new Span(out.getLast().from(), n));
      else out.add(new Span(n, n));
    }
    return out;
  }
}
