package io.codecity.core.render;

/**
 * What the top of the land is, which goes by where it is: teal where it is low or by water, violet
 * on hills, moss close to the forest and grass on the rest. Where two meet they mix in clumps that
 * get smaller the farther in it is. A few dips are marshes, and some of the forest is dark soil.
 */
public final class Cover {
  static final String TEAL = "minecraft:warped_nylium";
  static final String VIOLET = "minecraft:mycelium";
  static final String MOSS = "minecraft:moss_block";
  static final String MARSH = "minecraft:mud";
  static final String SHADE = "minecraft:podzol";

  /**
   * @param glades how much of the land is teal and violet, where 1 is about a third
   * @param moss how much of the land by the forest is moss, where 1 is about half
   * @param marsh how many of the dips are marshes, where 1 is a few
   * @param shade how much of the forest's ground is dark soil, where 1 is a few spots
   * @param size how wide those areas are, where 1 is about sixty blocks
   * @param soft about how many blocks it takes where one mixes with the next
   * @param from how much of any reason it takes for half the land to follow it
   * @param calm how many blocks from anything built it takes for them to be at their fullest
   */
  public record Look(
      double glades, double moss, double marsh, double shade, double size, double soft,
      double from, double calm) {
    static final Look NONE = new Look(0, 0, 0, 0, 1, 1, 1, 0);
  }

  /** How many blocks from water the land is wet, and from a tree it still belongs to the forest. */
  private static final double WET = 16;
  private static final double WOODS = 14;
  /** How many blocks over or under the streets a real hill or dip is. */
  private static final double HILL = 6;
  private static final double DIP = 4;
  /** About how much less of a reason there is one block on. */
  private static final double FADE = 0.04;
  private static final double WIDE = 60;
  /** How many blocks across the long tongues and the small clumps at an edge are. */
  private static final double TONGUE = 20;
  private static final double CLUMP = 9;
  /** How many blocks across a marsh and a dark spot in the forest are, about. */
  private static final double MARSHY = 45;
  private static final double SHADY = 28;

  private static final int WOODED = 13;
  private static final int TONGUES = 14;
  private static final int CLUMPS = 17;
  private static final int MARSHES = 19;
  private static final int SHADES = 20;

  private final Look look;
  private final Plains.Shape shape;
  private final Room water;
  private final Room trees;

  Cover(Look look, Plains.Shape shape, Room water, Room trees) {
    this.look = look;
    this.shape = shape;
    this.water = water;
    this.trees = trees;
  }

  /**
   * @param height of the land over the streets
   * @param away how many blocks it is to anything built
   */
  String at(int x, int z, double height, double away) {
    double tint = shape.tint(x, z);
    double wet = near(water, WET, x, z);
    double low = Math.clamp(-height / HILL, 0, 1);
    double high = Math.clamp(height / HILL, 0, 1);
    // The grass drifts between the same two colors, so each goes where it already looks like that.
    double teal = strength(look.glades, wet + low - 0.4 * tint);
    double violet = strength(look.glades, high + 0.4 * tint - wet);
    double wave = shape.wave(WOODED, WIDE * look.size, x, z);
    double moss = strength(look.moss, near(trees, WOODS, x, z) * (0.6 + 0.6 * wave));
    double most = Math.max(moss, Math.max(teal, violet));
    double calm = look.calm == 0 ? 1 : Math.clamp(away / look.calm, 0, 1);
    double clump = (1 + uneven(shape, x, z)) / 2;
    if (most * calm <= clump) return CityRenderer.GRASS;
    if (most == moss) {
      double dark = near(trees, WOODS, x, z) * (0.5 + 0.7 * shape.wave(SHADES, SHADY, x, z));
      return strength(look.shade, dark) * calm > clump ? SHADE : MOSS;
    }
    if (most != teal) return VIOLET;
    double dip = Math.clamp(-height / DIP, 0, 1);
    double marsh = dip * (0.5 + 0.7 * shape.wave(MARSHES, MARSHY, x, z));
    return strength(look.marsh, marsh) * calm > clump ? MARSH : TEAL;
  }

  /** From 0 where nothing is like that to 1 where everything is. */
  private double strength(double amount, double reason) {
    if (amount <= 0) return 0;
    return Math.clamp((reason * amount - look.from) / (FADE * Math.max(1, look.soft)) + 0.5, 0, 1);
  }

  private static double near(Room of, double far, int x, int z) {
    return of.has(x, z) ? Math.clamp(1 - of.at(x, z) / far, 0, 1) : 0;
  }

  /** From -1 to 1, in rounded tongues and clumps and never in single blocks. */
  static double uneven(Plains.Shape shape, int x, int z) {
    return 0.6 * shape.wave(TONGUES, TONGUE, x, z) + 0.4 * shape.wave(CLUMPS, CLUMP, x, z);
  }
}
