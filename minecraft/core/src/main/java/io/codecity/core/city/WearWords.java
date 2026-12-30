package io.codecity.core.city;

/** How long something was left alone, in words. */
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

  /** @param age from 0 (just now) to 100, which these share evenly */
  public static WearWords of(double age) {
    int at = (int) (age / 100 * values().length);
    return values()[Math.clamp(at, 0, values().length - 1)];
  }
}
