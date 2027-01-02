package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Eras;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.Aging;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.SettingsLoader;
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

  /** @param daysAgo when it was added, and then edited */
  private double wear(double fixes, int... daysAgo) {
    Integer[] days = new Integer[daysAgo.length];
    for (int i = 0; i < days.length; i++) days[days.length - 1 - i] = TODAY - daysAgo[i];
    return wear(fixes, days.length - 1, List.of(days), null);
  }

  private double wear(double fixes, int edits, List<Integer> days, String modified) {
    FileNode file =
        new FileNode(
            "a", "a", ".c", 9L, 9, false, null, modified, null, edits, days, null, null, null);
    return Wear.of(file, ERAS, NOW, settings(fixes));
  }

  private PaletteSettings settings(double fixes) {
    return new PaletteSettings(new Aging(10 * YEAR, fixes, 0.1), Map.of(), Map.of());
  }

  @Test
  void wearCanBeTurnedBackIntoDays() {
    for (int worn = 1; worn <= 100; worn++)
      assertEquals(worn, wear(4, (int) Math.round(Wear.alone(worn, settings(4)))), 0.5);
    assertEquals(0, Wear.alone(0, settings(4)));
  }

  @Test
  void wearStartsWhileTheWordIsStillFresh() {
    double soon = wear(4, 1);
    assertTrue(0 < soon && soon < 1, "After a day: " + soon);
    assertEquals(WearWords.FRESH, WearWords.of(soon));
    assertEquals(WearWords.LIGHT, WearWords.of(WearWords.LIGHT.from()));
  }

  @Test
  void sharesNeverSayMoreThanTheirWord() {
    assertEquals("0%", WearWords.percent(0));
    for (double age = 0.1; age <= 100; age += 0.1) {
      WearWords w = WearWords.of(age);
      int says = Integer.parseInt(WearWords.percent(age).replaceAll("\\D", ""));
      assertTrue(says >= 0 && says <= 100, age + " says " + says);
      assertEquals(w, WearWords.of(says), age + " says " + says);
    }
  }

  @Test
  void aNewBuildingIsCleanAndWearsWhileNobodyTouchesIt() {
    assertEquals(0, wear(4, 0));
    assertEquals(20, wear(4, 2 * YEAR), 1e-9);
    assertTrue(wear(4, 9 * YEAR) > wear(4, 3 * YEAR));
    assertEquals(100, wear(4, 10 * YEAR), 1e-9);
    assertEquals(100, wear(4, 30 * YEAR));
  }

  @Test
  void anEditRepairsPartOfTheWearAndTheNextOneMore() {
    double left = wear(4, 8 * YEAR);
    double once = wear(4, 8 * YEAR, 0);
    double twice = wear(4, 8 * YEAR, 0, 0);
    assertTrue(0 < twice && twice < once && once < left);
    assertTrue(wear(2, 8 * YEAR, 0) < once);
    assertEquals(WearWords.FRESH, WearWords.of(wear(1, 8 * YEAR, 0)));
    double year = wear(4, YEAR, 0);
    assertTrue(0 < year && year < wear(4, YEAR), "After a year and one edit: " + year);
  }

  @Test
  void aRepairedBuildingWearsOnFromWhereItIs() {
    double fixed = wear(4, 12 * YEAR, 0);
    double later = wear(4, 12 * YEAR + 200, 200);
    assertTrue(fixed < later && later < wear(4, 12 * YEAR + 400, 400));
    // Just as fast as a new one.
    assertEquals(wear(4, 200), later - wear(4, 12 * YEAR, 0), 1e-9);
  }

  @Test
  void theEditThatReachesANewEraBuildsItAnew() {
    assertTrue(wear(4, 9 * YEAR, 0, 0) > 0);
    assertEquals(0, wear(4, 9 * YEAR, 0, 0, 0));
    assertEquals(wear(4, YEAR), wear(4, 9 * YEAR, YEAR, YEAR, YEAR), 1e-9);
    double repairedSince = wear(4, 9 * YEAR, 8 * YEAR, 7 * YEAR, 3 * YEAR, 0);
    assertEquals(wear(4, 3 * YEAR, 0), repairedSince, 1e-9);
  }

  @Test
  void aLongHistoryOnlyKnowsItsLatestDays() {
    assertEquals(0, wear(4, 900, List.of(TODAY, TODAY), null));
    assertTrue(wear(4, 900, List.of(TODAY, TODAY - 8 * YEAR), null) > 0);
  }

  @Test
  void withoutAHistoryItGoesByTheFilesDate() {
    assertEquals(0, wear(4, 0, List.of(), NOW.toString()));
    assertEquals(20, wear(4, 0, List.of(), NOW.minus(730, ChronoUnit.DAYS).toString()), 1e-9);
    assertEquals(SettingsLoader.wornWithoutDate(), wear(4, 0, List.of(), null));
  }
}
