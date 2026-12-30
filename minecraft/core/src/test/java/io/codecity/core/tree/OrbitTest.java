package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Tree.Spot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OrbitTest {
  private static final TreeLook LOOK = SettingsLoader.trees();

  private static final List<Orbit.Wave> WAVES =
      List.of(Orbit.Wave.NONE, new Orbit.Wave(2, 5, 1), new Orbit.Wave(10, 1, 4));

  @Test
  void endsWhereItStarted() {
    for (Orbit.Wave wave : WAVES) {
      Orbit orbit = new Orbit(0, 0, 5, 20, 0.3, 1, wave);
      Orbit.Place from = orbit.at(0.7);
      Orbit.Place to = orbit.at(0.7 + orbit.whole());
      assertEquals(from.x(), to.x(), 1e-9);
      assertEquals(from.y(), to.y(), 1e-9);
      assertEquals(from.z(), to.z(), 1e-9);
    }
  }

  /** Close around every season's trees, and never through their leaves. */
  @Test
  void clearsTheLeavesItPassesAndNoMore() {
    for (int month = 0; month < 12; month++)
      for (double share : new double[] {0.3, 0.6, 0.9})
        for (double tilt : new double[] {0, 0.25, 0.6})
          for (Orbit.Wave wave : WAVES) {
          Set<Spot> tree = Tree.grow(month, 30, 24, LOOK.form(0.9, month + 0.5)).keySet();
          Orbit orbit = Orbit.around(tree, 30 * share, tilt, 1, wave);
          double nearest = Double.MAX_VALUE;
          for (double turn = 0; turn < orbit.whole(); turn += 0.02) {
            Orbit.Place at = orbit.at(turn);
            for (Spot s : tree)
              if (Math.abs(s.y() + 0.5 - at.y()) < 1)
                nearest = Math.min(nearest, Math.hypot(s.x() - at.x(), s.z() - at.z()));
          }
          String what = "month " + month + " at " + share + " tilted " + tilt + " " + wave + ": " + nearest;
          assertTrue(nearest > 0.45, what);
          if (tilt == 0 && wave.rise() == 0) assertTrue(nearest < 2, what);
        }
  }
}
