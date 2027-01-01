package io.codecity.core.pack;

import io.codecity.core.city.FileFacts;
import java.util.List;

/** Every era a city can have, oldest first, for the cards that show how far something got. */
public record Timeline(List<Badge> badges, Eras eras) {
  public static final Timeline NONE = new Timeline(List.of(), new Eras(List.of(0)));

  /** How many more weeks of edits take a file to its next era, or 0 if nobody knows or there is none. */
  public int left(Integer edits) {
    if (edits == null) return 0;
    int next = eras.style(edits) + 1;
    return next < eras.from().size() ? Math.max(0, eras.from().get(next) - edits) : 0;
  }

  /** How many weeks a file was edited in. */
  public String count(int edits) {
    return "edited across " + weeks(edits);
  }

  /** The same for a street, which goes by the average of its files. */
  public String average(int edits) {
    return "edited across avg " + weeks(edits);
  }

  /** In the last era more change nothing, so only what that takes. */
  private String weeks(int edits) {
    int last = eras.from().getLast();
    return last > 0 && edits >= last ? last + "+ weeks" : FileFacts.count(edits, "week");
  }

  /**
   * How far something is from the first era to the last, from 0 to 1, where each is as far from the
   * next.
   *
   * @param edits null for something that has none of its own, like a street
   */
  public double done(Badge now, Integer edits) {
    double on = left(edits) == 0 ? 0 : 1 - eras.part(edits) / 100;
    return Math.clamp((now.at() + on) / Math.max(1, badges.size() - 1), 0, 1);
  }
}
