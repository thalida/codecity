package io.codecity.core.layout;

import java.util.List;

/** Where everything goes, in CodeCity units. The main street starts at 0, 0 along +x. */
public record CityLayout(List<PlacedBuilding> buildings, List<PlacedStreet> streets) {}
