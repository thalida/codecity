package io.codecity.core.amount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FadeTest {
  @Test
  void comesAndGoesInItsTimeHoweverOftenItIsAsked() {
    for (int times : new int[] {1, 7, 400}) {
      double in = 0;
      double out = 1;
      for (int i = 0; i < times; i++) {
        in = Fade.step(in, true, 2, 0.5, 1.0 / times);
        out = Fade.step(out, false, 2, 0.5, 0.25 / times);
      }
      assertEquals(0.5, in, 1e-9);
      assertEquals(0.5, out, 1e-9);
    }
    assertEquals(1, Fade.step(0.9, true, 1, 1, 5));
    assertEquals(0, Fade.step(0.1, false, 1, 1, 5));
  }

  @Test
  void isThereAtOnceWithoutAnyTime() {
    assertEquals(1, Fade.step(0, true, 0, 1, 0.01));
    assertEquals(0, Fade.step(1, false, 1, 0, 0.01));
    assertEquals(8, Fade.near(3, 8, 0, 0.01));
  }

  @Test
  void getsLessFromWhereItStartsToWhereItEnds() {
    assertEquals(1, Fade.far(10, 10, 30));
    assertEquals(0.25, Fade.far(25, 10, 30), 1e-9);
    assertEquals(0, Fade.far(99, 10, 30));
    assertEquals(1, Fade.far(10, 10, 10));
    assertEquals(0, Fade.far(10.1, 10, 10));
  }

  @Test
  void followsAsFastHoweverOftenItIsAsked() {
    double once = Fade.near(0, 10, 2, 1);
    double often = 0;
    for (int i = 0; i < 300; i++) often = Fade.near(often, 10, 2, 1.0 / 300);
    assertEquals(once, often, 1e-9);
    assertTrue(Fade.near(0, 10, 2, 2) > 9);
    assertEquals(4, Fade.near(4, 10, 2, 0));
  }
}
