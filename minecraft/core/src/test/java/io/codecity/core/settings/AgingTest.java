package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AgingTest {
  private static final double YEAR = 365;
  private static final Aging AGING = new Aging(10 * YEAR, 4, 0.1);

  private static final List<Aging> ALL =
      List.of(AGING, new Aging(200, 1, 0.1), new Aging(1500, 9, 0.2));

  @Test
  void itGoesFromNewOverHalfToAFullRuin() {
    for (Aging a : ALL) {
      assertEquals(0, a.worn(0), 1e-9);
      assertEquals(0.5, a.worn(a.ruin() / 2), 1e-9);
      assertEquals(1, a.worn(a.ruin()), 1e-9);
      assertEquals(1, a.worn(3 * a.ruin()));
    }
  }

  @Test
  void itWearsAsMuchEveryYear() {
    for (int year = 0; year <= 10; year++) assertEquals(year / 10.0, AGING.worn(year * YEAR), 1e-9);
  }

  @Test
  void howWornItIsSaysHowLongItWasLeftAlone() {
    for (Aging a : ALL)
      for (double days = 0; days <= a.ruin(); days += a.ruin() / 7)
        assertEquals(days, a.days(a.worn(days)), 1e-6);
  }

  @Test
  void aFewEditsMakeARuinFreshAndTheFirstTakesOffMost() {
    for (Aging a : ALL) {
      double worn = 1;
      double off = Double.MAX_VALUE;
      for (int edit = 0; edit < a.fixes(); edit++) {
        assertTrue(worn > a.fresh() + 1e-9, "fresh after " + edit);
        double left = a.repaired(worn);
        assertTrue(left < worn && worn - left < off);
        off = worn - left;
        worn = left;
      }
      assertEquals(a.fresh(), worn, 1e-9);
      assertEquals(0, a.repaired(0));
    }
  }
}
