package io.codecity.core.render;

import io.codecity.core.layout.Axis;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Litter;
import io.codecity.core.tree.Moonlight;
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
  /** How many layers of snow fill a block. */
  private static final double SNOW = 8;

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
  private record Grown(int foot, Map<Spot, Part> parts, Set<Spot> lights) {}

  public Trees(List<CityTree> trees, TreeLook look) {
    this.look = look;
    for (CityTree t : trees) {
      int out = reach(t, look);
      for (int cx = (t.x() - out) >> 4; cx <= (t.x() + out) >> 4; cx++)
        for (int cz = (t.z() - out) >> 4; cz <= (t.z() + out) >> 4; cz++)
          chunks.computeIfAbsent(CityRenderer.key(cx, cz), k -> new ArrayList<>()).add(t);
    }
  }

  /** How far from its trunk any of a tree is, and what lies under it. */
  static int reach(CityTree t, TreeLook look) {
    // Roots reach out too, but never farther than the longest branch.
    double tree = Tree.farthest(t.height(), t.width(), look.form(t.grown(), t.when()));
    return (int) Math.ceil(Math.max(tree, Litter.reach(t, look)));
  }

  /** Every block a tree with this look can have. */
  static Set<String> palette(TreeLook look) {
    Set<String> out = new TreeSet<>();
    for (Axis along : new Axis[] {null, Axis.X, Axis.Y})
      for (String wood : look.woods()) out.add(wood(wood, along));
    for (String leaves : look.months()) out.add(leaves(leaves));
    out.add(light(look));
    for (int thick = 1; thick <= 8; thick++) out.add(Litter.snow(thick));
    out.addAll(Litter.palette(look));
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
            if (y > low) {
              String block = block(part, t, look);
              if (part instanceof Part.Wood) blocks.put(new Spot(x, y, z), block);
              else blocks.putIfAbsent(new Spot(x, y, z), block);
            }
            // Where the ground falls away under a trunk or root, it goes on down to it.
            if (s.y() <= 0 && part instanceof Part.Wood w && w.along() == null)
              for (int down = y - 1; down > low; down--)
                blocks.put(new Spot(x, down, z), block(part, t, look));
          });
    }
    litter(chunk, ground, blocks);
    // Last, so none of it is where another tree's leaves are.
    for (CityTree t : chunks.getOrDefault(CityRenderer.key(chunk.minX() >> 4, chunk.minZ() >> 4), List.of())) {
      Grown g = grown(t, foot);
      for (Spot s : g.lights) {
        int x = t.x() + s.x();
        int z = t.z() + s.z();
        int y = g.foot + 1 + s.y();
        if (!chunk.contains(x, z)) continue;
        int low = ground[(z - chunk.minZ()) * size + x - chunk.minX()];
        // Clear of the plants that grow there.
        if (low != CityRenderer.BUILT && y > low + 2) blocks.putIfAbsent(new Spot(x, y, z), light(look));
      }
    }
    blocks.forEach((s, block) -> out.set(s.x(), s.y(), s.z(), block));
  }

  /** On open ground only, and never where a trunk or a root is. */
  private void litter(BlockRect chunk, int[] ground, Map<Spot, String> blocks) {
    int size = chunk.maxX() - chunk.minX();
    for (CityTree t : chunks.getOrDefault(CityRenderer.key(chunk.minX() >> 4, chunk.minZ() >> 4), List.of()))
      for (int i = 0; i < ground.length; i++) {
        if (ground[i] == CityRenderer.BUILT) continue;
        int x = chunk.minX() + i % size;
        int z = chunk.minZ() + i / size;
        String block = Litter.at(t, x - t.x(), z - t.z(), look);
        if (block != null) blocks.putIfAbsent(new Spot(x, ground[i] + 1, z), block);
      }
  }

  /** The tree that a block belongs to, or null, by the same rules as they're drawn. */
  public CityTree at(int x, int y, int z, ToIntFunction<CityTree> foot) {
    CityTree wood = null;
    CityTree leaves = null;
    CityTree under = null;
    for (CityTree t : chunks.getOrDefault(CityRenderer.key(x >> 4, z >> 4), List.of())) {
      Grown g = grown(t, foot);
      Part here = g.parts.get(new Spot(x - t.x(), y - g.foot - 1, z - t.z()));
      if (here instanceof Part.Wood) wood = t;
      if (here != null && leaves == null) leaves = t;
      boolean below = y <= g.foot;
      if (below && g.parts.get(new Spot(x - t.x(), 0, z - t.z())) instanceof Part.Wood) under = t;
    }
    return wood != null ? wood : leaves != null ? leaves : under;
  }

  /** Every part of a tree, counted from its trunk on the ground. */
  public static Map<Spot, Part> shape(CityTree t, TreeLook look) {
    return Tree.grow(t.seed(), t.height(), t.width(), look.form(t.grown(), t.when()));
  }

  /** The outside of a tree over the ground, counted from the block its trunk stands in. */
  public static float[] skin(CityTree t, TreeLook look) {
    Map<Spot, Part> parts = shape(t, look);
    int out = 0;
    int high = 0;
    for (Spot s : parts.keySet()) {
      out = Math.max(out, Math.max(Math.abs(s.x()), Math.abs(s.z())));
      high = Math.max(high, s.y() + 1);
    }
    int wide = 2 * out + 1;
    Skin skin = new Skin(wide, high, wide);
    for (var e : parts.entrySet()) {
      Spot s = e.getKey();
      int x = s.x() + out;
      int z = s.z() + out;
      if (s.y() < 0) continue;
      if (e.getValue() instanceof Part.Snow snow)
        skin.add(x, s.y(), z, x + 1, s.y() + snow.thick() / SNOW, z + 1);
      else skin.add(x, s.y(), z);
    }
    float[] sides = skin.sides();
    for (int i = 0; i < sides.length; i += 3) {
      sides[i] -= out;
      sides[i + 2] -= out;
    }
    return sides;
  }

  private Grown grown(CityTree t, ToIntFunction<CityTree> foot) {
    synchronized (grown) {
      Grown known = grown.get(t);
      if (known != null) return known;
    }
    Map<Spot, Part> parts = shape(t, look);
    Grown now = new Grown(foot.applyAsInt(t), parts, lights(parts, look));
    synchronized (grown) {
      grown.put(t, now);
    }
    return now;
  }

  private static Set<Spot> lights(Map<Spot, Part> tree, TreeLook look) {
    return look.light() == 0 ? Set.of() : Moonlight.around(tree, look.lightEvery());
  }

  /** One tree by itself on level ground, whose lowest blocks are at 0. */
  public static Map<Spot, String> alone(CityTree t, TreeLook look) {
    Map<Spot, String> out = new HashMap<>();
    Map<Spot, Part> tree = shape(t, look);
    lights(tree, look).forEach(s -> out.put(s, light(look)));
    tree
        .forEach(
            (s, part) -> {
              if (s.y() < 0) return;
              out.put(s, block(part, t, look));
            });
    int far = (int) Math.ceil(Litter.reach(t, look));
    for (int x = -far; x <= far; x++)
      for (int z = -far; z <= far; z++) {
        String block = Litter.at(t, x, z, look);
        if (block != null) out.putIfAbsent(new Spot(x, 0, z), block);
      }
    return out;
  }

  private static String block(Part part, CityTree t, TreeLook look) {
    return switch (part) {
      case Part.Wood w -> wood(look.wood(t.when()), w.along());
      case Part.Snow s -> Litter.snow(s.thick());
      case Part.Leaves l -> leaves(look.leaves(t.when()));
    };
  }

  private static String light(TreeLook look) {
    return "minecraft:light[level=" + look.light() + "]";
  }

  private static String wood(String block, Axis along) {
    return block + "[axis=" + (along == null ? "y" : along == Axis.X ? "x" : "z") + "]";
  }

  /** Without this the game takes away leaves that are far from a log. */
  private static String leaves(String block) {
    return block + "[persistent=true]";
  }
}
