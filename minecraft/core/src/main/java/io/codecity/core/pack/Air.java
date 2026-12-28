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
   * @param fresh how many percent of the spots the game tries get one on a street just edited
   * @param old the same on one left alone the longest
   */
  public record Drift(String particle, double fresh, double old) {
    /** @param age of the street, from 0 to 1 */
    public double percent(double age) {
      return fresh + (old - fresh) * age;
    }
  }
}
