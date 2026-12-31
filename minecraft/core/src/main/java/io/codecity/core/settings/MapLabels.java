package io.codecity.core.settings;

/**
 * How a city's map shows names and icons, where the whole map is 128 tall.
 *
 * @param name how tall street names can get; 0 is none
 * @param usual how tall they are even on a narrower street
 * @param least a name that would have to be smaller is left out
 * @param icon how wide icons can get; 0 is none
 * @param over how wide they are even on a narrower building
 * @param from a building narrower than this has none, unless icons are wider than that anyway
 * @param badge how dark the badge behind each icon is, from 0 to 1
 * @param quiet how much buildings fade into the ground, from 0 to 1
 */
public record MapLabels(
    double name, double usual, double least, double icon, double over, double from,
    double badge, double quiet) {
  /** From how wide a building on a map has room for anything on its roof. */
  public static final double ROOM = 4;
}
