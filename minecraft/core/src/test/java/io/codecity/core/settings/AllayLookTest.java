package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AllayLookTest {
  @Test
  void everythingAboutATrailGrowsWithItsAllay() {
    AllayLook look = SettingsLoader.allays();
    for (double share = 0.1; share <= 1; share += 0.1) {
      AllayLook.Trail less = look.trail(share - 0.1);
      AllayLook.Trail more = look.trail(share);
      assertTrue(more.length() > less.length());
      assertTrue(more.sparkles() > less.sparkles());
      assertTrue(more.sparkle() > less.sparkle());
      assertTrue(more.left(0.5) > less.left(0.5));
    }
  }

  @Test
  void aSparkleGoesOutByTheEndOfItsTrail() {
    for (double share : new double[] {0, 0.5, 1}) {
      AllayLook.Trail trail = SettingsLoader.allays().trail(share);
      assertEquals(1, trail.left(0));
      assertEquals(0, trail.left(1));
    }
  }
}
