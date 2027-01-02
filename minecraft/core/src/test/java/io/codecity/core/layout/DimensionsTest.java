package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.codecity.core.Fixtures;
import io.codecity.core.Scans;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.Kind;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.MediaKind;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.ValueSource;

class DimensionsTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

  private static final LayoutSettings S = SettingsLoader.layoutDefaults();
  private static final RangeStat LINES = new RangeStat(10, 1000);
  private static final RangeStat BYTES = new RangeStat(100, 50_000);

  /** The building of a file in a repo whose files go from and to these sizes. */
  private static BuildingSize size(FileNode f, RangeStat lines, RangeStat bytes) {
    Manifest m = Scans.of(null, List.of(f), List.of());
    Manifest web = new Manifest(m.tree(), lines, bytes, null, List.of(), List.of());
    return new Dimensions(Fixtures.facts(m), S, web).of(f.path());
  }

  private static BuildingSize size(Long size, Integer lines) {
    return size(Scans.file("f.c", size, lines), LINES, BYTES);
  }

  private static BuildingSize media(Integer w, Integer h) {
    return size(Scans.binary("f.png", MediaKind.IMAGE, w, h), LINES, BYTES);
  }

  @Test
  void hundredLinesInAThousandLineRepo() {
    BuildingSize b = size(1000L, 100);
    assertEquals(12, b.floors());
    assertEquals(192, b.h());
  }

  @Test
  void sameSizeRepoUsesMinimums() {
    RangeStat same = new RangeStat(500, 500);
    BuildingSize b = size(Scans.file("f.c", 500L, 500), same, same);
    assertEquals(new BuildingSize(16, 16, 16, 1), b);
  }

  /** From its own smallest file to its own biggest, whatever those are. */
  @ParameterizedTest
  @ValueSource(strings = {"weighted-200", "nested-600", "weighted-2000"})
  void aRepoUsesEverySizeThereIs(String name) {
    Manifest m = Fixtures.manifest(name);
    LayoutSettings world = SettingsLoader.worldLayout();
    Facts facts = Fixtures.facts(m);
    Dimensions sizes = new Dimensions(facts, world, null);
    List<BuildingSize> all =
        facts.files().values().stream()
            .filter(f -> f.kind() == Kind.TEXT)
            .map(f -> sizes.of(f.path()))
            .toList();
    assertTrue(all.stream().allMatch(b -> b.w() >= world.minWidth() && b.w() <= world.maxWidth()));
    assertTrue(all.stream().allMatch(b -> b.floors() >= 1 && b.floors() <= world.maxFloors()));
    assertTrue(all.stream().anyMatch(b -> b.floors() == world.maxFloors()), "none is the tallest");
    assertTrue(all.stream().anyMatch(b -> b.floors() <= 2), "none is low");
  }

  @Test
  void unknownSizeIsNotEmpty() {
    BuildingSize b = size(null, null);
    assertTrue(b.floors() >= 1);
    assertEquals(16, b.w());
    // In a city it is as wide as what is in the middle, and not the smallest there is.
    LayoutSettings world = SettingsLoader.worldLayout();
    Manifest m =
        Scans.of(
            null,
            List.of(
                Scans.file("big", 9000L, 900), Scans.file("small", 1L, 1),
                Scans.file("unknown", null, null)),
            List.of());
    BuildingSize city = new Dimensions(Fixtures.facts(m), world, null).of("unknown");
    assertEquals((world.minWidth() + world.maxWidth()) / 2, city.w(), 1 / world.stepsPerUnit());
    assertEquals(
        Math.round(world.dataHeightRatio() * city.w() / world.floorHeight()), city.floors());
  }

  @Test
  void emptyFileIsASlab() {
    BuildingSize b = size(0L, 0);
    assertEquals(0, b.floors());
    assertEquals(0.8, b.h());
  }

  @Test
  void mediaFollowsItsShape() {
    double w = media(1, 1).w();
    assertEquals(Math.round(w * 0.4 / 16), media(9999, 1).floors());
    assertEquals(Math.round(w * 2.5 / 16), media(1, 9999).floors());
    assertEquals(Math.round(w / 16), media(0, 0).floors());
    assertEquals(Math.round(w / 16), media(null, null).floors());
  }

  @Test
  void widerStreetsForBiggerFolders() {
    int[][] expected = {{0, 32}, {3, 32}, {4, 48}, {8, 80}, {16, 96}, {31, 96}, {32, 128}, {9999, 128}};
    for (int[] e : expected) {
      DirNode dir = new DirNode("d", ".", List.of(), e[0], 0);
      Manifest m = new Manifest(dir, LINES, BYTES, null, List.of(), List.of());
      assertEquals(e[1], new Dimensions(Fixtures.facts(m), S, m).streetWidth(dir));
    }
  }

  /** A side street is never wider than the street it comes off. */
  @ParameterizedTest
  @ValueSource(strings = {"edge-files", "names", "weighted-200", "nested-600"})
  void streetsNarrowOnTheWayOut(String name) {
    Manifest m = Fixtures.manifest(name);
    LayoutSettings world = SettingsLoader.worldLayout();
    Facts facts = Fixtures.facts(m);
    Dimensions sizes = new Dimensions(facts, world, null);
    var streets = LayoutEngine.layout(m, facts, world, null, dir -> 0).streets();
    for (PlacedStreet s : streets) {
      assertTrue(s.width() >= sizes.streetWidth(s.dir()), s.dir().path());
      if (s.root()) continue;
      String up = RepoPath.above(s.dir().path());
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
    Facts facts = Fixtures.facts(m);
    Dimensions sizes = new Dimensions(facts, S, m);
    JsonArray expected = json.getAsJsonObject("plain").getAsJsonArray("buildings");
    assertEquals(facts.files().size(), expected.size());
    for (JsonElement row : expected) {
      JsonArray r = row.getAsJsonArray();
      String path = r.get(0).getAsString();
      BuildingSize b = sizes.of(path);
      assertEquals(r.get(3).getAsDouble(), b.w(), 1e-4, path + " width");
      assertEquals(r.get(4).getAsDouble(), b.d(), 1e-4, path + " depth");
      assertEquals(r.get(5).getAsDouble(), b.h(), 1e-4, path + " height");
      assertEquals(r.get(6).getAsInt(), b.floors(), path + " floors");
    }
  }
}
