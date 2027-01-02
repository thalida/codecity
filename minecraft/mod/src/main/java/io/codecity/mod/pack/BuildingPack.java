package io.codecity.mod.pack;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.amount.Amount;
import io.codecity.core.pack.Choose;
import io.codecity.core.pack.Grow.Span;
import io.codecity.core.pack.Grow;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.pack.Shape.Grown;
import io.codecity.core.settings.PictureSettings;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.Building.Way;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** The buildings and palettes of one pack, and which of them a file gets. */
public record BuildingPack(Map<String, Building> buildings, PackDraft draft) {
  /** The upper part of a building is one in this many of its rows. */
  private static final int UPPER = 3;
  /** As high as you walk up without a jump, in blocks. */
  private static final double STEP = 0.5;
  /** The labels on any piece of a pack's streets. They turn together, a road and its crossing too. */
  private static final LoadingCache<BuildingPack, Set<String>> ON_STREETS =
      CacheBuilder.newBuilder().weakKeys().build(CacheLoader.from(BuildingPack::onStreets));

  /**
   * What CodeCity knows about a file.
   *
   * @param wear from 0, new, to 1, a full ruin
   * @param file a number of its own, so it always gets the same building
   */
  public record Wanted(int plot, int floors, String color, double wear, long file) {}

  /**
   * One file's building, counted from its plot's left corner at the back. Row 0 stands on the
   * street's ground, and the rows below it replace that ground.
   *
   * @param at where on the plot the building stands
   * @param size of the building alone
   * @param pictures the places on its walls for its file's picture
   */
  public record Made(
      String building, String palette, Vec3i at, Vec3i size, Map<BlockPos, BlockState> blocks,
      List<Hung> pictures) {
    /** The same building with its left and right swapped, before it has any pictures. */
    public Made flipped(int plot) {
      Map<BlockPos, BlockState> out = new HashMap<>();
      blocks.forEach(
          (p, s) ->
              out.put(
                  new BlockPos(plot - 1 - p.getX(), p.getY(), p.getZ()),
                  s.mirror(Mirror.FRONT_BACK)));
      BlockPos to = new BlockPos(plot - at.getX() - size.getX(), at.getY(), at.getZ());
      return new Made(building, palette, to, size, out, pictures);
    }
  }

  /**
   * Names of the buildings that can be this size and fill the plot from side to side, in a steady
   * order. If none does, the ones that come closest, so a file is only left out when nothing fits.
   */
  public List<String> fitting(Wanted w) {
    TreeMap<String, Integer> beside = beside(w);
    if (beside.isEmpty()) return List.of();
    int most = Math.max(draft.mostBeside().orElse(w.plot), Collections.min(beside.values()));
    beside.values().removeIf(empty -> empty > most);
    return List.copyOf(beside.keySet());
  }

  /** How much of the plot each building that fits leaves empty beside it. */
  private TreeMap<String, Integer> beside(Wanted w) {
    TreeMap<String, Integer> out = new TreeMap<>();
    buildings.forEach(
        (name, b) -> {
          if (b.use() != Use.BUILDING) return;
          b.shape()
              .on(w.plot, w.floors, w.file)
              .ifPresent(g -> out.put(name, g.beside(w.plot)));
        });
    return out;
  }

  /** The name of the file's building, or empty if none fits. One that suits its place goes first. */
  public Optional<String> pick(Wanted w, Predicate<String> suits) {
    List<String> fits = fitting(w);
    List<String> best = fits.stream().filter(suits).toList();
    return Choose.one(
        best.isEmpty() ? fits : best, n -> buildings.get(n).frequency(), w.file, 1);
  }

  /** How many rows a fitting building reaches above the street. */
  public int top(Wanted w, String name) {
    Building b = buildings.get(name);
    return b.shape().on(w.plot, w.floors, w.file).orElseThrow().y().length - b.ground();
  }

  /** How many blocks of the plot are in front of the door nearest the street. */
  public int beforeDoor(Wanted w, String name, OptionalInt built) {
    Building b = buildings.get(name);
    int[] z = b.shape().on(w.plot, w.floors, w.file).orElseThrow().z();
    return IntStream.range(0, z.length)
        .filter(i -> built.isPresent() && z[i] == built.getAsInt())
        .map(i -> z.length - 1 - i)
        .min()
        .orElse(0);
  }

