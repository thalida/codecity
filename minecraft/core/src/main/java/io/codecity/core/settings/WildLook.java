package io.codecity.core.settings;

import java.util.HashMap;
import java.util.Map;

/**
 * What grows on the land around a city.
 *
 * @param amounts how much there is of each kind, where 1 is as its biome says
 * @param drifts how big its patches are, where 1 is as its biome says
 * @param eras how many blocks from a street its era still decides what grows
 */
public record WildLook(Map<String, Double> amounts, double drifts, double eras) {
  /** The same plants, this many times as many. */
  WildLook with(double more) {
    Map<String, Double> all = new HashMap<>(amounts);
    all.replaceAll((kind, much) -> much * more);
    return new WildLook(all, drifts, eras);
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
}
