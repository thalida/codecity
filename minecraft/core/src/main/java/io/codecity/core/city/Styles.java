package io.codecity.core.city;

import io.codecity.core.facts.Eras;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * What the building packs decide about a city before anything is drawn.
 *
 * @param eras how many weeks of work take a file to each style
 * @param gates how many blocks deep the gate of each street is, by the street's path. Those that
 *     have none may be left out.
 */
public record Styles(Eras eras, Function<City, Map<String, Integer>> gates) {
  /** No packs, so a single era and no gates. */
  public static final Styles NONE = new Styles(new Eras(List.of(0)), city -> Map.of());
}
