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
      Orbit orbit = new Orbit(0, 0, 5, 20, tilt, 1, 5);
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
          Orbit orbit = Orbit.around(tree, 30 * share, tilt, 1, 0, 30);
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

  /** Never tiny around a thin part, and never far above or below a wide tree. */
  @Test
  void fitsTheTreeAsAWhole() {
    for (int month = 0; month < 12; month++)
      for (double share : new double[] {0.25, 0.6, 0.9})
        for (double tilt : new double[] {0, 0.4, 0.87}) {
          Set<Spot> tree = Tree.grow(month, 20, 30, LOOK.form(0.9, month + 0.5)).keySet();
          double wide =
              tree.stream().mapToDouble(s -> Math.hypot(s.x(), s.z())).max().orElseThrow() + 1;
          Orbit orbit = Orbit.around(tree, 20 * share, tilt, 1, 0.75, 5);
          String what = "month " + month + " at " + share + " tilted " + tilt + ": " + orbit;
          assertTrue(orbit.far() > wide * 0.45, what);
          assertTrue(orbit.far() < wide * 1.5, what);
          assertTrue(orbit.high() < 20 * share + 6, what);
          assertTrue(orbit.high() - orbit.at(orbit.lowest()).y() < 5 + 1e-9, what);
        }
  }
}
