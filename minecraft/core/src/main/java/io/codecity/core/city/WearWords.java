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

  /** @param age from 0, the only fresh one, to 100. The others share the rest evenly. */
  public static WearWords of(double age) {
    if (age <= 0) return FRESH;
    int worn = values().length - 1;
    return values()[Math.min(worn, 1 + (int) (age / 100 * worn))];
  }
}
