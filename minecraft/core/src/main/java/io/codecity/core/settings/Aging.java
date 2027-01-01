package io.codecity.core.settings;

/**
 * How everything in a city ages, quickly at first and then ever slower, and what edits take off
 * that. Wear goes from 0, as new, to 1, a full ruin.
 *
 * @param half after how many days something is half worn
 * @param ruin after how many days it is worn all the way
 * @param fixes how many edits in a row make a full ruin like new
 */
public record Aging(double half, double ruin, double fixes) {
  public Aging {
    ruin = Math.max(2, ruin);
    half = Math.clamp(half, 1, ruin / 2);
    fixes = Math.max(1, fixes);
  }

  /** How worn something is that nobody has touched for so many days. */
  public double worn(double days) {
    return clock().share(days);
  }

  /** After how many days something is this worn, the other way around. */
  public double days(double worn) {
    return clock().number(worn);
  }

  /** What one edit leaves of its wear. Each one after it takes off less. */
  public double repaired(double worn) {
    double all = 1 + fixes;
    return Math.max(0, 1 - Math.log(Math.pow(all, 1 - worn) + 1) / Math.log(all));
  }

  /** From today to a full ruin, the only way that is at a half after {@link #half} days. */
  private Scale clock() {
    double bend = ruin - 2 * half;
    return new Scale(0, bend == 0 ? Double.POSITIVE_INFINITY : half * half / bend, ruin);
  }
}
