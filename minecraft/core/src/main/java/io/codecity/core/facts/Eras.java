package io.codecity.core.facts;

import java.util.ArrayList;
import java.util.List;

/**
 * Which style a file gets, from how many weeks it was edited in. Those only ever add up, so a
 * building can be upgraded but never goes back.
 *
 * @param from how many weeks each style starts at, fewest first; there has to be one
 */
public record Eras(List<Integer> from) {
  /** The part of a style where nothing is known, and for what borrows from another style. */
  public static final double MIDDLE = 0.5;

  /**
   * As many eras as there are packs for, each about as many times longer than the one before it.
   *
   * @param last how many weeks take a file to the last one
   */
  public static Eras spaced(int many, int last) {
    List<Integer> from = new ArrayList<>();
    for (int i = 0; i < many; i++) {
      int at = (int) Math.round(Math.pow(Math.max(1, last), (double) i / Math.max(1, many - 1)));
      from.add(i == 0 ? at : Math.max(at, from.getLast() + 1));
    }
    return new Eras(List.copyOf(from));
  }

  /** The place in the list of the style for a file. One nobody counted is as good as new. */
  int style(Integer weeks) {
    int known = weeks == null ? 0 : weeks;
    int style = 0;
    while (style < from.size() - 1 && known >= from.get(style + 1)) style++;
    return style;
  }

  /**
   * How far a file is through its style: near 0 when it just got there, near 1 when the next one is
   * close. The last style has no end, so there it only gets closer to 1.
   */
  double part(Integer weeks) {
    if (weeks == null) return MIDDLE;
    int style = style(weeks);
    int start = from.get(style);
    if (style == from.size() - 1)
      return 1 - (double) Math.max(1, start) / Math.max(1, Math.max(start, weeks));
    int end = from.get(style + 1);
    return (Math.max(start, weeks) + 0.5 - start) / (end - start);
  }

  /** How many more weeks take a file to its next style, or 0 if nobody knows or there is none. */
  int left(Integer weeks) {
    if (weeks == null) return 0;
    int next = style(weeks) + 1;
    return next < from.size() ? Math.max(0, from.get(next) - weeks) : 0;
  }

  /** After how many weeks a file is in this part of a style, the other way around. */
  int weeks(int style, double part) {
    int start = from.get(style);
    if (style == from.size() - 1)
      return (int) Math.round(Math.max(1, start) / Math.clamp(1 - part, 0.01, 1));
    int end = from.get(style + 1);
    return Math.clamp(Math.round(start - 0.5 + part * (end - start)), start, end - 1);
  }
}
