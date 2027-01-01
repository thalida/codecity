package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SkyDayTest {
  private final SkyDay day = SettingsLoader.skyDay();

  @Test
  void midnightLeavesTheNightAsItIs() {
    SkyLook night = day.at(SkyDay.MIDNIGHT);
    assertEquals(0, night.top() | night.low());
    assertEquals(0, night.bright() + night.lit() + night.glow() + night.clouds());
    assertEquals(2, night.river() + night.stars());
  }

  @Test
  void eachPartOfTheDayHasItsOwnLook() {
    assertEquals(day.day(), day.at(SkyDay.NOON));
    assertEquals(day.sunrise(), day.at(SkyDay.rising(day.near())));
    assertEquals(day.sunset(), day.at(SkyDay.setting(day.near())));
    assertEquals(day.twilight(), day.at(SkyDay.rising(-day.near())));
  }

  @Test
  void theSkyNeverJumps() {
    int steps = 2400;
    for (int i = 0; i < steps; i++) {
      SkyLook a = day.at((double) i / steps);
      SkyLook b = day.at((double) (i + 1) / steps);
      assertEquals(a.bright(), b.bright(), 0.02);
      for (int at = 0; at <= 16; at += 8)
        assertTrue(Math.abs((a.low() >> at & 0xFF) - (b.low() >> at & 0xFF)) <= 4, "at " + i);
    }
  }

  @Test
  void rainTakesColorAndLight() {
    RainSky rain = SettingsLoader.rainSky();
    SkyLook noon = day.at(SkyDay.NOON);
    assertEquals(noon, rain.over(noon, 0, 0));
    SkyLook wet = rain.over(noon, 1, 0);
    assertTrue(wet.bright() < noon.bright() && wet.stars() < noon.stars());
    assertTrue(rain.over(noon, 1, 1).bright() < wet.bright());
  }

  @Test
  void rainComesAsOftenAsAsked() {
    assertEquals(1000, RainSky.until(1000, 1));
    assertEquals(500, RainSky.until(1000, 2));
    assertEquals(1000, RainSky.until(1000, 0));
  }
}
