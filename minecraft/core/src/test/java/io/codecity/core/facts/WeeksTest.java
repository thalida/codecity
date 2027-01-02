package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WeeksTest {
  @ParameterizedTest
  @CsvSource({
    "'9, 9, 9, 9', 9",
    "'15, 12, 9, 9', 15",
    "'30, 16, 15, 9', '30, 16, 15'",
    "9, 9",
    // Daily work is a new week every seventh day.
    "'14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0', '14, 13, 6'",
    "'', ''",
  })
  void workInOneWeekCountsOnce(String days, String last) {
    List<Integer> on =
        days.isEmpty()
            ? List.of() : Arrays.stream(days.split(", ")).map(Integer::valueOf).toList();
    assertEquals("[" + last + "]", Weeks.of(on).toString());
  }

  @ParameterizedTest
  @CsvSource({"'9, 9', 0", "'12, 9', 3", "'30, 16, 15, 9', 0", "'14, 13, 6, 0', 1", "'15, 9', 6", "'', 0"})
  void theLastWeekSaysHowManyDaysItWentOn(String days, int into) {
    List<Integer> on =
        days.isEmpty()
            ? List.of() : Arrays.stream(days.split(", ")).map(Integer::valueOf).toList();
    assertEquals(into / 7.0, Weeks.into(on));
  }
}
