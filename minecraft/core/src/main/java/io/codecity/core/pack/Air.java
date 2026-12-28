package io.codecity.core.pack;

import java.util.List;

/**
 * What a style's streets do around whoever walks them.
 *
 * @param drifts what floats in the air
 * @param music the game's name for the music there, or empty for whatever plays anyway
 * @param touches what answers when someone comes close
 */
public record Air(List<Drift> drifts, String music, List<Touch> touches) {
  public static final Air NONE = new Air(List.of(), "", List.of());

  /**
   * Blocks that answer when someone comes close.
   *
   * @param blocks their names, with commas between them. One that starts with # is a tag
   * @param sound the game's name for it, or empty
   * @param particle as in {@link Drift}, or empty
   */
  public record Touch(String blocks, String sound, String particle) {}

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
