package io.codecity.core.render;

/**
 * Where a building's name goes for whoever looks at it: right on the side they see, a little over
 * where they look.
 *
 * @param x in the world, as are the others
 */
public record NameSpot(double x, double y, double z) {
  /** What a name has to stay on: the ground a building is on, and between which heights. */
  public record Walls(BlockRect ground, double low, double high) {}

  /** Where someone looks from and the way they do, which is one block long. */
  public record Look(double x, double y, double z, double east, double up, double south) {}

  /**
   * @param half how far the name reaches to either side of its middle. It faces whoever looks, and
   *     that much of the building is on both sides of it where it can be
   * @param above how far over the middle of the view it goes, in degrees
   * @return null for someone right by the building, or who looks past it
   */
  public static NameSpot of(Walls walls, Look look, double half, double above) {
    double far = away(walls.ground, look.x, look.z, look.east, look.south);
    if (Double.isNaN(far)) return null;
    double flat = Math.hypot(look.east, look.south);
    double y = look.y + far / flat * look.up + far * Math.tan(Math.toRadians(above));
    double turn = turn(walls.ground, look, Math.atan2(half, far));
    double east = (look.east * Math.cos(turn) - look.south * Math.sin(turn)) / flat;
    double south = (look.east * Math.sin(turn) + look.south * Math.cos(turn)) / flat;
    double there = away(walls.ground, look.x, look.z, east, south);
    if (Double.isNaN(there)) return null;
    return new NameSpot(
        look.x + there * east, Math.clamp(y, walls.low, Math.max(walls.low, walls.high)),
        look.z + there * south);
  }

  /** How far to turn for a name this wide to the eye to have the building all around it. */
  private static double turn(BlockRect r, Look look, double wide) {
    double left = 0;
    double right = 0;
    for (int x : new int[] {r.minX(), r.maxX()})
      for (int z : new int[] {r.minZ(), r.maxZ()}) {
        double east = x - look.x;
        double south = z - look.z;
        double aside =
            Math.atan2(
                look.east * south - look.south * east, look.east * east + look.south * south);
        left = Math.min(left, aside);
        right = Math.max(right, aside);
      }
    if (right - left <= 2 * wide) return (left + right) / 2;
    return Math.clamp(0, left + wide, right - wide);
  }

  /** How many blocks it is to some ground, or not a number for someone on it or past it. */
  private static double away(BlockRect r, double x, double z, double east, double south) {
    var far = Ahead.to(r, x, z, Math.toDegrees(Math.atan2(-east, south)));
    return far.orElse(0) == 0 ? Double.NaN : far.getAsDouble();
  }
}
