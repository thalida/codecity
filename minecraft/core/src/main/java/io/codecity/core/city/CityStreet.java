package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;

/**
 * A folder's street in blocks.
 *
 * @param depth how many folders down from the main street's 0
 * @param files how many are right in the folder, and not in one inside it
 * @param lately in how many weeks someone worked on each of those lately, added up
 */
public record CityStreet(
    String path, String name, BlockRect base, Axis axis, int depth, boolean root,
    int files, int lately) {
  public int width() {
    return axis == Axis.X ? base.maxZ() - base.minZ() : base.maxX() - base.minX();
  }

  CityStreet named(String name) {
    return new CityStreet(path, name, base, axis, depth, root, files, lately);
  }
}
