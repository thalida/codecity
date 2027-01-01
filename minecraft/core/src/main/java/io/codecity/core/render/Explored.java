package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Which squares of a city someone has been near, for what they find by walking. */
public final class Explored {
  /** How many blocks across a square is. */
  public static final int SQUARE = 16;

  private final Set<Long> squares = new HashSet<>();

  public static long square(double x, double z) {
    return key((int) Math.floor(x / SQUARE), (int) Math.floor(z / SQUARE));
  }

  private static long key(int column, int row) {
    return (long) column << 32 | row & 0xFFFFFFFFL;
  }

  public boolean has(double x, double z) {
    return squares.contains(square(x, z));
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
}
