package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AgingTest {
  private static final double YEAR = 365;
  private static final Aging AGING = new Aging(2 * YEAR, 10 * YEAR, 4);

  /** Also ones that wear evenly, and ones that wear faster and faster. */
  private static final List<Aging> ALL =
      List.of(AGING, new Aging(100, 200, 1), new Aging(100, 150, 9), new Aging(700, 365, 4));

  @Test
  void itGoesFromNewOverHalfToAFullRuin() {
    for (Aging a : ALL) {
      assertEquals(0, a.worn(0), 1e-9);
      assertEquals(0.5, a.worn(a.half()), 1e-9);
      assertEquals(1, a.worn(a.ruin()), 1e-9);
      assertEquals(1, a.worn(3 * a.ruin()));
    }
  }

  @Test
  void itAlwaysWearsOnAndLessEveryYear() {
    for (int year = 1; year < 10; year++) {
      double now = AGING.worn(year * YEAR) - AGING.worn((year - 1) * YEAR);
      double next = AGING.worn((year + 1) * YEAR) - AGING.worn(year * YEAR);
      assertTrue(0 < next && next < now, "year " + year);
    }
  }

  @Test
  void howWornItIsSaysHowLongItWasLeftAlone() {
    for (Aging a : ALL)
      for (double days = 0; days <= a.ruin(); days += a.ruin() / 7)
        assertEquals(days, a.days(a.worn(days)), 1e-6);
  }

  @Test
  void aFewEditsFixARuinAndEachTakesOffLess() {
    for (Aging a : ALL) {
      double worn = 1;
      double off = Double.MAX_VALUE;
      for (int edit = 0; edit < a.fixes(); edit++) {
        assertTrue(worn > 0, "fixed after " + edit);
        double left = a.repaired(worn);
        assertTrue(left < worn && worn - left < off);
        off = worn - left;
        worn = left;
      }
      assertEquals(0, worn, 1e-9);
      assertEquals(0, a.repaired(0));
    }
  }
}
