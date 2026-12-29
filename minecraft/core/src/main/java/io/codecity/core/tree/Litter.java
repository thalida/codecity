package io.codecity.core.tree;

import io.codecity.core.settings.TreeLook;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeSet;

/** What a tree drops on the ground under it: petals, leaves or snow, thickest at its trunk. */
public final class Litter {
  /** As many as the game has pieces of petals or leaves in one block. */
  private static final int MOST = 4;

  /** About how many blocks wide a patch is. */
  private static final int PATCH = 4;

  private static final List<String> WAYS = List.of("north", "east", "south", "west");

  private Litter() {}

  /** How far from its trunk any of it lies. */
  public static double reach(CityTree t, TreeLook look) {
    return look.litterAmount() == 0 ? 0 : t.width() / 2 * look.litterReach();
  }

  /** What lies beside a tree at a place counted from its trunk, or null for nothing. */
  public static String at(CityTree t, int x, int z, TreeLook look) {
    double far = Math.hypot(x, z) / Math.max(1, reach(t, look));
    if (far >= 1) return null;
    SplittableRandom random =
        new SplittableRandom(t.seed() ^ (x * 73_856_093L ^ z * 83_492_791L));
    double here = look.litterAmount() * (1 - far * far);
    if (patches(t.seed(), x, z) >= here) return null;
    int pieces = 1 + (int) (random.nextDouble() * here * MOST);
    double from = patches(~t.seed(), x, z);
    return block(look.litter(t.when(), from), Math.min(MOST, pieces), WAYS.get(random.nextInt(4)));
  }

  /** From 0 to 1, and about the same a step away, so it lies in patches and not in specks. */
  private static double patches(long seed, int x, int z) {
    int left = Math.floorDiv(x, PATCH);
    int back = Math.floorDiv(z, PATCH);
    double i = Math.floorMod(x, PATCH) / (double) PATCH;
    double j = Math.floorMod(z, PATCH) / (double) PATCH;
    double near = mix(luck(seed, left, back), luck(seed, left + 1, back), i);
    double away = mix(luck(seed, left, back + 1), luck(seed, left + 1, back + 1), i);
    return mix(near, away, j);
  }

  private static double mix(double a, double b, double t) {
    return a + (b - a) * t;
  }

  private static double luck(long seed, int x, int z) {
    return new SplittableRandom(seed ^ (x * 19_349_663L ^ z * 83_492_791L)).nextDouble();
  }

  /** Every block that can lie under a tree with this look. */
  public static Set<String> palette(TreeLook look) {
    Set<String> out = new TreeSet<>();
    for (String block : look.litters())
      for (int n = 1; n <= MOST; n++) for (String way : WAYS) out.add(block(block, n, way));
    return out;
  }

  private static String block(String block, int pieces, String way) {
    return switch (block) {
      case "minecraft:snow" -> snow((pieces + 1) / 2);
      case "minecraft:leaf_litter" -> block + "[segment_amount=" + pieces + ",facing=" + way + "]";
      default -> block + "[flower_amount=" + pieces + ",facing=" + way + "]";
    };
  }

  /** @param thick how many of the eight layers that fill a block */
  public static String snow(int thick) {
    return "minecraft:snow[layers=" + thick + "]";
  }
}
