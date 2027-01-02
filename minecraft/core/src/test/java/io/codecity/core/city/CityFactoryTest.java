package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.StartArea;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

public class CityFactoryTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

  static final RepoAddress REPO = new RepoAddress("https://github.com/a/b", null);

  public static City city(String parityCase) {
    return city(Fixtures.manifest(parityCase));
  }

  public static City city(Manifest m) {
    return city(m, SettingsLoader.layoutDefaults());
  }

  private static City city(Manifest m, LayoutSettings settings) {
    return CityFactory.build(
        REPO,
        m,
        settings,
        Fixtures.START,
        SettingsLoader.paletteDefaults(), SettingsLoader.trees(),
        Styles.NONE);
  }

  private static CityBuilding building(City c, String path) {
    return c.buildings().stream().filter(b -> b.path().equals(path)).findFirst().orElseThrow();
  }

  @Test
  void thePlazaIsAsBigAsItsSettings() {
    City c =
        CityFactory.build(
            REPO,
            Fixtures.manifest("weighted-200"),
            SettingsLoader.worldLayout(),
            new StartArea(100, 112),
            SettingsLoader.paletteDefaults(), SettingsLoader.trees(),
        Styles.NONE);
    assertEquals(new BlockRect(-12, 0, 13, 28), c.plaza());
    BlockRect main =
        c.streets().stream().filter(CityStreet::root).findFirst().orElseThrow().base();
    assertEquals(main.minX() + main.maxX(), c.plaza().minX() + c.plaza().maxX(), "off center");
    assertEquals(0, main.maxZ(), "it runs north from the plaza");
    assertTrue(main.minZ() < 0);
  }

  @Test
  void eachStreetCountsItsOwnFilesAndTheirRecentWork() throws Exception {
    // Day 20000 is 2024-10-04.
    String scan =
        """
        {"scanned_at": "2024-10-04T00:00:00Z", "tree": {"name": "r", "path": "r", "type": "directory",
          "children": [%s, {"name": "a", "path": "r/a", "type": "directory", "children": [%s, %s]}]}}"""
            .formatted(file("r/one", "100"), file("r/a/two", "19999, 19985, 100"),
                file("r/a/three", "19990"));
    City c = city(ManifestParser.parse(new StringReader(scan)));
    CityStreet main = c.streets().stream().filter(CityStreet::root).findFirst().orElseThrow();
    CityStreet side = c.streets().stream().filter(s -> !s.root()).findFirst().orElseThrow();
    assertEquals(List.of(1, 0), List.of(main.files(), main.lately()));
    assertEquals(List.of(2, 3), List.of(side.files(), side.lately()));
  }

  private static String file(String path, String days) {
    return """
        {"name": "%s", "path": "%s", "type": "file", "extension": ".c", "size": 10, "lines": 5,
         "edits": 1, "worked_on": [%s]}"""
        .formatted(path.substring(path.lastIndexOf('/') + 1), path, days);
  }

  /** Git dates a moved file like a new one, and its card would say so while it looks worn. */
  @Test
  void aMovedFileKeepsTheDaysItWasWorkedOn() throws Exception {
    String scan =
        """
        {"scanned_at": "2024-10-04T00:00:00Z", "tree": {"name": "r", "path": "r", "type": "directory",
          "children": [{"name": "a.c", "path": "r/a.c", "type": "file", "extension": ".c", "size": 10,
            "lines": 5, "edits": 2, "created": "2024-10-03T00:00:00Z",
            "modified": "2024-10-03T00:00:00Z", "worked_on": [15000, 14000]}]}}""";
    CityBuilding moved = city(ManifestParser.parse(new StringReader(scan))).buildings().getFirst();
    assertEquals(15000, moved.facts().edited());
    assertEquals(14000, moved.facts().created());
    assertEquals(WearWords.OLD, WearWords.of(moved.age()));
  }

  /** A scan only has the last two parts of a longer address. */
  @Test
  void theMainStreetIsNamedLikeTheCity() throws Exception {
    RepoAddress nested = RepoAddress.parse("https://gitlab.com/group/sub/repo", null);
    City c =
        CityFactory.build(
            nested, Fixtures.manifest("edge-files"), SettingsLoader.worldLayout(), Fixtures.START,
            SettingsLoader.paletteDefaults(), SettingsLoader.trees(), Styles.NONE);
    CityStreet main = c.streets().stream().filter(CityStreet::root).findFirst().orElseThrow();
    assertEquals(c.name(), main.name());
    assertEquals("group/sub/repo", main.name());
  }

  @Test
  void eachBuildingKnowsItsFilesIcon() {
    City c = city("edge-files");
    assertEquals("c", building(c, "root/unmeasured.c").icon());
    assertEquals("image", building(c, "root/photo.png").icon());
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void neighboursNeverOverlap(String name) {
    checkOverlaps(city(name));
  }

  /** Minecraft's settings leave no room between lots, so rounding to blocks mustn't cost any. */
  @ParameterizedTest
  @FieldSource("CASES")
  void neighboursNeverOverlapInMinecraft(String name) {
    checkOverlaps(city(Fixtures.manifest(name), SettingsLoader.worldLayout()));
  }

  private static void checkOverlaps(City c) {
    Map<Long, String> taken = new HashMap<>();
    for (CityBuilding b : c.buildings()) {
      for (int x = b.base().minX(); x < b.base().maxX(); x++) {
        for (int z = b.base().minZ(); z < b.base().maxZ(); z++) {
          String other = taken.put(((long) x << 32) ^ (z & 0xffffffffL), b.path());
          assertEquals(null, other, b.path() + " overlaps");
        }
      }
    }
    for (CityStreet s : c.streets()) {
      for (int x = s.base().minX(); x < s.base().maxX(); x++) {
        for (int z = s.base().minZ(); z < s.base().maxZ(); z++) {
          String other = taken.get(((long) x << 32) ^ (z & 0xffffffffL));
          assertEquals(null, other, s.path() + " runs through a building");
        }
      }
    }
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void everyBuildingIsAtLeastFourWide(String name) {
    for (CityBuilding b : city(name).buildings()) {
      assertTrue(b.base().maxX() - b.base().minX() >= 4, b.path());
      assertTrue(b.base().maxZ() - b.base().minZ() >= 4, b.path());
    }
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void nothingStandsOnThePlaza(String name) {
    City c = city(name);
    assertEquals(new BlockRect(-24, 0, 24, 56), c.plaza());
    c.buildings().forEach(b -> assertFalse(b.base().overlaps(c.plaza()), b.path()));
    c.streets().forEach(s -> assertFalse(s.base().overlaps(c.plaza()), s.path()));
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void boundsHoldEverything(String name) {
    City c = city(name);
    assertEquals(c.bounds(), c.bounds().union(c.plaza()));
    c.buildings().forEach(b -> assertEquals(c.bounds(), c.bounds().union(b.base())));
    c.streets().forEach(s -> assertEquals(c.bounds(), c.bounds().union(s.base())));
  }

  @Test
  void heightsInBlocks() {
    // 1:1 pictures are one width tall: 28 blocks of width gives 7 floors of 4.
    CityBuilding b = building(city("edge-files"), "root/unsized.webp");
    int width = b.base().maxX() - b.base().minX();
    assertEquals(0, b.height() % 4);
    assertTrue(Math.abs(b.height() - width) <= 2, b.height() + " tall, " + width + " wide");
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void plotsAreSquareInMinecraft(String name) {
    for (CityBuilding b : city(Fixtures.manifest(name), SettingsLoader.worldLayout()).buildings()) {
      BlockRect r = b.base();
      assertEquals(r.maxX() - r.minX(), r.maxZ() - r.minZ(), b.path());
    }
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void everyDoorIsOnItsStreet(String name) {
    City c = city(Fixtures.manifest(name), SettingsLoader.worldLayout());
    for (CityBuilding b : c.buildings()) {
      BlockRect r = b.base();
      BlockRect step =
          switch (b.door()) {
            case NORTH -> new BlockRect(r.minX(), r.minZ() - 1, r.maxX(), r.minZ());
            case SOUTH -> new BlockRect(r.minX(), r.maxZ(), r.maxX(), r.maxZ() + 1);
            case WEST -> new BlockRect(r.minX() - 1, r.minZ(), r.minX(), r.maxZ());
            case EAST -> new BlockRect(r.maxX(), r.minZ(), r.maxX() + 1, r.maxZ());
          };
      assertTrue(c.streets().stream().anyMatch(s -> s.base().overlaps(step)), b.path());
    }
  }

  @Test
  void emptyFilesAreLots() {
    City c = city("edge-files");
    CityBuilding empty = building(c, "root/empty.txt");
    assertTrue(empty.lot());
    assertEquals(0, empty.height());
    CityBuilding unknown = building(c, "root/unmeasured.c");
    assertFalse(unknown.lot());
    assertTrue(unknown.height() >= 4);
  }

  @Test
  void depthCountsFolders() {
    City c = city("names");
    for (CityStreet s : c.streets()) {
      assertEquals(s.root() ? 0 : 1, s.depth(), s.path());
    }
    assertEquals("a/b", c.name());
  }

  @Test
  void worksWithoutAScanDate() {
    assertEquals(null, Fixtures.manifest("one-file").scannedAt());
    assertEquals("minecraft:", building(city("one-file"), "root/f00000.c").wall().substring(0, 10));
  }
}
