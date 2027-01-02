package io.codecity.core.city;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/** Where a file's building stands, in blocks. An empty file is only ground, with no height. */
public record CityBuilding(String path, BlockRect base, int height, Facing door) {}
