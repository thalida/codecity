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
        // Half of all it ever shows, which comes later than half its age.
        double at = 50;
        while (WearWords.shows(at) < 50) at++;
        Palette half = new Palette(pack, name, color, at);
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
      assertEquals(w, WearWords.of(w.from() + 0.01));
      assertEquals(w.ordinal() - 1, WearWords.of(w.from() - 0.01).ordinal());
    }
    assertEquals(WearWords.FRESH, WearWords.of(0));
  }

  /** Light, color and sound go by the same wear as everything else. */
  @Test
  void whatIsLeftGoesFromAllToWhatARuinKeeps() {
    assertEquals(1, WearWords.left(0));
    assertEquals(SettingsLoader.ruinKeeps(), WearWords.left(100), 1e-9);
    double before = 1;
    for (int age = 1; age <= 100; age++) {
      assertTrue(WearWords.left(age) < before, "nothing faded at " + age);
      before = WearWords.left(age);
    }
  }

  /** Each word looks clearly different from the one before, and hardly anything shows early on. */
  @ParameterizedTest
  @MethodSource("packs")
  void wearStartsSlowlyAndWhereItIsDamp(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    String name = pack.palettes().getFirst();
    double little = WearWords.WORN.from() - 1;
    assertTrue(worn(pack, name, 5, true) < 0.03);
    assertTrue(worn(pack, name, little, false) < 0.03, "Dry walls already look worn");
    assertTrue(worn(pack, name, little, true) > 0.2, "Damp walls don't look worn yet");
    double worn = worn(pack, name, WearWords.OLD.from() - 1, false);
    assertTrue(worn > 0.2 && worn < 0.5, "Worn: " + worn);
    assertTrue(worn(pack, name, 100, false) > 0.85);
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
          Palette now = new Palette(pack, name, "red", age);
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

  private static double worn(PackDraft pack, String name, double age, boolean exposed) {
    Palette now = new Palette(pack, name, "red", age);
    int worn = 0;
    // One in each of many files, as spots beside each other change together.
    for (int i = 0; i < SIDE * SIDE * SIDE; i++)
      if (!now.block(Palette.WALL, i, 0, 0, 0, exposed).map(WearTest::plain).equals(NEW)) worn++;
    return (double) worn / (SIDE * SIDE * SIDE);
  }
}
