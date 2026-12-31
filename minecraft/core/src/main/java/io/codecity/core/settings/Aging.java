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
    half = Math.max(1, half);
    ruin = Math.max(half + 1, ruin);
    fixes = Math.max(1, fixes);
  }

  /** How worn something is that nobody has touched for so many days. */
  public double worn(double days) {
    if (days >= ruin) return 1;
    double bend = bend();
    return bend == 0 ? days / ruin : Math.log1p(bend * days) / Math.log1p(bend * ruin);
  }

  /** After how many days something is this worn, the other way around. */
  public double days(double worn) {
    double bend = bend();
    return bend == 0 ? worn * ruin : Math.expm1(worn * Math.log1p(bend * ruin)) / bend;
  }

  /** What one edit leaves of its wear. Each one after it takes off less. */
  public double repaired(double worn) {
    double all = 1 + fixes;
    return Math.max(0, 1 - Math.log(Math.pow(all, 1 - worn) + 1) / Math.log(all));
  }

  /** The only one with which a logarithm is at a half after {@link #half} days. */
  private double bend() {
    return (ruin - 2 * half) / (half * half);
  }
}
