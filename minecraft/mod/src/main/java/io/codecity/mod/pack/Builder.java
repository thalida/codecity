package io.codecity.mod.pack;

import io.codecity.core.pack.Palette;
import io.codecity.core.pack.Shape.Grown;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Turns a building from a pack into the blocks of one file's building. */
public final class Builder {
  /** The game's own lists of which blocks are the same material in another form. */
  private static final Map<Block, BlockFamily> FAMILIES = new HashMap<>();

  private static final Map<Block, BlockFamily.Variant> FORMS = new HashMap<>();

  static {
    BlockFamilies.getAllFamilies()
        .forEach(
            f ->
                f.getVariants()
                    .forEach(
                        (form, b) -> {
                          FORMS.putIfAbsent(b, form);
                          FAMILIES.putIfAbsent(b, f);
                        }));
    BlockFamilies.getAllFamilies().forEach(f -> FAMILIES.put(f.getBaseBlock(), f));
    // The lists leave some blocks out, like smooth stone's slab.
    for (Block b : BuiltInRegistries.BLOCK) {
      if (b instanceof SlabBlock) FORMS.putIfAbsent(b, BlockFamily.Variant.SLAB);
      if (b instanceof StairBlock) FORMS.putIfAbsent(b, BlockFamily.Variant.STAIRS);
      if (b instanceof WallBlock) FORMS.putIfAbsent(b, BlockFamily.Variant.WALL);
    }
  }

  private final HolderGetter<Block> all;

  public Builder(HolderGetter<Block> all) {
    this.all = all;
  }

