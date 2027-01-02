package io.codecity.core.facts;

import io.codecity.core.settings.Aging;

/**
 * How much and how long ago something was worked on. A file and a folder have the same, so a card, a
 * street and a building say the same thing. What is null is not known.
 *
 * @param weeks in how many weeks. For a folder, the average of its files in the most common style
 * @param style which one it has, counted from the oldest
 * @param part how far through that style it is, from 0, just got there, to 1, about to leave it
 * @param left how many more weeks take it to the next one, or 0 if there is none
 * @param wear how worn it is, from 0, as new, to 1, a full ruin
 * @param edited the day of its last edit
 * @param usual the average day of the last edits of a folder's files
 */
public record Work(
    Integer weeks, int style, double part, int left, double wear, Long edited, Long usual) {
  /** New, and nothing is known about it. */
  public static final Work NONE = new Work(null, 0, Eras.MIDDLE, 0, 0, null, null);

  static Work of(Integer weeks, Eras styles, double wear, Long edited, Long usual) {
    return new Work(
        weeks, styles.style(weeks), styles.part(weeks), styles.left(weeks), wear, edited,
        usual);
  }

  /** A made-up one, for trying out how things look. It was left alone for as long as it is worn. */
  public static Work sample(
      Eras styles, int style, double part, double wear, Aging aging, long today) {
    long edited = today - Math.round(aging.days(wear));
    return of(styles.weeks(style, part), styles, wear, edited, edited);
  }
}
