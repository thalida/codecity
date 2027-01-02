package io.codecity.core.pack;

import io.codecity.core.amount.Amount;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What a style's streets do around whoever walks them.
 *
 * @param drifts what floats in the air
 * @param music the game's name for the music there, or empty for whatever plays anyway
 * @param light the color of its lamps' light, like #ffd88c, or empty for the game's own
 * @param touches what answers when someone comes close
 * @param arrival what sounds as someone goes in through an entrance
 */
public record Air(
    List<Drift> drifts, String music, String light, List<Touch> touches, Arrival arrival) {
  public static final Air NONE = new Air(List.of(), "", "", List.of(), Arrival.NONE);

  public Air {
    if (!light.matches("(#[0-9a-fA-F]{6})?"))
      throw new IllegalArgumentException("a color looks like #ffd88c");
  }

  /**
   * Blocks that answer when someone comes close.
   *
   * @param blocks their names, with commas between them. One that starts with # is a tag
   * @param sound the game's name for it, or empty
   * @param particle as in {@link Drift}, or empty
   * @param loud from 0, silent, to 1
   */
  public record Touch(String blocks, String sound, String particle, double loud) {
    public Touch {
      loudness(loud);
    }
  }

  /**
   * A few notes played one after the other.
   *
   * @param sound the game's name for it, or empty for none
   * @param notes how many half steps each is above the sound itself, or below it
   * @param apart how many seconds there are between two of them
   * @param fades how loud each is next to the one before, from 0 to 1. Less than 1 is an echo
   * @param loud how loud the first is, from 0 to 1
   */
  public record Arrival(
      String sound, List<Integer> notes, double apart, double fades, double loud) {
    public static final Arrival NONE = new Arrival("", List.of(0), 0.2, 1, 0.5);

    /** How far the game can bend a sound either way. */
    private static final int OCTAVE = 12;

    public Arrival {
      loudness(loud);
      loudness(fades);
      if (!(apart >= 0 && apart <= 5))
        throw new IllegalArgumentException("notes can be 0 to 5 seconds apart");
      if (notes.isEmpty()) throw new IllegalArgumentException("it needs a note, like 0");
      for (int n : notes)
        if (Math.abs(n) > OCTAVE)
          throw new IllegalArgumentException("notes go from -12 to 12");
    }

    /**
     * The tune on a worn street, which runs down like an old music box: slower, quieter and lower,
     * until on a full ruin its lowest note is the lowest the game can play. Notes above it come down
     * with it, by as much as a ruin loses of everything.
     *
     * @param slowest how many times as long it takes on a full ruin
     * @param keeps how much of light and sound a full ruin keeps
     */
    public List<Note> played(Amount worn, double slowest, double keeps) {
      int lowest = Collections.min(notes);
      double low = worn.between(lowest, -OCTAVE);
      double left = worn.kept(keeps);
      List<Note> out = new ArrayList<>();
      for (int i = 0; i < notes.size(); i++)
        out.add(
            new Note(
                i * apart * worn.between(1, slowest), loud * left * Math.pow(fades, i),
                Math.pow(2, (low + (notes.get(i) - lowest) * left) / OCTAVE)));
      return out;
    }
  }

  /**
   * One note of a tune.
   *
   * @param after how many seconds after the first
   * @param pitch how fast the sound is played, where 1 is as it is
   */
  public record Note(double after, double loud, double pitch) {}

  private static void loudness(double share) {
    if (!(share >= 0 && share <= 1)) throw new IllegalArgumentException("it goes from 0 to 1");
  }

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
