package io.codecity.core.style;

/**
 * How a building is dressed. Ages run from 0 for the repo's newest file to 1 for its oldest; the
 * hue family is a row of colour-families.json.
 */
public record BuildingLook(
    Style style, Condition condition, double createdAge, double modifiedAge, int hueFamily) {}
