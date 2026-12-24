package io.codecity.core.settings;

import java.util.Map;

/**
 * CodeCity's color settings. Hues are 0 to 359 and only color file types that have no Minecraft
 * color of their own; the halo is in CodeCity units.
 */
public record PaletteSettings(
    double halfLifeDays,
    Map<String, Integer> hueByExtension,
    Map<String, String> colorByExtension,
    double haloWidth) {}
