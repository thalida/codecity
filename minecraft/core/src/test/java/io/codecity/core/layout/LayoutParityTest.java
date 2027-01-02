package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.abort;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.Fixtures;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The Java layout must land everything where the web app does. */
class LayoutParityTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

  private static final LayoutSettings S = SettingsLoader.layoutDefaults();

  @ParameterizedTest
  @FieldSource("CASES")
  void matchesTheWebApp(String name) {
    compare(Fixtures.json(name));
  }

  @ParameterizedTest
  @ValueSource(strings = {"t-10k", "t-30k"})
  void matchesTheWebAppAtScale(String name) throws IOException {
    Path file = Path.of(System.getProperty("codecity.largeCities"), name + ".json");
    if (!Files.exists(file)) {
      String message = file + " is missing; run `just mc-export`";
      if (System.getenv("CI") != null) fail(message);
      abort(message);
    }
    compare(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
  }

  @Test
  void topFoldersJoinTheMainStreet() {
    // Real scans call the root ".", which no exported case does.
    FileNode f = new FileNode("a.c", "src/a.c", ".c", 9L, 9, false, null, null, null, null, List.of(), null, null, null);
    DirNode src = new DirNode("src", "src", List.of(f), 1, 1);
    DirNode root = new DirNode("repo", ".", List.of(src), 2, 1);
    Manifest m = new Manifest(root, new RangeStat(9, 9), new RangeStat(9, 9), null, List.of(), List.of());
    PlacedStreet side = LayoutEngine.asOnTheWeb(m, Fixtures.facts(m), S, Fixtures.START).streets().getFirst();
    assertEquals("src", side.dir().path());
    // Side 0 is north of the main street, so the southern end joins it.
    assertEquals(PlacedStreet.JoinEnd.HIGH, side.join());
  }

  private static void compare(JsonObject expected) {
    Manifest m = Fixtures.manifest(expected);
    compare(m, null, expected.getAsJsonObject("plain"), "plain");
    compare(m, Fixtures.START, expected.getAsJsonObject("reserved"), "reserved");
  }

  private static void compare(Manifest m, StartArea reserved, JsonObject expected, String variant) {
    CityLayout actual =
        assertTimeout(
            Duration.ofSeconds(20),
            () -> LayoutEngine.asOnTheWeb(m, Fixtures.facts(m), S, reserved));

    JsonArray buildings = expected.getAsJsonArray("buildings");
    assertEquals(buildings.size(), actual.buildings().size(), variant + " building count");
    for (int i = 0; i < buildings.size(); i++) {
      JsonArray e = buildings.get(i).getAsJsonArray();
      PlacedBuilding b = actual.buildings().get(i);
      String at = variant + " building " + i + " ";
      assertEquals(e.get(0).getAsString(), b.file().path(), at + "path");
      at += b.file().path() + " ";
      near(e, 1, b.x(), at + "x");
      near(e, 2, b.y(), at + "y");
      near(e, 3, b.w(), at + "w");
      near(e, 4, b.d(), at + "d");
      near(e, 5, b.h(), at + "h");
      assertEquals(e.get(6).getAsInt(), b.floors(), at + "floors");
      Facing door =
          switch (e.get(7).getAsString()) {
            case "n" -> Facing.NORTH;
            case "s" -> Facing.SOUTH;
            case "e" -> Facing.EAST;
            case "w" -> Facing.WEST;
            default -> throw new IllegalStateException(e.toString());
          };
      assertEquals(door, b.door(), at + "door");
    }

    JsonArray streets = expected.getAsJsonArray("streets");
    assertEquals(streets.size(), actual.streets().size(), variant + " street count");
    for (int i = 0; i < streets.size(); i++) {
      JsonArray e = streets.get(i).getAsJsonArray();
      PlacedStreet s = actual.streets().get(i);
      String at = variant + " street " + i + " ";
      assertEquals(e.get(0).getAsString(), s.dir().path(), at + "path");
      at += s.dir().path() + " ";
      near(e, 1, s.x(), at + "x");
      near(e, 2, s.y(), at + "y");
      near(e, 3, s.length(), at + "length");
      near(e, 4, s.width(), at + "width");
      assertEquals(e.get(5).getAsString(), s.axis().name().toLowerCase(), at + "axis");
      assertEquals(e.get(6).getAsBoolean(), s.root(), at + "root");
      String join = e.get(7).isJsonNull() ? "none" : e.get(7).getAsString();
      assertEquals(join, s.join().name().toLowerCase(), at + "join");
    }
    assertTrue(actual.streets().getLast().root(), "the main street comes last");
  }

  private static void near(JsonArray expected, int column, double actual, String what) {
    assertEquals(expected.get(column).getAsDouble(), actual, 1e-4, what);
  }
}
