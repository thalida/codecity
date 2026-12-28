package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
