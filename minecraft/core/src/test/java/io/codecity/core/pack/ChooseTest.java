package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class ChooseTest {
  private static double share(List<Integer> frequencies, int wanted) {
    return LongStream.range(0, 20_000)
            .filter(f -> Choose.one(frequencies, n -> n, f, 1).orElse(-1) == wanted)
            .count()
        / 20_000.0;
  }

  @Test
  void followsTheFrequencies() {
    assertEquals(.75, share(List.of(3, 1), 3), .02);
  }

  @Test
  void zeroIsNever() {
    assertEquals(0, share(List.of(0, 1), 0));
    assertTrue(Choose.one(List.of(0), n -> n, 5, 1).isEmpty());
    assertTrue(Choose.one(List.<Integer>of(), n -> n, 5, 1).isEmpty());
  }

  @Test
  void theSameFileAlwaysGetsTheSame() {
    List<Integer> all = List.of(1, 2, 3, 4);
    for (long f = 0; f < 100; f++)
      assertEquals(Choose.one(all, n -> n, f, 1), Choose.one(all, n -> n, f, 1));
  }
}
