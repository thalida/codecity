package io.codecity.core.settings;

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
  /** Where everything is if nothing differs, and whatever nobody knows. */
  private static final double MIDDLE = 0.5;

  /** From the smallest of these to the biggest, by the one in the middle. */
  public static Scale of(DoubleStream numbers) {
    double[] all = numbers.sorted().toArray();
    return all.length == 0
        ? new Scale(0, 0, 0)
        : new Scale(all[0], all[all.length / 2], all[all.length - 1]);
  }

  /** From 0 for the lowest to 1 for the highest. */
  public double share(double number) {
    if (high <= low) return MIDDLE;
    double in = Math.clamp(number, low, high) - low;
    double all = high - low;
    double step = step();
    return Double.isInfinite(step)
        ? in / all
        : StrictMath.log1p(in / step) / StrictMath.log1p(all / step);
  }

  /** The same for one that may not be known, which is null. */
  public double share(Number known) {
    return known == null ? MIDDLE : share(known.doubleValue());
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

  /** What slides between two ends, for this number. */
  public double between(double from, double to, Number number) {
    return from + (to - from) * share(number);
  }

  /** Where most are as low as can be, the next one up is what counts. */
  private double step() {
    return usual > low ? usual - low : 1;
  }
}
