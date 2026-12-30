package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
  void neverCutsALetterInHalf() {
    String cut = Shortened.of("\ud83d\ude00\ud83d\ude00\ud83d\ude00\ud83d\ude00", 5, String::length);
    assertEquals("\ud83d\ude00\u2026\ud83d\ude00", cut);
  }
}
