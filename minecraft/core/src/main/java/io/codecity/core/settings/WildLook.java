package io.codecity.core.settings;

import java.util.Map;

/**
 * What grows on the land around a city.
 *
 * @param amounts how much there is of each kind, where 1 is as its biome says
 * @param calm how many blocks from anything built it takes to grow at its fullest
 * @param drifts how big its patches are, where 1 is as its biome says
 */
public record WildLook(Map<String, Double> amounts, double calm, double drifts) {
  /** What still grows right beside a building. */
  private static final double BESIDE = 0.25;

  public double amount(String kind) {
    Double much = amounts.get(kind);
    if (much == null) throw new IllegalArgumentException("Nothing wild is called " + kind);
    return much;
  }

  /** How much of it grows this far from anything built, from 0 to 1. */
  public double near(double away) {
    return calm == 0 ? 1 : Math.min(1, BESIDE + (1 - BESIDE) * away / calm);
  }
}
