package io.codecity.core.pack;

import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/** Picks one of several things for a file, always the same one for the same file. */
public final class Choose {
  private Choose() {}

  /**
   * @param frequency how often each comes up next to the others; 0 is never
   * @param which tells apart the different choices made for one file
   */
  public static <T> Optional<T> one(
      List<T> from, ToDoubleFunction<T> frequency, long file, int which) {
    double left = Palette.part(file, which) * from.stream().mapToDouble(frequency).sum();
    T last = null;
    for (T t : from) {
      double often = frequency.applyAsDouble(t);
      if (often <= 0) continue;
      left -= often;
      last = t;
      if (left < 0) break;
    }
    return Optional.ofNullable(last);
  }
}
