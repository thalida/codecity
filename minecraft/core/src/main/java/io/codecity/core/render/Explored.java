package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which squares of a city someone has been near, so their map can fill in as they walk. */
public final class Explored {
  /** How many blocks across a square is. */
  public static final int SQUARE = 16;

  /** For someone who wants to see it all from the start. */
  public static final Explored EVERYTHING = new Explored(true);

  private final Set<Long> squares = new HashSet<>();
  private final boolean everything;

  public Explored() {
    this(false);
  }

  private Explored(boolean everything) {
    this.everything = everything;
  }

  public static long square(double x, double z) {
    return key((int) Math.floor(x / SQUARE), (int) Math.floor(z / SQUARE));
  }

  private static long key(int column, int row) {
    return (long) column << 32 | row & 0xFFFFFFFFL;
  }

  public boolean has(double x, double z) {
    return everything || squares.contains(square(x, z));
  }

  /** Grows whenever something new is found. */
  public int size() {
    return squares.size();
  }

  public List<Long> squares() {
    return List.copyOf(squares);
  }

  public void add(Collection<Long> more) {
    squares.addAll(more);
  }

  /** Adds what is within reach of a spot, and says which squares were new. */
  public List<Long> visit(double x, double z, double reach) {
    List<Long> found = new ArrayList<>();
    int most = (int) Math.ceil(reach / SQUARE);
    int column = (int) Math.floor(x / SQUARE);
    int row = (int) Math.floor(z / SQUARE);
    for (int c = column - most; c <= column + most; c++)
      for (int r = row - most; r <= row + most; r++) {
        boolean near =
            Math.hypot((c + 0.5) * SQUARE - x, (r + 0.5) * SQUARE - z) <= reach;
        if ((near || c == column && r == row) && squares.add(key(c, r))) found.add(key(c, r));
      }
    return found;
  }

  /** How much of a city's files have been found, from 0 to 1. */
  public double share(CityMap city) {
    if (city.houses().isEmpty()) return 1;
    return (double) city.houses().stream().filter(h -> has(h.x(), h.z())).count()
        / city.houses().size();
  }
}
