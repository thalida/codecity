package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Tree.Spot;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OrbitTest {
  private static final TreeLook LOOK = SettingsLoader.trees();

  @Test
  void isLowestWhereItSays() {
    for (double tilt : new double[] {-0.8, -0.1, 0.1, 0.8}) {
      Orbit orbit = new Orbit(0, 0, 5, 20, tilt, 1);
      double low = orbit.at(orbit.lowest()).y();
      for (double turn = 0; turn < 2 * Math.PI; turn += 0.1)
        assertTrue(orbit.at(turn).y() >= low - 1e-9, "tilted " + tilt);
    }
  }

  /** Close around every season's trees, and never through their leaves. */
  @Test
  void clearsTheLeavesItPassesAndNoMore() {
    for (int month = 0; month < 12; month++)
      for (double share : new double[] {0.3, 0.6, 0.9})
        for (double tilt : new double[] {0, 0.25, 0.6, 1}) {
          Set<Spot> tree = Tree.grow(month, 30, 24, LOOK.form(0.9, month + 0.5)).keySet();
          Orbit orbit = Orbit.around(tree, 30 * share, tilt, 1);
          double nearest = Double.MAX_VALUE;
          for (double turn = 0; turn < 2 * Math.PI; turn += 0.02) {
            Orbit.Place at = orbit.at(turn);
            assertTrue(at.y() > 0.99, "month " + month + " at " + share + " tilted " + tilt);
            for (Spot s : tree)
              if (Math.abs(s.y() + 0.5 - at.y()) < 1)
                nearest = Math.min(nearest, Math.hypot(s.x() - at.x(), s.z() - at.z()));
          }
          String what = "month " + month + " at " + share + " tilted " + tilt + ": " + nearest;
          assertTrue(nearest > 0.45, what);
          if (tilt == 0) assertTrue(nearest < 2, what);
        }
  }
}
