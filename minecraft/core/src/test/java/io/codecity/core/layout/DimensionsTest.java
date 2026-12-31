package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.codecity.core.Fixtures;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.MediaKind;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.FieldSource;

class DimensionsTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

  private static final LayoutSettings S = SettingsLoader.layoutDefaults();
  private static final RangeStat LINES = new RangeStat(10, 1000);
  private static final RangeStat BYTES = new RangeStat(100, 50_000);

  private static FileNode file(Long size, Integer lines) {
    return new FileNode("f", "r/f", ".c", size, lines, false, null, null, null, null, List.of(), null, null, null);
  }

  private static FileNode media(Integer w, Integer h) {
    return new FileNode(
        "f", "r/f", ".png", 50_000L, 0, true, null, null, null, null, List.of(), MediaKind.IMAGE, w, h);
  }

  @Test
  void hundredLinesInAThousandLineRepo() {
    BuildingSize b = Dimensions.of(file(1000L, 100), LINES, BYTES, S);
    assertEquals(12, b.floors());
    assertEquals(192, b.h());
  }

  @Test
  void sameSizeRepoUsesMinimums() {
    RangeStat same = new RangeStat(500, 500);
    BuildingSize b = Dimensions.of(file(500L, 500), same, same, S);
    assertEquals(new BuildingSize(16, 16, 16, 1), b);
  }

  @Test
  void smallFilesGetTheSmallestBuilding() {
    LayoutSettings world = SettingsLoader.worldLayout();
    BuildingSize tiny = Dimensions.of(file(127L, 6), LINES, BYTES, world);
    assertEquals(world.minWidth(), tiny.w());
    assertEquals(world.minFloors(), tiny.floors());
    assertTrue(Dimensions.of(file(3000L, 90), LINES, BYTES, world).w() > world.minWidth());
  }

  @Test
  void aFileIsAsBigInEveryCity() {
    LayoutSettings world = SettingsLoader.worldLayout();
    RangeStat other = new RangeStat(1, 9_000_000);
    assertEquals(
        Dimensions.of(file(3000L, 90), LINES, BYTES, world),
        Dimensions.of(file(3000L, 90), other, other, world));
  }

  @Test
  void unknownSizeIsNotEmpty() {
    BuildingSize b = Dimensions.of(file(null, null), LINES, BYTES, S);
    assertTrue(b.floors() >= 1);
    assertEquals(16, b.w());
  }

  @Test
  void emptyFileIsASlab() {
    BuildingSize b = Dimensions.of(file(0L, 0), LINES, BYTES, S);
    assertEquals(0, b.floors());
    assertEquals(0.8, b.h());
  }

  @Test
  void mediaFollowsItsShape() {
    double w = Dimensions.of(media(1, 1), LINES, BYTES, S).w();
    assertEquals(Math.round(w * 0.4 / 16), Dimensions.of(media(9999, 1), LINES, BYTES, S).floors());
    assertEquals(Math.round(w * 2.5 / 16), Dimensions.of(media(1, 9999), LINES, BYTES, S).floors());
    assertEquals(Math.round(w / 16), Dimensions.of(media(0, 0), LINES, BYTES, S).floors());
    assertEquals(Math.round(w / 16), Dimensions.of(media(null, null), LINES, BYTES, S).floors());
  }

  @Test
  void widerStreetsForBiggerFolders() {
    int[][] expected = {{0, 32}, {3, 32}, {4, 48}, {8, 80}, {16, 96}, {31, 96}, {32, 128}, {9999, 128}};
    for (int[] e : expected) {
      assertEquals(e[1], Dimensions.streetWidth(new DirNode("d", "d", List.of(), e[0], 0), S));
    }
  }

  @Test
  void widerStreetsForBiggerBuildings() {
    LayoutSettings world = SettingsLoader.worldLayout();
    double small = Dimensions.streetWidth(new double[] {world.minWidth()}, world);
    double big = Dimensions.streetWidth(new double[] {world.maxWidth(), world.maxWidth()}, world);
    double mixed =
        Dimensions.streetWidth(
            new double[] {world.maxWidth(), world.minWidth(), world.minWidth()}, world);
    assertEquals(world.tiers().getFirst().width(), small);
    assertTrue(small < mixed && mixed <= big, small + ", " + mixed + ", " + big);
  }

  /** A side street is never wider than the street it comes off. */
  @ParameterizedTest
  @ValueSource(strings = {"edge-files", "names", "weighted-200", "nested-600"})
  void streetsNarrowOnTheWayOut(String name) {
    LayoutSettings world = SettingsLoader.worldLayout();
    var streets = LayoutEngine.layout(Fixtures.manifest(name), world, null).streets();
    for (PlacedStreet s : streets) {
      assertTrue(s.width() >= Dimensions.streetWidth(s.dir(), world), s.dir().path());
      if (s.root()) continue;
      String up = LayoutEngine.parentPath(s.dir().path());
      PlacedStreet parent =
          streets.stream()
              .filter(p -> p.dir().path().equals(up))
              .findFirst()
              .orElse(streets.getLast());
      assertTrue(parent.width() >= s.width(), s.dir().path());
    }
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void matchesEveryExportedBuilding(String parityCase) {
    JsonObject json = Fixtures.json(parityCase);
    Manifest m = Fixtures.manifest(json);
    Map<String, FileNode> files = new HashMap<>();
    collect(m.tree(), files);
    JsonArray expected = json.getAsJsonObject("plain").getAsJsonArray("buildings");
    assertEquals(files.size(), expected.size());
    for (JsonElement row : expected) {
      JsonArray r = row.getAsJsonArray();
      String path = r.get(0).getAsString();
      BuildingSize b = Dimensions.of(files.get(path), m.lines(), m.bytes(), S);
      assertEquals(r.get(3).getAsDouble(), b.w(), 1e-4, path + " width");
      assertEquals(r.get(4).getAsDouble(), b.d(), 1e-4, path + " depth");
      assertEquals(r.get(5).getAsDouble(), b.h(), 1e-4, path + " height");
      assertEquals(r.get(6).getAsInt(), b.floors(), path + " floors");
    }
  }

  private static void collect(DirNode dir, Map<String, FileNode> out) {
    for (TreeNode child : dir.children()) {
      switch (child) {
        case FileNode f -> out.put(f.path(), f);
        case DirNode d -> collect(d, out);
      }
    }
  }
}
