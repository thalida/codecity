package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Grow.Span;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GrowTest {
  private static long floors(int[] laid, List<Integer> starts) {
    return Arrays.stream(laid).filter(starts::contains).count();
  }

  @Test
  void staysAsDrawnWithoutRoomOrRepeats() {
    int[] drawn = {0, 1, 2, 3, 4};
    assertArrayEquals(drawn, Grow.across(5, List.of(new Span(2, 2)), 5));
    assertArrayEquals(drawn, Grow.across(5, List.of(), 40));
  }

  @Test
  void repeatsTogetherSoTwoSidesStayTheSame() {
    List<Span> both = List.of(new Span(1, 1), new Span(3, 3));
    assertArrayEquals(new int[] {0, 1, 1, 2, 3, 3, 4}, Grow.across(5, both, 7));
    assertArrayEquals(new int[] {0, 1, 1, 2, 3, 3, 4}, Grow.across(5, both, 8));
  }

  @Test
  void repeatsWholePartsInOrder() {
    assertArrayEquals(
        new int[] {0, 1, 2, 1, 2, 1, 2, 3}, Grow.across(4, List.of(new Span(1, 2)), 9));
  }

  @Test
  void neverPassesTheRoomItHas() {
    List<Span> repeats = List.of(new Span(2, 4), new Span(6, 7));
    for (int room = 9; room < 60; room++) {
      int wide = Grow.across(9, repeats, room).length;
      assertTrue(wide <= room && wide > room - 5, wide + " in " + room);
    }
  }

  @Test
  void hasExactlyTheFloorsAskedFor() {
    List<Integer> starts = List.of(0, 5, 9, 13);
    List<Span> repeats = List.of(new Span(5, 8));
    for (int wanted = 4; wanted < 70; wanted++) {
      int[] laid = Grow.up(20, starts, repeats, wanted).orElseThrow();
      assertEquals(wanted, floors(laid, starts));
      assertEquals(19, laid[laid.length - 1], "the top went missing");
    }
  }

  @Test
  void sharesFloorsBetweenRepeats() {
    List<Integer> starts = List.of(0, 5, 10, 15);
    List<Span> repeats = List.of(new Span(5, 9), new Span(10, 14));
    int[] laid = Grow.up(20, starts, repeats, 8).orElseThrow();
    assertEquals(3, Arrays.stream(laid).filter(s -> s == 5).count());
    assertEquals(3, Arrays.stream(laid).filter(s -> s == 10).count());
  }

  @Test
  void saysWhenItCannotHaveThatManyFloors() {
    List<Integer> starts = List.of(0, 5, 10, 15);
    List<Span> pairs = List.of(new Span(5, 14));
    assertTrue(Grow.up(20, starts, pairs, 3).isEmpty(), "fewer than drawn");
    assertTrue(Grow.up(20, starts, pairs, 5).isEmpty(), "half a pair");
    assertTrue(Grow.up(20, starts, pairs, 6).isPresent());
    assertTrue(Grow.up(20, starts, List.of(), 5).isEmpty(), "nothing repeats");
    assertTrue(Grow.up(20, starts, List.of(), 4).isPresent(), "just as drawn");
  }

  @Test
  void aRepeatNeedsAStartAndAnEnd() {
    assertThrows(IllegalArgumentException.class, () -> new Span(3, 2));
  }
}
