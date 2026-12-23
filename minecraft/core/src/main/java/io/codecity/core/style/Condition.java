package io.codecity.core.style;

/** How well kept a building is, from when its file was last edited. */
public enum Condition {
  PRISTINE,
  LIVED_IN,
  WORN,
  ABANDONED;

  public static Condition of(double recency) {
    if (recency >= 0.6) return PRISTINE;
    if (recency >= 0.4) return LIVED_IN;
    return recency >= 0.25 ? WORN : ABANDONED;
  }
}
