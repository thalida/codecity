package io.codecity.core.tree;

import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Where light nobody can see hangs in the air around a tree, so its leaves show at night. */
public final class Moonlight {
  /** How far from the leaves, so none of it is brighter than the rest. */
  private static final int OUT = 2;
  /** Over the plants on the ground. */
  private static final int LOWEST = 2;

  private Moonlight() {}

  /** @param every how many blocks apart */
  public static Set<Spot> around(Map<Spot, Part> tree, int every) {
    Set<Spot> out = new HashSet<>();
    tree.forEach(
        (s, part) -> {
          if (!(part instanceof Part.Leaves)) return;
          for (int x = first(s.x(), every); x <= s.x() + OUT; x += every)
            for (int y = first(s.y(), every); y <= s.y() + OUT; y += every)
              for (int z = first(s.z(), every); z <= s.z() + OUT; z += every) {
                Spot at = new Spot(x, y, z);
                if (y >= LOWEST && !tree.containsKey(at)) out.add(at);
              }
        });
    return out;
  }

  private static int first(int near, int every) {
    return Math.ceilDiv(near - OUT, every) * every;
  }
}
