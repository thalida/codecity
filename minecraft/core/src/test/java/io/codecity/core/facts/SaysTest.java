package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SaysTest {
  private static final Eras STYLES = new Eras(List.of(1, 3, 8));
  private static final Work NONE = Work.outside(STYLES);
  private static final long MARCH = LocalDate.of(2024, 3, 1).toEpochDay();

  private static FileFacts file(Kind kind, Long bytes, Integer lines, Integer wide, Long created) {
    return new FileFacts("a", kind, "x", "red", bytes, lines, wide, wide, created, NONE);
  }

  private static Work work(Integer weeks, Long usual) {
    return Work.of(weeks, NONE, STYLES, 0, usual, usual);
  }

  private static CommitFacts commit(Integer files) {
    return new CommitFacts("abc", "", MARCH * Days.SECONDS + 5, files, ".", false, List.of());
  }

  @Test
  void aTextFileSaysHowLongItIs() {
    assertEquals(
        List.of("1,234 lines", "4.5 KB"), Says.contents(file(Kind.TEXT, 4608L, 1234, null, null)));
    assertEquals(List.of("1 line", "7 B"), Says.contents(file(Kind.TEXT, 7L, 1, null, null)));
  }

  @Test
  void aPictureSaysHowBigItIs() {
    assertEquals(
        List.of("64×64", "2.0 MB"), Says.contents(file(Kind.IMAGE, 2L << 20, null, 64, null)));
  }

  @Test
  void aFolderSaysWhatIsInIt() {
    Work edited = work(1, 20L);
    FolderFacts f = new FolderFacts("a", "a", 1, 1200, 1, 7, edited);
    assertEquals(List.of("1,200 files", "1 folder"), Says.contents(f));
    assertEquals(List.of("Edited Jan 21, 1970"), Says.dates(f));
    FolderFacts empty = new FolderFacts("a", "a", 1, 0, 0, 0, NONE);
    assertEquals(List.of("0 files"), Says.contents(empty));
    assertEquals(List.of(), Says.dates(empty));
  }

  @Test
  void whatNobodyKnowsSaysSo() {
    FileFacts text = file(Kind.TEXT, null, null, null, null);
    assertEquals(List.of("lines unknown", "size unknown"), Says.contents(text));
    assertEquals(
        List.of("shape unknown", "1 B"), Says.contents(file(Kind.IMAGE, 1L, null, null, null)));
    assertEquals(List.of("1 B"), Says.contents(file(Kind.DATA, 1L, null, null, null)));
    assertEquals("Created Mar 1, 2024", Says.date(file(Kind.TEXT, 1L, 1, null, MARCH)));
    assertEquals("date unknown", Says.date(text));
    assertEquals("last edit unknown", Says.untouched(NONE, MARCH, ""));
    assertEquals("edit weeks unknown", Says.weeks(NONE, STYLES, ""));
    assertEquals("changed files unknown", Says.changed(commit(null)));
    assertEquals("commits unknown", Says.made((Integer) null));
  }

  @ParameterizedTest
  @CsvSource({
    "2027-03-01, committed 3 years ago", "2027-02-28, committed 2 years ago",
    "2025-03-01, committed 1 year ago", "2024-10-05, committed 7 months ago",
    "2024-03-02, committed 1 day ago", "2024-03-01, committed today",
    // A clock that is behind.
    "2024-02-01, committed today"
  })
  void aCommitsAgeCountsFromItsDay(LocalDate today, String age) {
    assertEquals(age, Says.age(commit(1), today.toEpochDay()));
  }

  @ParameterizedTest
  @CsvSource({
    "2026-05-04, no edits for 2 years", "2024-04-02, no edits for 1 month",
    "2024-03-02, no edits for 1 day", "2024-03-01, edited today"
  })
  void aFileSaysHowLongNobodyEditedIt(LocalDate today, String says) {
    assertEquals(says, Says.untouched(work(1, MARCH), today.toEpochDay(), ""));
  }

  @Test
  void aStreetSaysHowLongThatWasOnAverage() {
    assertEquals(
        "no edits for avg 2 years",
        Says.untouched(work(1, MARCH), MARCH + 800, Says.AVERAGE));
    assertEquals("edited today", Says.untouched(work(1, MARCH), MARCH, Says.AVERAGE));
  }

  @Test
  void aMergeCanChangeNoFiles() {
    assertEquals("no files changed", Says.changed(commit(0)));
    assertEquals("edited 1 file", Says.changed(commit(1)));
  }

  @Test
  void weeksAreCountedUntilTheLastStyle() {
    assertEquals("edited across 1 week", Says.weeks(work(1, null), STYLES, ""));
    assertEquals("edited across 7 weeks", Says.weeks(work(7, null), STYLES, ""));
    assertEquals("edited across 8+ weeks", Says.weeks(work(8, null), STYLES, ""));
    assertEquals("edited across avg 8+ weeks", Says.weeks(work(500, null), STYLES, Says.AVERAGE));
    assertEquals(
        "edited across 5 weeks", Says.weeks(work(5, null), new Eras(List.of(0)), ""));
  }
}
