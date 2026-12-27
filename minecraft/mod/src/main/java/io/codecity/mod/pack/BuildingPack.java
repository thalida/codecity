package io.codecity.mod.pack;

import io.codecity.core.pack.Choose;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.pack.Shape.Grown;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The buildings and palettes of one pack, and which of them a file gets. */
public record BuildingPack(Map<String, Building> buildings, PackDraft draft) {
  /**
   * What CodeCity knows about a file.
   *
   * @param age from 0 (just edited) to 100 (oldest)
   * @param file a number of its own, so it always gets the same building
   */
  public record Wanted(int plot, int floors, String color, double age, long file) {}

  /**
   * One file's building in its yard, counted from the plot's left corner at the back. Row 0 stands on
   * the street's ground, and the rows below it replace that ground.
   *
   * @param at where on the plot the building stands
   * @param size of the building alone
   */
  public record Made(
      String building, String yard, String palette, Vec3i at, Vec3i size,
      Map<BlockPos, BlockState> blocks) {}

  /**
   * Names of the buildings that can be this size and fill the plot from side to side, in a steady
   * order. If none does, the ones that come closest, so a file is only left out when nothing fits.
   */
  public List<String> fitting(Wanted w) {
    TreeMap<String, Integer> beside = beside(w, free(w));
    if (beside.isEmpty()) return List.of();
    int most = Math.max(draft.mostBeside().orElse(w.plot), Collections.min(beside.values()));
    beside.values().removeIf(empty -> empty > most);
    return List.copyOf(beside.keySet());
  }

  /** How many blocks stay free on each side: what the pack asks for, or none if nothing fits then. */
  private int free(Wanted w) {
    if (!SettingsLoader.yards()) return 0;
    return beside(w, draft.leastAround()).isEmpty() ? 0 : draft.leastAround();
  }

  /** How much of the plot each building that fits leaves empty beside it. */
  private TreeMap<String, Integer> beside(Wanted w, int free) {
    TreeMap<String, Integer> out = new TreeMap<>();
    buildings.forEach(
        (name, b) -> {
          if (b.isYard()) return;
          b.shape()
              .on(w.plot, free, w.floors, w.file)
              .ifPresent(g -> out.put(name, g.beside(w.plot)));
        });
    return out;
  }

  /** The name of the file's building, or empty if the pack has none that fits. */
  public Optional<String> pick(Wanted w) {
    return Choose.one(fitting(w), n -> buildings.get(n).frequency(), w.file, 1);
  }

  /** How many rows a fitting building reaches above the street. */
  public int top(Wanted w, String name) {
    Building b = buildings.get(name);
    return b.shape().on(w.plot, free(w), w.floors, w.file).orElseThrow().y().length - b.ground();
  }

  /** The palette a file gets, or empty if the pack has none. */
  public Optional<String> palette(Wanted w) {
    return Choose.one(draft.palettes(), draft::frequency, w.file, 2);
  }

  /** One of the fitting buildings, in a palette of choice. Without one, only the file's color. */
  public Made make(Wanted w, String name, Optional<String> palette, Builder builder) {
    Palette paint =
        palette
            .map(p -> new Palette(draft, p, w.color, w.age))
            .orElseGet(() -> Palette.plain(w.color, w.age));
    Building b = buildings.get(name);
    Grown grown = b.shape().on(w.plot, free(w), w.floors, w.file).orElseThrow();
    Vec3i size = new Vec3i(grown.x().length, grown.y().length, grown.z().length);
    int behind = w.plot - size.getZ();
    Vec3i at =
        new Vec3i(
            (w.plot - size.getX()) / 2, -b.ground(),
            SettingsLoader.yards() ? behind / 2 : behind);
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    builder.build(b, grown, paint, w.file).forEach((p, s) -> blocks.put(p.offset(at), s));
    // Found in the building as it was built, since a palette may take the door away with age.
    Map<BlockPos, BlockState> built = asBuilt(b, grown, at);
    dropHanging(blocks, built, blocks.keySet());
    Set<BlockPos> marked = new HashSet<>();
    Builder.grow(b, grown)
        .forEach(
            (to, from) -> {
              if (b.isWayIn(from)) marked.add(to.offset(at));
            });
    OptionalInt door = Building.door(marked, built);
    Map<String, Grown> yards = new TreeMap<>();
    buildings.forEach(
        (n, y) -> {
          if (y.isYard() && SettingsLoader.yards())
            y.shape()
                .over(w.plot, w.file, y.gate(), door)
                .ifPresent(g -> yards.put(n, g));
        });
    Optional<String> yard =
        Choose.one(List.copyOf(yards.keySet()), n -> buildings.get(n).frequency(), w.file, 3);
    yard.ifPresent(
        n -> {
          Building y = buildings.get(n);
          Vec3i down = new Vec3i(0, -y.ground(), 0);
          Map<BlockPos, BlockState> own = new HashMap<>();
          builder.build(y, yards.get(n), paint, w.file)
              .forEach((p, s) -> own.put(p.offset(down), s));
          Set<BlockPos> house = new HashSet<>(blocks.keySet());
          around(blocks, built, own, pieces(y, yards.get(n), down), w.plot);
          asBuilt(y, yards.get(n), down).forEach(built::putIfAbsent);
          Set<BlockPos> outside = new HashSet<>(blocks.keySet());
          outside.removeAll(house);
          dropHanging(blocks, built, outside);
        });
    return new Made(name, yard.orElse(""), palette.orElse(""), at, size, blocks);
  }

