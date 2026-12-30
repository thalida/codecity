package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Eras;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.PaletteSettings;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WearTest {
  private static final Instant NOW = Instant.parse("2026-12-28T00:00:00Z");
  private static final int TODAY = (int) Instant.EPOCH.until(NOW, ChronoUnit.DAYS);
  private static final int YEAR = 365;
  private static final Eras ERAS = new Eras(List.of(0, 3, 5));

  /** How worn it can be before that shows. */
  private double fresh;

  /** @param daysAgo when it was added, and then edited */
  private double wear(double repair, int... daysAgo) {
    Integer[] days = new Integer[daysAgo.length];
    for (int i = 0; i < days.length; i++) days[days.length - 1 - i] = TODAY - daysAgo[i];
    return wear(repair, days.length - 1, List.of(days), null);
  }

  private double wear(double repair, int edits, List<Integer> days, String modified) {
    FileNode file =
        new FileNode(
            "a", "a", ".c", 9L, 9, false, null, modified, edits, days, null, null, null);
    return Wear.of(file, ERAS, NOW, new PaletteSettings(730, repair, fresh, Map.of(), Map.of()));
  }

  @Test
  void nothingShowsAtFirstAndThenItCatchesUp() {
    double before = wear(0.5, 100);
    fresh = before;
    assertEquals(0, wear(0.5, 50));
    assertEquals(0, wear(0.5, 100));
    assertEquals(WearWords.FRESH, WearWords.of(wear(0.5, 100)));
    double soon = wear(0.5, 110);
    assertTrue(0 < soon && soon < before);
    assertEquals(WearWords.LIGHT, WearWords.of(soon));
    assertEquals(50, wear(0.5, 2 * YEAR), 1e-9);
  }

  @Test
  void eachWordIsOnTheBarWhereItIsSaid() {
    for (WearWords w : WearWords.values()) assertEquals(w, WearWords.of(100 * w.at()));
  }

  @Test
  void aNewBuildingIsCleanAndWearsWhileNobodyTouchesIt() {
    assertEquals(0, wear(0.5, 0));
    assertEquals(50, wear(0.5, 2 * YEAR), 1e-9);
    assertTrue(wear(0.5, 9 * YEAR) > wear(0.5, 3 * YEAR));
  }

  @Test
  void anEditRepairsPartOfTheWearAndTheNextOneMore() {
    double left = wear(0.5, 3 * YEAR);
    double once = wear(0.5, 3 * YEAR, 0);
    double twice = wear(0.5, 3 * YEAR, 0, 0);
    assertTrue(0 < twice && twice < once && once < left);
    assertTrue(wear(0.8, 3 * YEAR, 0) < once);
    assertEquals(left, wear(0, 3 * YEAR, 0), 1e-9);
    assertEquals(0, wear(1, 3 * YEAR, 0));
  }

  @Test
  void theEditThatReachesANewEraBuildsItAnew() {
    assertTrue(wear(0.5, 9 * YEAR, 0, 0) > 0);
    assertEquals(0, wear(0.5, 9 * YEAR, 0, 0, 0));
    assertEquals(wear(0.5, YEAR), wear(0.5, 9 * YEAR, YEAR, YEAR, YEAR), 1e-9);
    double repairedSince = wear(0.5, 9 * YEAR, 8 * YEAR, 7 * YEAR, 3 * YEAR, 0);
    assertEquals(wear(0.5, 3 * YEAR, 0), repairedSince, 1e-9);
  }

  @Test
  void aLongHistoryOnlyKnowsItsLatestDays() {
    assertEquals(0, wear(0.5, 900, List.of(TODAY, TODAY), null));
    assertTrue(wear(0.5, 900, List.of(TODAY, TODAY - YEAR), null) > 0);
  }

  @Test
  void withoutAHistoryItGoesByTheFilesDate() {
    assertEquals(0, wear(0.5, 0, List.of(), NOW.toString()));
    assertEquals(50, wear(0.5, 0, List.of(), NOW.minus(730, ChronoUnit.DAYS).toString()), 1e-9);
    assertEquals(50, wear(0.5, 0, List.of(), null));
  }
}
