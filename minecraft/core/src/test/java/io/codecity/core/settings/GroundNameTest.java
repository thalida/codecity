package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundNameTest {
  private static final GroundName NAME = SettingsLoader.groundName();

  @Test
  void isItsOwnSizeOnTheGround() {
    assertEquals(NAME.size(), NAME.seenFrom(0));
  }

  @Test
  void growsWithTheHeightSoItStaysAsBigToTheEye() {
    assertTrue(NAME.seenFrom(50) > NAME.size());
    assertEquals(NAME.seenFrom(50) / 50, NAME.seenFrom(100) / 100, 1e-9);
  }

  @Test
  void showsOnTheWayInAndWhenSomeoneLooksDownOrFlies() {
    assertTrue(NAME.isShown(0, 0, false));
    assertFalse(NAME.isShown(NAME.stays(), 0, false));
    assertTrue(NAME.isShown(NAME.stays(), NAME.down(), false));
    assertTrue(NAME.isShown(NAME.stays(), 0, true));
  }

  @Test
  void staysUnderWhereSomeoneLooks() {
    for (double pitch = -30; pitch + NAME.below() < 90; pitch += 5) {
      double under = Math.toDegrees(Math.atan2(2, NAME.ahead(2, pitch, false)));
      assertTrue(under >= pitch + NAME.below() - 1e-9);
    }
    assertTrue(NAME.ahead(2, 90, false) <= 0);
  }

  @Test
  void isNeverFartherAheadThanAsked() {
    assertEquals(NAME.ahead(), NAME.ahead(2, -90, false));
  }
}
