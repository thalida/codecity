package io.codecity.core.render;

import io.codecity.core.amount.Scale;
import java.util.Arrays;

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
   * @param size about how many blocks wide those areas are
   * @param step how many times as big anything is as the next smaller one of its kind
   * @param soft about how many blocks it takes where one mixes with the next
   * @param from how much of any reason it takes for half the land to follow it
   */
  public record Look(
      double glades, double moss, double marsh, double shade, double size, double step,
      double soft, double from) {
    static final Look NONE = new Look(0, 0, 0, 0, 1, 1, 1, 1);

    /** About how many blocks wide the patches inside those areas are. */
    double patch() {
      return size / step;
    }

    /** Up to how many blocks away something still counts as beside it, as woods and water do. */
    double near() {
      return patch() / step;
    }

    /** About how many blocks wide the smallest clumps are. */
    double clump() {
      return near() / step;
    }
  }

  private static final int WOODED = 13;
  private static final int TONGUES = 14;
  private static final int CLUMPS = 17;
  private static final int MARSHES = 19;
  private static final int SHADES = 20;

  private final Look look;
  private final Plains.Shape shape;
  private final Room water;
  private final Room trees;
  private final Scale hills;
  private final Scale dips;

  /** @param heights how high the land of this island is, here and there, over the streets */
  Cover(Look look, Plains.Shape shape, Room water, Room trees, int[] heights) {
    this.look = look;
    this.shape = shape;
    this.water = water;
    this.trees = trees;
    hills = Scale.of(Arrays.stream(heights).filter(h -> h > 0).asDoubleStream());
    dips = Scale.of(Arrays.stream(heights).filter(h -> h < 0).mapToDouble(h -> -h));
  }

  /** @param height of the land over the streets */
  String at(int x, int z, double height) {
    double tint = shape.tint(x, z);
    double wet = near(water, x, z);
    double low = height < 0 ? dips.at(-height).share() : 0;
    double high = height > 0 ? hills.at(height).share() : 0;
    // The grass drifts between the same two colors, so each goes where it already looks like that.
    double teal = strength(look.glades, wet + low * (1 - tint));
    double violet = strength(look.glades, high * (1 + tint) - wet);
    double woods = near(trees, x, z);
    double moss = strength(look.moss, half(woods, shape.wave(WOODED, look.size, x, z)));
    double most = Math.max(moss, Math.max(teal, violet));
    double clump = (1 + uneven(x, z)) / 2;
    if (most <= clump) return CityRenderer.GRASS;
    if (most == moss) {
      double dark = half(woods, shape.wave(SHADES, look.patch(), x, z));
      return strength(look.shade, dark) > clump ? SHADE : MOSS;
    }
    if (most != teal) return VIOLET;
    double marsh = half(low, shape.wave(MARSHES, look.size, x, z));
    return strength(look.marsh, marsh) > clump ? MARSH : TEAL;
  }

  /** As much of a reason as it takes for half of wherever the first one is all there. */
  private double half(double reason, double wave) {
    return look.from * reason * (1 + wave);
  }

  /** From 0 where nothing is like that to 1 where everything is. */
  private double strength(double amount, double reason) {
    if (amount <= 0) return 0;
    double mixed = Math.max(1, look.soft) / look.patch();
    return Math.clamp((reason * amount - look.from) / mixed + 0.5, 0, 1);
  }

  private double near(Room of, int x, int z) {
    return of.has(x, z) ? Math.clamp(1 - of.at(x, z) / look.near(), 0, 1) : 0;
  }

  /** From -1 to 1, in rounded tongues and smaller clumps, and never in single blocks. */
  double uneven(int x, int z) {
    double tongues = shape.wave(TONGUES, look.near(), x, z);
    double clumps = shape.wave(CLUMPS, look.clump(), x, z);
    return (look.step * tongues + clumps) / (look.step + 1);
  }
}
