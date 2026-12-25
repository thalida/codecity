package io.codecity.core.pack;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/** Picks one of several things for a file, always the same one for the same file. */
public final class Choose {
  private Choose() {}

  /**
   * @param frequency how often each comes up next to the others; 0 is never
   * @param which tells apart the different choices made for one file
   */
  public static <T> Optional<T> one(
      List<T> from, ToIntFunction<T> frequency, long file, int which) {
    double left = Palette.part(file, which) * from.stream().mapToInt(frequency).sum();
    for (T t : from) {
      left -= frequency.applyAsInt(t);
      if (left < 0) return Optional.of(t);
    }
    return Optional.empty();
  }
}
