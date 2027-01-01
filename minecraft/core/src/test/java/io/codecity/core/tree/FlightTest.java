package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class FlightTest {
  private static final Flight.Rules RULES = new Flight.Rules(0.5, 5, 0.2);
  private static final double STEP = 0.02;
  private static final Function<Integer, Spiral> PATHS =
      x ->
          Spiral.around(List.of(), 4, 16, 0)
              .times(4, 0)
              .at(new Place(x, 0, 0))
              .winding(1, x % 2 == 0 ? 1 : -1);

  /** Every tree it comes to in so many seconds, one after the other. */
  private static List<Integer> round(Flight<Integer> f, List<Integer> trees, int seconds) {
    List<Integer> out = new ArrayList<>(List.of(f.tree()));
    for (double t = 0; t < seconds; t += STEP) {
      f.step(STEP, RULES, trees, PATHS);
      if (!f.tree().equals(out.getLast())) out.add(f.tree());
    }
    return out;
  }

  @Test
  void goesPastEveryTreeBeforeItSeesOneAgain() {
    Flight<Integer> f = new Flight<>(30, PATHS.apply(30), 0);
    assertEquals(List.of(30, 45, 0, 90), round(f, List.of(0, 90, 30, 45), 110).subList(0, 4));
  }

  @Test
  void neverJumpsOnTheWay() {
    Flight<Integer> f = new Flight<>(0, PATHS.apply(0), 0);
    Place was = f.at();
    boolean left = false;
    for (double t = 0; t < 120; t += STEP) {
      f.step(STEP, RULES, List.of(0, 40, 75), PATHS);
      double fast = f.at().minus(was).length() / STEP;
      assertTrue(fast < 3 * RULES.fast(), fast + " blocks a second after " + t);
      was = f.at();
      left |= !f.isAtTree();
    }
    assertTrue(left);
  }

  @Test
  void staysWithNowhereToGoUntilThereIs() {
    Flight<Integer> f = new Flight<>(0, PATHS.apply(0), 0);
    assertEquals(List.of(0), round(f, List.of(0), 60));
    assertTrue(f.isAtTree());
    assertEquals(List.of(0, 40), round(f, List.of(0, 40), 60).subList(0, 2));
  }

  @Test
  void leavesATreeItShouldNoLongerBeAt() {
    Flight<Integer> f = new Flight<>(0, PATHS.apply(0), 0);
    List<Integer> near = List.of(200, 240);
    double left = 0;
    for (; f.isAtTree() && left < 60; left += STEP) f.step(STEP, RULES, near, PATHS);
    // It only waits until it faces the right way, not for the lap it would stay otherwise.
    assertTrue(left < 2 * Math.PI / RULES.speed(), "After " + left);
    List<Integer> after = round(f, near, 200);
    assertEquals(List.of(200, 240, 200), after.subList(1, 4));
  }

  @Test
  void goesOnFromWhereItIsPut() {
    Flight<Integer> f = new Flight<>(0, PATHS.apply(0), 0);
    f.put(75, PATHS.apply(75), 1);
    assertEquals(PATHS.apply(75).at(1), f.at());
    assertEquals(List.of(75, 40), round(f, List.of(0, 40, 75), 30).subList(0, 2));
  }
}
