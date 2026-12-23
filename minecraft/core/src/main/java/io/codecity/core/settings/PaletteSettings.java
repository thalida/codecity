package io.codecity.core.settings;

import java.util.Map;

/** CodeCity's colour settings. Hues are 0 to 359; the halo is in CodeCity units. */
public record PaletteSettings(
    double halfLifeDays, Map<String, Integer> hueByExtension, double haloWidth) {}
