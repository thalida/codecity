package io.codecity.core.settings;

import io.codecity.core.city.WearWords;

/** A color as wear leaves it: duller and darker, down to what a full ruin keeps. */
public final class AgeFade {
  private AgeFade() {}

  /** @param age how worn it is, from 0 to 100 */
  public static int of(int color, double age) {
    double left = WearWords.left(age);
    int[] parts = {color >> 16 & 255, color >> 8 & 255, color & 255};
    int most = Math.max(parts[0], Math.max(parts[1], parts[2]));
    int least = Math.min(parts[0], Math.min(parts[1], parts[2]));
    double gray = (most + least) / 2.0;
    int out = color >>> 24;
    for (int p : parts) out = out << 8 | (int) Math.round((gray + (p - gray) * left) * left);
    return out;
  }
}
