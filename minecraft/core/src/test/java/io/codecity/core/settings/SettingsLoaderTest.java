package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.Test;

class SettingsLoaderTest {
  @Test
  void defaultsComeFromCodeCity() {
    LayoutSettings s = SettingsLoader.layoutDefaults();
    assertEquals(8, s.buildingGap());
    assertEquals(32, s.streetGap());
    assertEquals(64, s.maxFloors());
    assertEquals(0.5, s.gemRadiusFrac());
    assertEquals(8, s.gemMinRadius());
    assertEquals(
        List.of(32.0, 48.0, 80.0, 96.0, 128.0),
        s.tiers().stream().map(LayoutSettings.Tier::width).toList());
    assertEquals(
        List.of(0, 4, 8, 16, 32),
        s.tiers().stream().map(LayoutSettings.Tier::minDescendants).toList());

    PaletteSettings p = SettingsLoader.paletteDefaults();
    assertEquals(90, p.halfLifeDays());
    assertEquals(52, p.hueByExtension().get(".py"));
    assertEquals(24, p.haloWidth());
  }

  @Test
  void worldBuildingsHaveRoomForTheirDesigns() {
    LayoutSettings world = SettingsLoader.worldLayout();
    assertEquals(48, world.minWidth());
    assertEquals(128, world.maxWidth());
    assertEquals(2, world.minFloors());
    assertEquals(16, world.floorHeight());

    LayoutSettings web = SettingsLoader.layoutDefaults();
    assertEquals(web.streetGap(), world.streetGap());
    assertEquals(web.maxFloors(), world.maxFloors());
    assertEquals(web.tiers(), world.tiers());
  }

  @Test
  void missingSettingNamesItself() {
    JsonObject broken = SettingsLoader.defaults();
    broken.getAsJsonObject("STREET_LAYOUT").remove("BUILDING_GAP");
    Exception e =
        assertThrows(IllegalStateException.class, () -> SettingsLoader.layout(broken));
    assertTrue(e.getMessage().contains("STREET_LAYOUT.BUILDING_GAP"), e.getMessage());
  }
}
