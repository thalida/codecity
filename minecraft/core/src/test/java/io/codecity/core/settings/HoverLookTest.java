package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HoverLookTest {
  @Test
  void theOutlineThickensForSomeoneFarAwayOnly() {
    HoverLook.Ring ring = SettingsLoader.hover().ring();
    assertEquals(ring.thick(), ring.thick(0));
    assertEquals(ring.thick(), ring.thick(ring.far()));
    assertEquals(ring.thick(200) / 200, ring.thick(400) / 400, 1e-9);
  }
}
