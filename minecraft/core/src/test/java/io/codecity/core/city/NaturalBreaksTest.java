package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import io.codecity.core.city.NaturalBreaks.Group;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NaturalBreaksTest {
  /** Pairs of day and how many files that day has. */
  private static List<Long> days(int... dayAndFiles) {
    List<Long> out = new ArrayList<>();
    for (int i = 0; i < dayAndFiles.length; i += 2) {
      for (int n = 0; n < dayAndFiles[i + 1]; n++) out.add((long) dayAndFiles[i]);
    }
    return out;
  }

  private static List<Group> groups(List<Long> days) {
    return NaturalBreaks.of(days, 4);
  }

  @Test
  void oneDay() {
    assertEquals(List.of(new Group(0, 0, 50)), groups(days(0, 50)));
  }

  @Test
  void twoBursts() {
    assertEquals(
        List.of(new Group(0, 2, 30), new Group(100, 101, 40)),
        groups(days(0, 10, 1, 10, 2, 10, 100, 20, 101, 20)));
  }

  @Test
  void manyYearGap() {
    assertEquals(
        List.of(new Group(0, 4, 6), new Group(1900, 2000, 750)),
        groups(days(0, 3, 4, 3, 1900, 200, 1960, 300, 2000, 250)));
  }

  @Test
  void lateAddition() {
    assertEquals(
        List.of(new Group(0, 2, 30), new Group(100, 101, 40), new Group(400, 400, 5)),
        groups(days(0, 10, 1, 10, 2, 10, 100, 20, 101, 20, 400, 5)));
  }

  @Test
  void steadyWork() {
    int[] pairs = new int[200];
    for (int day = 0; day < 100; day++) {
      pairs[2 * day] = day;
      pairs[2 * day + 1] = 2;
    }
    assertEquals(
        List.of(
            new Group(0, 24, 50), new Group(25, 49, 50), new Group(50, 74, 50),
            new Group(75, 99, 50)),
        groups(days(pairs)));
  }

  @Test
  void orderDoesNotMatter() {
    assertEquals(groups(days(0, 1, 90, 2)), groups(days(90, 2, 0, 1)));
  }

  @Test
  void noDates() {
    assertEquals(List.of(), groups(List.of()));
  }

  @Test
  void sevenThousandDaysUnderASecond() {
    List<Long> days = new ArrayList<>();
    for (long d = 0; d < 7_000; d++) days.add(d * d % 7_919);
    assertTimeout(Duration.ofSeconds(1), () -> groups(days));
  }
}