  /**
   * How far from the plot's left the door's middle is once the building has grown.
   *
   * @param built where the door is on the building as it was built
   */
  public OptionalDouble door(Wanted w, String name, OptionalInt built) {
    int[] x = buildings.get(name).shape().on(w.plot, w.floors, w.file).orElseThrow().x();
    return IntStream.range(0, x.length)
        .filter(i -> built.isPresent() && x[i] == built.getAsInt())
        .mapToDouble(i -> (w.plot - x.length) / 2 + i + 0.5)
        .findFirst();
  }

  /**
   * Where on the plot the upper part of the grown building has its middle, so what floats over a
   * tower is over the tower, even one that stands to the side.
   */
  public Vec3 peak(Wanted w, String name, Building.Bulk bulk) {
    Grown g = buildings.get(name).shape().on(w.plot, w.floors, w.file).orElseThrow();
    int from = g.y().length - Math.ceilDiv(g.y().length, UPPER);
    double x = middle(g.x(), g.y(), from, bulk.across()) + (w.plot - g.x().length) / 2;
    double z = middle(g.z(), g.y(), from, bulk.deep()) + w.plot - g.z().length;
    return new Vec3(x, top(w, name), z);
  }

  /** The middle of what is filled along one side, from a row up. */
  private static double middle(int[] along, int[] up, int from, int[][] filled) {
    double sum = 0;
    double all = 0;
    for (int y = from; y < up.length; y++)
      for (int i = 0; i < along.length; i++) {
        int here = filled[up[y]][along[i]];
        sum += here * (i + 0.5);
        all += here;
      }
    return all == 0 ? along.length / 2.0 : sum / all;
  }

  /**
   * What a file's building is made of, or empty if the pack has no palettes.
   *
   * @param part how far it is to the next style, from 0
   */
  public Optional<Materials> palette(long file, double part) {
    Map<String, Integer> chances = draft.chances();
    return Choose.one(List.copyOf(chances.keySet()), chances::get, file, 2)
        .map(p -> new Materials(p, part));
  }

  private Palette paint(Optional<Materials> of, Building b, String color, double wear) {
    return of
        .map(m -> new Palette(draft, m.palette(), color, wear, turned(m, b::uses)))
        .orElseGet(() -> Palette.plain(color, wear));
  }

  private List<String> turned(Materials m, Predicate<String> has) {
    return Palette.turned(draft, m.part(), has);
  }

  private Set<String> onStreets() {
    Set<String> out = new HashSet<>();
    for (Building b : buildings.values())
      if (b.use() != Use.BUILDING && b.use() != Use.BILLBOARD)
        b.marks().keySet().forEach(p -> out.add(b.label(p)));
    return out;
  }

  /** One of the fitting buildings, in a palette of choice. Without one, only the file's color. */
  public Made make(Wanted w, String name, Optional<Materials> palette, Builder builder) {
    Building b = buildings.get(name);
    Palette paint = paint(palette, b, w.color, w.wear);
    Grown grown = b.shape().on(w.plot, w.floors, w.file).orElseThrow();
    Vec3i size = new Vec3i(grown.x().length, grown.y().length, grown.z().length);
    // Right at the street, with any room left behind it.
    Vec3i at = new Vec3i((w.plot - size.getX()) / 2, -b.ground(), w.plot - size.getZ());
    Map<BlockPos, BlockState> blocks = built(b, grown, at, paint, w.file, builder);
    hold(blocks, b, grown, at, paint, w.file, builder, false);
    return new Made(name, palette.map(Materials::palette).orElse(""), at, size, blocks, List.of());
  }

  /**
   * The same building with this pack's frames in its walls, wherever there is room.
   *
   * @param shape how tall the picture is, for each block it is wide
   */
  public Made withPicture(
      Made made, Wanted w, Optional<Materials> palette, Builder builder, double shape,
      PictureSettings as) {
    return Billboards.on(this, made, w, palette, builder, shape, as);
  }

  /**
   * What a frame needs around its picture.
   *
   * @param deep how many blocks it is from back to front
   * @param beside how much wider than the picture it is
   * @param over how much taller
   */
  record Frame(int deep, int beside, int over) {}

  Frame frame(String name) {
    Building b = buildings.get(name);
    BoundingBox picture = picture(b.blocks().keySet().stream().filter(p -> covered(b, p)).toList());
    return new Frame(
        b.size().getZ(), b.size().getX() - picture.getXSpan(),
        b.size().getY() - picture.getYSpan());
  }

