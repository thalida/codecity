package io.codecity.core.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import io.codecity.core.settings.WorldSettings.Field;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WorldSettingsTest {
  private static final Field FOG = field("SCENE", "FOG_INTENSITY");
  private static final Field WIDEST = field("BUILDING_DIMENSIONS", "MAX_WIDTH");
  private static final Field NARROWEST = field("BUILDING_DIMENSIONS", "MIN_WIDTH");
  private static final Field STREETS = field("STREET_TIERS", "TIERS");

  private final WorldSettings settings = WorldSettings.shipped();

  private static Field field(String group, String key) {
    return new Field(group, key);
  }

  @AfterEach
  void putBack() {
    WorldSettings.shipped().use();
  }

  @Test
  void everySettingSaysWhatItIs() {
    Set<String> titles = new HashSet<>();
    Set<Field> fields = new HashSet<>();
    for (WorldSettings.Setting one : settings.settings()) {
      assertTrue(titles.add(one.title()), "two settings are called " + one.title());
      assertFalse(one.tip().isBlank());
      assertFalse(settings.isChanged(one));
      for (WorldSettings.Part p : one.parts()) {
        assertTrue(fields.add(p.field()), p.field() + " is there twice");
        settings.value(p.field());
      }
      for (Field f : one.follow().keySet()) assertTrue(fields.add(f), f + " is there twice");
    }
  }

  /** Or the same number would be written down twice, and only one of them would count. */
  @Test
  void whatFollowsAnotherHasNoValueOfItsOwn() {
    JsonObject values = SettingsLoader.shipped().getAsJsonObject("values");
    for (WorldSettings.Setting one : settings.settings())
      for (Field f : one.follow().keySet())
        assertFalse(
            values.has(f.group()) && values.getAsJsonObject(f.group()).has(f.key()), f.toString());
  }

  /** A name the web app doesn't know would change nothing, and nobody would notice. */
  @Test
  void whatTheWebAppHasIsCalledTheSame() {
    JsonObject web = SettingsLoader.web();
    for (var group : SettingsLoader.shipped().getAsJsonObject("values").entrySet())
      if (web.has(group.getKey()))
        for (String key : group.getValue().getAsJsonObject().keySet())
          assertTrue(web.getAsJsonObject(group.getKey()).has(key), group.getKey() + " " + key);
  }

  @Test
  void whatFollowsASettingMovesWithIt() {
    double icon = SettingsLoader.iconSize();
    double near = SettingsLoader.doorLabels().most();
    settings.set(field("FILE_ICONS", "MOST"), 20);
    settings.use();
    assertEquals(near / 2, SettingsLoader.doorLabels().most());
    assertEquals(icon, SettingsLoader.iconSize());
    for (WorldSettings.Setting one : settings.settings())
      for (var f : one.follow().entrySet()) {
        var main = settings.value(one.parts().getFirst().field()).getAsJsonPrimitive();
        if (main.isNumber())
          assertEquals(
              main.getAsDouble() * f.getValue(), settings.value(f.getKey()).getAsDouble(), 1e-5);
      }
  }

  @Test
  void aChangeIsUsedAndKept() {
    settings.set(FOG, 0.1);
    settings.use();
    assertEquals(0.1, SettingsLoader.worldFog().strength());
    assertTrue(WorldSettings.read(settings.write()).isChanged(FOG));
  }

  @Test
  void iconsAreMinecraftsOwnSettings() {
    assertTrue(SettingsLoader.iconSize() > 0);
    settings.set(field("FILE_ICONS", "SIZE"), 12);
    settings.set(field("FILE_ICONS", "HEIGHT"), 3);
    settings.set(field("FILE_ICONS", "BADGE"), 0.5);
    settings.use();
    assertEquals(12, SettingsLoader.iconSize());
    assertEquals(3, SettingsLoader.iconHeight());
    assertEquals(0.5, SettingsLoader.badgeDarkness());
    settings.set(field("FILE_ICONS", "COLOR"), 0.25);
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
    settings.set(field("NIGHT", "BRIGHTNESS"), 0.4);
    settings.set(field("SCENE", "FOG_COLOR"), "#102030");
    settings.set(FOG, 0.7);
    settings.use();
    assertEquals(0.4, SettingsLoader.nightBrightness());
    assertEquals(new FogSettings(0x102030, 0.7), SettingsLoader.worldFog());
  }

  @Test
  void streetNamesHaveTheirOwnLimit() {
    settings.set(field("STREET_NAMES", "MOST"), 70);
    settings.set(field("STREETS", "LABEL_STROKE"), "#102030");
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
    settings.set(field("GEM", "SIDES"), 20);
    settings.set(field("GEM", "GLOW_ANIMATE_COLORS"), false);
    settings.set(field("GEM", "GLOW_ENABLED"), false);
    settings.set(field("START_GEM", "BEAM"), false);
    settings.use();
    gem = SettingsLoader.gem();
    assertEquals(20, gem.sides());
    assertEquals(gem.edges(), gem.light(3, 0.5));
    assertEquals(0, gem.inner().strength());
    assertEquals(0, gem.beam());
    assertThrows(IllegalArgumentException.class, () -> settings.choose(field("START_GEM", "FORM"), "ball"));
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

  /** Whatever the file says, the editor has to be able to show it and take it back. */
  @Test
  void everyColorCanBeTypedBackIn() {
    for (WorldSettings.Setting one : settings.settings())
      for (WorldSettings.Part p : one.parts()) {
        var value = settings.value(p.field());
        switch (p.kind(value)) {
          case "color" -> settings.set(p.field(), value.getAsString());
          case "number" -> settings.set(p.field(), value.getAsDouble());
          case "select" -> settings.choose(p.field(), value.getAsString());
          default -> {}
        }
        assertFalse(settings.isChanged(p.field()), p.field().toString());
      }
  }

  @Test
  void theDarkGroundIsMeasuredInBlocks() {
    assertEquals(0, SettingsLoader.worldHalo());
    settings.set(field("FOOTPRINT", "ENABLED"), true);
    settings.set(field("FOOTPRINT", "HALO_WIDTH"), 32);
    settings.use();
    assertEquals(8, SettingsLoader.worldHalo());
  }

  @Test
  void whatIsTurnedOffIsGone() {
    settings.set(field("SCENE", "AURORA_ENABLED"), false);
    settings.set(field("SCENE", "STARS_ENABLED"), false);
    settings.set(field("SCENE", "FOG_ENABLED"), false);
    settings.use();
    assertEquals(0, SettingsLoader.worldSky().aurora());
    assertEquals(0, SettingsLoader.worldSky().stars());
    assertEquals(0, SettingsLoader.worldFog().strength());
  }

  /** Or saving one setting in the editor would show up as a change to all of them. */
  @Test
  void savingWritesTheFileAsItIs() throws IOException {
    try (var in = WorldSettings.class.getResourceAsStream("/codecity/settings.json")) {
      assertEquals(new String(in.readAllBytes(), StandardCharsets.UTF_8), settings.write());
    }
  }

  @Test
  void puttingItBackLeavesNothingBehind() {
    String untouched = settings.write();
    settings.set(FOG, 0.1);
    settings.reset(FOG);
    assertEquals(untouched, settings.write());
    settings.undo();
    assertTrue(settings.isChanged(FOG));
    settings.undo();
    assertFalse(settings.canUndo());
    settings.redo();
    assertTrue(settings.isChanged(FOG));
  }

  @Test
  void whatCannotWorkIsRefused() {
    assertThrows(IllegalArgumentException.class, () -> settings.set(FOG, -1));
    assertThrows(IllegalArgumentException.class, () -> settings.set(FOG, Double.NaN));
    assertThrows(IllegalArgumentException.class, () -> settings.set(field("SCENE", "SKY_COLOR"), "blue"));
    settings.set(WIDEST, 60);
    assertThrows(IllegalArgumentException.class, () -> settings.set(NARROWEST, 61));
    assertTrue(settings.value(NARROWEST).getAsDouble() < 60);
  }

  @Test
  void eachStreetWidthCanChange() {
    settings.use();
    double narrowest = SettingsLoader.worldLayout().tiers().getFirst().width();
    settings.setWidth(STREETS, 1, 52);
    settings.use();
    assertEquals(52, SettingsLoader.worldLayout().tiers().get(1).width());
    assertEquals(narrowest, SettingsLoader.worldLayout().tiers().getFirst().width());
  }

  @Test
  void theFolderSizeEachStreetWidthStartsAtCanChange() {
    settings.use();
    var before = SettingsLoader.worldLayout().tiers();
    int next = before.get(2).minDescendants();
    settings.setStart(STREETS, 1, next - 1);
    settings.use();
    assertEquals(next - 1, SettingsLoader.worldLayout().tiers().get(1).minDescendants());
    assertThrows(
        IllegalArgumentException.class, () -> settings.setStart(STREETS, 1, next),
        "two widths would start at the same size");
    assertThrows(
        IllegalArgumentException.class, () -> settings.setStart(STREETS, 0, 1),
        "the smallest folders would have no street");
  }
}
