package io.codecity.core.facts;

import io.codecity.core.amount.Aging;
import io.codecity.core.amount.Amount;

/**
 * How much and how long ago something was worked on. A file and a folder have the same, so a
 * card, a street and a building say the same thing. What is null is not known.
 *
 * @param weeks in how many weeks. For a folder, the average of its files in the most common style
 * @param style which one it has, counted from the oldest. Without weeks it is that of its folder
 * @param part how far through that style it is, from 0, just got there, to 1, about to leave it
 * @param left how many more weeks take it to the next one, or 0 if there is none or nobody knows
 * @param wear how worn it is, from 0, as new, to 1, a full ruin
 * @param edited the day of its last edit
 * @param usual the average day of the last edits of a folder's files
 */
public record Work(
    Integer weeks, int style, double part, int left, double wear, Long edited, Long usual) {
  static Work of(Integer weeks, Work around, Eras styles, double wear, Long edited, Long usual) {
    return of(weeks, 0, around, styles, wear, edited, usual);
  }

  /**
   * @param into how much of one more week it was worked on, from 0
   * @param around of the folder it is in, for the style of what nobody knows the weeks of
   */
  static Work of(
      Integer weeks, double into, Work around, Eras styles, double wear, Long edited, Long usual) {
    return weeks == null
        ? new Work(null, around.style, around.part, 0, wear, edited, usual)
        : new Work(
            weeks, styles.style(weeks), styles.part(weeks, into), styles.left(weeks), wear, edited,
            usual);
  }

  /** Around the repo itself, where nothing is known. */
  static Work outside(Eras styles) {
    return new Work(null, styles.middle(), Amount.MIDDLE.share(), 0, 0, null, null);
  }

  /** A made-up one, for trying out how things look. It was left alone for as long as it is worn. */
  public static Work sample(
      Eras styles, int style, double part, double wear, Aging aging, long today) {
    long edited = today - Math.round(aging.days(wear));
    return new Work(
        styles.weeks(style, part), style, part, styles.left(styles.weeks(style, part)), wear,
        edited, edited);
  }
}
