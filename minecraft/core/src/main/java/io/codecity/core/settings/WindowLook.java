package io.codecity.core.settings;

/**
 * How lit windows look.
 *
 * @param glow how bright they are, from 0, the game's own look, to 1
 * @param pale how white the light behind their glass is, from 0, the file's color, to 1
 */
public record WindowLook(double glow, double pale) {}
