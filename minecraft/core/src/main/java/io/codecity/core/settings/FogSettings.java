package io.codecity.core.settings;

/** The haze over a city. The color is RGB, and strength goes from 0 (none) to 1. */
public record FogSettings(int color, double strength) {}
