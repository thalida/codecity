package io.codecity.core.settings;

/**
 * How a city's name shows on the screen of whoever arrives. Times are in seconds.
 *
 * @param size how big a dot of its letters is, in dots of other text
 * @param about whether a line under it says how big the city is
 */
public record TitleLook(boolean shown, double size, boolean about, double fade, double stay) {}
