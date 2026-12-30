package io.codecity.core.settings;

/**
 * CodeCity's sky.
 *
 * @param color RGB
 * @param stars how full of them it is, or 0 for none
 * @param aurora how bright the river of stars across it is, or 0 for none
 * @param edge the color of most of that, RGB
 * @param middle the next one, and what is between it and the last
 * @param heart its warmest color
 * @param dust how dark the dust in it is, from 0 to 1
 * @param crowd how many times more small stars are in it than next to it
 * @param bright how bright every star is, where 1 is as in the web app
 * @param big how bright the few big stars are
 * @param horizon how much it glows behind the forest
 */
public record SkySettings(int color, double stars, double aurora, int edge, int middle, int heart,
    double dust, double crowd, double bright, double big, double horizon) {}
