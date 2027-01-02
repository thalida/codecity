package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.settings.SettingsLoader;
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
  private static final int SPOTS = 100;
  private static final Optional<String> NEW = Optional.of("red_concrete");

  static List<Path> packs() throws IOException {
    try (Stream<Path> all = Files.list(PACKS)) {
      return all.filter(p -> p.toString().endsWith(".json")).sorted().toList();
    }
  }

  /** Where it is damp, as that goes first. */
  private static double gone(Palette now, String label) {
    int gone = 0;
    for (int i = 0; i < SIDE * SIDE * SIDE; i++)
      if (now.block(label, 7, i % SIDE, i / SIDE % SIDE, i / SIDE / SIDE, true).equals(Optional.of("air")))
        gone++;
    return (double) gone / (SIDE * SIDE * SIDE);
  }

  @ParameterizedTest
  @MethodSource("packs")
  void nothingIsMissingUntilItCountsAsWorn(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    double almost = WearWords.WORN.from() - 1e-4;
    assertEquals(WearWords.LIGHT, WearWords.of(almost));
    int lost = 0;
    for (String name : pack.palettes()) {
      Palette young = new Palette(pack, name, "red", almost);
      Palette worn = new Palette(pack, name, "red", WearWords.WORN.from() + 0.05);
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
        Palette half = new Palette(pack, name, color, 0.5);
        int fresh = 0;
        for (int i = 0; i < SIDE * SIDE * SIDE; i++) {
          String now =
              half.block(Palette.WALL, i, 0, 0, 0, i % 2 == 0)
                  .orElseThrow();
          if (now.endsWith("_concrete") || now.endsWith("_wool")) fresh++;
        }
        assertEquals(0.5, (double) fresh / (SIDE * SIDE * SIDE), 0.05, name + " " + color);
      }
  }

  @Test
  void everyWordBeginsWhereTheOneBeforeItEnds() {
    for (WearWords w : WearWords.values()) {
      if (w == WearWords.FRESH) continue;
      assertEquals(w, WearWords.of(w.from() + 1e-4));
      assertEquals(w.ordinal() - 1, WearWords.of(w.from() - 1e-4).ordinal());
    }
    assertEquals(WearWords.FRESH, WearWords.of(0));
  }

  /** Light, color and sound go by the same wear as everything else. */
  @Test
  void whatIsLeftGoesFromAllToWhatARuinKeeps() {
    assertEquals(1, WearWords.left(0));
    assertEquals(SettingsLoader.ruinKeeps(), WearWords.left(1), 1e-9);
    double before = 1;
    for (int age = 1; age <= 100; age++) {
      assertTrue(WearWords.left(age / 100.0) < before, "nothing faded at " + age);
      before = WearWords.left(age / 100.0);
    }
  }

  /** Each word looks clearly different from the one before, and it starts where it is damp. */
  @ParameterizedTest
  @MethodSource("packs")
  void wearStartsWhereItIsDamp(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    String name = pack.palettes().getFirst();
    double before = 0;
    for (double wear :
        List.of(WearWords.LIGHT.from(), WearWords.WORN.from(), WearWords.OLD.from(), 1.0)) {
      double dry = worn(pack, name, wear, false);
      double damp = worn(pack, name, wear, true);
      assertTrue(damp >= dry, wear + ": dry " + dry + ", damp " + damp);
      assertTrue((dry + damp) / 2 > before + 0.1, wear + " looks like the one before");
      before = (dry + damp) / 2;
    }
    assertTrue(worn(pack, name, WearWords.LIGHT.from(), false) < 0.05, "Dry walls look worn at once");
    assertTrue(before > 0.99);
  }

  /** Whatever got worn stays worn, and a hole never fills in again. */
  @ParameterizedTest
  @MethodSource("packs")
  void wearOnlyEverAddsUp(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    for (String name : pack.palettes()) {
      Palette brandNew = new Palette(pack, name, "red", 0);
      List<String> labels = new ArrayList<>(pack.rows(name, PackDraft.Rows.LABELS));
      labels.add(Palette.WALL);
      for (String label : labels) {
        boolean[] worn = new boolean[SPOTS];
        boolean[] gone = new boolean[SPOTS];
        for (int age = 1; age <= 100; age += 9) {
          Palette now = new Palette(pack, name, "red", age / 100.0);
          for (int i = 0; i < worn.length; i++) {
            Optional<String> is = block(now, label, i);
            String where = name + " " + label + " at " + age;
            boolean isNew = is.equals(block(brandNew, label, i));
            assertFalse(worn[i] && isNew && !brandNew.comesWithAge(label), where + " is new again");
            boolean isGone = is.equals(Optional.of("air")) && !brandNew.comesWithAge(label);
            assertTrue(isGone || !gone[i], where + " filled in");
            worn[i] |= !isNew;
            gone[i] |= isGone;
          }
        }
      }
    }
  }

  private static Optional<String> block(Palette palette, String label, int i) {
    return palette.block(label, i, i, 3, 5, i % 2 == 0).map(WearTest::plain);
  }

  private static String plain(String block) {
    return block.replace("minecraft:", "");
  }

  private static double worn(PackDraft pack, String name, double wear, boolean exposed) {
    Palette now = new Palette(pack, name, "red", wear);
    int worn = 0;
    // One in each of many files, as spots beside each other change together.
    for (int i = 0; i < SIDE * SIDE * SIDE; i++)
      if (!now.block(Palette.WALL, i, 0, 0, 0, exposed).map(WearTest::plain).equals(NEW)) worn++;
    return (double) worn / (SIDE * SIDE * SIDE);
  }
}
