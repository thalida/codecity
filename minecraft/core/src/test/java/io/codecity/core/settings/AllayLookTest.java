package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.amount.Amount;
import org.junit.jupiter.api.Test;

class AllayLookTest {
  @Test
  void everythingAboutATrailGrowsWithItsAllay() {
    AllayLook look = SettingsLoader.allays();
    for (double share = 0.1; share <= 1; share += 0.1) {
      AllayLook.Trail less = look.trail(new Amount(share - 0.1));
      AllayLook.Trail more = look.trail(new Amount(share));
      assertTrue(more.lasts() > less.lasts());
      assertTrue(more.sparkles() > less.sparkles());
      assertTrue(more.sparkle() > less.sparkle());
      assertTrue(more.left(0.5) > less.left(0.5));
    }
  }

  @Test
  void moreCommitsNeverMeanFewerSparkles() {
    AllayLook look = SettingsLoader.allays();
    assertEquals(look.left(), look.around(new Amount(0)));
    for (double share = 0.1; share <= 1; share += 0.1)
      assertTrue(look.around(new Amount(share)) > look.around(new Amount(share - 0.1)));
  }

  @Test
  void aSparkleGoesOutByTheEndOfItsTrail() {
    for (double share : new double[] {0, 0.5, 1}) {
      AllayLook.Trail trail = SettingsLoader.allays().trail(new Amount(share));
      assertEquals(1, trail.left(0));
      assertEquals(0, trail.left(1));
    }
  }
}
