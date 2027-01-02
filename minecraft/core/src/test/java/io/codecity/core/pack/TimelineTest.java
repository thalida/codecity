package io.codecity.core.pack;

import io.codecity.core.city.FileFacts;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TimelineTest {
  private static final Timeline ERAS = new Timeline(
      List.of(new Badge("a", "", "", 0), new Badge("b", "", "", 1), new Badge("c", "", "", 2)),
      new Eras(List.of(1, 3, 8)));

  @Test
  void theEditsLeftTakeAFileToItsNextEra() {
    for (int edits = 1; edits < 8; edits++) {
      int left = ERAS.eras().left(edits);
      int now = ERAS.eras().style(edits);
      assertEquals(now, ERAS.eras().style(edits + left - 1));
      assertEquals(now + 1, ERAS.eras().style(edits + left));
    }
  }

  @Test
  void everyEditGoesFartherAndEachEraStartsAtItsOwnMark() {
    double last = -1;
    for (int edits = 1; edits <= 8; edits++) {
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
    assertEquals("edited across 1 week", ERAS.count(1, ""));
    assertEquals("edited across 7 weeks", ERAS.count(7, ""));
    assertEquals("edited across 8+ weeks", ERAS.count(8, ""));
    assertEquals("edited across 8+ weeks", ERAS.count(500, ""));
    assertEquals("edited across avg 7 weeks", ERAS.count(7, FileFacts.AVERAGE));
    assertEquals("edited across avg 8+ weeks", ERAS.count(9, FileFacts.AVERAGE));
    assertEquals("edited across 5 weeks", Timeline.NONE.count(5, ""));
  }

  @Test
  void nothingIsLeftInTheLastEraOrWhenNobodyCounted() {
    assertEquals(0, ERAS.eras().left(8));
    assertEquals(0, ERAS.eras().left(100));
    assertEquals(0, ERAS.eras().left(null));
    assertEquals(0, Timeline.NONE.eras().left(5));
  }
}
