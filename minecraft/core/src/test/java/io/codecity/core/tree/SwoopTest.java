package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SwoopTest {
  @ParameterizedTest
  @ValueSource(doubles = {0, 0.3, 0.7, 0.95, 5})
  void findsItsWayBackFromEverywhere(double much) {
    Swoop swoop = new Swoop(much);
    for (double even = -20; even < 20; even += 0.01)
      assertEquals(even, swoop.even(swoop.turn(even)), 1e-6, "at " + even);
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.3, 0.7})
  void isFastestAtTheBottomAndSlowestAtTheTop(double much) {
    Swoop swoop = new Swoop(much);
    // The same distance takes ever longer on the way up.
    for (double turn = 0.2; turn < Math.PI; turn += 0.1) {
      double before = swoop.even(turn - 0.1);
      assertTrue(swoop.even(turn) - before > before - swoop.even(turn - 0.2));
    }
  }

  @ParameterizedTest
  @ValueSource(doubles = {0, 0.7})
  void takesAsLongToComeAround(double much) {
    Swoop swoop = new Swoop(much);
    assertEquals(2 * Math.PI, swoop.turn(1 + 2 * Math.PI) - swoop.turn(1), 1e-6);
  }
}
