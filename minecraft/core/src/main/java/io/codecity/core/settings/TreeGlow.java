package io.codecity.core.settings;

import java.util.List;

/**
 * What lights trees up at night.
 *
 * @param inside how bright the light hidden among the leaves is, from 0 to 15
 * @param every how many blocks apart those are
 * @param lamps how many of the leaves are a glowing block instead, from 0 to 1
 * @param berries how many of the lowest leaves have glow berries under them, from 0 to 1
 * @param longest how many blocks the longest of those hang down
 * @param lichen how much of the bark has glowing lichen on it, from 0 to 1
 * @param blocks the glowing block of each season, from winter to fall
 */
public record TreeGlow(
    int inside, int every, double lamps, double berries, int longest, double lichen,
    List<String> blocks) {}
