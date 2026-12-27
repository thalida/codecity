package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import io.codecity.core.render.BlockGrid;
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
  }

  @Test
  void worldBuildingsHaveRoomForTheirDesigns() {
    LayoutSettings world = SettingsLoader.worldLayout();
    assertEquals(112, world.minWidth());
    assertEquals(136, world.maxWidth());
    assertEquals(1, world.minFloors());
    assertEquals(32, world.maxFloors());
    assertEquals(16, world.floorHeight());

    LayoutSettings web = SettingsLoader.layoutDefaults();
    assertEquals(web.streetGap(), world.streetGap());
  }

  @Test
  void worldStreetsAreNarrowerButStillShowWhichFoldersAreBig() {
    var web = SettingsLoader.layoutDefaults().tiers();
    var world = SettingsLoader.worldLayout().tiers();
    assertEquals(web.size(), world.size());
    for (int i = 0; i < web.size(); i++) {
      assertEquals(web.get(i).minDescendants(), world.get(i).minDescendants());
      assertTrue(world.get(i).width() < web.get(i).width());
      assertEquals(0, world.get(i).width() % BlockGrid.UNITS_PER_BLOCK, "part of a block");
      if (i > 0) assertTrue(world.get(i).width() > world.get(i - 1).width());
    }
  }

  @Test
  void missingSettingNamesItself() {
    JsonObject broken = SettingsLoader.defaults();
    broken.getAsJsonObject("STREET_LAYOUT").remove("BUILDING_GAP");
    Exception e =
        assertThrows(IllegalStateException.class, () -> SettingsLoader.worldLayout(broken));
    assertTrue(e.getMessage().contains("STREET_LAYOUT.BUILDING_GAP"), e.getMessage());
  }
}
