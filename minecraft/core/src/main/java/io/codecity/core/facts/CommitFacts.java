package io.codecity.core.facts;

import java.time.LocalDate;
import java.util.List;

/**
 * Everything known about a commit.
 *
 * @param number its ID, which no other has
 * @param second when it was made, counted from 1970
 * @param files how many it changed, or null if nobody knows
 * @param folder the one it was mostly about, which is the repo itself if there was none
 * @param gone whether that folder isn't there any more
 * @param people everyone who worked on it, by name
 */
public record CommitFacts(
    String number, String subject, long second, Integer files, String folder, boolean gone,
    List<String> people) {
  /** The day it was made, counted from 1970. */
  public long day() {
    return Days.of(second);
  }

  /** In which part of the year it was made, from 0, the first of January, to 12. */
  public double when() {
    LocalDate on = LocalDate.ofEpochDay(day());
    return on.getMonthValue() - 1 + (on.getDayOfMonth() - 1.0) / on.lengthOfMonth();
  }
}
