package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

class SkinTest {
  /** Blocks wherever a 3x3x3 cube's place, counted along x, then z, then y, fits. */
  private static float[] of(IntPredicate is) {
    Skin skin = new Skin(3, 3, 3);
    for (int i = 0; i < 27; i++) if (is.test(i)) skin.add(i % 3, i / 9, i / 3 % 3);
    return skin.sides();
  }

  private static double area(float[] sides) {
    double all = 0;
    for (int i = 0; i < sides.length; i += Skin.SIDE) {
      double one = 1;
      for (int axis = 0; axis < 3; axis++) {
        double far = Math.abs(sides[i + 6 + axis] - sides[i + axis]);
        if (far > 0) one *= far;
      }
      all += one;
    }
    return all;
  }

  @Test
  void onlyWhatShowsIsThereAndRowsAreOne() {
    assertEquals(6, area(of(i -> i == 13)));
    assertEquals(6 * Skin.SIDE, of(i -> i == 4 || i == 13 || i == 22).length);
    assertEquals(14, area(of(i -> i == 4 || i == 13 || i == 22)));
    assertEquals(54, area(of(i -> true)));
    assertEquals(54 + 6, area(of(i -> i != 13)));
  }

  @Test
  void aPartOfABlockHasAllItsSides() {
    Skin skin = new Skin(1, 1, 1);
    skin.add(0, 0, 0, 1, 0.5, 1);
    assertEquals(4, area(skin.sides()));
  }
}
