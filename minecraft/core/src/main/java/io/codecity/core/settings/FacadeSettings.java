package io.codecity.core.settings;

/** CodeCity's window and grime settings. Shares run from 0 to 1, widths are in CodeCity units. */
public record FacadeSettings(
    int maxColumns,
    double widthPerColumn,
    double missing,
    double missingWhenOld,
    double litExponent,
    double grimeNew,
    double grimeOld) {}