  /**
   * Blocks by where they go, counted from the building's lowest left corner at the back. How they
   * join their neighbors is left to the world they go in.
   */
  public Map<BlockPos, BlockState> build(
      Building b, Grown grown, Palette palette, long file) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    Map<BlockPos, BlockPos> spots = grow(b, grown);
    light(b, spots);
    Map<BlockPos, BlockPos> lamps = lamps(b, spots, palette);
    Exposed exposed =
        new Exposed(
            p -> isOpen(b, spots, p),
            p -> spots.containsKey(p) && b.label(spots.get(p)).equals(Palette.WINDOW),
            b.ground());
    Map<BlockPos, Double> turns = turns(b, spots, lamps, palette, exposed, file);
    spots.forEach(
        (to, from) -> {
          BlockState placed = b.blocks().get(from);
          String label = b.label(from);
          BlockPos spot = lamps.getOrDefault(to, foot(to, placed));
          out.put(
              to,
              label.isEmpty()
                  ? placed
                  : palette
                      .block(
                          label, file, spot.getX(), spot.getY(), spot.getZ(), turns.get(to))
                      .flatMap(
                          name -> named(name).map(wanted -> with(like(placed, wanted), name)))
                      .orElse(placed));
        });
    dropLoose(b, spots, palette, out);
    for (String label : palette.sure())
      spots.keySet().stream()
          .filter(p -> b.label(spots.get(p)).equals(label))
          .mapToDouble(turns::get)
          .min()
          .stream()
          .boxed()
          .flatMap(turn -> palette.first(label, turn).stream())
          .forEach(
              name ->
                  named(name).ifPresent(
                      wanted ->
                          inSight(b, label, spots, out)
                              .ifPresent(
                                  p -> out.put(p, with(wanted.defaultBlockState(), name)))));
    return out;
  }

  /**
   * When each spot changes, from 0 to 1. Windows go dim one after another, each as long after the
   * last, so how worn a building is says how many did and the first goes right away. What has none
   * starts with its first small patch instead.
   */
  private static Map<BlockPos, Double> turns(
      Building b, Map<BlockPos, BlockPos> spots, Map<BlockPos, BlockPos> lamps, Palette palette,
      Exposed exposed, long file) {
    Map<BlockPos, Double> out = new HashMap<>();
    TreeSet<Double> lights = new TreeSet<>();
    TreeSet<Double> others = new TreeSet<>();
    spots.forEach(
        (to, from) -> {
          String label = b.label(from);
          if (label.isEmpty()) return;
          BlockPos p = lamps.getOrDefault(to, foot(to, b.blocks().get(from)));
          double turn =
              palette.turn(label, file, p.getX(), p.getY(), p.getZ(), exposed.at(p));
          out.put(to, turn);
          if (label.equals(Palette.LIGHT)) lights.add(turn);
          else if (palette.isWorn()
              && !palette.comesWithAge(label)
              && !palette.block(label, file, p.getX(), p.getY(), p.getZ(), 0.0)
                  .equals(palette.block(label, file, p.getX(), p.getY(), p.getZ(), 1.0)))
            others.add(turn);
        });
    Map<Double, Double> places = new HashMap<>();
    for (double turn : lights) places.put(turn, (double) places.size() / lights.size());
    if (lights.isEmpty() && !others.isEmpty()) places.put(others.first(), 0.0);
    out.replaceAll(
        (p, turn) ->
            lights.isEmpty() || b.label(spots.get(p)).equals(Palette.LIGHT)
                ? places.getOrDefault(turn, turn)
                : turn);
    return out;
  }

  /** The spot of a label that is easiest to see from the street, next to something to hold on to. */
  private static Optional<BlockPos> inSight(
      Building b, String label, Map<BlockPos, BlockPos> from, Map<BlockPos, BlockState> out) {
    int front = from.keySet().stream().mapToInt(BlockPos::getZ).max().orElse(0);
    return from.keySet().stream()
        .filter(p -> b.label(from.get(p)).equals(label))
        .filter(p -> Arrays.stream(Direction.values()).anyMatch(d -> isSolid(out, p.relative(d))))
        .min(
            Comparator.comparing((BlockPos p) -> isHidden(out, p, front))
                .thenComparing(BlockPos::getY)
                .thenComparing(p -> -p.getZ())
                .thenComparing(BlockPos::getX));
  }

  private static boolean isSolid(Map<BlockPos, BlockState> out, BlockPos p) {
    return out.containsKey(p) && full(out.get(p).getBlock());
  }

  /** Whether anything solid is between a spot and the front of the building. */
  private static boolean isHidden(Map<BlockPos, BlockState> out, BlockPos p, int front) {
    return IntStream.rangeClosed(1, front - p.getZ()).anyMatch(n -> isSolid(out, p.south(n)));
  }

  /** What comes with age goes again if what it held on to is gone, or was left out of this size. */
  private static void dropLoose(
      Building b, Map<BlockPos, BlockPos> from, Palette palette, Map<BlockPos, BlockState> out) {
    Set<BlockPos> loose = new HashSet<>();
    Deque<BlockPos> held = new ArrayDeque<>();
    out.forEach(
        (p, s) -> {
          if (s.isAir() || s.is(Blocks.LIGHT)) return;
          if (p.getY() > b.ground() && palette.comesWithAge(b.label(from.get(p)))) loose.add(p);
          else held.add(p);
        });
    while (!held.isEmpty()) {
      BlockPos p = held.remove();
      for (Direction d : Direction.values()) if (loose.remove(p.relative(d))) held.add(p.relative(d));
    }
    loose.forEach(out::remove);
  }

  /**
   * Puts one of the drawing's lights behind every window that had something else there before its
   * parts were repeated. What someone can see from outside stays as it is.
   */
  private static void light(Building b, Map<BlockPos, BlockPos> spots) {
    BlockPos light = b.first(Palette.LIGHT);
    if (light == null) return;
    Set<BlockPos> dark = new HashSet<>();
    spots.forEach(
        (p, from) -> {
          if (!b.label(from).equals(Palette.WINDOW)) return;
          for (Direction d : Direction.values()) {
            BlockPos behind = p.relative(d.getOpposite());
            if (!from.relative(d.getOpposite()).equals(spots.get(behind))
                && isOpen(b, spots, p.relative(d))
                && isBuried(b, spots, behind)) dark.add(behind);
          }
        });
    dark.forEach(p -> spots.put(p, light));
  }

  private static boolean isBuried(Building b, Map<BlockPos, BlockPos> spots, BlockPos p) {
    return !isOpen(b, spots, p)
        && !b.label(spots.get(p)).equals(Palette.WINDOW)
        && Arrays.stream(Direction.values()).noneMatch(d -> isBare(b, spots, p, d));
  }

  /** Whether nothing covers all of this side of a block. */
  private static boolean isBare(
      Building b, Map<BlockPos, BlockPos> spots, BlockPos p, Direction side) {
    BlockPos next = p.relative(side);
    return isOpen(b, spots, next)
        && (!spots.containsKey(next)
            || !b.blocks()
                .get(spots.get(next))
                .isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side.getOpposite()));
  }

  /** Whether someone could see through here. Buildings are solid inside, so that is outside. */
  private static boolean isOpen(Building b, Map<BlockPos, BlockPos> spots, BlockPos p) {
    BlockPos from = spots.get(p);
    return from == null
        || !b.label(from).equals(Palette.WINDOW) && !full(b.blocks().get(from).getBlock());
  }

  /** Where each block goes, and the spot in the building as it was built that it comes from. */
  static Map<BlockPos, BlockPos> grow(Building b, Grown grown) {
    Map<BlockPos, BlockPos> out = new HashMap<>();
    for (int y = 0; y < grown.y().length; y++)
      for (int z = 0; z < grown.z().length; z++)
        for (int x = 0; x < grown.x().length; x++) {
          BlockPos from = new BlockPos(grown.x()[x], grown.y()[y], grown.z()[z]);
          if (b.blocks().containsKey(from)) out.put(new BlockPos(x, y, z), from);
        }
    return out;
  }

  /**
   * One spot for each lamp: glowing blocks that touch and share a label go out together. With a
   * patch size of its own that is only for what is about as small as a patch, such as one window.
   */
  private static Map<BlockPos, BlockPos> lamps(
      Building b, Map<BlockPos, BlockPos> grown, Palette palette) {
    Map<BlockPos, String> glows = new HashMap<>();
    grown.forEach(
        (to, from) -> {
          if (b.blocks().get(from).getLightEmission() > 0) glows.put(to, b.label(from));
        });
    Map<BlockPos, BlockPos> out = new HashMap<>();
    Set<BlockPos> seen = new HashSet<>();
    // In order, so a lamp has the same spot on every computer.
    for (BlockPos first : glows.keySet().stream().sorted().toList()) {
      if (!seen.add(first)) continue;
      List<BlockPos> lamp = new ArrayList<>(List.of(first));
      for (int i = 0; i < lamp.size(); i++)
        for (Direction d : Direction.values()) {
          BlockPos to = lamp.get(i).relative(d);
          if (glows.get(first).equals(glows.get(to)) && seen.add(to)) lamp.add(to);
        }
      int most = palette.ownPatch(glows.get(first)).map(p -> p == 1 ? 1 : 2 * p).orElse(0);
      BoundingBox all = BoundingBox.encapsulatingPositions(lamp).orElseThrow();
      int size = Math.max(all.getXSpan(), Math.max(all.getYSpan(), all.getZSpan()));
      if (most == 0 || size <= most) lamp.forEach(p -> out.put(p, first));
    }
    return out;
  }

  /** The upper half of a door or a tall plant goes by its lower half, so both always match. */
  private static BlockPos foot(BlockPos p, BlockState s) {
    return s.getOptionalValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
        .filter(half -> half == DoubleBlockHalf.UPPER)
        .map(half -> p.below())
        .orElse(p);
  }

  private Optional<Block> named(String name) {
    return Optional.ofNullable(Identifier.tryParse(name.split("\\[")[0]))
        .flatMap(id -> all.get(ResourceKey.create(Registries.BLOCK, id)))
        .map(h -> h.value());
  }

  /** What a pack says after a block's name, such as light[level=9]. */
  static BlockState with(BlockState s, String name) {
    int from = name.indexOf('[');
    if (from < 0) return s;
    for (String said : name.substring(from + 1).replace("]", "").split(",")) {
      String[] parts = said.split("=", 2);
      Property<?> p = s.getBlock().getStateDefinition().getProperty(parts[0]);
      if (p != null && parts.length == 2) s = set(s, p, parts[1]);
    }
    return s;
  }

  private static <T extends Comparable<T>> BlockState set(
      BlockState s, Property<T> p, String to) {
    return p.getValue(to).map(v -> s.setValue(p, v)).orElse(s);
  }

  /**
   * The wanted material in the form that was built: stairs stay stairs, turned the same way. A
   * material without that form leaves the block as it was built. A wall, a fence and bars can take
   * each other's place, as all are slim and join what is beside them.
   */
  static BlockState like(BlockState placed, Block wanted) {
    if (wanted.defaultBlockState().isAir()) return wanted.defaultBlockState();
    if (slim(placed.getBlock()) && slim(wanted)) return wanted.withPropertiesOf(placed);
    if (placed.getBlock() instanceof IronBarsBlock && !(wanted instanceof IronBarsBlock))
      return pane(wanted).map(p -> p.withPropertiesOf(placed)).orElse(placed);
    Block to = wanted;
    BlockFamily.Variant form = FORMS.get(placed.getBlock());
    if (form != null && !full(placed.getBlock()) && form != FORMS.get(wanted)) {
      BlockFamily family = FAMILIES.get(wanted);
      to = family == null ? null : family.get(form);
      if (to == null) to = byName(wanted, form);
    }
    return to == null ? placed : to.withPropertiesOf(placed);
  }

  private static boolean slim(Block b) {
    return b instanceof WallBlock || b instanceof FenceBlock || b instanceof IronBarsBlock;
  }

  private static Optional<Block> pane(Block material) {
    Identifier id = BuiltInRegistries.BLOCK.getKey(material);
    return BuiltInRegistries.BLOCK.getOptional(id.withSuffix("_pane"));
  }

  /** A material's form by its name in the game, or null if it has none. */
  private static Block byName(Block material, BlockFamily.Variant form) {
    Identifier id = BuiltInRegistries.BLOCK.getKey(material);
    return BuiltInRegistries.BLOCK
        .getOptional(id.withSuffix("_" + form.name().toLowerCase(Locale.ROOT)))
        .orElse(null);
  }

  /** Whether it fills its whole spot. A cobweb's outline does, but you see and walk through it. */
  private static boolean full(Block b) {
    return Block.isShapeFullBlock(
        b.defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
  }
}
