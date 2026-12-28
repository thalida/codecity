package io.codecity.core.pack;

import java.util.List;

/**
 * What fills the air of a style's streets.
 *
 * @param music the game's name for the music there, or empty for whatever plays anyway
 */
public record Air(List<Drift> drifts, String music) {
  public static final Air NONE = new Air(List.of(), "");

  /**
   * One kind of particle in the air.
   *
   * @param particle its name, or the JSON the game has for one with a color or size
   * @param percent how many of the spots the game tries get one
   */
  public record Drift(String particle, double percent) {}
}
