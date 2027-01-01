package io.codecity.core.settings;

/**
 * How much of what CodeCity knows shows on a street.
 *
 * @param wear how much a folder's age wears it, from 0 to 1
 * @param lampRoom the fewest blocks from one lamp to the next
 * @param thingsRoom about how many blocks from one thing beside the road to the next; 0 is none
 * @param thingsBeside how many blocks stay free on both sides of a thing
 * @param clearWay how many blocks of a street's width no thing ever stands on
 * @param thingsTries how many spots are tried for each thing
 * @param entranceRoom how many blocks behind a street's start stay free of things
 * @param doorRoom how many blocks to each side of a door stay free
 * @param doorways whether every front door has its way out marked
 * @param cover whether leaves and moss gather around the buildings
 * @param ends whether a wall closes the far end of every street
 * @param nearEras how much a file counts towards the styles next to its own, from 0 to 1
 * @param outliers which share of its least and of its most worn buildings a street leaves out
 * @param archLow about how many blocks high the entrance is of a street with one building
 * @param archGrows how many more it gets each time there are twice as many
 */
public record StreetLook(
    double wear, int lampRoom, int thingsRoom, int thingsBeside, int clearWay,
    int thingsTries, int entranceRoom, int doorRoom, boolean doorways, boolean cover,
    boolean ends, double nearEras, double outliers, double archLow, double archGrows) {
  /** How deep a thing may be on each side of a road this wide between its curbs. */
  public int thingDeep(int road) {
    return Math.max(0, (road - clearWay) / 2);
  }

  /** About how high the entrance is of a street with this many buildings, at any depth. */
  public int arch(int buildings) {
    return (int) Math.round(archLow + archGrows * Math.log(Math.max(1, buildings)) / Math.log(2));
  }
}