  private static boolean covered(Building b, BlockPos p) {
    return b.label(p).equals(Building.PICTURE);
  }

  private static BoundingBox picture(List<BlockPos> covers) {
    return BoundingBox.encapsulatingPositions(covers).orElseThrow();
  }

  /** A frame's blocks from its lowest left corner at the back, and which the picture covers. */
  record Framed(Map<BlockPos, BlockState> blocks, BoundingBox picture) {}

  Framed frame(String name, Ground g, Wanted w, Optional<Materials> palette, Builder builder) {
    Building b = buildings.get(name);
    Grown grown = slices(b, g).orElseThrow();
    List<BlockPos> covers = new ArrayList<>();
    Builder.grow(b, grown)
        .forEach(
            (to, from) -> {
              if (covered(b, from)) covers.add(to);
            });
    return new Framed(
        builder.build(b, grown, paint(palette, b, w.color, w.wear), w.file), picture(covers));
  }

  /**
   * A piece of ground to cover.
   *
   * @param wide from side to side, seen from its front
   * @param deep from front to back, or how high a billboard is
   * @param seed a number of its own, so it always looks the same
   * @param tall from as low as its drawings can be to as high, or null for as it is drawn
   */
  public record Ground(int wide, int deep, double wear, long seed, Amount tall) {
    public Ground(int wide, int deep, double wear, long seed) {
      this(wide, deep, wear, seed, null);
    }
  }

  /**
   * What covers a piece of ground, counted from its left corner at the back, as in {@link Made}.
   *
   * @param standing everything above the ground, by what stands on its own
   */
  public record Laid(Map<BlockPos, BlockState> blocks, List<Set<BlockPos>> standing) {}

  /**
   * The drawing for a piece of ground: of the ones that fit it, one of the widest, and of those one
   * that comes closest to the wanted height.
   */
  public Optional<String> piece(Use use, Ground g) {
    List<String> widest = widest(use, g);
    if (widest.isEmpty()) return Optional.empty();
    if (g.tall != null) {
      int high = high(widest, g);
      int nearest = widest.stream().mapToInt(n -> off(n, high)).min().orElseThrow();
      widest.removeIf(n -> off(n, high) > nearest);
      // Of two as near, always the higher, or a busier street could get a lower one.
      int top = widest.stream().mapToInt(n -> buildings.get(n).high(high)).max().orElseThrow();
      widest.removeIf(n -> buildings.get(n).high(high) < top);
    }
    return Choose.one(widest, n -> buildings.get(n).frequency(), g.seed, 1);
  }

  private List<String> widest(Use use, Ground g) {
    TreeMap<Integer, List<String>> byWidth = new TreeMap<>();
    new TreeMap<>(buildings)
        .forEach(
            (name, b) -> {
              if (b.use() != use || b.frequency() == 0 || slices(b, g).isEmpty()) return;
              int least = least(b.size().getX(), b.repeats(Way.ACROSS));
              byWidth.computeIfAbsent(least, k -> new ArrayList<>()).add(name);
            });
    return byWidth.isEmpty() ? List.of() : byWidth.lastEntry().getValue();
  }

  private int off(String name, int high) {
    return Math.abs(buildings.get(name).high(high) - high);
  }

  /** How high that is in blocks, from the lowest to the highest any of these can be. */
  private int high(List<String> names, Ground g) {
    if (g.tall == null) return Integer.MAX_VALUE;
    int low = names.stream().mapToInt(n -> buildings.get(n).high(0)).min().orElseThrow();
    int most =
        names.stream().mapToInt(n -> buildings.get(n).high(Integer.MAX_VALUE)).max().orElseThrow();
    return (int) Math.round(g.tall.between(low, most));
  }

  /** The drawing as high as this ground asks for. */
  private Building fitted(String name, Ground g) {
    Building b = buildings.get(name);
    return g.tall == null ? b : b.lowered(high(widest(b.use(), g), g));
  }

  /** One of the things to stand beside a road, no deeper than there is room for. */
  public Optional<String> thing(int deep, long seed) {
    List<String> fit =
        buildings.entrySet().stream()
            .filter(e -> e.getValue().use() == Use.THING && e.getValue().size().getZ() <= deep)
            .map(Map.Entry::getKey)
            .sorted()
            .toList();
    return Choose.one(fit, n -> buildings.get(n).frequency(), seed, 1);
  }

