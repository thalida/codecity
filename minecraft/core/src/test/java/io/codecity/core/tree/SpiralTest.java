package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.tree.Tree.Spot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpiralTest {
  private static final double STEP = 0.01;

  /** A trunk that leans over, with a wide crown at its top. */
  private static List<Spot> tree() {
    List<Spot> out = new ArrayList<>();
    for (int y = 0; y < 16; y++) out.add(new Spot(y / 4, y, 0));
    for (int x = -3; x <= 9; x++)
      for (int z = -4; z <= 4; z++)
        for (int y = 11; y < 20; y++) out.add(new Spot(x, y, z));
    return out;
  }

  @Test
  void clearsEveryLeafItPasses() {
    Spiral s = Spiral.around(tree(), 2, 18, 0).winding(3, -1).starting(1);
    for (double along = 0; along < 2 * s.top(); along += STEP) {
      Place at = s.at(along);
      for (Spot leaf : tree()) {
        boolean beside = Math.abs(leaf.y() + 0.5 - at.y()) <= 0.5;
        double away = Math.hypot(leaf.x() - at.x(), leaf.z() - at.z());
        assertTrue(!beside || away >= 0.5, "Through " + leaf + " at " + along);
      }
    }
  }

  @Test
  void onlyClimbsUntilItsTop() {
    Spiral s = Spiral.around(tree(), 2, 18, 0.5).winding(1, 1);
    assertEquals(2, s.at(0).y(), 1e-9);
    assertEquals(18, s.at(s.top()).y(), 1e-9);
    for (double along = STEP; along < s.top(); along += STEP)
      assertTrue(s.at(along).y() > s.at(along - STEP).y(), "Sinks at " + along);
  }

  @Test
  void neverStartsInTheGround() {
    Spiral s = Spiral.around(tree(), -5, 18, 0.5);
    assertTrue(s.at(0).y() >= 1);
  }

  @Test
  void startsOnTheSideOfWhoLooks() {
    Spiral s = Spiral.around(tree(), 2, 18, 0.5).winding(1, -1);
    Place eye = new Place(40, 3, -60);
    Place first = s.facing(eye).at(0);
    for (double from = 0; from < 2 * Math.PI; from += 0.1)
      assertTrue(
          first.minus(eye).length() <= s.starting(from).at(0).minus(eye).length() + 0.01);
  }
}
