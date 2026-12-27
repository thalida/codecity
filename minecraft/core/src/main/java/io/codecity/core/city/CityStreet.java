package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;

/** A folder's street in blocks. Depth counts folders down from the main street's 0. */
public record CityStreet(
    String path, String name, BlockRect base, Axis axis, int depth, boolean root) {
  public int width() {
    return axis == Axis.X ? base.maxZ() - base.minZ() : base.maxX() - base.minX();
  }

  CityStreet named(String name) {
    return new CityStreet(path, name, base, axis, depth, root);
  }
}
