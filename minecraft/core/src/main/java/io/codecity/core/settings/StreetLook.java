package io.codecity.core.settings;

/**
 * How much of what CodeCity knows shows on a street.
 *
 * @param wear how much a folder's age wears it, from 0 to 1
 * @param lampRoom the fewest blocks from one lamp to the next
 * @param thingsRoom about how many blocks from one thing beside the road to the next; 0 is none
 * @param thingsBeside how many blocks stay free on both sides of a thing
 * @param thingsTries how many spots are tried for each thing
 * @param entranceRoom how many blocks behind a street's start stay free of things
 * @param doorRoom how many blocks to each side of a door stay free
 * @param doorways whether every front door has its way out marked
 * @param cover whether leaves and moss gather around the buildings
 * @param walls whether something marks where plots end
 * @param ends whether a wall closes the far end of every street
 */
public record StreetLook(
    double wear, int lampRoom, int thingsRoom, int thingsBeside, int thingsTries, int entranceRoom,
    int doorRoom, boolean doorways, boolean cover, boolean walls,
    boolean ends) {}
