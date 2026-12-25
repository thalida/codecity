package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import io.codecity.core.Fixtures;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.SettingsLoader;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BuildingColorsTest {
  private static final PaletteSettings P = SettingsLoader.paletteDefaults();
  private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

  private static FileNode edited(String ext, String modified) {
    return new FileNode(
        "f", "r/f" + ext + modified, ext, 1L, 1, false, null, modified, null, null, null);
  }

  private static FileNode editedDaysAgo(long days) {
    return edited(".py", NOW.minus(days, ChronoUnit.DAYS).toString());
  }

  private static BuildingColors colors(List<FileNode> files) {
    return new BuildingColors(files, NOW, P);
  }

  @Test
  void knownHues() {
    assertEquals(52, BuildingColors.hue(".py", P));
    assertEquals(201, BuildingColors.hue(".ts", P));
    assertEquals(145, BuildingColors.hue(".md", P));
  }

  @Test
  void unknownHueMatchesTheWeb() {
    JsonObject hues = Fixtures.json("hues");
    assertEquals(5, hues.size());
    hues.entrySet()
        .forEach(e -> assertEquals(e.getValue().getAsInt(), BuildingColors.hue(e.getKey(), P)));
  }

  @Test
  void eachHueGoesToItsClosestDye() {
    assertEquals("red", dye(0));
    assertEquals("red", dye(13));
    assertEquals("orange", dye(14));
    assertEquals("yellow", dye(52));
    assertEquals("green", dye(55));
    assertEquals("lime", dye(145));
    assertEquals("cyan", dye(168));
    assertEquals("light_blue", dye(201));
    assertEquals("blue", dye(216));
    assertEquals("purple", dye(260));
    assertEquals("magenta", dye(288));
    assertEquals("pink", dye(344));
    assertEquals("red", dye(345));
    assertEquals("red", dye(359));
  }

  private static String dye(int hue) {
    return BuildingColors.block(hue, ColorStep.VIVID)
        .replace("minecraft:", "")
        .replace("_concrete", "");
  }

  @Test
  void everyFileTypeTheWebColorsHasAMinecraftColor() {
    assertEquals(P.hueByExtension().keySet(), P.colorByExtension().keySet());
    assertEquals("yellow", P.colorByExtension().get(".py"));
    P.colorByExtension()
        .forEach(
            (type, color) ->
                assertTrue(BuildingColors.families().contains(color), type + " is " + color));
  }

  @Test
  void aFileTypeCanBeAnotherHueButNeverOneWithoutColor() {
    assertEquals("minecraft:pink_concrete", python("pink"));
    for (String dull : List.of("white", "light_gray", "gray", "black", "brown", "pnik"))
      assertEquals("minecraft:yellow_concrete", python(dull), dull);
  }

  private static String python(String color) {
    PaletteSettings own =
        new PaletteSettings(90, P.hueByExtension(), Map.of(".py", color), P.haloWidth());
    FileNode file = editedDaysAgo(0);
    BuildingColors c = new BuildingColors(List.of(file), NOW, own);
    assertEquals(c.vivid(file), c.wall(file));
    return c.wall(file);
  }

  @Test
  void anyFileTypeAtAllHasAHue() {
    for (String type :
        List.of("", ".", ".nobody-knows", ".\u6f22\u5b57", ".\ud83d\ude00", "Makefile"))
      assertTrue(BuildingColors.families().contains(BuildingColors.color(type, P)), type);
  }

  @Test
  void recencyCurve() {
    assertEquals(1.0, BuildingColors.recency(NOW.toString(), NOW, 90), 1e-9);
    assertEquals(
        0.5, BuildingColors.recency(NOW.minus(90, ChronoUnit.DAYS).toString(), NOW, 90), 1e-9);
    assertEquals(
        1.0, BuildingColors.recency(NOW.plus(9, ChronoUnit.DAYS).toString(), NOW, 90), 1e-9);
    assertEquals(0.5, BuildingColors.recency(null, NOW, 90));
    assertEquals(0.5, BuildingColors.recency("yesterday-ish", NOW, 90));
  }

  @Test
  void sameBurstSameStep() {
    // On their own these two fall either side of the muted-to-faded line.
    double line = 0.25;
    long justMuted = 268;
    long justFaded = 272;
    assertEquals(true, 1 / (1 + justMuted / 90.0) > line && 1 / (1 + justFaded / 90.0) < line);
    FileNode a = editedDaysAgo(justMuted);
    FileNode b = editedDaysAgo(justFaded);
    BuildingColors c = colors(List.of(a, b, editedDaysAgo(2)));
    assertEquals(c.step(a), c.step(b));
  }

  @Test
  void stepsFollowTheGroupAverage() {
    assertEquals(ColorStep.VIVID, ColorStep.of(0.6));
    assertEquals(ColorStep.MUTED, ColorStep.of(0.59));
    assertEquals(ColorStep.MUTED, ColorStep.of(0.25));
    assertEquals(ColorStep.FADED, ColorStep.of(0.24));

    List<FileNode> files = new ArrayList<>();
    for (int i = 0; i < 9; i++) files.add(editedDaysAgo(0));
    FileNode old = editedDaysAgo(4_000);
    files.add(old);
    BuildingColors c = colors(files);
    assertEquals(ColorStep.VIVID, c.step(files.getFirst()));
    assertEquals(ColorStep.FADED, c.step(old));
    assertEquals("minecraft:yellow_concrete", c.wall(files.getFirst()));
    assertEquals("minecraft:yellow_terracotta", c.wall(old));
    assertEquals("minecraft:yellow_concrete", c.vivid(old));
  }

  @Test
  void missingDateIsMuted() {
    FileNode undated = edited(".py", null);
    assertEquals(ColorStep.MUTED, colors(List.of(undated, editedDaysAgo(0))).step(undated));
    assertEquals(ColorStep.MUTED, colors(List.of(undated)).step(undated));
  }

  @Test
  void wallsAreOnlyConcreteWoolOrTerracotta() {
    Set<String> seen = new HashSet<>();
    for (int hue = 0; hue < 360; hue++) {
      String dye = dye(hue);
      assertEquals("minecraft:" + dye + "_concrete", BuildingColors.block(hue, ColorStep.VIVID));
      assertEquals("minecraft:" + dye + "_wool", BuildingColors.block(hue, ColorStep.MUTED));
      assertEquals("minecraft:" + dye + "_terracotta", BuildingColors.block(hue, ColorStep.FADED));
      seen.add(dye);
    }
    assertEquals(11, seen.size());
  }
}
