package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Facts;
import io.codecity.core.layout.CityLayout;
import io.codecity.core.layout.Facing;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.layout.Rect;
import io.codecity.core.layout.StartArea;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Manifest;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Forest;
import java.util.List;
import java.util.Map;

/**
 * Lays a scan out, colours it and turns it into blocks. The layout's main street runs east; the
 * city's runs north, so it goes up on a map.
 */
public final class CityFactory {
  /** Building goes one call deeper per folder, and some repos nest hundreds deep. */
  public static final long STACK_BYTES = 64L * 1024 * 1024;

  private CityFactory() {}

  /**
   * @param start the room the plaza gets
   * @param styles what the building packs say, such as how deep the gate of each street is
   */
  public static City build(
      RepoAddress repo, Manifest m, LayoutSettings settings, StartArea start,
      PaletteSettings palette, TreeLook trees, Styles styles) {
    Facts facts = Facts.of(repo.displayName(), m, styles.eras(), palette);
    City city = build(repo, m, facts, settings, start, Map.of());
    // Which gate a street gets depends on everything in its folder, so on a city that's there.
    Map<String, Integer> depths = styles.gates().apply(city);
    if (!depths.isEmpty()) city = build(repo, m, facts, settings, start, depths);
    return city.with(Forest.plant(city, trees));
  }

  private static City build(
      RepoAddress repo, Manifest m, Facts facts, LayoutSettings settings, StartArea start,
      Map<String, Integer> gates) {
    CityLayout layout =
        LayoutEngine.layout(
            m,
            facts,
            settings,
            start,
            dir ->
                (dir == m.tree() ? settings.rootEndPad() : settings.parentJoinPad())
                    + gates.getOrDefault(dir.path(), 0) * BlockGrid.UNITS_PER_BLOCK);
    List<CityBuilding> buildings =
        layout.buildings().stream()
            .map(
                b ->
                    new CityBuilding(
                        b.file().path(), BlockGrid.of(turned(b.rect())),
                        b.floors() * BlockGrid.BLOCKS_PER_FLOOR, turned(b.door())))
            .toList();
    List<CityStreet> streets =
        layout.streets().stream()
            .map(
                s ->
                    new CityStreet(
                        s.dir().path(), BlockGrid.of(turned(s.rect())), s.axis().other()))
            .toList();
    BlockRect plaza = plaza(start);
    BlockRect bounds = plaza;
    for (CityBuilding b : buildings) bounds = bounds.union(b.base());
    for (CityStreet s : streets) bounds = bounds.union(s.base());
    return new City(repo, facts, buildings, streets, plaza, bounds, List.of());
  }

  static BlockRect plaza(StartArea start) {
    return new BlockRect(
        BlockGrid.edge(-start.width() / 2),
        0,
        BlockGrid.edge(start.width() / 2),
        BlockGrid.edge(start.depth()));
  }

  private static Rect turned(Rect r) {
    return new Rect(r.y(), -r.x(), r.d(), r.w());
  }

  private static Facing turned(Facing door) {
    return switch (door) {
      case NORTH -> Facing.WEST;
      case WEST -> Facing.SOUTH;
      case SOUTH -> Facing.EAST;
      case EAST -> Facing.NORTH;
    };
  }
}
