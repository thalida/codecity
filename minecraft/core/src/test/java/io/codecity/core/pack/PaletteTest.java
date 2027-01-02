package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
          new Palette(pack, "One", lit.getKey(), 0).block(Palette.LIGHT, 7, 1, 2, 3, false));
  }

  private static final int SIDE = 40;

  private static double share(double age, String label, String block) {
    return share(pack(), age, label, block);
  }

  private static double share(PackDraft pack, double age, String label, String block) {
    Palette p = new Palette(pack, "One", "red", age / 100);
    return spots().filter(s -> is(p, label, block, s, 0)).count() / (double) spots().count();
  }

  /** When a good part of everything has worn, and a good part has not. */
  private static final double MIXED = 70;

  /** How many blocks have the same block beside them. */
  private static double together(PackDraft pack, double age) {
    Palette p = new Palette(pack, "One", "red", age / 100);
    return spots().filter(s -> is(p, "frame", "old", s, 0) == is(p, "frame", "old", s, 1)).count()
        / (double) spots().count();
  }

  private static IntStream spots() {
    return IntStream.range(0, SIDE * SIDE * SIDE);
  }

  private static boolean is(Palette p, String label, String block, int spot, int right) {
    int x = spot % SIDE + right;
    return p.block(label, 7, x, spot / SIDE % SIDE, spot / SIDE / SIDE, false)
        .equals(Optional.of(block));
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
        new Palette(pack(), "One", "blue", 0).block(Palette.WALL, 7, 1, 2, 3, false));
  }

  @Test
  void everyFileColorPaintsTheWallsEvenWhenThePackSaysNothing() {
    for (String color : PackDraft.FILE_COLORS)
      for (double age : List.of(0.0, 0.5, 1.0)) {
        Optional<String> plain = Palette.plain(color, age).block(Palette.WALL, 7, 1, 2, 3, false);
        assertTrue(plain.orElse("").startsWith("minecraft:" + color + "_"), color + " at " + age);
        PackDraft bare = PackDraft.create("Bare");
        bare.addPalette("None");
        assertEquals(plain, new Palette(bare, "None", color, age).block(Palette.WALL, 7, 1, 2, 3, false));
      }
    assertEquals(Optional.empty(), Palette.plain("red", 0).block("frame", 7, 1, 2, 3, false));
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

  /** One run for every block: worn for a while before it falls, and never more than the setting. */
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
    assertTrue(before > 0 && before < 1, "gone from a ruin: " + before);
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
  void aWholeBuildingAlikeGoesThroughItsBlocksInTurn() {
    PackDraft pack = pack();
    pack.setPatch("One", "frame", Optional.of(PackDraft.WHOLE));
    pack.setBlocks(
        "One", Rows.LABELS, "frame", Stage.WORN, List.of(new Choice("light", 50), new Choice("dark", 50)));
    assertThrows(
        IllegalArgumentException.class, () -> pack.setPatch("One", "frame", Optional.of(-1)));
    PackDraft read = PackDraft.read(pack.write());
    assertEquals(1, share(read, 0, "frame", "a"));
    assertEquals(1, share(read, 45, "frame", "b"));
    assertEquals(1, share(read, 70, "frame", "light"));
    assertEquals(1, share(read, 100, "frame", "dark"));
  }

  @Test
  void patchesKeepThePercentsAndTheAging() {
    assertEquals(.7, share(patches(3), 0, "frame", "a"), .05);
    assertEquals(
        share(patches(1), MIXED, "frame", "old"), share(patches(3), MIXED, "frame", "old"), .05);
    Palette younger = new Palette(patches(3), "One", "red", 0.85);
    Palette older = new Palette(patches(3), "One", "red", 0.92);
    assertTrue(
        spots()
            .filter(s -> is(younger, "frame", "old", s, 0))
            .allMatch(s -> is(older, "frame", "old", s, 0)));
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
    assertEquals(Optional.empty(), new Palette(pack(), "One", "red", 0).block("roof", 7, 1, 2, 3, false));
  }

  @Test
  void whatHasNoFileColorLeavesWallsAsDrawn() {
    PackDraft pack = pack();
    assertEquals(
        new Palette(pack, "One", "red", 0).block("frame", 7, 1, 2, 3, false),
        Palette.uncolored(pack, Optional.of("One"), 0).block("frame", 7, 1, 2, 3, false));
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.NEW, List.of(new Choice(Palette.WALL, 100)));
    for (String label : List.of("frame", Palette.WALL, Palette.WINDOW))
      assertEquals(
          Optional.empty(),
          Palette.uncolored(pack, Optional.of("One"), 0).block(label, 7, 1, 2, 3, false));
  }

  /** What holds something up is drawn from this one, so it may never have a hole. */
  @Test
  void unbrokenHasEverythingButTheHoles() {
    PackDraft pack = pack();
    pack.setBlocks("One", Rows.LABELS, "frame", Stage.GONE, List.of(new Choice("air", 100)));
    assertTrue(share(pack, 100, "frame", "air") > 0.05);
    Palette whole = new Palette(pack, "One", "red", 1).unbroken();
    assertEquals(0, spots().filter(s -> is(whole, "frame", "air", s, 0)).count());
    assertEquals(1, spots().filter(s -> is(whole, "frame", "old", s, 0)).count() / (double) spots().count(), .001);
  }
}
