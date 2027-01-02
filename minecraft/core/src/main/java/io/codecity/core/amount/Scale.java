package io.codecity.core.amount;

import java.util.Arrays;
import java.util.stream.DoubleStream;

/**
 * The one formula: a number goes in, and how far it is from the lowest to the highest comes out.
 *
 * <p>It climbs fast up to what is usual and slower after, so one huge number leaves room for the
 * rest. Everything that scales goes by it.
 *
 * @param low the number that is at the very start
 * @param usual a common one. Twice as far from the lowest is always about as much farther on
 * @param high the number that is at the very end
 */
public record Scale(double low, double usual, double high) {
  /** From the smallest of these to the biggest, by the one in the middle. */
  public static Scale of(DoubleStream numbers) {
    double[] all = numbers.sorted().toArray();
    if (all.length == 0) return new Scale(0, 0, 0);
    // Where most are as low as can be, the next one up that there is counts as usual.
    double usual =
        Arrays.stream(all).skip(all.length / 2).filter(n -> n > all[0]).findFirst().orElse(all[0]);
    return new Scale(all[0], usual, all[all.length - 1]);
  }

  /** How much a number is, from the lowest to the highest. One nobody knows is null. */
  public Amount at(Number known) {
    return known == null || high <= low ? Amount.MIDDLE : new Amount(share(known.doubleValue()));
  }

  private double share(double number) {
    double in = Math.clamp(number, low, high) - low;
    double all = high - low;
    double step = step();
    return Double.isInfinite(step)
        ? in / all
        : StrictMath.log1p(in / step) / StrictMath.log1p(all / step);
  }

  /** Which number is this far along, the other way around. */
  public double number(double share) {
    double all = high - low;
    double step = step();
    return low
        + (Double.isInfinite(step)
            ? share * all
            : step * StrictMath.expm1(share * StrictMath.log1p(all / step)));
  }

  private double step() {
    return usual - low;
  }
}
