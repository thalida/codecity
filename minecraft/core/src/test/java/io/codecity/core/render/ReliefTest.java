package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReliefTest {
  /** Rises to the south, and gives the wrong height for a spot outside the chunk asked for. */
  private static Relief hill(BlockRect area) {
    return Relief.of(
        area,
        (cx, cz) -> (x, z) -> x >> 4 == cx && z >> 4 == cz ? Math.floorDiv(z, 40) : 100);
  }

  @ParameterizedTest
  @ValueSource(ints = {90, 700, 3000, 9000})
  void isAsHighAsTheLandItWasMeasuredOn(int side) {
    Relief r = hill(new BlockRect(-side / 3, -side / 2, side - side / 3, side - side / 2));
    for (int z = -side / 2; z < side - side / 2; z += 37)
      for (int x : new int[] {-side / 3, 0, side - side / 3 - 1})
        assertEquals(z / 40.0, r.at(x, z), 1 + r.step() / 40.0, x + "," + z + " in " + side);
  }

  @Test
  void knowsHowHighItsHillsUsuallyAre() {
    BlockRect area = new BlockRect(0, 0, 800, 800);
    assertEquals(0, Relief.of(area, (cx, cz) -> (x, z) -> 0).usual());
    // Level ground doesn't make the hills any lower.
    assertEquals(6, Relief.of(area, (cx, cz) -> (x, z) -> x < 600 ? 0 : z < 400 ? 6 : -6).usual());
  }

  @Test
  void knowsWhereThereIsNoLand() {
    Relief r =
        Relief.of(
            new BlockRect(0, 0, 400, 400),
            (cx, cz) -> (x, z) -> x < 200 ? -300 : Relief.NOTHING);
    assertTrue(r.has(100, 100));
    assertFalse(r.has(300, 100));
    assertFalse(r.has(9000, 100));
    assertEquals(0, r.at(300, 100));
  }

  @Test
  void aHugeCitysLandStillFitsInOneMessage() {
    assertTrue(hill(new BlockRect(0, 0, 9000, 9000)).heights().length <= 256 * 256);
  }
}
