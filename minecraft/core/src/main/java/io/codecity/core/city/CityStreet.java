package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;

/**
 * A folder's street in blocks. Depth counts folders down from the main street's 0.
 *
 * @param nameX where its name goes: the end where it leaves its parent, or the main street's start
 */
public record CityStreet(
    String path,
    String name,
    BlockRect base,
    Axis axis,
    int depth,
    boolean root,
    double nameX,
    double nameZ) {
  public int width() {
    return axis == Axis.X ? base.maxZ() - base.minZ() : base.maxX() - base.minX();
  }
}