  /** Whether this drawing can have the size of the ground. */
  public boolean covers(String name, Ground g) {
    return slices(buildings.get(name), g).isPresent();
  }

  private static int least(int size, List<Span> repeats) {
    return size - repeats.stream().mapToInt(s -> s.to() - s.from() + 1).sum();
  }

  /** Its height stays as it is. A billboard stands up, and has to be the exact size. */
  private static Optional<Grown> slices(Building b, Ground g) {
    var x = Grow.across(b.size().getX(), b.repeats(Way.ACROSS), g.wide, g.seed);
    if (b.use() == Use.BILLBOARD) {
      var up = Grow.across(b.size().getY(), b.repeats(Way.UP), g.deep, g.seed);
      if (x.isEmpty() || up.isEmpty()) return Optional.empty();
      if (x.get().length != g.wide || up.get().length != g.deep) return Optional.empty();
      return Optional.of(
          new Grown(x.get(), up.get(), IntStream.range(0, b.size().getZ()).toArray()));
    }
    var z = Grow.across(b.size().getZ(), b.repeats(Way.BACK), g.deep, g.seed);
    if (x.isEmpty() || z.isEmpty()) return Optional.empty();
    int[] y = IntStream.range(0, b.size().getY()).toArray();
    return Optional.of(new Grown(x.get(), y, z.get()));
  }

  /** A drawing that {@link #piece} found, laid from the front of the ground. */
  public Laid lay(String name, Ground g, Optional<Materials> palette, Builder builder) {
    Building b = fitted(name, g);
    Grown grown = slices(b, g).orElseThrow();
    Palette paint = Palette.uncolored(
            draft, palette.map(Materials::palette), g.wear,
            palette.map(m -> turned(m, ON_STREETS.getUnchecked(this)::contains)).orElse(List.of()));
    BlockPos at =
        new BlockPos((g.wide - grown.x().length) / 2, -b.ground(), g.deep - grown.z().length);
    Map<BlockPos, BlockState> blocks = built(b, grown, at, paint, g.seed, builder);
    // Where the road itself wears away, the plain ground under it shows, not a hole.
    blocks.entrySet().removeIf(e -> e.getKey().getY() < 0 && e.getValue().isAir());
    Map<BlockPos, BlockState> above = above(blocks);
    hold(above, b, grown, at, paint, g.seed, builder, true);
    blocks.putAll(above);
    Set<BlockPos> gathers = new HashSet<>();
    Builder.grow(b, grown)
        .forEach((to, from) -> {
          if (paint.comesWithAge(b.label(from))) gathers.add(to.offset(at));
        });
    fit(blocks, gathers);
    Set<BlockPos> own = new HashSet<>();
    List<Set<BlockPos>> standing = new ArrayList<>();
    Builder.grow(b, grown)
        .forEach(
            (to, from) -> {
              BlockPos p = to.offset(at);
              if (p.getY() < 0) return;
              // What comes with age only lies there, and a curb runs on past everything, so
              // neither joins two things together.
              if (paint.comesWithAge(b.label(from)) || p.getY() == 0 && low(b.blocks().get(from)))
                standing.add(Set.of(p));
              else own.add(p);
            });
    while (!own.isEmpty()) standing.add(together(own));
    return new Laid(blocks, standing);
  }

