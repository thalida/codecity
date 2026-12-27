package io.codecity.core.render;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.layout.Axis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * A city seen from above: areas of one color, lowest first, and its streets' names.
 *
 * @param land all the ground there is. Past it is the void.
 */
public record CityMap(BlockRect land, List<Area> areas, List<Street> streets) {
  public record Area(BlockRect at, int color) {}

  /**
   * @param along whether it runs east to west
   */
  public record Street(BlockRect at, boolean along, String name) {}

  /** Buildings are in their icon's color, and everything else in the color of its block. */
  public static CityMap of(City city, ToIntFunction<String> colorOf) {
    BlockRect land = CityRenderer.platform(city);
    List<Area> areas = new ArrayList<>();
    areas.add(new Area(land, colorOf.applyAsInt(CityRenderer.GRASS)));
    areas.add(new Area(city.plaza(), colorOf.applyAsInt(CityRenderer.PLAZA)));
    for (CityStreet s : city.streets())
      areas.add(new Area(s.base(), colorOf.applyAsInt(CityRenderer.ROAD)));
    for (CityBuilding b : city.buildings()) {
      int color =
          b.lot() ? colorOf.applyAsInt(CityRenderer.LOT) : BuildingColors.ofIcon(b.color());
      areas.add(new Area(b.base(), color));
    }
    return new CityMap(
        land,
        List.copyOf(areas),
        city.streets().stream()
            .map(s -> new Street(s.base(), s.axis() == Axis.X, s.name()))
            .toList());
  }

  /** The whole city as a square picture, north up, a row at a time. */
  public int[] picture(int size, int empty) {
    int[] dots = new int[size * size];
    Arrays.fill(dots, empty);
    MapView view = MapView.whole(this, size);
    for (Area a : areas) {
      // At least a dot, so nothing in a big city goes missing.
      int left = (int) Math.round(view.x(a.at.minX()));
      int top = (int) Math.round(view.y(a.at.minZ()));
      int right = Math.max(left + 1, (int) Math.round(view.x(a.at.maxX())));
      int bottom = Math.max(top + 1, (int) Math.round(view.y(a.at.maxZ())));
      for (int y = Math.max(0, top); y < Math.min(size, bottom); y++)
        for (int x = Math.max(0, left); x < Math.min(size, right); x++)
          dots[y * size + x] = a.color;
    }
    return dots;
  }
}
