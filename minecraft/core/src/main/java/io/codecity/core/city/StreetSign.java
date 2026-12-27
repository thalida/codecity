package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Where a street's name goes: the end where it leaves its parent, or the main street's start. */
public record StreetSign(CityStreet street, double x, double z) {
  public static List<StreetSign> of(City city) {
    Map<String, CityStreet> byPath = new HashMap<>();
    for (CityStreet s : city.streets()) byPath.put(s.path(), s);
    return city.streets().stream()
        .map(s -> of(s, s.root() ? null : byPath.get(LayoutEngine.parentPath(s.path()))))
        .toList();
  }

  private static StreetSign of(CityStreet s, CityStreet parent) {
    BlockRect r = s.base();
    double midX = (r.minX() + r.maxX()) / 2.0;
    double midZ = (r.minZ() + r.maxZ()) / 2.0;
    boolean along = s.axis() == Axis.X;
    // The main street runs north, or east in cities from before it did.
    double end = along ? r.minX() : r.maxZ();
    if (parent != null) {
      // Streets start in the middle of their parent, so the opening is at its edge.
      BlockRect road = parent.base();
      end =
          along
              ? midX * 2 > road.minX() + road.maxX() ? road.maxX() : road.minX()
              : midZ * 2 > road.minZ() + road.maxZ() ? road.maxZ() : road.minZ();
    }
    return new StreetSign(s, along ? end : midX, along ? midZ : end);
  }
}
