package io.codecity.core.settings;

/**
 * How the city's name over the gem looks. Sizes are in blocks.
 *
 * @param size how tall its letters are; 0 is none
 * @param up from the ground to its bottom
 * @param widest how wide a long name may get, in letter heights, before it is made smaller
 * @param far from this many blocks away it stays as big to the eye
 * @param highest how far up the gem's beam it follows a look; 0 is not at all
 * @param follow how fast it does; higher is faster
 * @param deep how thick the letters are, in dots of the game's letters
 * @param tint how much of the gem's colors they take, from 0 to 1
 * @param gleam how bright the light passing over them is, from 0 to 1
 * @param speed how fast its colors and light move
 */
public record NameLook(
    double size, double up, double widest, double far, double highest, double follow, double deep, int color, int edge, double tint,
    double gleam, double speed, double opacity) {}
