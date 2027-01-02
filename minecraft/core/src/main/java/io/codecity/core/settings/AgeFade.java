package io.codecity.core.settings;

import io.codecity.core.city.WearWords;

/**
 * How a color shows how long a file was left alone.
 *
 * @param rich how much of its saturation the oldest keeps, from 0 to 1
 * @param light how much of its lightness the oldest keeps, from 0 to 1
 * @param much how fast it gets there; 0 is never
 */
public record AgeFade(double rich, double light, double much) {
  /**
   * @param age from 0 for the newest to 100 for the oldest
   */
  public int of(int color, double age) {
    double old = Math.clamp(WearWords.shows(age) / 100 * much, 0, 1);
    double keeps = 1 + (Math.min(1, rich) - 1) * old;
    double bright = 1 + (Math.min(1, light) - 1) * old;
    int[] parts = {color >> 16 & 255, color >> 8 & 255, color & 255};
    int most = Math.max(parts[0], Math.max(parts[1], parts[2]));
    int least = Math.min(parts[0], Math.min(parts[1], parts[2]));
    double gray = (most + least) / 2.0;
    int out = color >>> 24;
    for (int p : parts) out = out << 8 | (int) Math.round((gray + (p - gray) * keeps) * bright);
    return out;
  }
}
