package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WildLookTest {
  @Test
  void anotherErasPlantsStayAwayFromAStreet() {
    WildLook look = SettingsLoader.wild();
    assertEquals(0, look.strange(0));
    assertEquals(1, look.strange(look.eras() * 2));
    WildLook same = new WildLook(look.amounts(), look.drifts(), 0);
    assertEquals(1, same.strange(0));
  }
}
