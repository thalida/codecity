package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

  @ParameterizedTest
  @ValueSource(ints = {700, 9000})
  void saysWhichWayTheLandGoes(int side) {
    Relief r = hill(new BlockRect(0, 0, side, side));
    assertEquals(1, r.slope(side / 2.0, side / 2.0, 200));
    assertEquals(-1, r.slope(side / 2.0, side / 2.0, -200));
    assertTrue(r.heights().length <= 256 * 256);
  }
}
