package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TreeTest {
  private static final TreeForm FORM = new TreeForm(0.15, 0.06, 0.25, 0.09, 0.3, 28, 0.4, 0.45, 0.5, 2, 0.6, 0.3, 0.3, 2, 0, 0, 1, 0, 0);
  private static final TreeForm EVERGREEN = new TreeForm(0.02, 0.01, 0.12, 0.07, 0.3, -18, 0.4, 0.28, 0, 1.15, 0.6, 0, 0, 1.6, 0.17, 0.75, 1, 0, 0);

  /** Both, and every season's in every way it can grow. */
  private static List<TreeForm> forms(long seed) {
    TreeLook look = SettingsLoader.trees();
    List<TreeForm> out = new ArrayList<>(List.of(FORM, EVERGREEN));
    for (int habit = 0; habit < look.habits().size(); habit++)
      for (int month = 0; month < 12; month += 3) out.add(look.form(0.9, month + 0.5, habit, seed));
    return out;
  }

  @Test
  void theSameCommitGrowsTheSameTree() {
    assertEquals(Tree.grow(7, 20, 16, FORM), Tree.grow(7, 20, 16, FORM));
    assertNotEquals(Tree.grow(7, 20, 16, FORM), Tree.grow(8, 20, 16, FORM));
  }

  @ParameterizedTest
  @CsvSource({"8, 5", "8, 9", "13, 11", "19, 21", "32, 20", "32, 35"})
  void staysInTheRoomItWasGiven(double height, double width) {
    for (long seed = 0; seed < 50; seed++) for (TreeForm form : forms(seed)) {
      Map<Spot, Part> tree = Tree.grow(seed, height, width, form);
      int top = tree.keySet().stream().mapToInt(Spot::y).max().orElseThrow();
      assertTrue(top <= height && top > height * 0.7, height + " grew to " + top);
      double far =
          tree.keySet().stream().mapToDouble(s -> Math.hypot(s.x(), s.z())).max().orElseThrow();
      assertTrue(far <= Tree.farthest(height, width, form), width + " wide reached " + far);
    }
  }

  /** Nothing floats: every block hangs on to the trunk, corners included. */
  @ParameterizedTest
  @CsvSource({"8, 5", "13, 11", "19, 21", "32, 35"})
  void isAllOnePiece(double height, double width) {
    for (long seed = 0; seed < 50; seed++) for (TreeForm form : forms(seed)) {
      Set<Spot> left = new HashSet<>(Tree.grow(seed, height, width, form).keySet());
      int all = left.size();
      Deque<Spot> next = new ArrayDeque<>(Set.of(new Spot(0, 0, 0)));
      assertTrue(left.remove(next.peek()), "No trunk");
      while (!next.isEmpty()) {
        Spot at = next.remove();
        for (int x = -1; x <= 1; x++)
          for (int y = -1; y <= 1; y++)
            for (int z = -1; z <= 1; z++) {
              Spot to = new Spot(at.x() + x, at.y() + y, at.z() + z);
              if (left.remove(to)) next.add(to);
            }
      }
      assertTrue(left.isEmpty(), left.size() + " of " + all + " float in tree " + seed);
    }
  }

  @Test
  void snowOnlyLiesOnLeavesUnderTheSky() {
    Map<Spot, Part> tree = Tree.grow(7, 32, 20, EVERGREEN);
    List<Spot> snow =
        tree.keySet().stream().filter(s -> tree.get(s) instanceof Part.Snow).toList();
    assertTrue(snow.size() > 50, "Only " + snow.size());
    for (Spot s : snow) {
      assertTrue(tree.get(new Spot(s.x(), s.y() - 1, s.z())) instanceof Part.Leaves);
      for (int y = s.y() + 1; y <= 32; y++)
        assertTrue(!tree.containsKey(new Spot(s.x(), y, s.z())), "Covered at " + s);
    }
  }
}
