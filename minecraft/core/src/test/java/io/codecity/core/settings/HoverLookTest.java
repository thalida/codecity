package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HoverLookTest {
  @Test
  void ringGrowsForSomeoneFarAwayOnly() {
    HoverLook.Ring ring = SettingsLoader.hover().ring();
    assertEquals(1, ring.grown(0));
    assertEquals(ring.grown(200) / 200, ring.grown(400) / 400, 1e-9);
  }

  private static final GemLook GEM = SettingsLoader.gem();

  @Test
  void theRingsColorsMeetWhereItCloses() {
    HoverLook.Ring ring = SettingsLoader.hover().ring();
    Set<Integer> colors = new HashSet<>();
    for (double at = 0; at < 1; at += 0.05) colors.add(ring.at(at, 3, GEM));
    assertTrue(colors.size() > GEM.faces().size());
    assertEquals(ring.at(0, 0, GEM), ring.at(1, 0, GEM));
  }

  @Test
  void withoutARainbowItIsOneColor() {
    HoverLook.Ring plain = new HoverLook.Ring(1, 0x123456, 1, 0, 0, 5, 20);
    for (double at = 0; at < 1; at += 0.1) assertEquals(0x123456, plain.at(at, 7, GEM));
  }
}
