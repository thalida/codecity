package io.codecity.core.render;

import io.codecity.core.layout.Axis;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Tree;
import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToIntFunction;

/** The trees around a city as blocks, one chunk at a time. */
public final class Trees {
  /** Enough for every tree that touches the few chunks made at once. */
  private static final int KEPT = 256;

  private final TreeLook look;
  private final Map<Long, List<CityTree>> chunks = new HashMap<>();
  private final Map<CityTree, Grown> grown =
      new LinkedHashMap<>(KEPT, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CityTree, Grown> eldest) {
          return size() > KEPT;
        }
      };

  /** @param foot the ground its trunk stands on */
  private record Grown(int foot, Map<Spot, Part> parts) {}

  Trees(List<CityTree> trees, TreeLook look) {
    this.look = look;
    for (CityTree t : trees) {
      // Roots reach out too, but never farther than the longest branch.
      int out = (int) Math.ceil(Tree.farthest(t.height(), t.width(), look.form(t.grown())));
      for (int cx = (t.x() - out) >> 4; cx <= (t.x() + out) >> 4; cx++)
        for (int cz = (t.z() - out) >> 4; cz <= (t.z() + out) >> 4; cz++)
          chunks.computeIfAbsent(CityRenderer.key(cx, cz), k -> new ArrayList<>()).add(t);
    }
  }

  /** Every block a tree with this look can have. */
  static Set<String> palette(TreeLook look) {
    Set<String> out = new TreeSet<>();
    for (Axis along : new Axis[] {null, Axis.X, Axis.Y})
      for (String wood : look.woods()) out.add(wood(wood, along));
    for (String leaves : look.months()) out.add(leaves(leaves));
    return out;
  }

  /**
   * What stands in a chunk, over its ground.
   *
   * @param ground how high every column is, or {@link CityRenderer#BUILT} where nothing may hang
   * @param foot how high the ground is anywhere
   */
  void draw(BlockRect chunk, int[] ground, ToIntFunction<CityTree> foot, BlockSink out) {
    int size = chunk.maxX() - chunk.minX();
    Map<Spot, String> blocks = new HashMap<>();
    for (CityTree t : chunks.getOrDefault(CityRenderer.key(chunk.minX() >> 4, chunk.minZ() >> 4), List.of())) {
      Grown g = grown(t, foot);
      g.parts.forEach(
          (s, part) -> {
            int x = t.x() + s.x();
            int z = t.z() + s.z();
            if (!chunk.contains(x, z)) return;
            int low = ground[(z - chunk.minZ()) * size + x - chunk.minX()];
            int y = g.foot + 1 + s.y();
            if (low == CityRenderer.BUILT) return;
            switch (part) {
              case Part.Wood w -> {
                if (y > low) blocks.put(new Spot(x, y, z), wood(look.wood(t.when()), w.along()));
                // Where the ground falls away under a trunk or root, it goes on down to it.
                if (s.y() <= 0 && w.along() == null)
                  for (int down = y - 1; down > low; down--)
                    blocks.put(new Spot(x, down, z), wood(look.wood(t.when()), null));
              }
              case Part.Leaves l -> {
                if (y > low)
                  blocks.putIfAbsent(
                      new Spot(x, y, z), leaves(look.leaves(t.when(), l.light())));
              }
            }
          });
    }
    blocks.forEach((s, block) -> out.set(s.x(), s.y(), s.z(), block));
  }

  private Grown grown(CityTree t, ToIntFunction<CityTree> foot) {
    synchronized (grown) {
      Grown known = grown.get(t);
      if (known != null) return known;
    }
    Grown now = new Grown(foot.applyAsInt(t), parts(t, look));
    synchronized (grown) {
      grown.put(t, now);
    }
    return now;
  }

  private static Map<Spot, Part> parts(CityTree t, TreeLook look) {
    return Tree.grow(t.seed(), t.height(), t.width(), look.form(t.grown()));
  }

  /** One tree by itself on level ground, whose lowest blocks are at 0. */
  public static Map<Spot, String> alone(CityTree t, TreeLook look) {
    Map<Spot, String> out = new HashMap<>();
    parts(t, look)
        .forEach(
            (s, part) -> {
              if (s.y() < 0) return;
              out.put(
                  s,
                  switch (part) {
                    case Part.Wood w -> wood(look.wood(t.when()), w.along());
                    case Part.Leaves l -> leaves(look.leaves(t.when(), l.light()));
                  });
            });
    return out;
  }

  private static String wood(String block, Axis along) {
    return block + "[axis=" + (along == null ? "y" : along == Axis.X ? "x" : "z") + "]";
  }

  /** Without this the game takes away leaves that are far from a log. */
  private static String leaves(String block) {
    return block + "[persistent=true]";
  }
}
