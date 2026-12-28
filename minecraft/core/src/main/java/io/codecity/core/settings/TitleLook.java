package io.codecity.core.settings;

/**
 * How a city's name shows on the screen of whoever arrives. Times are in seconds.
 *
 * @param about whether a line under it says whose it is and how big
 */
public record TitleLook(boolean shown, boolean about, double fade, double stay) {}
