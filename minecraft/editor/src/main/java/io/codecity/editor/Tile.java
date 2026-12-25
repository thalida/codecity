package io.codecity.editor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * One tile, saved as an ordinary Minecraft structure. What CodeCity needs to know about it travels
 * in marker entities: one for the tile itself, and one in each block's spot that has a label.
 */
public record Tile(
    Vec3i size, Map<BlockPos, BlockState> blocks, Map<BlockPos, CompoundTag> marks, CompoundTag about) {
  static final String LABEL = "label";
  /** On air that empties its spot; other empty spots leave alone whatever is there. */
  static final String CLEARS = "clears";

  private static final String MARKER = "minecraft:marker";
  private static final Comparator<Vec3i> ORDER =
      Comparator.<Vec3i>comparingInt(Vec3i::getY)
          .thenComparingInt(Vec3i::getZ)
          .thenComparingInt(Vec3i::getX);

  public Tile {
    blocks = sorted(blocks);
    marks = sorted(marks);
  }

  private static <T> Map<BlockPos, T> sorted(Map<BlockPos, T> spots) {
    Map<BlockPos, T> out = new TreeMap<>(ORDER);
    out.putAll(spots);
    return out;
  }

  /** The state without what Minecraft works out from the blocks around it. */
  static BlockState alone(BlockState s) {
    Set<String> given =
        switch (s.getBlock()) {
          case CrossCollisionBlock b -> Set.of("north", "east", "south", "west");
          case WallBlock b -> Set.of("north", "east", "south", "west", "up");
          case StairBlock b -> Set.of("shape");
          case LeavesBlock b -> Set.of("distance");
          default -> Set.of();
        };
    for (Property<?> p : s.getProperties()) if (given.contains(p.getName())) s = reset(s, p);
    return s;
  }

  private static <T extends Comparable<T>> BlockState reset(BlockState s, Property<T> p) {
    return s.setValue(p, s.getBlock().defaultBlockState().getValue(p));
  }

  List<String> labels() {
    return about.getListOrEmpty("labels").stream().map(t -> t.asString().orElse("")).toList();
  }

  Tile withLabels(List<String> labels) {
    CompoundTag next = about.copy();
    if (labels.isEmpty()) next.remove("labels");
    else next.put("labels", PackState.list(labels));
    return new Tile(size, blocks, marks, next);
  }

  /** The kind of piece, in the words the menus use. */
  String kind() {
    return switch (about.getStringOr("type", "")) {
      case "roof" -> "Roofs";
      case "floor" -> "Floors";
      case "ceiling" -> "Ceilings";
      case "lot", "lot edge" -> "Yard";
      default -> "Walls";
    };
  }

  boolean uses(String label) {
    return labels().contains(label)
        || marks.values().stream().anyMatch(m -> m.getStringOr(LABEL, "").equals(label));
  }

  /** The first tile of its kind in a pack. */
  static Tile empty(String kind) {
    CompoundTag about = new CompoundTag();
    about.putString(
        "type",
        switch (kind) {
          case "Roofs" -> "roof";
          case "Floors" -> "floor";
          case "Ceilings" -> "ceiling";
          case "Yard" -> "lot";
          default -> "middle";
        });
    about.putString("spot", "middle");
    return new Tile(new Vec3i(1, 1, 1), Map.of(), Map.of(), about);
  }

  /** Where what a side joins is written down. */
  static BlockPos edge(String side, Vec3i size) {
    return switch (side) {
      case "right" -> new BlockPos(size.getX() - 1, 0, size.getZ() - 1);
      case "top" -> new BlockPos(0, size.getY() - 1, size.getZ() - 1);
      case "back" -> BlockPos.ZERO;
      default -> new BlockPos(0, 0, size.getZ() - 1);
    };
  }

  /** Makes room on, or cuts off, the left, back, right, front and top, in blocks. */
  Tile resized(int left, int back, int right, int front, int top) {
    Vec3i next = size.offset(left + right, top, back + front);
    BlockPos by = new BlockPos(left, 0, back);
    CompoundTag says = about.copy();
    for (var t : says.getListOrEmpty("connectors")) {
      CompoundTag c = (CompoundTag) t;
      BlockPos p = spot(c.getListOrEmpty("at"));
      // Each stands on the side it speaks for, so it goes where that side goes.
      BlockPos to =
          switch (c.getStringOr("side", "")) {
            case "right" -> p.offset(left + right, 0, back);
            case "front" -> p.offset(left, 0, back + front);
            case "top" -> p.offset(left, top, back);
            case "left" -> p.offset(0, 0, back);
            case "back" -> p.offset(left, 0, 0);
            default -> p.offset(by);
          };
      c.put("at", ints(inside(to, next)));
    }
    return new Tile(next, moved(blocks, by, next), moved(marks, by, next), says);
  }

  private static <T> Map<BlockPos, T> moved(Map<BlockPos, T> spots, BlockPos by, Vec3i size) {
    Map<BlockPos, T> out = new LinkedHashMap<>();
    spots.forEach(
        (p, v) -> {
          BlockPos to = p.offset(by);
          if (inside(to, size).equals(to)) out.put(to, v);
        });
    return out;
  }

  private static BlockPos inside(BlockPos p, Vec3i size) {
    return new BlockPos(
        Math.clamp(p.getX(), 0, size.getX() - 1), Math.clamp(p.getY(), 0, size.getY() - 1),
        Math.clamp(p.getZ(), 0, size.getZ() - 1));
  }

  static Tile read(Path file, HolderGetter<Block> all) throws IOException {
    return read(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()), all);
  }

  static Tile read(CompoundTag nbt, HolderGetter<Block> all) throws IOException {
    List<BlockState> palette =
        nbt.getListOrEmpty("palette").stream()
            .map(t -> alone(NbtUtils.readBlockState(all, (CompoundTag) t)))
            .toList();
    Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    for (var t : nbt.getListOrEmpty("blocks")) {
      CompoundTag b = (CompoundTag) t;
      blocks.put(spot(b.getListOrEmpty("pos")), palette.get(b.getIntOr("state", 0)));
    }
    Map<BlockPos, CompoundTag> marks = new LinkedHashMap<>();
    CompoundTag about = null;
    for (var t : nbt.getListOrEmpty("entities")) {
      CompoundTag e = (CompoundTag) t;
      CompoundTag data =
          e.getCompoundOrEmpty("nbt").getCompoundOrEmpty("data").getCompoundOrEmpty("codecity");
      if (data.contains("tile")) about = data.getCompoundOrEmpty("tile");
      else marks.put(spot(e.getListOrEmpty("blockPos")), data);
    }
    if (about == null) throw new IOException("Not a tile");
    return new Tile(spot(nbt.getListOrEmpty("size")), blocks, marks, about);
  }

  /** Whether the file is a tile, and not one of the layouts saved next to them. */
  static boolean isTile(CompoundTag nbt) {
    return !nbt.getListOrEmpty("entities").isEmpty();
  }

  void write(Path file) throws IOException {
    List<BlockState> states = new ArrayList<>();
    ListTag palette = new ListTag();
    ListTag spots = new ListTag();
    blocks.forEach(
        (at, state) -> {
          if (!states.contains(state)) {
            states.add(state);
            palette.add(brief(state));
          }
          CompoundTag b = new CompoundTag();
          b.put("pos", ints(at));
          b.putInt("state", states.indexOf(state));
          spots.add(b);
        });
    ListTag markers = new ListTag();
    CompoundTag tile = new CompoundTag();
    tile.put("tile", about);
    markers.add(marker(new BlockPos(0, 0, size.getZ() - 1), tile));
    marks.forEach((at, mark) -> markers.add(marker(at, mark)));

    CompoundTag nbt = new CompoundTag();
    nbt.put("size", ints(size));
    nbt.put("palette", palette);
    nbt.put("blocks", spots);
    nbt.put("entities", markers);
    NbtUtils.addCurrentDataVersion(nbt);
    Files.createDirectories(file.getParent());
    NbtIo.writeCompressed(nbt, file);
  }

  /** Only the settings that differ from a freshly placed block, which keeps files short. */
  private static CompoundTag brief(BlockState state) {
    CompoundTag out = NbtUtils.writeBlockState(state);
    CompoundTag usual =
        NbtUtils.writeBlockState(state.getBlock().defaultBlockState())
            .getCompoundOrEmpty("properties");
    out.getCompound("properties")
        .ifPresent(
            own -> {
              usual.forEach(
                  (name, value) -> {
                    if (value.equals(own.get(name))) own.remove(name);
                  });
              if (own.isEmpty()) out.remove("properties");
            });
    return out;
  }

  private static CompoundTag marker(BlockPos at, CompoundTag says) {
    ListTag middle = new ListTag();
    for (int v : new int[] {at.getX(), at.getY(), at.getZ()}) middle.add(DoubleTag.valueOf(v + .5));
    CompoundTag data = new CompoundTag();
    data.put("codecity", says);
    CompoundTag nbt = new CompoundTag();
    nbt.put("id", StringTag.valueOf(MARKER));
    nbt.put("data", data);
    CompoundTag out = new CompoundTag();
    out.put("pos", middle);
    out.put("blockPos", ints(at));
    out.put("nbt", nbt);
    return out;
  }

  static ListTag ints(Vec3i v) {
    ListTag out = new ListTag();
    for (int n : new int[] {v.getX(), v.getY(), v.getZ()}) out.add(IntTag.valueOf(n));
    return out;
  }

  private static BlockPos spot(ListTag l) {
    return new BlockPos(l.getIntOr(0, 0), l.getIntOr(1, 0), l.getIntOr(2, 0));
  }
}
