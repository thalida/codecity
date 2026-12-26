package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Grow.Span;
import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ShapeTest {
  /** Three floors of 5 and a roof; the middle floor repeats, and one column. */
  private static Shape shape(OptionalInt most) {
    return new Shape(
        18, 22, 12, List.of(0, 5, 10), List.of(new Span(9, 9)), List.of(),
        List.of(new Span(5, 9)), most);
  }

  private static final Shape ANY = shape(OptionalInt.empty());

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
    assertEquals(17, ANY.on(21, 2, 3, 1).orElseThrow().x().length,
        "2 blocks stay free on each side");
    assertTrue(ANY.on(20, 2, 3, 1).isEmpty());
  }

  @Test
  void growingLeavesLessEmptyBesideIt() {
    assertEquals(0, ANY.on(40, 3, 1).orElseThrow().beside(40));
    Shape still =
        new Shape(18, 22, 12, List.of(0), List.of(), List.of(), List.of(), OptionalInt.empty());
    assertEquals(22, still.on(40, 1, 1).orElseThrow().beside(40));
  }

  @Test
  void neverGetsMoreFloorsThanItLooksRightWith() {
    Shape low = shape(OptionalInt.of(4));
    assertTrue(low.on(24, 4, 1).isPresent());
    assertTrue(low.on(24, 5, 1).isEmpty());
    assertEquals(List.of(new Span(2, 4)), low.floorsItCanHave(40));
  }

  @Test
  void saysHowManyFloorsItCanHave() {
    assertEquals(List.of(new Span(2, 40)), ANY.floorsItCanHave(40));
    Shape pairs =
        new Shape(
            9, 25, 9, List.of(0, 5, 10, 15), List.of(), List.of(), List.of(new Span(5, 14)),
            OptionalInt.empty());
    assertEquals(
        List.of(new Span(2, 2), new Span(4, 4), new Span(6, 6), new Span(8, 8)),
        pairs.floorsItCanHave(9));
  }

  @Test
  void aBuildingWithoutFloorsFitsNoFile() {
    Shape none =
        new Shape(9, 9, 9, List.of(), List.of(), List.of(), List.of(), OptionalInt.empty());
    assertTrue(none.on(18, 1, 1).isEmpty());
  }

  @Test
  void aYardFillsItsPlotFromWhicheverPartRepeats() {
    for (Span repeats : List.of(new Span(0, 0), new Span(2, 2))) {
      Shape yard =
          new Shape(
              3, 1, 3, List.of(), List.of(repeats), List.of(repeats), List.of(),
              OptionalInt.empty());
      var g = yard.over(10, 7, OptionalInt.empty(), OptionalInt.empty()).orElseThrow();
      assertTrue(IntStream.of(g.x()).noneMatch(i -> i < 0), "a gap across at " + repeats);
      assertTrue(IntStream.of(g.z()).noneMatch(i -> i < 0), "a gap behind at " + repeats);
    }
  }
}