  private static Map<BlockPos, BlockState> built(
      Building b, Grown grown, Vec3i at, Palette paint, long seed, Builder builder) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    builder.build(b, grown, paint, seed).forEach((p, s) -> out.put(p.offset(at), s));
    return out;
  }

  /** What holds something up stays however worn it is, and what nothing holds goes. */
  private static void hold(
      Map<BlockPos, BlockState> blocks, Building b, Grown grown, Vec3i at, Palette paint,
      long seed, Builder builder, boolean aboveGround) {
    if (paint.falls()) {
      var whole = built(b, grown, at, paint.unbroken(), seed, builder);
      Held.keep(blocks, whole, meantToHang(b, grown, at, paint, aboveGround, whole));
    }
    Held.drop(blocks, meantToHang(b, grown, at, paint, aboveGround, blocks));
    if (paint.falls()) builder.putOut(blocks, b, grown, at, paint, seed);
  }

  /** Nothing floats over a hole in the paving: what gathers there goes, and other things fill it. */
  private static void fit(Map<BlockPos, BlockState> blocks, Set<BlockPos> gathers) {
    for (BlockPos p : List.copyOf(blocks.keySet())) {
      BlockState s = blocks.get(p);
      if (p.getY() != -1 || !s.hasProperty(BlockStateProperties.SLAB_TYPE)) continue;
      BlockState over = blocks.get(p.above());
      if (over == null || !Held.solid(over)) continue;
      if (gathers.contains(p.above())) blocks.put(p.above(), Blocks.AIR.defaultBlockState());
      else blocks.put(p, s.setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE));
    }
  }

  /** Whether you can walk up onto it without a jump. */
  public static boolean low(BlockState s) {
    var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    return !s.isAir() && (shape.isEmpty() || shape.max(Direction.Axis.Y) <= STEP);
  }

  private static Map<BlockPos, BlockState> above(Map<BlockPos, BlockState> blocks) {
    Map<BlockPos, BlockState> out = new HashMap<>(blocks);
    out.keySet().removeIf(p -> p.getY() < 0);
    return out;
  }

  /** How many rows of a drawing are there whatever the room. */
  public int ownDepth(String name) {
    Building b = buildings.get(name);
    return least(b.size().getZ(), b.repeats(Way.BACK));
  }

  /**
   * The front of a road, before anything repeats.
   *
   * @param deep how many rows it has
   * @param high how far it reaches above the ground, or its middle does if it holds the city's gem
   * @param top how far from the front its highest part is
   * @param out how far anything on its upper half sticks out from there, to either side
   */
  public record Entrance(int deep, int high, double top, double out) {}

  /** @param high about how high it may be, as in {@link Ground} */
  public Entrance entrance(String name, Ground g) {
    return entrance(fitted(name, g));
  }

  private Entrance entrance(Building b) {
    int from = b.entrance();
    Palette any = Palette.uncolored(draft, draft.palettes().stream().findFirst(), 0, List.of());
    int high = 0;
    double top = 0;
    for (BlockPos p : b.blocks().keySet()) {
      int at = p.getY() + 1 - b.ground();
      if (p.getZ() < from || at <= high || any.comesWithAge(b.label(p))) continue;
      high = at;
      top = b.size().getZ() - p.getZ() - 0.5;
    }
    double out = 0;
    for (BlockPos p : b.blocks().keySet())
      if (p.getZ() >= from && 2 * (p.getY() + 1 - b.ground()) > high)
        out = Math.max(out, Math.abs(b.size().getZ() - p.getZ() - 0.5 - top) + 0.5);
    if (b.use() == Use.MAIN)
      high =
          b.blocks().keySet().stream()
              .filter(p -> p.getZ() >= from && p.getX() == b.size().getX() / 2)
              .filter(p -> !any.comesWithAge(b.label(p)))
              .mapToInt(p -> p.getY() + 1 - b.ground())
              .max()
              .orElse(high);
    return new Entrance(b.size().getZ() - from, high, top, out);
  }

  /** Takes out one block and all that touches it, one after the other. */
  private static Set<BlockPos> together(Set<BlockPos> from) {
    BlockPos first = from.iterator().next();
    Set<BlockPos> out = new HashSet<>(Set.of(first));
    Deque<BlockPos> next = new ArrayDeque<>(out);
    from.remove(first);
    while (!next.isEmpty()) {
      BlockPos p = next.remove();
      for (Direction d : Direction.values()) {
        BlockPos to = p.relative(d);
        if (from.remove(to) && out.add(to)) next.add(to);
      }
    }
    return out;
  }

  /**
   * What hangs in the drawing itself. What only comes with age always needs a hold, and what had
   * something beside it doesn't stay behind alone once that has worn away.
   */
  private static Set<BlockPos> meantToHang(
      Building b, Grown grown, Vec3i at, Palette paint, boolean aboveGround,
      Map<BlockPos, BlockState> now) {
    Map<BlockPos, BlockState> built = new HashMap<>();
    Set<BlockPos> later = new HashSet<>();
    Builder.grow(b, grown)
        .forEach(
            (to, from) -> {
              BlockPos p = to.offset(at);
              built.put(p, b.blocks().get(from));
              if (paint.comesWithAge(b.label(from))) later.add(p);
            });
    Set<BlockPos> out = Held.loose(aboveGround ? above(built) : built);
    out.removeAll(later);
    out.removeAll(Held.left(built, now, out));
    return out;
  }
}
