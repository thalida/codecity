package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.PackDraft.Ages;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ErasTest {
  private static final List<Ages> FIVE =
      List.of(
          new Ages(90, 100), new Ages(64, 89), new Ages(37, 63), new Ages(11, 36),
          new Ages(0, 10));

  private static List<Integer> styles(List<Ages> ages, Long... days) {
    Eras eras = new Eras(List.of(days), ages);
    return Stream.of(days).map(eras::style).toList();
  }

  @Test
  void oneBurstOfWorkIsAllNew() {
    assertEquals(List.of(4, 4), styles(FIVE, 700L, 700L));
  }

  @Test
  void theOldestAndNewestBurstsGetTheOldestAndNewestStyles() {
    assertEquals(List.of(0, 0, 4, 4), styles(FIVE, 0L, 1L, 400L, 401L));
  }

  @Test
  void aBurstInBetweenGoesByItsAge() {
    assertEquals(List.of(0, 2, 4), styles(FIVE, 0L, 50L, 100L));
    assertEquals(List.of(0, 1, 4), styles(FIVE, 0L, 35L, 100L));
    assertEquals(List.of(0, 3, 4), styles(FIVE, 0L, 65L, 100L));
  }

  @Test
  void burstsNeverShareAStyleOrGoBackInTime() {
    for (long gap = 1; gap < 60; gap++) {
      Long[] days = {0L, gap, 2 * gap + 3, 90L + gap, 200L};
      List<Integer> got = styles(FIVE, days);
      for (int i = 1; i < got.size(); i++)
        assertTrue(got.get(i) >= got.get(i - 1), List.of(days) + " became " + got);
    }
  }

  @Test
  void fewerStylesMeanFewerEras() {
    List<Integer> got = styles(FIVE.subList(0, 2), 0L, 50L, 100L, 150L);
    assertEquals(0, got.getFirst());
    assertEquals(1, got.getLast());
    assertEquals(List.of(0, 0), styles(FIVE.subList(0, 1), 0L, 100L));
  }

  @Test
  void aFilesPartOfItsEraCountsTheFilesAroundIt() {
    Eras eras = new Eras(List.of(0L, 1L, 2L, 3L, 400L, 401L), FIVE);
    List<Double> parts = Stream.of(0L, 1L, 2L, 3L).map(eras::part).toList();
    for (int i = 1; i < parts.size(); i++) assertTrue(parts.get(i) < parts.get(i - 1));
    assertEquals(100 - parts.getFirst(), parts.getLast(), 1e-9);
    assertTrue(eras.part(400L) > 50 && eras.part(401L) < 50);
    assertEquals(50, eras.part(null));
    assertEquals(50, new Eras(List.of(7L, 7L), FIVE).part(7L));
  }

  @Test
  void aFileWithoutADateJoinsTheMostCommonStyle() {
    List<Long> days = new ArrayList<>(List.of(0L, 100L, 100L, 100L));
    days.add(null);
    assertEquals(4, new Eras(days, FIVE).style(null));
    days.addAll(List.of(0L, 0L, 0L));
    assertEquals(0, new Eras(days, FIVE).style(null));
    assertEquals(4, new Eras(List.of(), FIVE).style(null));
  }
}
