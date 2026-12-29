package io.codecity.core.settings;

/**
 * CodeCity's sky.
 *
 * @param color RGB
 * @param stars how full of them it is, or 0 for none
 * @param aurora how bright its colored clouds are, or 0 for none
 * @param green how much of those is green, from 0 to 1
 */
public record SkySettings(int color, double stars, double aurora, double green) {}
