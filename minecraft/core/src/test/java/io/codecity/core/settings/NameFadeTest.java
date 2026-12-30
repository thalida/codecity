package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class NameFadeTest {
  private static final NameFade FADE = new NameFade(10, 50, 0.4);

  @ParameterizedTest
  @CsvSource({"0, 0, 1", "10, 0, 1", "30, 0, 0.7", "50, 0, 0.4", "500, 0, 0.4", "500, 1, 1"})
  void getsFaintButNeverGoes(double away, double lit, double clear) {
    assertEquals(clear, FADE.clear(away, lit), 1e-9);
  }

  @ParameterizedTest
  @ValueSource(doubles = {5, 15, 30, 60, 120, 250})
  void streetsStayClearerThanBuildings(double away) {
    double street = SettingsLoader.streetNameFade().clear(away, 0);
    double file = SettingsLoader.doorNameFade().clear(away, 0);
    assertTrue(away < 10 ? street >= file : street > file, street + " and " + file);
  }
}
