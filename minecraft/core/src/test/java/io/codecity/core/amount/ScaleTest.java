package io.codecity.core.amount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ScaleTest {
  private static final Scale LINES = new Scale(4, 56, 1974);

  @Test
  void itGoesFromOneEndToTheOtherWithoutAStop() {
    assertEquals(0, LINES.at(4).share());
    assertEquals(1, LINES.at(1974).share());
    for (int n = 4; n < 1974; n++) assertTrue(LINES.at(n + 1).share() > LINES.at(n).share());
    assertEquals(0, LINES.at(1).share());
    assertEquals(1, LINES.at(9999).share());
  }

  @Test
  void itGoesBothWays() {
    for (double n : new double[] {4, 10, 56, 300, 1974})
      assertEquals(n, LINES.number(LINES.at(n).share()), 1e-6);
    Scale even = new Scale(0, Double.POSITIVE_INFINITY, 10);
    assertEquals(0.3, even.at(3).share(), 1e-12);
    assertEquals(3, even.number(0.3), 1e-12);
  }

  @Test
  void oneHugeNumberLeavesRoomForTheRest() {
    Scale with = Scale.of(DoubleStream.concat(
        IntStream.rangeClosed(1, 100).asDoubleStream(), DoubleStream.of(1e6)));
    assertTrue(with.at(100).share() - with.at(50).share() > 0.04);
  }

  @Test
  void whereMostAreTheSmallestTheNextOneUpIsUsual() {
    assertEquals(
        new Scale(1, 5, 300).at(5), Scale.of(DoubleStream.of(1, 1, 1, 5, 300)).at(5));
  }

  @Test
  void whatIsAllTheSameOrNotKnownIsInTheMiddle() {
    assertEquals(0.5, LINES.at(null).share());
    assertEquals(0.5, Scale.of(DoubleStream.of(7, 7)).at(7).share());
    assertEquals(0.5, Scale.of(DoubleStream.empty()).at(3).share());
    assertEquals(1, Scale.of(DoubleStream.of(1, 1, 1, 9)).at(9).share());
  }
}
