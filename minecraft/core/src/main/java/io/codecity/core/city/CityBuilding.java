package io.codecity.core.city;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/**
 * A file's building in blocks. An empty file is a lot: ground, with no height.
 *
 * @param color one of {@link BuildingColors#families}
 * @param age how worn it is, from 0 (as new) to 100
 */
public record CityBuilding(
    String path,
    BlockRect base,
    int height,
    Facing door,
    String color,
    double age,
    String icon,
    boolean lot,
    FileFacts facts) {

  /** The rough shape that stands in when no pack can make a building for a file. */
  public String wall() {
    return BuildingColors.ofFamily(color, ColorStep.of(WearWords.of(age)));
  }
}
