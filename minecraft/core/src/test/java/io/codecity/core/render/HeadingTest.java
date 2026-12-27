package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HeadingTest {
  @ParameterizedTest
  @CsvSource({
    // Looking south, west is on the right.
    "0, 5, 0, 0", "-5, 0, 0, 90", "5, 0, 0, -90", "-5, 5, 0, 45", "5, -5, 0, -135",
    // Looking north, or a full turn further, east is.
    "0, -5, 180, 0", "5, 0, 180, 90", "5, 0, -180, 90", "5, 0, 540, 90",
    // Looking west, north is.
    "0, -5, 90, 90", "-5, 0, 90, 0"
  })
  void saysHowFarToTurnRight(double east, double south, double yaw, double turn) {
    assertEquals(turn, Heading.turn(east, south, yaw), 1e-6);
  }
}
