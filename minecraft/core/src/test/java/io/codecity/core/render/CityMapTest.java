package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CityMapTest {
  @Test
  void oneNewFileDoesNotMakeTheRestLookAlike() {
    double[] ages = {1, 40, 41, 42, 43};
    assertEquals(0, CityMap.old(ages, 1));
    assertEquals(100, CityMap.old(ages, 43));
    assertTrue(CityMap.old(ages, 42) - CityMap.old(ages, 40) > 25);
  }

  @Test
  void filesOfOneDayAreAllNew() {
    assertEquals(0, CityMap.old(new double[] {30, 30, 30}, 30));
  }
}
