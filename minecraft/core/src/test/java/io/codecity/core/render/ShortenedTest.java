package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShortenedTest {
  @Test
  void aNameThatFitsStaysWhole() {
    assertEquals("index.ts", Shortened.of("index.ts", 8, String::length));
  }

  @Test
  void aLongNameKeepsHowItStartsAndEnds() {
    String name = "safeLineFromWorldGeometry.ts";
    for (int room = 1; room < name.length(); room++) {
      String cut = Shortened.of(name, room, String::length);
      String[] parts = cut.split("\u2026", -1);
      assertEquals(room, cut.length());
      assertTrue(name.startsWith(parts[0]) && name.endsWith(parts[1]), cut);
      assertTrue(parts[0].length() - parts[1].length() <= 1, cut);
    }
  }

  @Test
  void aLongPathLosesWholeFoldersFromItsMiddle() {
    String path = "tests/test_apps/blueprintapp/apps/frontend/templates";
    assertEquals(path, Shortened.path(path, path.length(), String::length));
    for (int room = "tests/\u2026/templates".length(); room < path.length(); room++) {
      String cut = Shortened.path(path, room, String::length);
      String[] parts = cut.split("\u2026", -1);
      assertTrue(cut.length() <= room, cut);
      assertTrue(path.startsWith(parts[0]) && parts[0].endsWith("/"), cut);
      assertTrue(path.endsWith(parts[1]) && parts[1].startsWith("/"), cut);
    }
  }

  @Test
  void aPathOfLongFoldersIsCutLikeAName() {
    String path = "averylongfolder/anotherlongfolder";
    assertEquals(10, Shortened.path(path, 10, String::length).length());
  }

  @Test
  void aListNamesAsManyAsFitAndCountsTheRest() {
    List<String> names = List.of("Ada Lovelace", "Grace Hopper", "Alan Turing");
    String all = "Ada Lovelace, Grace Hopper, Alan Turing";
    assertEquals(all, Shortened.list(names, all.length(), String::length));
    assertEquals(
        "Ada Lovelace, Grace Hopper and 1 more",
        Shortened.list(names, all.length() - 1, String::length));
    assertEquals("Ada Lovelace and 2 more", Shortened.list(names, 30, String::length));
    assertEquals("Ada\u2026ace and 2 more", Shortened.list(names, 18, String::length));
    assertEquals("", Shortened.list(List.of(), 30, String::length));
  }

  @Test
  void factsGoOnToTheNextLineOnlyWhenTheyDoNotFit() {
    List<String> facts = List.of("12 lines", "3 KB", "today");
    assertEquals(
        List.of("12 lines, 3 KB, today"), Shortened.lines(facts, ", ", 21, String::length));
    assertEquals(
        List.of("12 lines, 3 KB", "today"), Shortened.lines(facts, ", ", 20, String::length));
    assertEquals(facts, Shortened.lines(facts, ", ", 1, String::length));
    assertEquals(List.of(), Shortened.lines(List.of(), ", ", 20, String::length));
  }

  @Test
  void aLongTextKeepsItsFirstLines() {
    List<String> lines = List.of("one two", "three", "four");
    assertEquals(lines, Shortened.start(lines, 3, 7, String::length));
    assertEquals(List.of("one two", "three\u2026"), Shortened.start(lines, 2, 7, String::length));
    assertEquals(List.of("one tw\u2026"), Shortened.start(lines, 1, 7, String::length));
    assertEquals(List.of("one\u2026"), Shortened.start(lines, 1, 5, String::length));
  }

  @Test
  void neverCutsALetterInHalf() {
    String cut = Shortened.of("\ud83d\ude00\ud83d\ude00\ud83d\ude00\ud83d\ude00", 5, String::length);
    assertEquals("\ud83d\ude00\u2026\ud83d\ude00", cut);
  }
}
