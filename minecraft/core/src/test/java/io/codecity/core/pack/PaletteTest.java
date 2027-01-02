package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PaletteTest {
  private static PackDraft pack() {
    PackDraft pack = PackDraft.create("A pack");
    pack.addLabel("frame");
    pack.addPalette("One");
    pack.addRow("One", "frame");
    pack.setBlocks(
        "One", Rows.LABELS, "frame", Stage.NEW, List.of(new Choice("a", 70), new Choice("b", 30)));
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.WORN, List.of(new Choice("old", 100)));
    pack.setBlocks("One", Rows.WALLS, "red", Stage.NEW, List.of(new Choice("red wall", 100)));
    pack.setBlocks("One", Rows.WALLS, "blue", Stage.NEW, List.of(new Choice("blue wall", 100)));
    pack.setBlocks("One", Rows.WINDOWS, "red", Stage.NEW, List.of(new Choice("red glass", 100)));
    return pack;
  }

  @Test
  void theLightInAWindowSuitsTheFilesColor() {
    PackDraft pack = pack();
    pack.addLabel(Palette.LIGHT);
    pack.addRow("One", Palette.LIGHT);
    pack.setBlocks("One", Rows.LABELS, Palette.LIGHT, Stage.NEW, List.of(new Choice("plain", 100)));
    pack.setBlocks("One", Rows.LIGHTS, "red", Stage.NEW, List.of(new Choice("warm", 100)));
    for (var lit : Map.of("red", "warm", "blue", "plain").entrySet())
      assertEquals(
          Optional.of(lit.getValue()),
          Cube.one(new Palette(pack, "One", lit.getKey(), 0, List.of()), Palette.LIGHT));
  }

  private static final int SIDE = 40;
  private static final Cube CUBE = Cube.dry(SIDE);

  private static double share(double age, String label, String block) {
    return share(pack(), age, label, block);
  }

  private static double share(PackDraft pack, double age, String label, String block) {
    Palette p = new Palette(pack, "One", "red", age / 100, List.of());
    return CUBE.share(p, label, block);
  }

  /** When a good part of everything has worn, and a good part has not. */
  private static final double MIXED = 70;

  /** How many blocks have the same block beside them. */
  private static double together(PackDraft pack, double age) {
    Palette p = new Palette(pack, "One", "red", age / 100, List.of());
    Map<Integer, String> cube = CUBE.of(p, "frame");
    IntPredicate old = s -> "old".equals(cube.get(s));
    return spots().filter(s -> old.test(s) == old.test(s + 1)).count() / (double) spots().count();
  }

  private static IntStream spots() {
    return IntStream.range(0, SIDE * SIDE * SIDE);
  }

  private static PackDraft patches(int size) {
    PackDraft pack = pack();
    pack.setPatch("One", size);
    return pack;
  }

  @Test
  void mixesBlocksByTheirPercents() {
    assertEquals(.7, share(0, "frame", "a"), .02);
    assertEquals(.3, share(0, "frame", "b"), .02);
  }

  @Test
  void theFileColorsWallsAndWindows() {
    assertEquals(1, share(0, Palette.WALL, "red wall"));
    assertEquals(1, share(0, Palette.WINDOW, "red glass"));
    assertEquals(
        Optional.of("blue wall"),
        Cube.one(new Palette(pack(), "One", "blue", 0, List.of()), Palette.WALL));
  }

  @Test
  void everyFileColorPaintsTheWallsEvenWhenThePackSaysNothing() {
    for (String color : PackDraft.FILE_COLORS)
      for (double age : List.of(0.0, 0.5, 1.0)) {
        Optional<String> plain = Cube.one(Palette.plain(color, age), Palette.WALL);
        assertTrue(plain.orElse("").startsWith("minecraft:" + color + "_"), color + " at " + age);
        PackDraft bare = PackDraft.create("Bare");
        bare.addPalette("None");
        assertEquals(plain, Cube.one(new Palette(bare, "None", color, age, List.of()), Palette.WALL));
      }
    assertEquals(Optional.empty(), Cube.one(Palette.plain("red", 0), "frame"));
  }

  @Test
  void whatSaysNothingAboutWearNeverChanges() {
    assertEquals(1, share(100, Palette.WINDOW, "red glass"));
  }

  @Test
  void wearsALittleAtATimeAndNeverBack() {
    double before = 0;
    for (int age = 0; age <= 100; age += 5) {
      double now = share(age, "frame", "old");
      assertTrue(now >= before, "got newer at " + age);
      before = now;
    }
    assertEquals(0, share(0, "frame", "old"));
    assertEquals(1, share(100, "frame", "old"), .001);
  }

  /** One run for every block: worn for a while before it falls, and as much as the setting says. */
  @Test
  void aBlockIsNewThenWornThenGone() {
    PackDraft pack = pack();
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.GONE, List.of(new Choice("air", 100)));
    double first = 100 * WearWords.WORN.from();
    assertEquals(0, share(pack, first, "frame", "air"));
    double before = 0;
    for (double age = first; age <= 100; age += 5) {
      double now = share(pack, age, "frame", "air");
      assertTrue(now >= before, "filled in at " + age);
      before = now;
    }
    assertEquals(SettingsLoader.ruined(), share(pack, 100, "frame", "air"), .001);
    pack.setAll("One", Rows.LABELS, "frame", true);
    PackDraft read = PackDraft.read(pack.write());
    assertTrue(read.all("One", Rows.LABELS, "frame"));
    assertEquals(1, share(read, 100, "frame", "air"), .001);
    assertEquals(0, share(read, 0, "frame", "air"));
  }

  @Test
  void biggerPatchesKeepMoreNeighborsAlike() {
    assertTrue(together(patches(3), MIXED) > together(patches(1), MIXED));
    assertTrue(together(patches(6), MIXED) > together(patches(3), MIXED));
  }

  @Test
  void aLabelsOwnPatchSizeWinsOverItsPalettes() {
    PackDraft pack = patches(6);
    pack.setPatch("One", "frame", Optional.of(1));
    assertEquals(together(patches(1), MIXED), together(pack, MIXED));
    pack.setPatch("One", "frame", Optional.empty());
    assertEquals(together(patches(6), MIXED), together(pack, MIXED));
  }

  @Test
  void patchesKeepThePercentsAndTheAging() {
    assertEquals(.7, share(patches(3), 0, "frame", "a"), .05);
    assertEquals(
        share(patches(1), MIXED, "frame", "old"), share(patches(3), MIXED, "frame", "old"), .05);
    Map<Integer, String> before = CUBE.of(new Palette(patches(3), "One", "red", 0.85, List.of()), "frame");
    Map<Integer, String> after = CUBE.of(new Palette(patches(3), "One", "red", 0.92, List.of()), "frame");
    assertTrue(
        spots()
            .filter(s -> "old".equals(before.get(s)))
            .allMatch(s -> "old".equals(after.get(s))));
  }

  @Test
  void aLabelCanNameTheFilesOwnWall() {
    PackDraft pack = pack();
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.NEW, List.of(new Choice(Palette.WALL, 100)));
    assertEquals(1, share(pack, 0, "frame", "red wall"));
    pack.setBlocks("One", Rows.WALLS, "red", Stage.NEW, List.of(new Choice(Palette.WALL, 100)));
    assertEquals(1, share(pack, 0, "frame", Palette.WALL));
  }

  @Test
  void saysNothingAboutLabelsItDoesNotHave() {
    assertEquals(Optional.empty(), Cube.one(new Palette(pack(), "One", "red", 0, List.of()), "roof"));
  }

  @Test
  void whatHasNoFileColorLeavesWallsAsDrawn() {
    PackDraft pack = pack();
    assertEquals(
        Cube.one(new Palette(pack, "One", "red", 0, List.of()), "frame"),
        Cube.one(Palette.uncolored(pack, Optional.of("One"), 0, List.of()), "frame"));
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.NEW, List.of(new Choice(Palette.WALL, 100)));
    for (String label : List.of("frame", Palette.WALL, Palette.WINDOW))
      assertEquals(
          Optional.empty(),
          Cube.one(Palette.uncolored(pack, Optional.of("One"), 0, List.of()), label));
  }

  /** What holds something up is drawn from this one, so it may never have a hole. */
  @Test
  void unbrokenHasEverythingButTheHoles() {
    PackDraft pack = pack();
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.GONE, List.of(new Choice("air", 100)));
    assertTrue(share(pack, 100, "frame", "air") > 0.05);
    Palette whole = new Palette(pack, "One", "red", 1, List.of()).unbroken();
    assertEquals(0, CUBE.share(whole, "frame", "air"));
    assertEquals(1, CUBE.share(whole, "frame", "old"), .001);
  }

  @Test
  void onTheWayToTheNextStyleOnePartTurnsAfterAnother() {
    PackDraft pack = pack();
    List<String> parts = List.of("lamp", "foot", "mossy foot", "trim");
    pack.addPalette("Next");
    for (String label : parts) {
      if (!pack.labels().contains(label)) pack.addLabel(label);
      for (String in : List.of("One", "Next")) {
        if (!pack.rows(in, Rows.LABELS).contains(label)) pack.addRow(in, label);
        pack.setBlocks(in, Rows.LABELS, label, Stage.NEW, List.of(new Choice(in, 100)));
      }
    }
    pack.setNext("Next", true);
    List<String> was = List.of();
    for (int part = 0; part <= 100; part++) {
      Palette now = new Palette(pack, "One", "red", 0, Palette.turned(pack, part / 100.0, l -> true));
      List<String> turned =
          parts.stream().filter(l -> Cube.one(now, l).equals(Optional.of("Next"))).toList();
      // Nothing turns back, and moss goes with what it grows on.
      assertTrue(turned.containsAll(was), part + ": " + turned);
      assertEquals(turned.contains("foot"), turned.contains("mossy foot"));
      assertEquals(parts.subList(0, turned.size()), turned);
      was = turned;
      if (part == 0) assertEquals(List.of(), turned);
    }
    assertEquals(parts, was);
    // What a building doesn't have takes none of the way.
    assertEquals(List.of("trim"), Palette.turned(pack, 0.5, "trim"::equals));
  }
}
