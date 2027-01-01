package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Rows;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Whether what every style looks like agrees with the word its card has for it. */
class WearTest {
  private static final Path PACKS = Path.of("../mod/src/main/resources/data/codecity/codecity/pack");
  private static final int SIDE = 16;

  static List<Path> packs() throws IOException {
    try (Stream<Path> all = Files.list(PACKS)) {
      return all.filter(p -> p.toString().endsWith(".json")).sorted().toList();
    }
  }

  private static double gone(Palette now, String label) {
    int gone = 0;
    for (int i = 0; i < SIDE * SIDE * SIDE; i++)
      if (now.block(label, 7, i % SIDE, i / SIDE % SIDE, i / SIDE / SIDE).equals(Optional.of("air")))
        gone++;
    return (double) gone / (SIDE * SIDE * SIDE);
  }

  @ParameterizedTest
  @MethodSource("packs")
  void nothingIsMissingUntilItCountsAsWorn(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    double almost = WearWords.WORN.from() - 0.01;
    assertEquals(WearWords.LIGHT, WearWords.of(almost));
    int lost = 0;
    for (String name : pack.palettes()) {
      Palette young = new Palette(pack, name, "red", almost);
      Palette worn = new Palette(pack, name, "red", WearWords.WORN.from() + 5);
      Palette old = new Palette(pack, name, "red", WearWords.OLD.from());
      List<String> labels = new ArrayList<>(pack.rows(name, Rows.LABELS));
      labels.add(Palette.WALL);
      for (String label : labels) {
        if (young.comesWithAge(label)) continue;
        assertEquals(0, gone(young, label), name + ": " + label + " has holes");
        assertTrue(gone(worn, label) <= gone(old, label), name + ": " + label);
        if (gone(old, label) > 0) lost++;
      }
    }
    assertTrue(lost > 0, "Nothing ever breaks");
  }

  /** Files of every color look equally worn in every style. Wool looks like new concrete. */
  @ParameterizedTest
  @MethodSource("packs")
  void everyColorWearsAsMuchAsAnyOther(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    for (String name : pack.palettes())
      for (String color : PackDraft.FILE_COLORS) {
        Palette half = new Palette(pack, name, color, 50);
        int fresh = 0;
        for (int i = 0; i < SIDE * SIDE * SIDE; i++) {
          String now =
              half.block(Palette.WALL, 7, i % SIDE, i / SIDE % SIDE, i / SIDE / SIDE)
                  .orElseThrow();
          if (now.endsWith("_concrete") || now.endsWith("_wool")) fresh++;
        }
        assertEquals(0.45, (double) fresh / (SIDE * SIDE * SIDE), 0.12, name + " " + color);
      }
  }

  @Test
  void everyWordBeginsWhereTheOneBeforeItEnds() {
    for (WearWords w : WearWords.values()) {
      if (w == WearWords.FRESH) continue;
      assertEquals(w, WearWords.of(w.from() + 0.01));
      if (w != WearWords.LIGHT) assertEquals(w.ordinal() - 1, WearWords.of(w.from() - 0.01).ordinal());
    }
    assertEquals(WearWords.FRESH, WearWords.of(0));
    assertEquals(0, WearWords.broken(WearWords.WORN.from()));
    assertEquals(1, WearWords.broken(WearWords.OLD.from()));
  }
}
