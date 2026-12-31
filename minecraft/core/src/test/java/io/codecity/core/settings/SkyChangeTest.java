package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SkyChangeTest {
  @Test
  void theSkyComesRoundAndNeverGoesDark() {
    SkyChange change = new SkyChange(1, 5, 0.6, 0.3);
    boolean more = false;
    boolean less = false;
    for (int s = 0; s < 1000; s++) {
      assertTrue(change.aurora(s) >= 0 && change.stars(s) > 0 && change.fog(s) > 0);
      more |= change.aurora(s) > 1.5;
      less |= change.aurora(s) < 0.5;
    }
    assertTrue(more && less);
    assertEquals(change.aurora(20), change.aurora(20 + 5 * 60), 1e-9);
  }

  @Test
  void aSkySetToStayStays() {
    SkyChange none = new SkyChange(0, 5, 0.6, 0.3);
    assertEquals(1, none.aurora(77));
    assertEquals(1, none.stars(77));
    assertEquals(1, none.fog(77));
  }
}
