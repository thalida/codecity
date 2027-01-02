package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ErasTest {
  private static final Eras FIVE = new Eras(List.of(0, 3, 5, 8, 15)).until(99);

  @Test
  void aFileMovesUpWhenItHasEnoughEdits() {
    assertEquals(0, FIVE.style(0));
    for (int style = 1; style < FIVE.from().size(); style++) {
      int edits = FIVE.from().get(style);
      assertEquals(style, FIVE.style(edits));
      assertEquals(style - 1, FIVE.style(edits - 1));
    }
  }

  @Test
  void anotherEditNeverTakesAFileBack() {
    for (int edits = 1; edits < 100; edits++) {
      int before = FIVE.style(edits - 1);
      int after = FIVE.style(edits);
      assertTrue(after >= before);
      if (after == before) assertTrue(FIVE.part(edits, 0) > FIVE.part(edits - 1, 0));
    }
  }

  @Test
  void aPartIsAlwaysInsideItsEra() {
    for (int edits = 0; edits < 100; edits++) {
      assertTrue(FIVE.part(edits, 0) >= 0 && FIVE.part(edits, 0) < 1);
    }
  }

  @Test
  void everyDayOfWorkTakesAFileFarther() {
    for (int weeks = 1; weeks < 98; weeks++)
      for (int day = 1; day < 7; day++) {
        double part = FIVE.part(weeks, day / 7.0);
        assertTrue(part > FIVE.part(weeks, (day - 1) / 7.0) && part < 1, weeks + " " + day);
      }
    for (int start : FIVE.from()) assertEquals(0, FIVE.part(start, 0));
  }

  @Test
  void aPartCanBeTurnedBackIntoWeeks() {
    for (int edits = 0; edits < 100; edits++)
      assertEquals(edits, FIVE.weeks(FIVE.style(edits), FIVE.part(edits, 0)));
    for (int style = 0; style < FIVE.from().size(); style++)
      for (int part = 0; part <= 100; part++)
        assertEquals(style, FIVE.style(FIVE.weeks(style, part / 100.0)));
  }

  @Test
  void theMiddleOfFiveIsNeitherNewNorOld() {
    assertEquals(2, FIVE.middle());
    assertEquals(0, new Eras(List.of(0)).middle());
  }

  @Test
  void erasSpaceThemselvesOutEachLongerThanTheLast() {
    assertEquals(List.of(1, 2, 3, 6, 12), Eras.spaced(5, 12).from());
    for (int many = 1; many < 9; many++) {
      List<Integer> from = Eras.spaced(many, 12).from();
      assertEquals(many, from.size());
      for (int i = 1; i < many; i++) assertTrue(from.get(i) > from.get(i - 1));
      if (many > 1) assertEquals(12, from.getLast());
    }
    assertEquals(List.of(1, 2, 3), Eras.spaced(3, 1).from());
  }

  @Test
  void oneStyleIsForEveryFile() {
    Eras one = new Eras(List.of(4));
    assertEquals(0, one.style(0));
    assertEquals(0, one.style(50));
    assertTrue(one.part(0, 0) >= 0);
  }
}
