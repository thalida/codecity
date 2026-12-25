package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Grow.Span;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class GrowTest {
  private static long floors(int[] laid, List<Integer> starts) {
    return Arrays.stream(laid).filter(starts::contains).count();
  }

  @Test
  void staysAsDrawnWithoutRoomOrRepeats() {
    int[] drawn = {0, 1, 2, 3, 4};
    assertArrayEquals(drawn, Grow.across(5, List.of(new Span(2, 2)), 5, 1).orElseThrow());
    assertArrayEquals(drawn, Grow.across(5, List.of(), 40, 1).orElseThrow());
  }

  @Test
  void repeatsTogetherSoTwoSidesStayTheSame() {
    List<Span> both = List.of(new Span(1, 1), new Span(3, 3));
    assertArrayEquals(new int[] {0, 1, 1, 2, 3, 3, 4}, Grow.across(5, both, 7, 1).orElseThrow());
    assertArrayEquals(new int[] {0, 1, 1, 2, 3, 3, 4}, Grow.across(5, both, 8, 1).orElseThrow());
  }

  @Test
  void repeatsWholePartsInOrder() {
    assertArrayEquals(
        new int[] {0, 1, 2, 1, 2, 1, 2, 3}, Grow.across(4, List.of(new Span(1, 2)), 9, 1).orElseThrow());
  }

  @Test
  void neverPassesTheRoomItHas() {
    List<Span> repeats = List.of(new Span(2, 4), new Span(6, 7));
    for (int room = 9; room < 60; room++) {
      int wide = Grow.across(9, repeats, room, 1).orElseThrow().length;
      assertTrue(wide <= room && wide > room - 5, wide + " in " + room);
    }
  }

  @Test
  void hasExactlyTheFloorsAskedFor() {
    List<Integer> starts = List.of(0, 5, 9, 13);
    List<Span> repeats = List.of(new Span(5, 8));
    for (int wanted = 4; wanted < 70; wanted++) {
      int[] laid = Grow.up(20, starts, repeats, wanted, 1).orElseThrow();
      assertEquals(wanted, floors(laid, starts));
      assertEquals(19, laid[laid.length - 1], "the top went missing");
    }
  }

  @Test
  void sharesFloorsBetweenRepeats() {
    List<Integer> starts = List.of(0, 5, 10, 15);
    List<Span> repeats = List.of(new Span(5, 9), new Span(10, 14));
    int[] laid = Grow.up(20, starts, repeats, 8, 1).orElseThrow();
    assertEquals(3, Arrays.stream(laid).filter(s -> s == 5).count());
    assertEquals(3, Arrays.stream(laid).filter(s -> s == 10).count());
  }

  @Test
  void saysWhenItCannotHaveThatManyFloors() {
    List<Integer> starts = List.of(0, 5, 10, 15);
    List<Span> pairs = List.of(new Span(5, 14));
    assertTrue(Grow.up(20, starts, pairs, 1, 1).isEmpty(), "fewer than what can't be left out");
    assertTrue(Grow.up(20, starts, pairs, 3, 1).isEmpty(), "half of the only pair");
    assertTrue(Grow.up(20, starts, pairs, 2, 1).isPresent(), "no pair at all");
    assertTrue(Grow.up(20, starts, pairs, 5, 1).isEmpty(), "half a pair");
    assertTrue(Grow.up(20, starts, pairs, 6, 1).isPresent());
    assertTrue(Grow.up(20, starts, List.of(), 5, 1).isEmpty(), "nothing repeats");
    assertTrue(Grow.up(20, starts, List.of(), 4, 1).isPresent(), "just as drawn");
  }

  /** A ground floor, three versions of a floor next to each other, and a roof. */
  private static final List<Integer> STARTS = List.of(0, 5, 10, 15);

  private static final List<Span> VERSIONS =
      List.of(new Span(5, 9), new Span(10, 14), new Span(15, 19));

  private static List<Integer> starts(int wanted, long seed) {
    int[] laid = Grow.up(22, STARTS, VERSIONS, wanted, seed).orElseThrow();
    assertEquals(wanted, floors(laid, STARTS));
    return Arrays.stream(laid).filter(STARTS::contains).boxed().toList();
  }

  @Test
  void versionsNextToEachOtherNeverComeTwiceInARow() {
    for (int seed = 0; seed < 50; seed++)
      for (int wanted = 2; wanted < 40; wanted++) {
        List<Integer> starts = starts(wanted, seed);
        for (int i = 1; i < starts.size(); i++) assertNotEquals(starts.get(i - 1), starts.get(i));
      }
  }

  @Test
  void aTallBuildingUsesEveryVersionAboutAsOften() {
    List<Integer> starts = starts(31, 7);
    for (Span v : VERSIONS) assertEquals(10, starts.stream().filter(s -> s == v.from()).count());
  }

  @Test
  void aShortBuildingLeavesVersionsOut() {
    assertEquals(2, starts(2, 1).size());
    assertEquals(1, starts(1, 1).size());
    assertTrue(Grow.up(22, STARTS, VERSIONS, 0, 1).isEmpty(), "the ground floor always stays");
  }

  @Test
  void filesDifferButOneFileNeverChanges() {
    assertEquals(starts(9, 3), starts(9, 3));
    assertTrue(
        LongStream.range(0, 20).mapToObj(n -> starts(9, n)).distinct().count()
            > 5);
  }

  @Test
  void versionsMayHaveDifferentNumbersOfFloors() {
    List<Integer> starts = List.of(0, 5, 10, 15);
    List<Span> oneOrTwo = List.of(new Span(5, 9), new Span(10, 19));
    for (int wanted = 2; wanted < 40; wanted++)
      assertEquals(
          wanted, floors(Grow.up(22, starts, oneOrTwo, wanted, wanted).orElseThrow(), starts));
  }

  @Test
  void bothSidesGetTheSameVersionsInTheSameOrder() {
    List<Span> sides =
        List.of(new Span(1, 1), new Span(2, 3), new Span(6, 6), new Span(7, 8));
    for (int seed = 0; seed < 30; seed++) {
      List<Integer> laid =
          Arrays.stream(Grow.across(10, sides, 40, seed).orElseThrow()).boxed().toList();
      int middle = laid.indexOf(4);
      List<Integer> left = laid.subList(1, middle);
      List<Integer> right = laid.subList(middle + 2, laid.size() - 1);
      assertEquals(left, right.stream().map(n -> n - 5).toList());
      assertTrue(laid.size() <= 40 && laid.size() > 36, "" + laid.size());
    }
  }

  @Test
  void aNarrowPlotLeavesSidewaysVersionsOut() {
    List<Span> versions = List.of(new Span(1, 3), new Span(4, 6));
    assertEquals(5, Grow.across(8, versions, 6, 1).orElseThrow().length);
    assertEquals(2, Grow.across(8, versions, 4, 1).orElseThrow().length);
    assertTrue(Grow.across(8, versions, 1, 1).isEmpty());
  }

  @Test
  void growsEachSideSoOneSliceLandsWhereItShould() {
    List<Span> sides = List.of(new Span(1, 1), new Span(5, 5));
    for (int spot = 2; spot < 26; spot++) {
      int[] laid = Grow.around(7, sides, 28, 1, 3, spot).orElseThrow();
      assertEquals(3, laid[spot]);
      assertEquals(0, laid[0]);
      assertEquals(6, laid[27]);
    }
    assertTrue(Grow.around(7, sides, 28, 1, 3, 1).isEmpty(), "no room for the left corner");
  }

  @Test
  void roomThatCannotBeFilledStaysEmptyAtTheEdges() {
    assertArrayEquals(
        new int[] {-1, 0, 1, 2, -1}, Grow.around(3, List.of(), 5, 1, 1, 2).orElseThrow());
  }

  @Test
  void aRepeatNeedsAStartAndAnEnd() {
    assertThrows(IllegalArgumentException.class, () -> new Span(3, 2));
  }
}
