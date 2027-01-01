package io.codecity.core.city;

import io.codecity.core.settings.SettingsLoader;

/** How worn something looks, in words. */
public enum WearWords {
  FRESH("Fresh"),
  LIGHT("A little worn"),
  WORN("Worn"),
  OLD("Very worn");

  private final String says;

  WearWords(String says) {
    this.says = says;
  }

  public String says() {
    return says;
  }

  /** How worn something is, never rounded up to what the next word is for. */
  public static String percent(double age) {
    return (int) age + "%";
  }

  /** The least worn this is said of, from 0 to 100. */
  public double from() {
    return switch (this) {
      case FRESH -> 0;
      case LIGHT -> Math.min(SettingsLoader.littleWornFrom(), SettingsLoader.wornFrom());
      case WORN -> SettingsLoader.wornFrom();
      case OLD -> Math.max(SettingsLoader.wornFrom(), SettingsLoader.veryWornFrom());
    };
  }

  /** @param age from 0 to 100 */
  public static WearWords of(double age) {
    WearWords out = FRESH;
    for (WearWords w : values()) if (age >= w.from()) out = w;
    return out;
  }

  /**
   * How much of all its wear something shows by now, from 0 to 100. Slow at first and then faster
   * and faster, or what is only a little worn would already look like a ruin.
   */
  public static double shows(double age) {
    return 100 * slowly(age / 100, SettingsLoader.wearCurve());
  }

  /** The same for windows, which go dim from the first bit of wear on. */
  public static double dims(double age) {
    return 100 * slowly(age / 100, SettingsLoader.windowCurve());
  }

  /** How big holes are by now, from 0 until something counts as worn to 1 for a ruin. */
  public static double broken(double age) {
    return slowly((age - WORN.from()) / (100 - WORN.from()), SettingsLoader.wearCurve());
  }

  private static double slowly(double part, double curve) {
    return Math.pow(Math.clamp(part, 0, 1), curve);
  }
}
