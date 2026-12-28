package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AgeFadeTest {
  private static final int YELLOW = 0xFFE8C81E;

  private static int sum(int color) {
    return (color >> 16 & 255) + (color >> 8 & 255) + (color & 255);
  }

  @Test
  void aBuildingGetsDarkerWithEveryYearAndKeepsItsHue() {
    AgeFade fade = SettingsLoader.mapAging();
    assertEquals(YELLOW, fade.of(YELLOW, 0));
    int before = YELLOW;
    for (int age = 10; age <= 100; age += 10) {
      int now = fade.of(YELLOW, age);
      assertTrue(sum(now) < sum(before), "no darker at " + age);
      assertTrue((now >> 16 & 255) >= (now >> 8 & 255) && (now >> 8 & 255) > (now & 255));
      assertEquals(255, now >>> 24);
      before = now;
    }
  }

  @Test
  void withoutFadingEveryAgeIsAsBright() {
    assertEquals(YELLOW, new AgeFade(0.5, 0.1, 0).of(YELLOW, 100));
  }
}
