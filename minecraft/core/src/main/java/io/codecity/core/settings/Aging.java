package io.codecity.core.settings;

/**
 * How everything in a city ages: as much every year, until it is a full ruin. Wear goes from 0, as
 * new, to 1.
 *
 * @param ruin after how many days something is worn all the way
 * @param fixes how many edits in a row make a full ruin fresh
 * @param fresh the most wear that still counts as fresh, from 0 to 1
 */
public record Aging(double ruin, double fixes, double fresh) {
  public Aging {
    ruin = Math.max(1, ruin);
    fixes = Math.max(1, fixes);
  }

  /** How worn something is that nobody has touched for so many days. */
  public double worn(double days) {
    return Math.clamp(days / ruin, 0, 1);
  }

  /** After how many days something is this worn, the other way around. */
  public double days(double worn) {
    return worn * ruin;
  }

  /** What one edit leaves of its wear. Each takes off the same share of what there is. */
  public double repaired(double worn) {
    return worn * Math.pow(fresh, 1 / fixes);
  }
}
