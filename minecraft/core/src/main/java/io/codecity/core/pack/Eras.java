package io.codecity.core.pack;

import java.util.List;

/**
 * Which style a file gets, from how many weeks it was edited in. Those only ever add up, so a
 * building can be upgraded but never goes back.
 *
 * @param from how many edits each style starts at, fewest first; there has to be one
 */
public record Eras(List<Integer> from) {
  /** The part of an era where nothing is known, and for what borrows from another era. */
  public static final double MIDDLE = 50;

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

  private static int known(Integer edits) {
    return edits == null ? 0 : edits;
  }
}
