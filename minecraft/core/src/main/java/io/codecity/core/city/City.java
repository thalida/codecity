package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockRect;
import java.util.List;

/** Everything needed to draw a city, in blocks from the start of its main street. */
public record City(
    String name,
    RepoAddress repo,
    String contentSignature,
    List<CityBuilding> buildings,
    List<CityStreet> streets,
    BlockRect plaza,
    BlockRect bounds) {}
