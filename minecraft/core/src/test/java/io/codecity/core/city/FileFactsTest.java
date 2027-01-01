package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.codecity.core.scan.Commit;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FileFactsTest {
  private static FileFacts file(Long size, Integer lines, MediaKind kind, Integer wide) {
    return FileFacts.of(
        new FileNode(
            "a.b", "x/a.b", ".b", size, lines, kind != null, "2024-03-01T10:00:00Z", null, null, null,
            List.of(), kind, wide, wide));
  }

  @Test
  void aTextFileSaysHowLongItIs() {
    assertEquals(List.of("1,234 lines", "4.5 KB"), file(4608L, 1234, null, null).contents());
    assertEquals(List.of("1 line", "7 B"), file(7L, 1, null, null).contents());
  }

  @Test
  void aPictureSaysHowBigItIsAndNeverCountsLines() {
    assertEquals(
        List.of("64×64", "2.0 MB"), file(2L << 20, 0, MediaKind.IMAGE, 64).contents());
  }

  @ParameterizedTest
  @CsvSource({
    "a.WOFF2, true, LETTER", "a.ttf, true, LETTER", "a.zip, true, BYTES", "a.txt, false, NONE"
  })
  void aFontShowsALetter(String name, boolean binary, Picture hangs) {
    String extension = name.substring(1);
    FileNode file =
        new FileNode(
            name, name, extension, 9L, 1, binary, null, null, null, null, List.of(), null, null, null);
    assertEquals(hangs, FileFacts.of(file).picture());
  }

  @ParameterizedTest
  @CsvSource({
    "2027-03-01, committed 3 years ago", "2027-02-28, committed 2 years ago", "2025-03-01, committed 1 year ago",
    "2024-10-05, committed 7 months ago", "2024-03-02, committed 1 day ago", "2024-03-01, committed today",
    // A clock that is behind.
    "2024-02-01, committed today"
  })
  void aCommitsAgeCountsFromItsDay(LocalDate today, String age) {
    assertEquals(age, FileFacts.age(commit("2024-03-01"), today));
  }

  @ParameterizedTest
  @CsvSource({
    "2026-05-04, no edits for 2 years", "2024-04-02, no edits for 1 month",
    "2024-03-02, no edits for 1 day", "2024-03-01, edited today"
  })
  void itsCardSaysHowLongNobodyEditedIt(LocalDate today, String says) {
    assertEquals(says, FileFacts.untouched(LocalDate.of(2024, 3, 1).toEpochDay(), today, ""));
    assertNull(FileFacts.untouched(null, today, ""));
  }

  @Test
  void aStreetsCardSaysHowLongThatWasOnAverage() {
    LocalDate today = LocalDate.of(2026, 5, 4);
    assertEquals(
        "no edits for avg 2 years",
        FileFacts.untouched(today.toEpochDay() - 800, today, FileFacts.AVERAGE));
    assertEquals(
        "edited today", FileFacts.untouched(today.toEpochDay(), today, FileFacts.AVERAGE));
  }

  @Test
  void aMergeCanChangeNoFiles() {
    assertEquals("no files changed", FileFacts.changed(0));
    assertEquals("edited 1 file", FileFacts.changed(1));
  }

  @Test
  void whatNobodyKnowsIsNeverAZero() {
    assertEquals(List.of("size unknown"), file(null, null, null, null).contents());
    assertEquals(List.of("Created Mar 1, 2024"), file(1L, 1, null, null).dates());
    assertEquals(List.of(), FileFacts.UNKNOWN.dates());
    assertNull(FileFacts.age(commit(null), LocalDate.EPOCH));
  }

  private static Commit commit(String date) {
    return new Commit("abc", date, 1, null, List.of(), "");
  }
}
