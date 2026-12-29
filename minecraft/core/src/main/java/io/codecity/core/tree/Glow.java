package io.codecity.core.tree;

import io.codecity.core.layout.Facing;
import io.codecity.core.settings.TreeGlow;
import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.HashMap;
import java.util.Map;

/** Lights up a tree that has grown: hidden light and lamps in its leaves, berries and lichen. */
public final class Glow {
  private static final int[][] AROUND = {
    {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
  };

  private Glow() {}

  /** The same tree always gets the same lights. */
  public static Map<Spot, Part> on(Map<Spot, Part> tree, long seed, TreeGlow look) {
    Map<Spot, Part> out = new HashMap<>(tree);
    tree.forEach(
        (s, part) -> {
          switch (part) {
            case Part.Leaves l -> leaves(tree, out, s, seed, look);
            case Part.Wood w -> bark(tree, out, s, seed, look);
            default -> {}
          }
        });
    return out;
  }

  private static void leaves(
      Map<Spot, Part> tree, Map<Spot, Part> out, Spot s, long seed, TreeGlow look) {
    boolean deep = true;
    for (int[] to : AROUND) deep &= tree.containsKey(beside(s, to[0], to[1], to[2]));
    boolean due =
        Math.floorMod(s.x(), look.every()) == 0
            && Math.floorMod(s.y(), look.every()) == 0
            && Math.floorMod(s.z(), look.every()) == 0;
    // Out of sight, or there would be a hole in the leaves.
    if (deep && due && look.inside() > 0) out.put(s, new Part.Light());
    else if (!deep && Tree.noise(seed, s) < look.lamps()) out.put(s, new Part.Lamp());
    Spot under = beside(s, 0, -1, 0);
    if (tree.containsKey(under)) return;
    double chance = Tree.noise(seed + 1, s);
    if (chance >= look.berries()) return;
    int asked = 1 + (int) (chance / look.berries() * look.longest());
    int free = 0;
    while (free < asked && !tree.containsKey(beside(under, 0, -free, 0))) free++;
    for (int n = 0; n < free; n++)
      out.put(beside(under, 0, -n, 0), new Part.Berries(n == free - 1));
  }

  private static void bark(
      Map<Spot, Part> tree, Map<Spot, Part> out, Spot s, long seed, TreeGlow look) {
    if (s.y() < 0) return;
    for (Facing side : Facing.values()) {
      int x = side == Facing.EAST ? 1 : side == Facing.WEST ? -1 : 0;
      int z = side == Facing.SOUTH ? 1 : side == Facing.NORTH ? -1 : 0;
      Spot at = beside(s, x, 0, z);
      if (tree.containsKey(at) || Tree.noise(seed + 2 + side.ordinal(), s) >= look.lichen()) continue;
      out.putIfAbsent(at, new Part.Lichen(opposite(side)));
    }
  }

  private static Facing opposite(Facing side) {
    return switch (side) {
      case NORTH -> Facing.SOUTH;
      case SOUTH -> Facing.NORTH;
      case EAST -> Facing.WEST;
      case WEST -> Facing.EAST;
    };
  }

  private static Spot beside(Spot s, int x, int y, int z) {
    return new Spot(s.x() + x, s.y() + y, s.z() + z);
  }
}
