package io.codecity.core.settings;

/**
 * How files are marked by their doors: an icon with the file's name under it.
 *
 * @param height how far above the place they start, in blocks
 * @param iconSize how wide an icon is, or 0 for none
 * @param nameSize how tall a name is however long it is, or 0 for none
 * @param most how many show at once, the nearest first
 */
public record FileLabels(double height, double iconSize, double nameSize, int most) {}
