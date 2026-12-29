package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TreeTest {
  private static final TreeForm FORM = new TreeForm(0.15, 0.06, 0.25, 0.09, 0.3, 28, 0.4, 0.45, 2);

  @Test
  void theSameCommitGrowsTheSameTree() {
    assertEquals(Tree.grow(7, 20, 16, FORM), Tree.grow(7, 20, 16, FORM));
    assertNotEquals(Tree.grow(7, 20, 16, FORM), Tree.grow(8, 20, 16, FORM));
  }

  @ParameterizedTest
  @CsvSource({"8, 5", "8, 9", "13, 11", "19, 21", "32, 20", "32, 35"})
  void staysInTheRoomItWasGiven(double height, double width) {
    for (long seed = 0; seed < 50; seed++) {
      Map<Spot, Part> tree = Tree.grow(seed, height, width, FORM);
      int top = tree.keySet().stream().mapToInt(Spot::y).max().orElseThrow();
      assertTrue(top <= height && top > height * 0.7, height + " grew to " + top);
      double far =
          tree.keySet().stream().mapToDouble(s -> Math.hypot(s.x(), s.z())).max().orElseThrow();
      double lean = (FORM.lean() + FORM.twist()) * height * 1.3;
      assertTrue(far <= width / 2 + lean + 2, width + " wide reached " + far);
    }
  }

  /** Nothing floats: every block hangs on to the trunk, corners included. */
  @ParameterizedTest
  @CsvSource({"8, 5", "13, 11", "19, 21", "32, 35"})
  void isAllOnePiece(double height, double width) {
    for (long seed = 0; seed < 50; seed++) {
      Set<Spot> left = new HashSet<>(Tree.grow(seed, height, width, FORM).keySet());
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
}
