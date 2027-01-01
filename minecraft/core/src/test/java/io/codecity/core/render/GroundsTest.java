package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundsTest {
  private static final BlockRect ROAD = new BlockRect(-5, -200, 5, 0);
  private static final BlockRect LANDING = new BlockRect(-10, 0, 10, 20);
  private static final Grounds BOTH = Grounds.of(ROAD, LANDING);

  @Test
  void whoIsOnAnyPartIsThere() {
    for (double z = -199.5; z < 20; z++) {
      assertTrue(BOTH.isOn(0, z));
      assertEquals(0, BOTH.away(0, z));
      assertEquals(0, BOTH.ahead(0, z, 30).orElseThrow());
    }
    assertFalse(BOTH.isOn(8, -3));
  }

  @Test
  void isAsFarAsItsClosestPart() {
    assertEquals(4, BOTH.away(9, -100));
    assertEquals(ROAD, BOTH.closest(9, -100));
    assertEquals(LANDING, BOTH.closest(9, -2));
    assertEquals(30, BOTH.ahead(0, 50, 180).orElseThrow(), 1e-9);
    assertTrue(BOTH.ahead(0, 50, 0).isEmpty());
  }
}
