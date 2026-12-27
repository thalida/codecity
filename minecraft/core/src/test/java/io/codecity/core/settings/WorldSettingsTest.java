package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.WorldSettings.Field;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WorldSettingsTest {
  private static final Field AURORA = field("AURORA_INTENSITY");
  private static final Field WIDEST = field("MAX_WIDTH");
  private static final Field NARROWEST = field("MIN_WIDTH");

  private final WorldSettings settings = WorldSettings.read("{}");

  private static Field field(String group, String key) {
    return new Field(group, key);
  }

  private static Field field(String key) {
    return WorldSettings.fields().stream()
        .filter(f -> f.key().equals(key))
        .findFirst()
        .orElseThrow();
  }

  @AfterEach
  void putBack() {
    SettingsLoader.use(SettingsLoader.minecraft());
  }

  @Test
  void everySettingSaysWhatItIs() {
    var titles = new java.util.HashSet<String>();
    for (Field f : WorldSettings.fields()) {
      assertTrue(titles.add(f.title()), "two settings are called " + f.title());
      assertFalse(f.title().isBlank());
      assertFalse(f.tip().isBlank());
      assertFalse(settings.isChanged(f), f.key());
    }
  }

  @Test
  void aChangeIsUsedAndKept() {
    settings.set(AURORA, 0.1);
    settings.use();
    assertEquals(0.1, SettingsLoader.worldSky().aurora());
    assertTrue(WorldSettings.read(settings.write()).isChanged(AURORA));
  }

  @Test
  void iconsAreMinecraftsOwnSettings() {
    assertTrue(SettingsLoader.iconSize() > 0);
    settings.set(field("SIZE"), 12);
    settings.set(field("HEIGHT"), 3);
    settings.set(field("BADGE"), 0.5);
    settings.use();
    assertEquals(12, SettingsLoader.iconSize());
    assertEquals(3, SettingsLoader.iconHeight());
    assertEquals(0.5, SettingsLoader.badgeDarkness());
    settings.set(field("COLOR"), 0.25);
    settings.set(field("MOST"), 15);
    settings.use();
    assertEquals(0.25, SettingsLoader.iconColor());
    assertEquals(15, SettingsLoader.mostIcons());
    settings.set(field("SHOWN"), false);
    settings.use();
    assertEquals(0, SettingsLoader.iconSize());
  }

  @Test
  void theNightAndItsFogCanBeSet() {
    settings.set(field("BRIGHTNESS"), 0.4);
    settings.set(field("FOG_COLOR"), "#102030");
    settings.set(field("FOG_INTENSITY"), 0.7);
    settings.use();
    assertEquals(0.4, SettingsLoader.nightBrightness());
    assertEquals(new FogSettings(0x102030, 0.7), SettingsLoader.worldFog());
  }

  @Test
  void streetNamesHaveTheirOwnLimit() {
    settings.set(field("STREET_NAMES", "MOST"), 70);
    settings.set(field("LABEL_STROKE"), "#102030");
    settings.use();
    assertEquals(70, SettingsLoader.mostStreetNames());
    assertEquals(40, SettingsLoader.mostIcons());
    assertEquals(0x102030, SettingsLoader.streetNameOutline());
    settings.set(field("STREET_NAMES", "SHOWN"), false);
    settings.use();
    assertEquals(0, SettingsLoader.mostStreetNames());
  }

  /** Whatever the web app writes, the editor has to be able to show it and take it back. */
  @Test
  void everyColorCanBeTypedBackIn() {
    for (Field f : WorldSettings.fields())
      if (f.kind().equals("color")) settings.set(f, f.start().getAsString());
  }

  @Test
  void theDarkGroundIsMeasuredInBlocks() {
    assertEquals(0, SettingsLoader.worldHalo());
    settings.set(field("ENABLED"), true);
    settings.set(field("HALO_WIDTH"), 32);
    settings.use();
    assertEquals(8, SettingsLoader.worldHalo());
  }

  @Test
  void whatIsTurnedOffIsGone() {
    settings.set(field("AURORA_ENABLED"), false);
    settings.set(field("STARS_ENABLED"), false);
    settings.set(field("FOG_ENABLED"), false);
    settings.use();
    assertEquals(0, SettingsLoader.worldSky().aurora());
    assertEquals(0, SettingsLoader.worldSky().stars());
    assertEquals(0, SettingsLoader.worldFog().strength());
  }

  @Test
  void puttingItBackLeavesNothingBehind() {
    String untouched = settings.write();
    settings.set(AURORA, 0.1);
    settings.reset(AURORA);
    assertEquals(untouched, settings.write());
    settings.undo();
    assertTrue(settings.isChanged(AURORA));
    settings.undo();
    assertFalse(settings.canUndo());
    settings.redo();
    assertTrue(settings.isChanged(AURORA));
  }

  @Test
  void whatCannotWorkIsRefused() {
    assertThrows(IllegalArgumentException.class, () -> settings.set(AURORA, -1));
    assertThrows(IllegalArgumentException.class, () -> settings.set(AURORA, Double.NaN));
    assertThrows(IllegalArgumentException.class, () -> settings.set(field("SKY_COLOR"), "blue"));
    settings.set(WIDEST, 60);
    assertThrows(IllegalArgumentException.class, () -> settings.set(NARROWEST, 61));
    assertFalse(settings.isChanged(NARROWEST));
  }

  @Test
  void eachStreetWidthCanChange() {
    Field streets = field("TIERS");
    settings.use();
    double narrowest = SettingsLoader.worldLayout().tiers().getFirst().width();
    settings.setWidth(streets, 1, 52);
    settings.use();
    assertEquals(52, SettingsLoader.worldLayout().tiers().get(1).width());
    assertEquals(narrowest, SettingsLoader.worldLayout().tiers().getFirst().width());
  }
}
