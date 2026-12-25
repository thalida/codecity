package io.codecity.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;

/**
 * One floor plan: which part of a building stands on each spot, and what may go there. Y counts
 * floors from 1; the rest is x across the street side and z toward the street.
 */
record Layout(Vec3i size, Map<BlockPos, CompoundTag> spots, List<CompoundTag> joins, CompoundTag about) {
  static final String WIDTH = "width";
  static final String DEPTH = "depth";
  private static final String FILE = "shape_";
  private static final String TILE = "codecity:tile";
  private static final String PART = "codecity:part";
  private static final String JOIN = "codecity:connector";
  private static final String NOTHING = "minecraft:structure_void";

  static String title(String file) {
    return Workshop.title(file.startsWith(FILE) ? file.substring(FILE.length()) : file);
  }

  static String file(String title) {
    String own = title.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    if (own.isEmpty()) throw new IllegalArgumentException("a name can't be empty");
    return FILE + own;
  }

  static Layout of(CompoundTag nbt) {
    ListTag size = nbt.getListOrEmpty("size");
    Vec3i s = new Vec3i(size.getIntOr(0, 1), size.getIntOr(1, 2), size.getIntOr(2, 1));
    Map<BlockPos, CompoundTag> spots = new TreeMap<>();
    List<CompoundTag> joins = new ArrayList<>();
    CompoundTag about = new CompoundTag();
    for (var t : nbt.getListOrEmpty("blocks")) {
      CompoundTag b = (CompoundTag) t;
      CompoundTag says = b.getCompoundOrEmpty("nbt").copy();
      String id = says.getStringOr("id", "");
      says.remove("id");
      ListTag p = b.getListOrEmpty("pos");
      BlockPos at = new BlockPos(p.getIntOr(0, 0), p.getIntOr(1, 0), p.getIntOr(2, 0));
      switch (id) {
        case TILE -> about = says;
        case PART -> spots.put(at, says);
        case JOIN -> joins.add(says);
        default -> {}
      }
    }
    return new Layout(s, spots, joins, about);
  }

  /** An empty plot with one floor. */
  static Layout empty(int wide, int deep) {
    CompoundTag about = new CompoundTag();
    about.putString("type", "shape");
    about.putInt("often", 1);
    return new Layout(new Vec3i(wide, 2, deep), Map.of(), List.of(), about);
  }

  CompoundTag write() {
    List<String> kinds = List.of(TILE, JOIN, PART, NOTHING);
    ListTag palette = new ListTag();
    for (String k : kinds) {
      CompoundTag p = new CompoundTag();
      p.putString("id", k);
      palette.add(p);
    }
    Map<BlockPos, CompoundTag> all = new LinkedHashMap<>();
    int front = size.getZ() - 1;
    all.put(new BlockPos(0, 0, front), block(0, about, TILE));
    for (int i = 0; i < joins.size(); i++)
      all.put(new BlockPos(i + 1, 0, front), block(1, joins.get(i), JOIN));
    spots.forEach((p, says) -> all.put(p, block(2, says, PART)));
    ListTag blocks = new ListTag();
    for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, size.getX() - 1, size.getY() - 1, front)) {
      CompoundTag b = all.getOrDefault(p, block(3, null, null));
      b.put("pos", Tile.ints(p));
      blocks.add(b);
    }
    CompoundTag out = new CompoundTag();
    out.put("size", Tile.ints(size));
    out.put("palette", palette);
    out.put("blocks", blocks);
    out.put("entities", new ListTag());
    NbtUtils.addCurrentDataVersion(out);
    return out;
  }

  private static CompoundTag block(int kind, CompoundTag says, String id) {
    CompoundTag b = new CompoundTag();
    b.putInt("state", kind);
    if (says == null) return b;
    CompoundTag nbt = says.copy();
    nbt.putString("id", id);
    b.put("nbt", nbt);
    return b;
  }

  int floors() {
    return size.getY() - 1;
  }

  /** Changes some spots, each of them on its own copy. */
  Layout change(Predicate<BlockPos> which, Consumer<CompoundTag> how) {
    Map<BlockPos, CompoundTag> next = new TreeMap<>(spots);
    next.replaceAll(
        (p, says) -> {
          if (!which.test(p)) return says;
          CompoundTag c = says.copy();
          how.accept(c);
          return c;
        });
    return new Layout(size, next, joins, about);
  }

  Layout with(BlockPos p, CompoundTag says) {
    Map<BlockPos, CompoundTag> next = new TreeMap<>(spots);
    if (says == null) next.remove(p);
    else next.put(p, says);
    return new Layout(size, next, joins, about);
  }

  Layout about(Consumer<CompoundTag> how) {
    CompoundTag next = about.copy();
    how.accept(next);
    return new Layout(size, spots, joins, next);
  }

  /** Adds or takes columns at the right, rows at the back, and floors on top. */
  Layout resized(int wide, int floors, int deep) {
    Vec3i to = size.offset(wide, floors, deep);
    Map<BlockPos, CompoundTag> next = new TreeMap<>();
    spots.forEach(
        (p, says) -> {
          BlockPos q = p.offset(0, 0, deep);
          if (q.getX() < to.getX() && q.getY() < to.getY() && q.getZ() >= 0) next.put(q, says);
        });
    return new Layout(to, next, joins, about);
  }

  static boolean repeats(CompoundTag spot, String way) {
    return spot.getListOrEmpty("repeats").stream()
        .anyMatch(t -> t.asString().orElse("").equals(way));
  }

  static void repeat(CompoundTag spot, String way, boolean on) {
    List<String> ways = new ArrayList<>();
    for (String w : List.of(WIDTH, DEPTH))
      if (w.equals(way) ? on : repeats(spot, w)) ways.add(w);
    if (ways.isEmpty()) spot.remove("repeats");
    else spot.put("repeats", PackState.list(ways));
  }

  boolean column(int x) {
    return spots.entrySet().stream()
        .anyMatch(e -> e.getKey().getX() == x && repeats(e.getValue(), WIDTH));
  }

  boolean row(int z) {
    return spots.entrySet().stream()
        .anyMatch(e -> e.getKey().getZ() == z && repeats(e.getValue(), DEPTH));
  }

  /** The words that say which other layouts this one stands on or carries. */
  List<String> goesWith() {
    List<String> out = new ArrayList<>();
    for (CompoundTag j : joins)
      j.getListOrEmpty("is").forEach(t -> t.asString().filter(w -> !out.contains(w)).ifPresent(out::add));
    return out;
  }

  /** Says which part of a building this is, and which group of layouts it belongs with. */
  Layout stands(String level, String group) {
    CompoundTag next = about.copy();
    if (level.isEmpty()) next.remove("level");
    else next.putString("level", level);
    List<CompoundTag> with = new ArrayList<>();
    if (!level.isEmpty() && !group.isBlank())
      for (String side : List.of("bottom", "top")) {
        if (level.equals("ground") && side.equals("bottom")) continue;
        if (level.equals("top") && side.equals("top")) continue;
        CompoundTag j = new CompoundTag();
        j.putString("side", side);
        j.put("is", PackState.list(List.of(group)));
        j.put("joins", PackState.list(List.of(group)));
        with.add(j);
      }
    return new Layout(size, spots, with, next);
  }
}
