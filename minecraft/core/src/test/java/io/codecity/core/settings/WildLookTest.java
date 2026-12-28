package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WildLookTest {
  @Test
  void growsFullerTheFartherFromTheCity() {
    WildLook look = SettingsLoader.wild();
    double before = 0;
    for (double away = 0; away <= look.calm(); away++) {
      double now = look.near(away);
      assertTrue(now > before && now <= 1, "At " + away + " blocks: " + now);
      before = now;
    }
    assertEquals(1, look.near(look.calm()));
    assertEquals(1, look.near(look.calm() * 10));
  }

  @Test
  void anotherErasPlantsStayAwayFromAStreet() {
    WildLook look = SettingsLoader.wild();
    assertEquals(0, look.strange(0));
    assertEquals(1, look.strange(look.eras() * 2));
    WildLook same = new WildLook(look.amounts(), look.calm(), look.drifts(), 0);
    assertEquals(1, same.strange(0));
  }
}
