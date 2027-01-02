package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.scan.FileNode;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WeeksTest {
  @ParameterizedTest
  @CsvSource({
    // Added, and then edited again and again within a week.
    "3, '9, 9, 9, 9', 1, 9",
    "3, '15, 12, 9, 9', 1, 15",
    "3, '30, 16, 15, 9', 3, '30, 16, 15'",
    "0, '9', 1, 9",
    // Daily work is a new week every seventh day.
    "14, '14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0', 3, '14, 13, 6'",
    // Nothing says when.
    "7, '', 8, ''",
  })
  void editsInOneWeekCountOnce(int edits, String days, int counted, String last) {
    List<Integer> on =
        days.isEmpty()
            ? List.of() : Arrays.stream(days.split(", ")).map(Integer::valueOf).toList();
    Weeks weeks =
        Weeks.of(
            new FileNode(
                "a", "a", "", 9L, 9, false, null, null, edits, on, null, null, null));
    assertEquals(counted, weeks.many());
    assertEquals("[" + last + "]", weeks.last().toString());
  }
}
