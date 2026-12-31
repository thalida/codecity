package io.codecity.core.settings;

import java.util.HashMap;
import java.util.Map;

/**
 * What grows on the land around a city.
 *
 * @param amounts how much there is of each kind, where 1 is as its biome says
 * @param calm how many blocks from anything built it takes to grow at its fullest
 * @param drifts how big its patches are, where 1 is as its biome says
 * @param eras how many blocks from a street its era still decides what grows
 */
public record WildLook(Map<String, Double> amounts, double calm, double drifts, double eras) {
  /** What still grows right beside a building. */
  private static final double BESIDE = 0.25;

  /** The same plants, this many times as many, and at their fullest this close to anything built. */
  WildLook with(double calm, double more) {
    Map<String, Double> all = new HashMap<>(amounts);
    all.replaceAll((kind, much) -> much * more);
    return new WildLook(all, calm, drifts, eras);
  }

  public double amount(String kind) {
    Double much = amounts.get(kind);
    if (much == null) throw new IllegalArgumentException("Nothing wild is called " + kind);
    return much;
  }

  /** How much of a plant from another era grows this far from a street, from 0 to 1. */
  public double strange(double away) {
    return eras == 0 ? 1 : Math.min(1, away / eras);
  }

  /** How much of it grows this far from anything built, from 0 to 1. */
  public double near(double away) {
    return calm == 0 ? 1 : Math.min(1, BESIDE + (1 - BESIDE) * away / calm);
  }
}
