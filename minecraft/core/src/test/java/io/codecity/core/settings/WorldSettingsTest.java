package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.WorldSettings.Field;
import java.util.List;
import java.util.stream.IntStream;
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
    settings.set(field("FILE_ICONS", "SIZE"), 12);
    settings.set(field("FILE_ICONS", "HEIGHT"), 3);
    settings.set(field("BADGE"), 0.5);
    settings.use();
    assertEquals(12, SettingsLoader.iconSize());
    assertEquals(3, SettingsLoader.iconHeight());
    assertEquals(0.5, SettingsLoader.badgeDarkness());
    settings.set(field("COLOR"), 0.25);
    settings.set(field("FILE_ICONS", "MOST"), 15);
    settings.use();
    assertEquals(0.25, SettingsLoader.iconColor());
    assertEquals(15, SettingsLoader.mostIcons());
    settings.set(field("FILE_ICONS", "SHOWN"), false);
    settings.use();
    assertEquals(0, SettingsLoader.iconSize());
  }

  @Test
  void doorLabelsHaveTheirOwnSettings() {
    settings.set(field("DOOR_LABELS", "MOST"), 5);
    settings.use();
    assertEquals(40, SettingsLoader.mostIcons());
    assertEquals(5, SettingsLoader.doorLabels().most());
    assertTrue(SettingsLoader.doorLabels().nameSize() > 0);
    settings.set(field("DOOR_LABELS", "SHOWN"), false);
    settings.use();
    assertEquals(0, SettingsLoader.doorLabels().nameSize());
    assertEquals(0, SettingsLoader.doorLabels().iconSize());
  }

  @Test
  void theFewSparklesWithoutAnAllayAreSpreadOut() {
    settings.set(field("ALLAYS", "LEFT"), 24);
    for (int few : new int[] {0, 1, 4, 24, 60}) {
      settings.set(field("ALLAYS", "LEFT_AWAY"), few);
      settings.use();
      AllayLook look = SettingsLoader.allays();
      List<Integer> stay = IntStream.range(0, 24).filter(look::stays).boxed().toList();
      assertEquals(Math.min(few, 24), stay.size());
      for (int i = 1; i < stay.size(); i++)
        assertEquals(24 / stay.size(), stay.get(i) - stay.get(i - 1));
    }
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

  @Test
  void theGemLightsUpInTheColorsOfItsSides() {
    GemLook gem = SettingsLoader.gem();
    assertEquals(gem.faces().getFirst(), gem.light(0, 0));
    assertEquals(gem.faces().get(4), gem.light(0, 0.5));
    settings.choose(field("SIDES"), "20");
    settings.set(field("GLOW_ANIMATE_COLORS"), false);
    settings.set(field("GLOW_ENABLED"), false);
    settings.set(field("START_GEM", "BEAM"), false);
    settings.use();
    gem = SettingsLoader.gem();
    assertEquals(20, gem.sides());
    assertEquals(gem.edges(), gem.light(3, 0.5));
    assertEquals(0, gem.inner().strength());
    assertEquals(0, gem.beam());
    assertThrows(IllegalArgumentException.class, () -> settings.choose(field("SIDES"), "7"));
  }

  @Test
  void theNameFollowsALookDownToTheGem() {
    double gem = SettingsLoader.gem().top(15);
    NameLook name = SettingsLoader.cityName();
    assertTrue(gem > 2 * SettingsLoader.gem().radius(15));
    assertEquals(gem + name.low(), name.at(-1000, gem, name.size()));
    assertEquals(name.highest(), name.at(1e9, gem, name.size()));
    double looked = (gem + name.highest()) / 2;
    assertEquals(looked - name.size() / 2, name.at(looked, gem, name.size()));
    settings.set(field("CITY_NAME", "FOLLOWS"), false);
    settings.use();
    name = SettingsLoader.cityName();
    assertEquals(name.up(), name.at(-1000, gem, name.size()));
  }

  @Test
  void theNameFitsTheScreenFromAnywhere() {
    NameLook name = SettingsLoader.cityName();
    for (double wide : new double[] {0.5, 6, 40})
      for (double seen : new double[] {0.6, 2.5})
        for (double away = 1; away < 5000; away *= 2) {
          double tall = name.tall(wide, away, seen, 1.4);
          assertTrue(tall > 0 && tall * wide <= name.screen() * away * seen + 1e-9);
          assertTrue(tall <= name.tall(wide, 2 * away, seen, 1.4), "it gets bigger up close");
        }
  }

  @Test
  void anArchGrowsWithTheBuildingsOnItsStreet() {
    StreetLook look = SettingsLoader.streetLook();
    assertEquals(Math.round(look.archLow()), look.arch(0));
    assertEquals(look.arch(0), look.arch(1));
    for (int n = 1; n < 1000; n *= 2) assertTrue(look.arch(2 * n) > look.arch(n));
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

  @Test
  void theFolderSizeEachStreetWidthStartsAtCanChange() {
    Field streets = field("TIERS");
    settings.use();
    var before = SettingsLoader.worldLayout().tiers();
    int next = before.get(2).minDescendants();
    settings.setStart(streets, 1, next - 1);
    settings.use();
    assertEquals(next - 1, SettingsLoader.worldLayout().tiers().get(1).minDescendants());
    assertThrows(
        IllegalArgumentException.class, () -> settings.setStart(streets, 1, next),
        "two widths would start at the same size");
    assertThrows(
        IllegalArgumentException.class, () -> settings.setStart(streets, 0, 1),
        "the smallest folders would have no street");
  }
}
