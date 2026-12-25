package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Grow.Span;
import io.codecity.core.pack.Shape.Limit;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ShapeTest {
  /** Three floors of 5 and a roof; the middle floor repeats, and one column. */
  private static Shape shape(Limit floors, Limit width) {
    return new Shape(
        18, 22, 12, List.of(0, 5, 10), List.of(new Span(9, 9)), List.of(),
        List.of(new Span(5, 9)), floors, width);
  }

  private static final Shape ANY = shape(Limit.NONE, Limit.NONE);

  @Test
  void growsToAFilesPlotAndFloors() {
    var grown = ANY.on(24, 6, 1).orElseThrow();
    assertEquals(24, grown.x().length);
    assertEquals(12, grown.z().length);
    assertEquals(22 + 3 * 5, grown.y().length);
  }

  @Test
  void isDrawnAsItIsWhenThatFits() {
    var grown = ANY.on(18, 3, 1).orElseThrow();
    assertArrayEquals(IntStream.range(0, 18).toArray(), grown.x());
    assertArrayEquals(IntStream.range(0, 22).toArray(), grown.y());
  }

  @Test
  void neverStandsOnAPlotThatIsTooSmall() {
    assertTrue(ANY.on(17, 3, 1).isPresent(), "it can leave out the column that repeats");
    assertTrue(ANY.on(16, 3, 1).isEmpty());
  }

  @Test
  void leavesNoMoreYardBesideItThanAllowed() {
    Shape still =
        new Shape(
            18, 22, 12, List.of(0), List.of(), List.of(), List.of(), Limit.NONE, Limit.NONE);
    assertTrue(still.on(22, 1, 1).orElseThrow().leavesAtMost(4, 22));
    assertFalse(still.on(23, 1, 1).orElseThrow().leavesAtMost(4, 23));
    assertTrue(ANY.on(40, 3, 1).orElseThrow().leavesAtMost(0, 40), "it grows instead");
  }

  @Test
  void isOnlyForTheFilesItIsMeantFor() {
    Limit upTo4 = new Limit(Optional.empty(), Optional.of(4));
    Limit from20 = new Limit(Optional.of(20), Optional.empty());
    assertTrue(shape(upTo4, Limit.NONE).on(24, 4, 1).isPresent());
    assertTrue(shape(upTo4, Limit.NONE).on(24, 5, 1).isEmpty());
    assertTrue(shape(Limit.NONE, from20).on(19, 3, 1).isEmpty());
    assertTrue(shape(Limit.NONE, from20).on(20, 3, 1).isPresent());
  }

  @Test
  void saysHowManyFloorsItCanHave() {
    assertEquals(List.of(new Span(2, 40)), ANY.floorsItCanHave(40));
    Shape pairs =
        new Shape(
            9, 25, 9, List.of(0, 5, 10, 15), List.of(), List.of(), List.of(new Span(5, 14)),
            Limit.NONE, Limit.NONE);
    assertEquals(
        List.of(new Span(2, 2), new Span(4, 4), new Span(6, 6), new Span(8, 8)), pairs.floorsItCanHave(9));
  }

  @Test
  void aBuildingWithoutFloorsFitsNoFile() {
    Shape none =
        new Shape(
            9, 9, 9, List.of(), List.of(), List.of(), List.of(), Limit.NONE, Limit.NONE);
    assertTrue(none.on(18, 1, 1).isEmpty());
  }
}
