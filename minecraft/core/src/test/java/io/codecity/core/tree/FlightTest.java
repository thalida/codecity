package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.tree.Orbit.Place;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class FlightTest {
  private static final Flight.Rules RULES = new Flight.Rules(0.5, 1, 5, 0.2);
  private static final double STEP = 0.02;
  private static final Function<Integer, Loop> LOOPS =
      x -> new Loop(new Orbit(x, 0, 4, 10, 0.3, x, 4), new Swoop(0.4), x % 2 == 0 ? 1 : -1);

  /** Every tree it comes to in so many seconds, one after the other. */
  private static List<Integer> round(Flight<Integer> f, List<Integer> trees, int seconds) {
    List<Integer> out = new ArrayList<>(List.of(f.tree()));
    for (double t = 0; t < seconds; t += STEP) {
      f.step(STEP, RULES, trees, LOOPS);
      if (!f.tree().equals(out.getLast())) out.add(f.tree());
    }
    return out;
  }

  @Test
  void goesPastEveryTreeBeforeItSeesOneAgain() {
    Flight<Integer> f = new Flight<>(30, LOOPS.apply(30), 0);
    assertEquals(List.of(30, 45, 0, 90), round(f, List.of(0, 90, 30, 45), 110).subList(0, 4));
  }

  @Test
  void neverJumpsOnTheWay() {
    Flight<Integer> f = new Flight<>(0, LOOPS.apply(0), 0);
    Place was = f.at();
    boolean left = false;
    for (double t = 0; t < 120; t += STEP) {
      f.step(STEP, RULES, List.of(0, 40, 75), LOOPS);
      double fast = f.at().minus(was).length() / STEP;
      assertTrue(fast < 3 * RULES.fast(), fast + " blocks a second after " + t);
      was = f.at();
      left |= !f.isLooping();
    }
    assertTrue(left);
  }

  @Test
  void staysWithNowhereToGoUntilThereIs() {
    Flight<Integer> f = new Flight<>(0, LOOPS.apply(0), 0);
    assertEquals(List.of(0), round(f, List.of(0), 60));
    assertTrue(f.isLooping());
    assertNull(f.way(0));
    assertEquals(List.of(0, 40), round(f, List.of(0, 40), 60).subList(0, 2));
  }

  @Test
  void fliesTheWayItShows() {
    Flight<Integer> f = new Flight<>(0, LOOPS.apply(0), 0);
    f.step(STEP, RULES, List.of(0, 40), LOOPS);
    var way = f.way(0);
    while (f.isLooping()) f.step(STEP, RULES, List.of(0, 40), LOOPS);
    assertTrue(f.at().minus(way.apply(0)).length() < RULES.fast() * STEP * 3);
    while (f.tree() == 0) f.step(STEP, RULES, List.of(0, 40), LOOPS);
    assertTrue(f.at().minus(way.apply(1)).length() < RULES.fast() * STEP * 3);
    // Still there to see for someone who looks at the tree it came from.
    assertEquals(way.apply(0.5), f.way(0).apply(0.5));
  }

  @Test
  void goesOnFromWhereItIsPut() {
    Flight<Integer> f = new Flight<>(0, LOOPS.apply(0), 0);
    f.put(75, LOOPS.apply(75), 1);
    assertEquals(LOOPS.apply(75).at(1), f.at());
    assertEquals(List.of(75, 40), round(f, List.of(0, 40, 75), 30).subList(0, 2));
  }
}
