package io.codecity.core.settings;

/**
 * How files are marked in one kind of place: an icon with the file's name under it.
 *
 * @param height how far above the place they start, in blocks
 * @param iconSize how wide an icon is, or 0 for none
 * @param mostIcons how many show at once, the nearest first
 * @param nameSize how tall a name is, or 0 for none
 * @param nameRoom how wide a name can get before it is made smaller
 * @param mostNames how many show at once, the nearest first
 */
public record FileLabels(
    double height,
    double iconSize,
    int mostIcons,
    double nameSize,
    double nameRoom,
    int mostNames) {}
