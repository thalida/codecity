package io.codecity.core.render;

import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Glow;
import io.codecity.core.tree.Tree;
import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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

  public Trees(List<CityTree> trees, TreeLook look) {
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
    out.addAll(look.glow().blocks());
    out.add(light(look));
    for (boolean tip : new boolean[] {true, false}) out.add(berries(tip));
    for (Facing on : Facing.values()) out.add(lichen(on));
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
    blocks.forEach((s, block) -> out.set(s.x(), s.y(), s.z(), block));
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
      if (here != null && !(here instanceof Part.Wood) && leaves == null) leaves = t;
      boolean below = y <= g.foot;
      if (below && g.parts.get(new Spot(x - t.x(), 0, z - t.z())) instanceof Part.Wood) under = t;
    }
    return wood != null ? wood : leaves != null ? leaves : under;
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
    Map<Spot, Part> tree = Tree.grow(t.seed(), t.height(), t.width(), look.form(t.grown()));
    return Glow.on(tree, t.seed(), look.glow());
  }

  /** One tree by itself on level ground, whose lowest blocks are at 0. */
  public static Map<Spot, String> alone(CityTree t, TreeLook look) {
    Map<Spot, String> out = new HashMap<>();
    parts(t, look)
        .forEach(
            (s, part) -> {
              if (s.y() < 0) return;
              out.put(s, block(part, t, look));
            });
    return out;
  }

  private static String block(Part part, CityTree t, TreeLook look) {
    return switch (part) {
      case Part.Wood w -> wood(look.wood(t.when()), w.along());
      case Part.Leaves l -> leaves(look.leaves(t.when(), l.light()));
      case Part.Light l -> light(look);
      case Part.Lamp l -> look.lamp(t.when());
      case Part.Berries b -> berries(b.tip());
      case Part.Lichen l -> lichen(l.on());
    };
  }

  private static String light(TreeLook look) {
    return "minecraft:light[level=" + look.glow().inside() + "]";
  }

  /** As old as they get, so they never grow any longer. */
  private static String berries(boolean tip) {
    return tip
        ? "minecraft:cave_vines[age=25,berries=true]"
        : "minecraft:cave_vines_plant[berries=true]";
  }

  private static String lichen(Facing on) {
    return "minecraft:glow_lichen[" + on.name().toLowerCase(Locale.ROOT) + "=true]";
  }

  private static String wood(String block, Axis along) {
    return block + "[axis=" + (along == null ? "y" : along == Axis.X ? "x" : "z") + "]";
  }

  /** Without this the game takes away leaves that are far from a log. */
  private static String leaves(String block) {
    return block + "[persistent=true]";
  }
}
