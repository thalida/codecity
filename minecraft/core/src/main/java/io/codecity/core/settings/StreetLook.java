package io.codecity.core.settings;

/**
 * How much of what CodeCity knows shows on a street.
 *
 * @param busy how many lamps and other things stand on every block of its length
 * @param clearWay how many blocks of a street's width no thing ever stands on
 * @param doorRoom how many blocks to each side of a door stay free
 * @param doorways whether every front door has its way out marked
 * @param cover whether leaves and moss gather around the buildings
 * @param ends whether a wall closes the far end of every street
 * @param outliers which share of its least and of its most worn buildings a street leaves out
 */
public record StreetLook(
    double busy, int clearWay, int doorRoom, boolean doorways, boolean cover,
    boolean ends, double outliers) {
  /** How many blocks stay free between two things: half of what they get on average, or more. */
  public int apart() {
    return busy == 0 ? Integer.MAX_VALUE : (int) Math.ceil(1 / busy / 2);
  }

  /** How deep a thing may be on each side of a road this wide between its curbs. */
  public int thingDeep(int road) {
    return Math.max(0, (road - clearWay) / 2);
  }
}
