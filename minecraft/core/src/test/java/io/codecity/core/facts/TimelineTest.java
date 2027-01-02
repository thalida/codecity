package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Timeline;
import java.util.List;
import org.junit.jupiter.api.Test;

class TimelineTest {
  private static final Timeline ERAS =
      new Timeline(
          List.of(new Badge("a", "", "", 0), new Badge("b", "", "", 1), new Badge("c", "", "", 2)),
          new Eras(List.of(1, 3, 8)));

  private static Work work(Integer weeks) {
    return Work.of(weeks, Work.outside(ERAS.eras()), ERAS.eras(), 0, null, null);
  }

  @Test
  void theWeeksLeftTakeAFileToItsNextEra() {
    for (int weeks = 1; weeks < 8; weeks++) {
      Work now = work(weeks);
      assertEquals(now.style(), work(weeks + now.left() - 1).style());
      assertEquals(now.style() + 1, work(weeks + now.left()).style());
    }
  }

  @Test
  void everyWeekGoesFartherAndEachEraStartsAtItsOwnMark() {
    double last = -1;
    for (int weeks = 1; weeks <= 8; weeks++) {
      Work now = work(weeks);
      double done = ERAS.done(now);
      assertTrue(
          done > last && done >= ERAS.start(ERAS.badges().get(now.style())), weeks + " weeks");
      assertTrue(done < (now.style() + 1) / 2.0 || weeks == 8, weeks + " weeks");
      last = done;
    }
    assertEquals(1, last);
  }

  @Test
  void nothingIsLeftInTheLastEraOrWhenNobodyCounted() {
    assertEquals(0, work(8).left());
    assertEquals(0, work(100).left());
    assertEquals(0, work(null).left());
    assertEquals(0, Work.of(5, null, Timeline.NONE.eras(), 0, null, null).left());
  }
}
