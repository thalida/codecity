package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.amount.Amount;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PackDraftTest {
  private static final List<Choice> OAK = List.of(new Choice("oak_planks", 100));
  private static final List<Choice> MIXED =
      List.of(new Choice("oak_planks", 70), new Choice("spruce_planks", 30));

  private PackDraft pack;

  @BeforeEach
  void newPack() {
    pack = PackDraft.create("Cottages");
    pack.addLabel("wood");
    pack.addLabel("roof");
    pack.addPalette("Oak");
  }

  @Test
  void aLabelHasOneRowInEachPalette() {
    pack.addRow("Oak", "wood");
    assertThrows(IllegalArgumentException.class, () -> pack.addRow("Oak", "wood"));
    assertEquals(List.of("roof"), pack.unusedLabels("Oak"));

    pack.addRow("Oak", "roof");
    assertThrows(IllegalArgumentException.class, () -> pack.switchRow("Oak", "wood", "roof"));
  }

  @Test
  void switchingARowsLabelKeepsItsBlocksAndPlace() {
    pack.addLabel("beams");
    pack.addRow("Oak", "wood");
    pack.addRow("Oak", "roof");
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.NEW, MIXED);
    pack.switchRow("Oak", "wood", "beams");
    assertEquals(List.of("beams", "roof"), pack.rows("Oak", Rows.LABELS));
    assertEquals(MIXED, pack.blocks("Oak", Rows.LABELS, "beams", Stage.NEW));
  }

  @Test
  void aRowNeedsALabelFromTheLabelsList() {
    assertThrows(IllegalArgumentException.class, () -> pack.addRow("Oak", "marble"));
  }

  @Test
  void renamingALabelRenamesItInEveryPalette() {
    pack.addPalette("Birch");
    pack.addRow("Oak", "wood");
    pack.addRow("Birch", "wood");
    pack.setBlocks("Birch", Rows.LABELS, "wood", Stage.NEW, OAK);
    pack.renameLabel("wood", "timber");
    assertEquals(List.of("timber", "roof"), pack.labels());
    assertEquals(List.of("timber"), pack.rows("Oak", Rows.LABELS));
    assertEquals(OAK, pack.blocks("Birch", Rows.LABELS, "timber", Stage.NEW));
    assertThrows(IllegalArgumentException.class, () -> pack.renameLabel("timber", "roof"));
  }

  @Test
  void removingALabelRemovesItsRows() {
    pack.addRow("Oak", "wood");
    pack.removeLabel("wood");
    assertEquals(List.of("roof"), pack.labels());
    assertTrue(pack.rows("Oak", Rows.LABELS).isEmpty());
  }

  @Test
  void eachPaletteHasItsOwnWallsAndWindowsForEveryFileColor() {
    pack.addPalette("Birch");
    for (Rows rows : List.of(Rows.WALLS, Rows.WINDOWS)) {
      assertEquals(BuildingColors.families(), pack.rows("Oak", rows));
      pack.setBlocks("Oak", rows, "red", Stage.WORN, MIXED);
      assertEquals(MIXED, pack.blocks("Oak", rows, "red", Stage.WORN));
      assertFalse(pack.blocks("Birch", rows, "red", Stage.WORN).equals(MIXED));

      pack.copyToEveryPalette("Oak", rows);
      assertEquals(MIXED, pack.blocks("Birch", rows, "red", Stage.WORN));
      pack.setBlocks("Oak", rows, "red", Stage.WORN, OAK);
      assertEquals(MIXED, pack.blocks("Birch", rows, "red", Stage.WORN));
    }
  }

  @Test
  void everyStageHasItsOwnBlocks() {
    pack.addRow("Oak", "wood");
    for (Stage stage : Stage.values()) {
      pack.setBlocks("Oak", Rows.LABELS, "wood", stage, OAK);
      assertEquals(OAK, pack.blocks("Oak", Rows.LABELS, "wood", stage));
    }
  }

  @Test
  void clearingAStageLeavesTheOthers() {
    pack.addRow("Oak", "wood");
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.NEW, OAK);
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.WORN, MIXED);
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.WORN, List.of());
    assertEquals(OAK, pack.blocks("Oak", Rows.LABELS, "wood", Stage.NEW));
    assertTrue(pack.blocks("Oak", Rows.LABELS, "wood", Stage.WORN).isEmpty());
  }

  @Test
  void aPackSaysWhichEraItIsFor() {
    assertTrue(pack.era().isEmpty());
    pack.setEra(Optional.of(8));
    assertEquals(Optional.of(8), pack.era());
    assertThrows(IllegalArgumentException.class, () -> pack.setEra(Optional.of(-1)));
    pack.setEra(Optional.empty());
    assertTrue(pack.era().isEmpty());
  }

  @Test
  void whatStaysEmptyBesideABuildingCanHaveALimit() {
    assertTrue(pack.mostBeside().isEmpty());
    pack.setMostBeside(Optional.of(0));
    assertEquals(Optional.of(0), PackDraft.read(pack.write()).mostBeside());
    assertThrows(IllegalArgumentException.class, () -> pack.setMostBeside(Optional.of(-1)));
    pack.setMostBeside(Optional.empty());
    assertTrue(pack.mostBeside().isEmpty());
  }

  @Test
  void aPackKeepsWhatFillsItsAir() {
    assertEquals(Air.NONE, pack.air());
    Air air = new Air(List.of(new Air.Drift("end_rod", true)), "music.end", "#aabbcc",
            List.of(new Air.Touch("amethyst_cluster", "", "glow")),
            new Air.Arrival("block.note_block.bell", List.of(-5, 0, 7), 0.2, 0.6));
    pack.setAir(air);
    assertEquals(air, PackDraft.read(pack.write()).air());
    pack.setAir(Air.NONE);
    assertEquals(Air.NONE, PackDraft.read(pack.write()).air());
  }

  @Test
  void newSpecksGiveWayToWornOnesAsAStreetWears() {
    Air.Drift spark = new Air.Drift("end_rod", false);
    Air.Drift ash = new Air.Drift("ash", true);
    Air.Drift dust = new Air.Drift("dust", true);
    Air air = new Air(List.of(spark, ash, dust), "", "", List.of(), Air.Arrival.NONE);
    for (double worn = 0; worn <= 1; worn += 0.25) {
      Amount now = new Amount(worn);
      assertEquals(1 - worn, air.percent(spark, now, 1, 6), 1e-9);
      assertEquals(3 * worn, air.percent(ash, now, 1, 6), 1e-9);
      assertEquals(air.percent(ash, now, 1, 6), air.percent(dust, now, 1, 6));
    }
  }

  @Test
  void aPackKeepsWhetherItIsComparedAtNight() {
    assertFalse(pack.atNight());
    pack.setAtNight(true);
    assertTrue(PackDraft.read(pack.write()).atNight());
    pack.setAtNight(false);
    assertFalse(PackDraft.read(pack.write()).atNight());
  }

  @Test
  void aRefusedChangeLeavesThePackAlone() {
    String before = pack.write();
    assertThrows(IllegalArgumentException.class, () -> pack.addLabel("roof"));
    assertThrows(IllegalArgumentException.class, () -> pack.setFrequency("Oak", -1));
    assertThrows(IllegalArgumentException.class, () -> pack.setPatch("Oak", 0));
    assertEquals(before, pack.write());
  }

  @Test
  void anotherLabelTakesOverAnUnusedRowButKeepsItsOwn() {
    pack.addPalette("Birch");
    pack.addRow("Oak", "wood");
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.NEW, OAK);
    pack.addRow("Birch", "wood");
    pack.addRow("Birch", "roof");
    pack.setBlocks("Birch", Rows.LABELS, "roof", Stage.NEW, MIXED);
    pack.replaceLabel("wood", "roof");
    assertEquals(List.of("roof"), pack.labels());
    assertEquals(OAK, pack.blocks("Oak", Rows.LABELS, "roof", Stage.NEW));
    assertEquals(MIXED, pack.blocks("Birch", Rows.LABELS, "roof", Stage.NEW));
  }

  @Test
  void onePaletteSaysWhatPartsTurnInto() {
    pack.addPalette("Birch");
    pack.addPalette("Onward");
    assertEquals(Optional.empty(), pack.next());
    pack.setNext("Oak", true);
    pack.setNext("Onward", true);
    pack.setFrequency("Birch", 3);
    PackDraft read = PackDraft.read(pack.write());
    assertEquals(Optional.of("Onward"), read.next());
    assertEquals(Map.of("Oak", 1, "Birch", 3), read.chances());
    assertEquals(List.of(0.25, 0.75, 0.0), read.palettes().stream().map(read::share).toList());
    pack.copyPalette("Onward", "Onward copy");
    assertEquals(List.of("Onward"), pack.palettes().stream().filter(p -> pack.share(p) == 0).toList());
    pack.copyToEveryPalette("Oak", Rows.WALLS);
    assertEquals(
        List.of(), pack.blocks("Onward", Rows.WALLS, PackDraft.FILE_COLORS.getFirst(), Stage.NEW));
    pack.setNext("Onward", false);
    assertEquals(Optional.empty(), pack.next());
  }

  @Test
  void aCopiedPaletteChangesOnItsOwn() {
    pack.setFrequency("Oak", 30);
    pack.copyPalette("Oak", "Oak copy");
    pack.setFrequency("Oak copy", 0);
    pack.setPatch("Oak copy", 4);
    assertEquals(1, pack.patch("Oak"));
    assertEquals(4, PackDraft.read(pack.write()).patch("Oak copy"));
    assertEquals(30, pack.frequency("Oak"));
    assertEquals(0, pack.frequency("Oak copy"));
    pack.removePalette("Oak");
    assertEquals(List.of("Oak copy"), pack.palettes());
  }

  @Test
  void percentsAlwaysComeTo100() {
    List<Choice> three = PackDraft.with(PackDraft.with(OAK, "stone"), "dirt");
    for (int percent : List.of(0, 1, 33, 99, 100)) {
      for (int i = 0; i < three.size(); i++) {
        List<Choice> now = PackDraft.withPercent(three, i, percent);
        assertEquals(percent, now.get(i).percent());
        assertEquals(100, now.stream().mapToInt(Choice::percent).sum());
        assertEquals(
            100, PackDraft.without(now, i).stream().mapToInt(Choice::percent).sum());
      }
    }
    assertEquals(OAK, PackDraft.withPercent(OAK, 0, 20));
    assertTrue(PackDraft.without(OAK, 0).isEmpty());
  }

  @Test
  void savingAndOpeningKeepsEverythingIncludingWhatTheEditorDoesNotKnow() {
    pack.addRow("Oak", "wood");
    pack.setBlocks("Oak", Rows.LABELS, "wood", Stage.NEW, MIXED);
    pack.setEra(Optional.of(4));
    PackDraft opened = PackDraft.read(pack.write());
    assertEquals(MIXED, opened.blocks("Oak", Rows.LABELS, "wood", Stage.NEW));
    assertEquals(Optional.of(4), opened.era());
    assertEquals(pack.write(), opened.write());

    PackDraft extra = PackDraft.read("{\"name\":\"A\",\"made by\":\"someone\"}");
    extra.addLabel("wood");
    assertTrue(extra.write().contains("someone"));
  }

  @Test
  void everyFileColorHasAWallAndWindowRow() {
    assertEquals(BuildingColors.families(), pack.rows("Oak", Rows.WALLS));
    assertEquals(BuildingColors.families(), pack.rows("Oak", Rows.WINDOWS));
  }

  @Test
  void aRenamedPackKeepsEverythingElseAndNeedsAName() {
    pack.rename("  Farms ");
    assertEquals("Farms", pack.name());
    assertEquals(List.of("wood", "roof"), pack.labels());
    assertThrows(IllegalArgumentException.class, () -> pack.rename("  "));
    assertEquals("Farms", pack.name());
  }
}
