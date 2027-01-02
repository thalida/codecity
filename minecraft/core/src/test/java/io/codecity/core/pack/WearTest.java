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
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Whether what every style looks like agrees with the word its card has for it. */
class WearTest {
  private static final Path PACKS = Path.of("../mod/src/main/resources/data/codecity/codecity/pack");
  private static final int SIDE = 16;
  /** Half of it in the rain. */
  private static final Cube CUBE = new Cube(SIDE, SIDE / 2);
  private static final Cube SPOTS = new Cube(6, 2);

  static List<Path> packs() throws IOException {
    try (Stream<Path> all = Files.list(PACKS)) {
      return all.filter(p -> p.toString().endsWith(".json")).sorted().toList();
    }
  }

  /** Of a building that has every part there is. */
  private static List<String> turned(PackDraft pack, double part) {
    return Palette.turned(pack, part, l -> true);
  }

  private static double gone(Palette now, String label) {
    return CUBE.share(now, label, "air");
  }

  @ParameterizedTest
  @MethodSource("packs")
  void nothingIsMissingUntilItCountsAsWorn(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    double almost = WearWords.WORN.from() - 1e-4;
    assertEquals(WearWords.LIGHT, WearWords.of(almost));
    int lost = 0;
    for (String name : pack.palettes()) {
      Palette young = new Palette(pack, name, "red", almost, List.of());
      Palette worn = new Palette(pack, name, "red", WearWords.WORN.from() + 0.05, List.of());
      Palette old = new Palette(pack, name, "red", WearWords.OLD.from(), List.of());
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
        Palette half = new Palette(pack, name, color, 0.5, List.of());
        long fresh =
            CUBE.of(half, Palette.WALL).values().stream()
                .filter(b -> b.endsWith("_concrete") || b.endsWith("_wool"))
                .count();
        assertEquals(0.5, (double) fresh / CUBE.size(), 0.01, name + " " + color);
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
      assertEquals(wear, (dry + damp) / 2, 0.02, "rain makes it more");
      assertTrue(wear > before + 0.05, wear + " looks like the one before");
      before = wear;
    }
    assertTrue(worn(pack, name, WearWords.LIGHT.from(), false) < 0.05, "Dry walls look worn at once");
  }

  /** Lamps of every style lose as much light as anything does, and none of them goes out. */
  @ParameterizedTest
  @MethodSource("packs")
  void aLampKeepsWhatARuinKeeps(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    for (String name : pack.chances().keySet())
      for (String lamp : List.of("street lamp", "door lamp", "light in the gem"))
        for (int next : List.of(0, 1))
          for (double wear : List.of(0.0, 0.25, WearWords.WORN.from(), 0.5, 0.75, 1.0)) {
            var light =
                CUBE.of(new Palette(pack, name, "red", wear, turned(pack, next)), lamp).values().stream()
                    .filter(b -> !b.equals("air"))
                    .mapToInt(Cube::shines)
                    .summaryStatistics();
            String what = name + " " + lamp + " at " + wear + ", turned " + next;
            assertEquals(15 * WearWords.left(wear), light.getAverage(), 0.3, what);
            assertTrue(light.getMin() > 0, what + " goes out");
          }
  }

  /** A part made as in the next style falls and gets mossy as much as it did before. */
  @ParameterizedTest
  @MethodSource("packs")
  void aTurnedPartWearsAsMuchAsBefore(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    for (String next : pack.next().stream().toList())
      for (String name : pack.chances().keySet())
        for (String label : pack.rows(next, Rows.LABELS))
          for (double wear : List.of(WearWords.OLD.from(), 1.0)) {
            Palette before = new Palette(pack, name, "red", wear, List.of());
            Palette turned = new Palette(pack, name, "red", wear, turned(pack, 1));
            String what = name + ": " + label + " at " + wear;
            assertEquals(gone(before, label), gone(turned, label), 0.1, what);
            assertEquals(mossy(before, label) > 0, mossy(turned, label) > 0, what);
          }
  }

  private static long mossy(Palette now, String label) {
    return label.startsWith("mossy ")
        ? CUBE.of(now, label).values().stream().filter(b -> b.startsWith("moss")).count() : 0;
  }

  /** Whatever got worn stays worn, and a hole never fills in again. */
  @ParameterizedTest
  @MethodSource("packs")
  void wearOnlyEverAddsUp(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    for (String name : pack.palettes()) {
      Palette brandNew = new Palette(pack, name, "red", 0, List.of());
      List<String> labels = new ArrayList<>(pack.rows(name, PackDraft.Rows.LABELS));
      labels.add(Palette.WALL);
      for (String label : labels) {
        boolean[] worn = new boolean[SPOTS.size()];
        boolean[] gone = new boolean[SPOTS.size()];
        Map<Integer, String> fresh = SPOTS.of(brandNew, label);
        for (int age = 1; age <= 100; age += 9) {
          Palette now = new Palette(pack, name, "red", age / 100.0, List.of());
          Map<Integer, String> blocks = SPOTS.of(now, label);
          for (int i = 0; i < worn.length; i++) {
            String is = blocks.get(i);
            String where = name + " " + label + " at " + age;
            boolean isNew = Objects.equals(is, fresh.get(i));
            assertFalse(worn[i] && isNew && !brandNew.comesWithAge(label), where + " is new again");
            boolean isGone = "air".equals(is) && !brandNew.comesWithAge(label);
            assertTrue(isGone || !gone[i], where + " filled in");
            worn[i] |= !isNew;
            gone[i] |= isGone;
          }
        }
      }
    }
  }

  /** How worn the half in the rain is, or the other one. */
  private static double worn(PackDraft pack, String name, double wear, boolean damp) {
    Map<Integer, String> now = CUBE.of(new Palette(pack, name, "red", wear, List.of()), Palette.WALL);
    return now.entrySet().stream()
            .filter(e -> CUBE.isDamp(e.getKey()) == damp && !e.getValue().endsWith("red_concrete"))
            .count()
        / (CUBE.size() / 2.0);
  }
}
