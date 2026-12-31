package io.codecity.core.settings;

import java.util.Map;

/**
 * CodeCity's color settings. Hues are 0 to 359 and only color file types that have no Minecraft
 * color of their own.
 *
 * @param fresh how worn a building is, up to 100, before anything on it shows its age
 */
public record PaletteSettings(
    Aging aging,
    double fresh,
    Map<String, Integer> hueByExtension,
    Map<String, String> colorByExtension) {}
