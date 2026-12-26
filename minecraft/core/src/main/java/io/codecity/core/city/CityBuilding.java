package io.codecity.core.city;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/** A file's building in blocks. An empty file is a lot: ground, with no height. */
public record CityBuilding(
    String path,
    BlockRect base,
    int height,
    Facing door,
    String wall,
    String trim,
    String icon,
    boolean lot) {}
