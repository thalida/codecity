package io.codecity.core.city;

import io.codecity.core.amount.Amount;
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
  public static String percent(double wear) {
    return (int) (100 * wear) + "%";
  }

  /** The least worn this is said of, from 0 to 1. */
  public double from() {
    return switch (this) {
      case FRESH -> 0;
      case LIGHT -> Math.min(SettingsLoader.littleWornFrom(), SettingsLoader.wornFrom());
      case WORN -> SettingsLoader.wornFrom();
      case OLD -> Math.max(SettingsLoader.wornFrom(), SettingsLoader.veryWornFrom());
    };
  }

  /** @param wear from 0 to 1 */
  public static WearWords of(double wear) {
    WearWords out = FRESH;
    for (WearWords w : values()) if (wear >= w.from()) out = w;
    return out;
  }

  /** How much something is still what it was when new, from 1 down to what a full ruin keeps. */
  public static double left(double wear) {
    return new Amount(wear).kept(SettingsLoader.ruinKeeps());
  }
}
