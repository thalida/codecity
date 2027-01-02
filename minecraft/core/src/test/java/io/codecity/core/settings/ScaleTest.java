package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ScaleTest {
  private static final Scale LINES = new Scale(4, 56, 1974);

  @Test
  void itGoesFromOneEndToTheOtherWithoutAStop() {
    assertEquals(0, LINES.share(4));
    assertEquals(1, LINES.share(1974));
    for (int n = 4; n < 1974; n++) assertTrue(LINES.share(n + 1) > LINES.share(n));
    assertEquals(0, LINES.share(1));
    assertEquals(1, LINES.share(9999));
  }

  @Test
  void itGoesBothWays() {
    for (double n : new double[] {4, 10, 56, 300, 1974})
      assertEquals(n, LINES.number(LINES.share(n)), 1e-6);
    Scale even = new Scale(0, Double.POSITIVE_INFINITY, 10);
    assertEquals(0.3, even.share(3), 1e-12);
    assertEquals(3, even.number(0.3), 1e-12);
  }

  @Test
  void oneHugeNumberLeavesRoomForTheRest() {
    Scale with = Scale.of(DoubleStream.concat(
        IntStream.rangeClosed(1, 100).asDoubleStream(), DoubleStream.of(1e6)));
    assertTrue(with.share(100) - with.share(50) > 0.04);
  }

  @Test
  void whatIsAllTheSameOrNotKnownIsInTheMiddle() {
    assertEquals(0.5, LINES.share((Number) null));
    assertEquals(0.5, Scale.of(DoubleStream.of(7, 7)).share(7));
    assertEquals(0.5, Scale.of(DoubleStream.empty()).share(3));
    assertEquals(1, Scale.of(DoubleStream.of(1, 1, 1, 9)).share(9));
  }
}
