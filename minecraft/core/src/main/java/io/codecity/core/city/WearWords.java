package io.codecity.core.city;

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

  /** Where it is on a bar from 0 to 1: in the middle of the ages it is for. */
  public double at() {
    return Math.max(0, (ordinal() - 0.5) / (values().length - 1));
  }

  /** The least worn this is said of, from 0 to 100. Fresh is only 0, and the others share the rest. */
  public double from() {
    return 100.0 * Math.max(0, ordinal() - 1) / (values().length - 1);
  }

  /** @param age from 0 to 100 */
  public static WearWords of(double age) {
    if (age <= 0) return FRESH;
    WearWords out = LIGHT;
    for (WearWords w : values()) if (w != FRESH && age >= w.from()) out = w;
    return out;
  }

  /** How big holes are by now, from 0 until something counts as worn to 1 once it is very worn. */
  public static double broken(double age) {
    return Math.clamp((age - WORN.from()) / (OLD.from() - WORN.from()), 0, 1);
  }
}
