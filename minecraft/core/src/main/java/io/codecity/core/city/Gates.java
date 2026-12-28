package io.codecity.core.city;

import java.util.Map;

/** Knows how deep the gate at the start of each street is, so nothing gets built beside it. */
@FunctionalInterface
public interface Gates {
  Gates NONE = city -> Map.of();

  /** In blocks, by the street's path. Streets that have none may be left out. */
  Map<String, Integer> depths(City city);
}
