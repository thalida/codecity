package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class RanksTest {
  @Test
  void oneVeryOldPlaceDoesNotMakeTheRestLookNew() {
    assertArrayEquals(new double[] {0, 1, .5, .25, .75}, Ranks.of(1, 100, 3, 2, 4));
  }

  @Test
  void placesOfTheSameAgeStandTogether() {
    assertArrayEquals(new double[] {0, 0, 1, 0, 0}, Ranks.of(0, 0, 9, 0, 0));
  }

  @Test
  void aPlaceOnItsOwnIsNew() {
    assertArrayEquals(new double[] {0}, Ranks.of(80));
    assertArrayEquals(new double[] {}, Ranks.of());
  }
}
