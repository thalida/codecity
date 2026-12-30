package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TimelineTest {
  private static final Timeline ERAS = new Timeline(
      List.of(new Badge("a", "", "", 0), new Badge("b", "", "", 1), new Badge("c", "", "", 2)),
      new Eras(List.of(0, 3, 8)));

  @Test
  void theEditsLeftTakeAFileToItsNextEra() {
    for (int edits = 0; edits < 8; edits++) {
      int left = ERAS.left(edits);
      int now = ERAS.eras().style(edits);
      assertEquals(now, ERAS.eras().style(edits + left - 1));
      assertEquals(now + 1, ERAS.eras().style(edits + left));
    }
  }

  @Test
  void everyEditGoesFartherAndEachEraStartsAtItsOwnMark() {
    double last = -1;
    for (int edits = 0; edits <= 8; edits++) {
      Badge now = ERAS.badges().get(ERAS.eras().style(edits));
      double done = ERAS.done(now, edits);
      assertTrue(done > last && done >= ERAS.done(now, null), edits + " edits");
      assertTrue(done < (now.at() + 1) / 2.0 || edits == 8, edits + " edits");
      last = done;
    }
    assertEquals(1, last);
  }

  @Test
  void editsAreCountedUntilTheLastEra() {
    assertEquals("0 edit days", ERAS.count(0));
    assertEquals("1 edit day", ERAS.count(1));
    assertEquals("7 edit days", ERAS.count(7));
    assertEquals("8+ edit days", ERAS.count(8));
    assertEquals("8+ edit days", ERAS.count(500));
    assertEquals("5 edit days", Timeline.NONE.count(5));
  }

  @Test
  void nothingIsLeftInTheLastEraOrWhenNobodyCounted() {
    assertEquals(0, ERAS.left(8));
    assertEquals(0, ERAS.left(100));
    assertEquals(0, ERAS.left(null));
    assertEquals(0, Timeline.NONE.left(5));
  }
}
