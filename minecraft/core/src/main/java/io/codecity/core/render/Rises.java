package io.codecity.core.render;

import io.codecity.core.amount.Amount;
import io.codecity.core.amount.Scale;
import java.util.Arrays;

/**
 * How much of a hill or a dip a spot is, next to the others of its island. The ground goes by it,
 * and so does the light on the map.
 *
 * @param hills from the lowest land over the streets to the highest
 * @param dips the same for how far land is under them
 */
public record Rises(Scale hills, Scale dips) {
  private static final Amount NONE = new Amount(0);

  /** @param heights how high the land is here and there, over the streets */
  static Rises of(int[] heights) {
    return new Rises(
        Scale.of(Arrays.stream(heights).filter(h -> h > 0).asDoubleStream()),
        Scale.of(Arrays.stream(heights).filter(h -> h < 0).mapToDouble(h -> -h)));
  }

  public Amount hill(double height) {
    return height > 0 ? hills.at(height) : NONE;
  }

  public Amount dip(double height) {
    return height < 0 ? dips.at(-height) : NONE;
  }
}
