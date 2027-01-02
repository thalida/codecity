package io.codecity.core.facts;

import java.util.ArrayList;
import java.util.List;

/**
 * Which style a file gets, from how many weeks it was edited in. Those only ever add up, so a
 * building can be upgraded but never goes back.
 *
 * @param from how many weeks each style starts at, fewest first; there has to be one
 * @param end the first week that is past the last style
 */
public record Eras(List<Integer> from, int end) {
  public Eras {
    end = Math.max(end, from.getLast() + 1);
  }

  /** Where no repo says how far its files get, the last one is as long as the one before it. */
  public Eras(List<Integer> from) {
    this(from, from.size() == 1 ? 0 : 2 * from.getLast() - from.get(from.size() - 2));
  }

  /** The same for a repo whose most edited file was worked on in so many weeks. */
  Eras until(int most) {
    return new Eras(from, most + 1);
  }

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

  /** The place in the list of the style for a file. */
  int style(int weeks) {
    int style = 0;
    while (style < from.size() - 1 && weeks >= from.get(style + 1)) style++;
    return style;
  }

  /** The one of a repo nobody knows the weeks of, which is as far from new as from old. */
  int middle() {
    return from.size() / 2;
  }

  /**
   * How far a file is through its style: 0 when it just got there, near 1 when the next one is
   * close, or in the last one when nothing in its repo got farther.
   *
   * @param into how much of one more week it was worked on
   */
  double part(int weeks, double into) {
    int style = style(weeks);
    int start = from.get(style);
    return Math.clamp((weeks + into - start) / (end(style) - start), 0, 1);
  }

  /** In how many weeks something was worked on, with what it has of one more. */
  double weeks(Work w) {
    return from.get(w.style()) + w.part() * (end(w.style()) - from.get(w.style()));
  }

  private int end(int style) {
    return style == from.size() - 1 ? end : from.get(style + 1);
  }

  /** How many more weeks take a file to its next style, or 0 if there is none. */
  int left(int weeks) {
    int next = style(weeks) + 1;
    return next < from.size() ? Math.max(0, from.get(next) - weeks) : 0;
  }

  /** After how many whole weeks a file is in this part of a style, the other way around. */
  int weeks(int style, double part) {
    int start = from.get(style);
    // A whole week stays one, however its share was rounded.
    int weeks = (int) Math.nextUp((float) (start + part * (end(style) - start)));
    return Math.clamp(weeks, start, end(style) - 1);
  }
}
