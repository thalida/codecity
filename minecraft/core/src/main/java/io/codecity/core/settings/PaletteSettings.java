package io.codecity.core.settings;

import java.util.Map;

/**
 * CodeCity's color settings. Hues are 0 to 359 and only color file types that have no Minecraft
 * color of their own.
 *
 * @param repair how much of its wear one edit takes off a building, from 0 to 1
 * @param fresh how worn a building is, up to 100, before anything on it shows its age
 */
public record PaletteSettings(
    double halfLifeDays,
    double repair,
    double fresh,
    Map<String, Integer> hueByExtension,
    Map<String, String> colorByExtension) {}
