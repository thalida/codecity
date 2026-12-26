package io.codecity.core.settings;

/** CodeCity's sky. The color is RGB, stars are how full of them it is, and 0 turns either off. */
public record SkySettings(int color, double stars, double aurora) {}
