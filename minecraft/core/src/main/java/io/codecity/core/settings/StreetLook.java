package io.codecity.core.settings;

/**
 * How much of what CodeCity knows shows on a street.
 *
 * @param wear how much a folder's age wears it, from 0 to 1
 * @param lampRoom the fewest blocks from one lamp to the next
 * @param thingsRoom about how many blocks from one thing beside the road to the next; 0 is none
 * @param doorways whether every front door has its way out marked
 * @param cover whether leaves and moss gather around the buildings
 */
public record StreetLook(
    double wear, int lampRoom, int thingsRoom, boolean doorways, boolean cover) {}