  /** The building at its size with its own blocks, before a palette or age changes any. */
  private static Map<BlockPos, BlockState> asBuilt(Building b, Grown grown, Vec3i at) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    Builder.grow(b, grown).forEach((to, from) -> out.put(to.offset(at), b.blocks().get(from)));
    return out;
  }

  /**
   * Adds the yard everywhere outside the building: next to it, under one that floats, and on top of
   * one that is dug in. Its ground goes on below the building, which may have a cellar in it.
   *
   * @param built the building when new, so its yard is the same at every age
   */
  private static void around(
      Map<BlockPos, BlockState> building, Map<BlockPos, BlockState> built,
      Map<BlockPos, BlockState> yard, Map<BlockPos, Piece> pieces, int plot) {
    Set<BlockPos> house = built.keySet();
    Set<BlockPos> crowded = crowded(house, yard, pieces, outside(house, yard.keySet(), plot), plot);
    Map<BlockPos, BlockPos> ground = ground(pieces.keySet(), crowded, plot);
    int deep = yard.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0);
    for (var g : ground.entrySet())
      for (int y = deep; y < 0; y++) {
        BlockState s = yard.get(g.getValue().atY(y));
        if (s == null) continue;
        BlockPos p = g.getKey().atY(y);
        // Ground the building lost to age shows the yard's, but what was dug out stays that way.
        boolean worn = building.containsKey(p) && building.get(p).isAir() && !built.get(p).isAir();
        if (worn) building.put(p, s);
        else building.putIfAbsent(p, s);
      }
    yard.forEach(
        (p, s) -> {
          if (p.getY() >= 0 && !crowded.contains(p)) building.putIfAbsent(p, s);
        });
  }

  /**
   * Every spot as high as the yard goes that is reached from beside the plot without going up or
   * down, so what has walls all around is inside even without a roof.
   */
  private static Set<BlockPos> outside(Set<BlockPos> house, Set<BlockPos> yard, int plot) {
    Set<BlockPos> out = new HashSet<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    int top = yard.stream().mapToInt(BlockPos::getY).max().orElse(0);
    for (int y = 0; y <= top; y++)
      for (int i = 0; i < plot; i++)
        for (int edge : new int[] {0, plot - 1})
          for (BlockPos p : List.of(new BlockPos(i, y, edge), new BlockPos(edge, y, i)))
            if (!house.contains(p) && out.add(p)) next.add(p);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.Plane.HORIZONTAL) {
        BlockPos to = p.relative(d);
        boolean near =
            Math.min(to.getX(), to.getZ()) >= 0 && Math.max(to.getX(), to.getZ()) < plot;
        if (near && !house.contains(to) && out.add(to)) next.add(to);
      }
    }
    return out;
  }

  /** Takes away which of these were held up as built, once what held them is gone. */
  private static void dropHanging(
      Map<BlockPos, BlockState> blocks, Map<BlockPos, BlockState> built, Set<BlockPos> which) {
    Set<BlockPos> left = solid(blocks);
    Set<BlockPos> hanging = held(solid(built));
    hanging.retainAll(left);
    hanging.retainAll(which);
    hanging.removeAll(held(left));
    hanging.forEach(p -> blocks.put(p, Blocks.AIR.defaultBlockState()));
  }

  /** Where there is something to stand on. Invisible light carries nothing. */
  private static Set<BlockPos> solid(Map<BlockPos, BlockState> blocks) {
    Set<BlockPos> out = new HashSet<>();
    blocks.forEach(
        (p, s) -> {
          if (!s.isAir() && !s.is(Blocks.LIGHT)) out.add(p);
        });
    return out;
  }

  /** The blocks that something carries, down to the ones on the ground. */
  private static Set<BlockPos> held(Set<BlockPos> blocks) {
    Set<BlockPos> out = new HashSet<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    for (BlockPos p : blocks) if (p.getY() == 0 && out.add(p)) next.add(p);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        if (blocks.contains(to) && out.add(to)) next.add(to);
      }
    }
    return out;
  }

  /** For every spot of the plot the closest of these, whose ground carries on there. */
  private static Map<BlockPos, BlockPos> nearest(Set<BlockPos> open, int plot) {
    Map<BlockPos, BlockPos> out = new HashMap<>();
    Deque<BlockPos> next = new ArrayDeque<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        BlockPos p = new BlockPos(x, 0, z);
        if (!open.contains(p)) continue;
        out.put(p, p);
        next.add(p);
      }
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.Plane.HORIZONTAL) {
        BlockPos to = p.relative(d);
        if (Math.min(to.getX(), to.getZ()) < 0 || Math.max(to.getX(), to.getZ()) >= plot) continue;
        if (out.putIfAbsent(to, out.get(p)) == null) next.add(to);
      }
    }
    return out;
  }

  /** One thing in a yard, and how far a repeat moved it: every copy is a thing of its own. */
  private record Piece(int number, int across, int back) {}

  private static Map<BlockPos, Piece> pieces(Building yard, Grown grown, Vec3i at) {
    Map<BlockPos, Piece> out = new HashMap<>();
    Builder.grow(yard, grown)
        .forEach(
            (to, from) ->
                yard.piece(from)
                    .ifPresent(
                        n ->
                            out.put(
                                to.offset(at),
                                new Piece(n, to.getX() - from.getX(), to.getZ() - from.getZ()))));
    return out;
  }

  /**
   * Where the ground of every spot comes from: a thing that stays has its own, and everything else
   * goes on from the closest ground that belongs to nothing. A fence's foot never spreads inwards.
   */
  private static Map<BlockPos, BlockPos> ground(
      Set<BlockPos> pieces, Set<BlockPos> crowded, int plot) {
    Set<BlockPos> plain = new HashSet<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) plain.add(new BlockPos(x, 0, z));
    pieces.forEach(p -> { if (p.getY() < 0) plain.remove(p.atY(0)); });
    Set<BlockPos> inner = new HashSet<>(plain);
    inner.removeIf(p -> onEdge(p, plot));
    Map<BlockPos, BlockPos> out = nearest(inner.isEmpty() ? plain : inner, plot);
    plain.forEach(p -> out.put(p, p));
    pieces.forEach(p -> { if (p.getY() < 0 && !crowded.contains(p)) out.put(p.atY(0), p.atY(0)); });
    return out;
  }

  /**
   * What the building leaves no room for, or has its own ground under. A thing it only reaches a
   * part of goes whole. What stands on the plot's edge may stand on the building's ground.
   */
  private static Set<BlockPos> crowded(
      Set<BlockPos> house, Map<BlockPos, BlockState> yard, Map<BlockPos, Piece> pieces,
      Set<BlockPos> outside, int plot) {
    Set<BlockPos> out = new HashSet<>();
    Set<Piece> gone = new HashSet<>();
    for (BlockPos p : yard.keySet()) {
      Piece piece = pieces.get(p);
      boolean ground = p.getY() < 0;
      if (ground && piece == null) continue;
      boolean room =
          !house.contains(p) && outside.contains(ground ? p.atY(0) : p)
              && (ground || onEdge(p, plot) && piece == null || !onItsGround(house, p));
      if (room) continue;
      if (piece == null) out.add(p);
      else gone.add(piece);
    }
    pieces.forEach((p, piece) -> { if (gone.contains(piece)) out.add(p); });
    return out;
  }

  private static boolean onEdge(BlockPos p, int plot) {
    return Math.min(p.getX(), p.getZ()) == 0 || Math.max(p.getX(), p.getZ()) == plot - 1;
  }

  /** Whether the building has its own ground below, with none of its roof in between. */
  private static boolean onItsGround(Set<BlockPos> house, BlockPos p) {
    for (int y = p.getY(); y >= 0; y--) if (house.contains(p.atY(y))) return false;
    return house.contains(p.atY(-1));
  }
}
