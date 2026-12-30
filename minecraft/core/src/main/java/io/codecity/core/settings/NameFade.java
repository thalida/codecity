package io.codecity.core.settings;

/**
 * How names get fainter from afar, so the close ones are what you read.
 *
 * @param from up to how many blocks away one is all there
 * @param to from how many blocks away it is as faint as it gets
 * @param faint how much of it is left then, from 0 to 1
 */
public record NameFade(double from, double to, double faint) {
  /**
   * How much of a name there is to see, from 0 to 1.
   *
   * @param lit how much someone looks at it, from 0 to 1, which brings it back
   */
  public double clear(double away, double lit) {
    double gone = away <= from ? 0 : to <= from ? 1 : Math.min(1, (away - from) / (to - from));
    return 1 - (1 - faint) * gone * (1 - lit);
  }
}
