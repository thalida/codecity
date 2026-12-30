package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HeadingTest {
  /** A street from north to south, 6 wide and 100 long. */
  private static final BlockRect ROAD = new BlockRect(-3, 0, 3, 100);

  @ParameterizedTest
  @CsvSource({
    // Down it from either end, and on it either way, a bit off its middle as well.
    "0, -20, 0", "0, 120, 180", "0, 50, 0", "0, 50, 180", "2, 50, 180", "0, 50, 2",
    // Beside it at any part.
    "-50, 50, -90", "-50, 50, -50", "-50, 50, -130", "50, 50, 90"
  })
  void isAheadWhileYouLookAtAnyPart(double x, double z, double yaw) {
    assertEquals(0, Heading.turn(ROAD, x, z, yaw), 1e-6);
  }

  @ParameterizedTest
  @CsvSource({
    // With it on the left the way to it is left, and the other way around.
    "-50, 20, 90, -1", "50, 20, -90, 1", "50, 50, 0, 1", "-50, 50, 0, -1", "0, 50, 80, -1",
    "0, 50, 100, 1"
  })
  void turnsTheShortWay(double x, double z, double yaw, double way) {
    double turn = Heading.turn(ROAD, x, z, yaw);
    assertEquals(way, Math.signum(turn), "turned " + turn);
    assertEquals(0, Heading.turn(ROAD, x, z, yaw + turn + way * 0.01), 1e-6);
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
