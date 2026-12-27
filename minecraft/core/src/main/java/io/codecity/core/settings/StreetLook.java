package io.codecity.core.settings;

/**
 * How much of what CodeCity knows shows on a street.
 *
 * @param wear how much a folder's age wears it, from 0 to 1
 * @param colors whether each has the color of its own files, or all have the main street's
 * @param lampRoom the fewest blocks from one lamp to the next
 * @param doorways whether every front door has its way out marked
 * @param cover whether leaves and moss gather around the buildings
 */
public record StreetLook(double wear, boolean colors, int lampRoom, boolean doorways, boolean cover) {}
