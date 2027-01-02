package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;

/** Where a folder's street runs, in blocks. */
public record CityStreet(String path, BlockRect base, Axis axis) {
  public int width() {
    return axis == Axis.X ? base.maxZ() - base.minZ() : base.maxX() - base.minX();
  }
}
