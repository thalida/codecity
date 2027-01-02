package io.codecity.core.pack;

import java.util.ArrayList;
import java.util.List;

/**
 * Which style a file gets, from how many weeks it was edited in. Those only ever add up, so a
 * building can be upgraded but never goes back.
 *
 * @param from how many weeks each style starts at, fewest first; there has to be one
 */
public record Eras(List<Integer> from) {
  /** The part of an era where nothing is known, and for what borrows from another era. */
  public static final double MIDDLE = 50;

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
  public int style(Integer edits) {
    int style = 0;
    while (style < from.size() - 1 && known(edits) >= from.get(style + 1)) style++;
    return style;
  }

  /**
   * How far a file still is from the end of its era: near 100 when it just got there, near 0 when
   * the next one is close. The last era has no end, so there it only gets closer to 0.
   */
  public double part(Integer edits) {
    if (edits == null) return MIDDLE;
    int style = style(edits);
    int start = from.get(style);
    if (style == from.size() - 1) {
      return 100.0 * Math.max(1, start) / Math.max(1, Math.max(start, edits));
    }
    int end = from.get(style + 1);
    return 100 * (end - Math.max(start, edits) - 0.5) / (end - start);
  }

  /** How many more weeks take a file to its next style, or 0 if nobody knows or there is none. */
  public int left(Integer edits) {
    if (edits == null) return 0;
    int next = style(edits) + 1;
    return next < from.size() ? Math.max(0, from.get(next) - edits) : 0;
  }

  /** After how many weeks a file is in this part of a style, the other way around. */
  public int edits(int style, double part) {
    int start = from.get(style);
    if (style == from.size() - 1)
      return (int) Math.round(100.0 * Math.max(1, start) / Math.clamp(part, 1, 100));
    int end = from.get(style + 1);
    return Math.clamp(Math.round(end - 0.5 - part * (end - start) / 100), start, end - 1);
  }

  private static int known(Integer edits) {
    return edits == null ? 0 : edits;
  }
}
