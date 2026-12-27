package io.codecity.core.city;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/**
 * A file's building in blocks. An empty file is a lot: ground, with no height.
 *
 * @param color one of {@link BuildingColors#families}
 * @param age how long since the last edit, from 0 (just now) towards 100
 * @param created the day the file was first saved, counted from 1970, or null if nobody knows
 */
public record CityBuilding(
    String path,
    BlockRect base,
    int height,
    Facing door,
    String color,
    double age,
    Long created,
    String icon,
    boolean lot) {

  /** The walls of the plain box that stands in when no pack has a building for a file. */
  public String wall() {
    return BuildingColors.ofFamily(color, ColorStep.of(1 - age / 100));
  }

  public String trim() {
    return BuildingColors.ofFamily(color, ColorStep.VIVID);
  }
}
