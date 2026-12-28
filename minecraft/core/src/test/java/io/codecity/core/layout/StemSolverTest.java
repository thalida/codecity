package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.layout.Occupancy.Entry;
import io.codecity.core.layout.Occupancy.Kind;
import io.codecity.core.layout.StemSolver.Placement;
import io.codecity.core.layout.StemSolver.Request;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** The behaviour tests of app/tests/city/layout/stemSolver.test.ts, with the same numbers. */
class StemSolverTest {
  private static final List<Rect> CENTRED = List.of(new Rect(0, 10, 4, 4));
  private static final List<Rect> OFF_CENTRE = List.of(new Rect(5, 10, 4, 4));

  private final Occupancy occupancy = new Occupancy();

  private void street(double minX, double minY, double maxX, double maxY) {
    occupancy.insert(new Entry(minX, minY, maxX, maxY, Kind.STREET, false, false));
  }

  private Request request(List<Rect> rects, double prior0, double prior1, double originPad) {
    return new Request(
        rects, Axis.X, 0, 0, new double[] {prior0, prior1}, originPad, 0, 8, 8, 0, Kind.BUILDING,
        occupancy);
  }

  @Nested
  class Flips {
    private void check(Axis axis, int side, boolean mirror, boolean flipX, boolean flipY) {
      assertEquals(flipX, StemSolver.flipX(axis, side, mirror));
      assertEquals(flipY, StemSolver.flipY(axis, side, mirror));
    }

    @Test
    void sideAndMirror() {
      check(Axis.X, 0, false, false, true);
      check(Axis.X, 1, false, false, false);
      check(Axis.X, 1, true, true, false);
      check(Axis.X, 0, true, true, true);
      check(Axis.Y, 0, false, true, false);
      check(Axis.Y, 1, true, false, true);
    }

    @Test
    void negateTheCentreOnly() {
      Rect r = new Rect(10, 20, 3, 4);
      assertEquals(r, r.flip(false, false));
      assertEquals(new Rect(-10, 20, 3, 4), r.flip(true, false));
      assertEquals(new Rect(10, -20, 3, 4), r.flip(false, true));
      assertEquals(new Rect(-10, -20, 3, 4), r.flip(true, true));
    }
  }

  @Nested
  class MirrorInvariant {
    @Test
    void emptyListIsInvariant() {
      assertTrue(StemSolver.mirrorInvariant(List.of(), Axis.X));
    }

    @Test
    void centredRectIsInvariant() {
      assertTrue(StemSolver.mirrorInvariant(List.of(new Rect(0, 10, 5, 5)), Axis.X));
    }

    @Test
    void offCentreRectIsNot() {
      assertFalse(StemSolver.mirrorInvariant(List.of(new Rect(5, 10, 5, 5)), Axis.X));
    }

    @Test
    void mirrorPairsAre() {
      assertTrue(
          StemSolver.mirrorInvariant(
              List.of(new Rect(5, 10, 5, 5), new Rect(-5, 10, 5, 5)), Axis.X));
      assertTrue(
          StemSolver.mirrorInvariant(
              List.of(new Rect(10, 5, 5, 5), new Rect(10, -5, 5, 5)), Axis.Y));
    }

    @Test
    void sameExtentButDifferentRectsAreNot() {
      assertFalse(
          StemSolver.mirrorInvariant(
              List.of(new Rect(5, 10, 5, 5), new Rect(-5, 30, 5, 5)), Axis.X));
    }
  }

  @Nested
  class SmallestStem {
    private double stem(List<Rect> rects, double priorStem, double originPad) {
      return StemSolver.smallestStem(request(rects, priorStem, priorStem, originPad), 1, false);
    }

    @Test
    void emptyOccupancyReturnsTheLargerFloor() {
      assertEquals(50, stem(CENTRED, 50, 30));
      assertEquals(30, stem(CENTRED, 10, 30));
    }

    @Test
    void slidesPastABlocker() {
      street(50, 8, 100, 12);
      assertEquals(110, stem(CENTRED, 50, 0));
    }

    @Test
    void unrelatedRectDoesNotConstrain() {
      street(50, 100, 100, 110);
      assertEquals(5, stem(CENTRED, 5, 0));
    }

    @Test
    void fitsInABigEnoughGap() {
      street(0, 8, 20, 12);
      street(50, 8, 100, 12);
      assertEquals(30, stem(CENTRED, 0, 0));
    }

    @Test
    void slidesPastBothWhenTheGapIsTooSmall() {
      street(0, 8, 20, 12);
      street(25, 8, 100, 12);
      assertEquals(110, stem(CENTRED, 0, 0));
    }

    @Test
    void theMostConstrainedRectDecides() {
      street(0, 8, 10, 12);
      street(0, 18, 50, 22);
      assertEquals(60, stem(List.of(new Rect(0, 10, 4, 4), new Rect(0, 20, 4, 4)), 0, 0));
    }

    @Test
    void longChainsEndInTheSamePlace() {
      // Far more blockers than the round-by-round scan handles before it sorts.
      for (int i = 0; i < 100; i++) street(i * 25, 8, i * 25 + 20, 12);
      assertEquals(99 * 25 + 20 + 2 + 8, stem(CENTRED, 0, 0));
    }

    @Test
    void parentBodyUsesBuildingGap() {
      for (boolean parentBody : new boolean[] {true, false}) {
        Occupancy o = new Occupancy();
        o.insert(new Entry(0, 8, 20, 12, Kind.STREET, parentBody, false));
        Request r =
            new Request(
                CENTRED, Axis.X, 0, 0, new double[] {0, 0}, 0, 0, 8, 32, 0, Kind.BUILDING, o);
        assertEquals(parentBody ? 30 : 54, StemSolver.smallestStem(r, 1, false));
      }
    }
  }

  @Nested
  class Place {
    @Test
    void emptyStreetTakesTheFirstSideUnmirrored() {
      assertEquals(new Placement(0, 0, false), StemSolver.place(request(CENTRED, 0, 0, 0)));
      assertEquals(new Placement(0, 0, false), StemSolver.place(request(OFF_CENTRE, 0, 0, 0)));
      assertEquals(new Placement(10, 0, false), StemSolver.place(request(CENTRED, 10, 10, 0)));
    }

    @Test
    void smallerStemWins() {
      street(0, 8, 20, 12);
      assertEquals(new Placement(0, 0, false), StemSolver.place(request(OFF_CENTRE, 0, 0, 0)));
    }

    @Test
    void mirrorsWhenThatFitsSooner() {
      // Both sides are blocked ahead of the street's start, but not behind it.
      street(0, 8, 20, 12);
      street(0, -12, 20, -8);
      assertEquals(
          new Placement(0, 0, true),
          StemSolver.place(request(List.of(new Rect(12, 10, 4, 4)), 0, 0, 0)));
    }

    @Test
    void eachSideHasItsOwnFloor() {
      assertEquals(new Placement(0, 1, false), StemSolver.place(request(CENTRED, 50, 0, 0)));
      assertEquals(new Placement(0, 0, false), StemSolver.place(request(CENTRED, 0, 50, 0)));
    }
  }
}
