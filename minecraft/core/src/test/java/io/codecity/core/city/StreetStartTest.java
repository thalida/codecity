package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Nothing stands beside a street's gate, or right behind it. */
class StreetStartTest {
  private static final LayoutSettings S = SettingsLoader.worldLayout();

  @ParameterizedTest
  @ValueSource(strings = {"edge-files", "names", "weighted-200", "nested-600"})
  void everyStreetStartsWithRoomForItsGate(String name) {
    Styles styles =
        new Styles(
            Styles.NONE.eras(),
            c ->
                c.streets().stream()
                    .collect(Collectors.toMap(CityStreet::path, s -> 3 + s.path().length() % 9)));
    City city =
        CityFactory.build(
            CityFactoryTest.REPO, Fixtures.manifest(name), S, SettingsLoader.worldPlaza(),
            SettingsLoader.paletteDefaults(), SettingsLoader.trees(), styles);
    Map<String, Integer> deep = styles.gates().apply(city);
    int exact = 0;
    for (StreetPlan p : StreetPlan.of(city)) {
      String path = p.street().path();
      List<BlockRect> along = new ArrayList<>();
      for (CityBuilding b : city.buildings())
        if (LayoutEngine.parentPath(b.path()).equals(path)) along.add(b.base());
      p.leaving().forEach(s -> along.add(s.street().base()));
      if (along.isEmpty()) continue;
      int first = along.stream().mapToInt(r -> into(p, r)).min().orElseThrow();
      double pad = p.from() == null ? S.rootEndPad() : S.parentJoinPad();
      int room = deep.get(path) + (int) Math.round(pad / BlockGrid.UNITS_PER_BLOCK);
      assertTrue(first >= room, path + " starts " + first + " blocks in, but needs " + room);
      if (first == room) exact++;
    }
    assertTrue(exact > 0, "no street starts as soon as it can");
    assertEquals(city, CityFactory.build(
        CityFactoryTest.REPO, Fixtures.manifest(name), S, SettingsLoader.worldPlaza(),
        SettingsLoader.paletteDefaults(), SettingsLoader.trees(), styles));
  }

  /** How many blocks past the entrance this begins. */
  private static int into(StreetPlan p, BlockRect r) {
    BlockRect road = p.road();
    return switch (p.entrance()) {
      case NORTH -> r.minZ() - road.minZ();
      case SOUTH -> road.maxZ() - r.maxZ();
      case WEST -> r.minX() - road.minX();
      case EAST -> road.maxX() - r.maxX();
    };
  }
}
