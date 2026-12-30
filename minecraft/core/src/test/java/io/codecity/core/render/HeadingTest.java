package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HeadingTest {
  /** A street from north to south, 6 wide and 100 long. */
  private static final BlockRect ROAD = new BlockRect(-3, 0, 3, 100);

  @ParameterizedTest
  @CsvSource({
    // Beside it that is straight across, and past either end it is the nearest corner.
    "-50, 20, -90, 0", "-50, 80, -90, 0", "50, 20, 0, 90", "13, -10, 0, 45", "0, 50, 77, 0"
  })
  void turnsToTheClosestBit(double x, double z, double yaw, double turn) {
    assertEquals(turn, Heading.turn(ROAD, x, z, yaw), 1e-6);
  }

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
