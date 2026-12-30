package io.codecity.mod.pack;

import io.codecity.core.pack.Grow;
import io.codecity.core.pack.Grow.Span;
import io.codecity.core.pack.Shape;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * One whole building, saved as an ordinary Minecraft structure. What CodeCity needs to know about it
 * travels in marker entities: one for the building, which stands on the street's level, and one in
 * each block's spot that has a label.
 *
 * @param ground how many of its lowest rows are below the street, where they replace the ground
 */
public record Building(
    Vec3i size,
    int ground,
    Map<BlockPos, BlockState> blocks,
    Map<BlockPos, CompoundTag> marks,
    CompoundTag about) {
  public static final String LABEL = "label";
  /** The label of what a picture is painted on. */
  public static final String PICTURE = "picture";

  /** Which way a part repeats. The names are also what it's saved under. */
  public enum Way {
    ACROSS,
    BACK,
    UP;

    String key() {
      return name().toLowerCase(Locale.ROOT);
    }
  }

  /** What a drawing is for. */
  public enum Use {
    BUILDING,
    /** A road as long as it has to be, with its entrance at the front. */
    STREET,
    /** The main street, whose gate holds the city's gem over its middle. */
    MAIN,
    /** The middle of a road where another one leaves it. */
    CROSSING,
    /** Where a front door meets the road, which is the frontmost part. */
    DOORWAY,
    /** The ground of a plot, wherever its building leaves it free. */
    PLOT,
    /** What marks the sides and the back of a plot, for its own building. */
    WALL,
    /** The whole plot of a file with nothing in it, waiting to be built on. */
    EMPTY,
    /** What closes a road at its far end, right behind the last of it. */
    END,
    /** Where people arrive, with the main street's gate at its back. */
    PLAZA,
    /** Something beside a road, as big as it is drawn, with its back to the edge. */
    THING,
    /** A frame for a picture, set into a wall, with its front the way the wall faces. */
    BILLBOARD;

    public String title() {
      return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
    }
  }

  private static final String USE = "use";
  private static final String BUILDING = "building";
  private static final String FLOORS = "floors";
  private static final String FREQUENCY = "frequency";
  private static final String MOST = "most floors";
  private static final String MARKER = "minecraft:marker";
  private static final Comparator<Vec3i> ORDER =
      Comparator.<Vec3i>comparingInt(Vec3i::getY)
          .thenComparingInt(Vec3i::getZ)
          .thenComparingInt(Vec3i::getX);

  public Building {
    blocks = sorted(blocks);
    marks = sorted(marks);
  }

  private static <T> Map<BlockPos, T> sorted(Map<BlockPos, T> spots) {
    Map<BlockPos, T> out = new TreeMap<>(ORDER);
    out.putAll(spots);
    // Looked up far more often than read in order.
    return new LinkedHashMap<>(out);
  }

  /** The state without what Minecraft works out from the blocks around it. */
  public static BlockState alone(BlockState s) {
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

  public static Building empty(Vec3i size) {
    return new Building(size, 0, Map.of(), Map.of(), new CompoundTag());
  }

  public String label(BlockPos p) {
    CompoundTag mark = marks.get(p);
    return mark == null ? "" : mark.getStringOr(LABEL, "");
  }

  public boolean uses(String label) {
    return marks.values().stream().anyMatch(m -> m.getStringOr(LABEL, "").equals(label));
  }

  /** The first spot with a label, or null. */
  BlockPos first(String label) {
    return marks.keySet().stream().filter(p -> label(p).equals(label)).findFirst().orElse(null);
  }

  /**
   * How many blocks each row holds, by how far from the left and by how far from the back.
   */
  public record Bulk(int[][] across, int[][] deep) {}

  public Bulk bulk() {
    Bulk out = new Bulk(new int[size.getY()][size.getX()], new int[size.getY()][size.getZ()]);
    blocks.forEach(
        (p, s) -> {
          if (s.isAir() || s.is(Blocks.LIGHT)) return;
          out.across[p.getY()][p.getX()]++;
          out.deep[p.getY()][p.getZ()]++;
        });
    return out;
  }

  /** How far from the left its front door is: the door nearest the street, if it has any. */
  public OptionalInt door() {
    return frontDoor().map(p -> OptionalInt.of(p.getX())).orElseGet(OptionalInt::empty);
  }

  /** How far from the back that door is. */
  public OptionalInt doorDeep() {
    return frontDoor().map(p -> OptionalInt.of(p.getZ())).orElseGet(OptionalInt::empty);
  }

  private Optional<BlockPos> frontDoor() {
    return blocks.entrySet().stream()
        .filter(e -> e.getValue().getBlock() instanceof DoorBlock)
        .map(Map.Entry::getKey)
        .max(Comparator.<BlockPos>comparingInt(BlockPos::getZ).thenComparingInt(p -> -p.getY()));
  }

  /** The lowest row of each floor, from the ground up. */
  public List<Integer> floors() {
    return Arrays.stream(about.getIntArray(FLOORS).orElse(new int[0])).sorted().boxed().toList();
  }

  public List<Span> repeats(Way way) {
    int[] ends = about.getIntArray(way.key()).orElse(new int[0]);
    List<Span> out = new ArrayList<>();
    for (int i = 0; i + 1 < ends.length; i += 2) out.add(new Span(ends[i], ends[i + 1]));
    return out;
  }

  /** How often it comes up next to other buildings that fit the same file. */
  public int frequency() {
    return about.getIntOr(FREQUENCY, 1);
  }

  /** Where a road's entrance begins: what comes after everything that repeats along it. */
  public int entrance() {
    return repeats(Way.BACK).stream().mapToInt(s -> s.to() + 1).max().orElse(0);
  }

  /** The rows that stay if its entrance is to reach only this far above the ground. */
  private int[] rows(int high) {
    int room = high >= size.getY() ? size.getY() : high + ground;
    return Grow.lower(size.getY(), repeats(Way.UP), room);
  }

  /** How high it gets when asked to be this high. */
  public int high(int wanted) {
    return rows(wanted).length - ground;
  }

  /**
   * With its entrance no higher than this, or as near to it as leaving out the rows that may repeat
   * gets it. The road behind stays whole, so its lamps do too.
   */
  public Building lowered(int high) {
    int[] rows = rows(high);
    if (rows.length == size.getY()) return this;
    Map<Integer, Integer> to = new HashMap<>();
    for (int y = 0; y < rows.length; y++) to.put(rows[y], y);
    return new Building(size, ground, lowered(blocks, to), lowered(marks, to), about)
        .withRepeats(Way.UP, List.of());
  }

  private <T> Map<BlockPos, T> lowered(Map<BlockPos, T> spots, Map<Integer, Integer> to) {
    Map<BlockPos, T> out = new HashMap<>();
    spots.forEach(
        (p, v) -> {
          if (p.getZ() < entrance()) out.put(p, v);
          else if (to.containsKey(p.getY())) out.put(p.atY(to.get(p.getY())), v);
        });
    return out;
  }

  /** Goes this many rows below the street, with everything above it staying where it is. */
  public Building dug(int rows) {
    int by = rows - ground;
    Vec3i next = size.offset(0, by, 0);
    BlockPos up = new BlockPos(0, by, 0);
    return new Building(next, rows, moved(blocks, up, next), moved(marks, up, next), about)
        .withRepeats(Way.UP, moved(repeats(Way.UP), by, next.getY()))
        .withFloors(floors().stream().map(f -> f + by).filter(f -> f >= 0).toList());
  }

  public Use use() {
    return Use.valueOf(about.getStringOr(USE, Use.BUILDING.name()).toUpperCase(Locale.ROOT));
  }

  public Building withUse(Use use) {
    return says(
        USE,
        use == Use.BUILDING ? null : StringTag.valueOf(use.name().toLowerCase(Locale.ROOT)));
  }

  /** The most floors it still looks right with, if it can't grow for ever. */
  public OptionalInt most() {
    return about.getInt(MOST).stream().mapToInt(n -> n).findFirst();
  }

  public Shape shape() {
    return new Shape(
        size.getX(), size.getY(), size.getZ(), floors(), repeats(Way.ACROSS), repeats(Way.BACK),
        repeats(Way.UP), most());
  }

  private Building says(String key, Tag value) {
    CompoundTag next = about.copy();
    if (value == null) next.remove(key);
    else next.put(key, value);
    return new Building(size, ground, blocks, marks, next);
  }

  public Building withFloors(List<Integer> floors) {
    return says(
        FLOORS,
        floors.isEmpty()
            ? null
            : new IntArrayTag(floors.stream().mapToInt(i -> i).sorted().distinct().toArray()));
  }

  public Building withRepeats(Way way, List<Span> spans) {
    int[] ends =
        spans.stream()
            .sorted(Comparator.comparingInt(Span::from))
            .flatMapToInt(s -> IntStream.of(s.from(), s.to()))
            .toArray();
    return says(way.key(), ends.length == 0 ? null : new IntArrayTag(ends));
  }

  public Building withFrequency(int often) {
    return says(FREQUENCY, IntTag.valueOf(often));
  }

  public Building withMost(OptionalInt most) {
    return says(MOST, most.isEmpty() ? null : IntTag.valueOf(most.getAsInt()));
  }

  /** Makes room on, or cuts off, the left, back, right, front and top, in blocks. */
  public Building resized(int left, int back, int right, int front, int top) {
    Vec3i next = size.offset(left + right, top, back + front);
    BlockPos by = new BlockPos(left, 0, back);
    return new Building(next, ground, moved(blocks, by, next), moved(marks, by, next), about)
        .withRepeats(Way.ACROSS, moved(repeats(Way.ACROSS), left, next.getX()))
        .withRepeats(Way.BACK, moved(repeats(Way.BACK), back, next.getZ()))
        .withRepeats(Way.UP, moved(repeats(Way.UP), 0, next.getY()))
        .withFloors(floors().stream().filter(f -> f < next.getY()).toList());
  }

  /** Cuts off the empty edges. */
  public Building trimmed() {
    if (blocks.isEmpty()) return this;
    BoundingBox all = BoundingBox.encapsulatingPositions(blocks.keySet()).orElseThrow();
    return resized(
        -all.minX(), -all.minZ(), all.maxX() + 1 - size.getX(), all.maxZ() + 1 - size.getZ(),
        all.maxY() + 1 - size.getY());
  }

  private static List<Span> moved(List<Span> spans, int by, int size) {
    return spans.stream()
        .map(s -> new int[] {Math.max(0, s.from() + by), Math.min(size - 1, s.to() + by)})
        .filter(s -> s[0] <= s[1])
        .map(s -> new Span(s[0], s[1]))
        .toList();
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

  public static Building read(Path file, HolderGetter<Block> all) throws IOException {
    return read(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()), all);
  }

  /** Leaves out whatever is past the building's edges. */
  public static Building read(CompoundTag nbt, HolderGetter<Block> all) throws IOException {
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
    int ground = 0;
    for (var t : nbt.getListOrEmpty("entities")) {
      CompoundTag e = (CompoundTag) t;
      CompoundTag data =
          e.getCompoundOrEmpty("nbt").getCompoundOrEmpty("data").getCompoundOrEmpty("codecity");
      BlockPos at = spot(e.getListOrEmpty("blockPos"));
      if (data.contains(BUILDING)) {
        about = data.getCompoundOrEmpty(BUILDING);
        ground = at.getY();
      } else marks.put(at, data);
    }
    if (about == null) throw new IOException("Not a building");
    Vec3i size = spot(nbt.getListOrEmpty("size"));
    return new Building(
        size, ground, moved(blocks, BlockPos.ZERO, size), moved(marks, BlockPos.ZERO, size), about);
  }

  public void write(Path file) throws IOException {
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
    CompoundTag building = new CompoundTag();
    building.put(BUILDING, about);
    markers.add(marker(new BlockPos(0, ground, 0), building));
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

  public static ListTag ints(Vec3i v) {
    ListTag out = new ListTag();
    for (int n : new int[] {v.getX(), v.getY(), v.getZ()}) out.add(IntTag.valueOf(n));
    return out;
  }

  private static BlockPos spot(ListTag l) {
    return new BlockPos(l.getIntOr(0, 0), l.getIntOr(1, 0), l.getIntOr(2, 0));
  }
}
