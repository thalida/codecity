package io.codecity.core.render;

import java.util.SplittableRandom;

/**
 * What the top of the land is, which goes by where it is: teal where it is low or by water, violet
 * on hills, moss close to the forest and grass on the rest. Each fades into the next.
 */
public final class Cover {
  static final String TEAL = "minecraft:warped_nylium";
  static final String VIOLET = "minecraft:mycelium";
  static final String MOSS = "minecraft:moss_block";

  /**
   * @param glades how much of the land is teal and violet, where 1 is about a third
   * @param moss how much of the land by the forest is moss, where 1 is about half
   * @param size how wide those areas are, where 1 is about sixty blocks
   * @param soft how many blocks one takes to fade into the next, about
   * @param calm how many blocks from anything built it takes for them to be at their fullest
   */
  public record Look(double glades, double moss, double size, double soft, double calm) {
    static final Look NONE = new Look(0, 0, 1, 1, 0);
  }

  /** How many blocks from water the land is wet, and from a tree it still belongs to the forest. */
  private static final double WET = 16;
  private static final double WOODS = 14;
  /** How many blocks over or under the streets a real hill or dip is. */
  private static final double HILL = 6;
  /** How much of any reason it takes for half the land to follow it. */
  private static final double ENOUGH = 0.55;
  /** About how much less of a reason there is one block on. */
  private static final double FADE = 0.04;
  private static final double WIDE = 60;
  /** Edges break up into bits about this many blocks across. */
  private static final double BITS = 5;

  private static final int WOODED = 13;
  private static final int EDGES = 14;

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
    if (most * calm <= bit(x, z)) return CityRenderer.GRASS;
    return most == moss ? MOSS : most == teal ? TEAL : VIOLET;
  }

  /** From 0 where nothing is like that to 1 where everything is. */
  private double strength(double amount, double reason) {
    return Math.clamp((reason * amount - ENOUGH) / (FADE * Math.max(1, look.soft)) + 0.5, 0, 1);
  }

  private static double near(Room of, double far, int x, int z) {
    return of.has(x, z) ? Math.clamp(1 - of.at(x, z) / far, 0, 1) : 0;
  }

  /** From 0 to 1, much the same as right beside it. */
  private double bit(int x, int z) {
    double grain = new SplittableRandom(x * 341_873_128_712L + z * 132_897_987_541L).nextDouble();
    return 0.02 + 0.96 * (0.45 * grain + 0.55 * (1 + shape.wave(EDGES, BITS, x, z)) / 2);
  }
}
