package io.codecity.mod;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.pack.Air;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Eras;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Palette;
import io.codecity.core.pack.StreetEras;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.Scale;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.StreetLook;
import io.codecity.mod.CityBuildings.Spot;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Ground;
import io.codecity.mod.pack.BuildingPack.Laid;
import io.codecity.mod.pack.Held;
import io.codecity.mod.pack.Packs;
import io.codecity.mod.pack.Turned;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/** What the packs lay on one city's streets, each piece made when a chunk under it is drawn. */
final class CityStreets {
  /** As high as something can be and still be walked over, in blocks. */
  private static final double STEP = 0.1;
  /** Longer than any gate is deep, in blocks. */
  private static final int ROOM = 256;

  /** A drawing and the ground it covers. */
  private record Piece(
      StreetPlan street, Use use, Drawing drawing, Ground ground, Turned at) {
    BuildingPack pack() {
      return drawing.pack;
    }

    String name() {
      return drawing.name;
    }
  }

  /** What a piece comes to in each chunk: the ground with what lies on it, and what stands there. */
  private record Done(Map<Long, List<Spot>> ground, Map<Long, List<Spot>> stands) {
    private Done() {
      this(new HashMap<>(), new HashMap<>());
    }
  }

  /**
   * The start of a street.
   *
   * @param top where its name floats: over the middle of its entrance
   * @param out how far it sticks out from under its top, to either side
   * @param air what it does around whoever walks it
   * @param wear how worn it looks, from 0 (as new) to 100
   * @param style which of the eras it is from
   * @param edits how many weeks most of its files were edited in, or null if nobody knows
   * @param era the same from 0 for the oldest of them to 1 for the newest
   */
  record Entrance(
      StreetPlan street, Vec3 top, double out, Air air, Badge badge, double wear, int style,
      Integer edits, double era) {}

  private final Builder builder;
  private final StreetLook look = SettingsLoader.streetLook();
  private final Scale busy;
  private final List<Entrance> entrances = new ArrayList<>();
  /** The road in front of each street's doors, where nothing may stand. */
  private final Map<String, List<BlockRect>> doors = new HashMap<>();
  /** The two blocks right in front of each street's doors. */
  private final Map<String, List<BlockRect>> ways = new HashMap<>();
  /** Where each street is closed. */
  private final Map<String, BlockRect> ends = new HashMap<>();
  private final Map<Long, List<Piece>> chunks = new HashMap<>();
  private final LoadingCache<Piece, Done> made;

  CityStreets(City city, Packs packs, Builder builder, CityBuildings buildings) {
    List<StreetPlan> plans = StreetPlan.of(city);
    busy = busy(city);
    StreetEras times = packs.isEmpty() ? null : times(city, packs);
    this.builder = builder;
    made =
        CacheBuilder.newBuilder()
            // By which piece it is: comparing two would go through every block of their packs.
            .weakKeys()
            .expireAfterAccess(Duration.ofMinutes(1))
            .softValues()
            .build(
                CacheLoader.from(
                    p -> Safely.make("the street " + path(p.street), () -> make(p), new Done())));
    if (plans.isEmpty()) return;
    List<Piece> crossings = new ArrayList<>();
    for (StreetPlan p : plans) {
      Turned road = new Turned(p.road(), p.entrance());
      Piece piece = times == null ? null : piece(p, kind(p), road, packs, times);
      Vec3 plain = top(null, road);
      Vec3 top = Safely.make("the entrance of " + path(p), () -> top(piece, road), plain);
      double out =
          Safely.make("the entrance of " + path(p), () -> measured(piece).out(), 0.0);
      int style = times == null ? 0 : times.eras().style(times.edits(path(p)));
      PackDraft pack = times == null ? null : packs.pack(style, number(p)).draft();
      Air air = pack == null ? Air.NONE : pack.air();
      Badge badge = pack == null ? Badge.NONE : pack.badge(style);
      double era = (double) style / Math.max(1, packs.styles().size() - 1);
      Integer edits = times == null ? null : times.edits(path(p));
      double wear = p.facts().age();
      entrances.add(
          new Entrance(p, top, out, air, badge, wear, style, edits, era));
      if (piece == null) continue;
      if (p.from() == null) {
        Piece plaza = piece(p, Use.PLAZA, new Turned(city.plaza(), p.entrance()), packs, times);
        if (plaza != null) add(plaza);
      }
      add(piece);
      if (look.ends()) end(p, road, packs, times);
      for (StreetPlan side : p.leaving()) {
        Turned before = new Turned(p.before(side), p.entrance());
        Piece crossing = piece(p, Use.CROSSING, before, packs, times);
        if (crossing != null) crossings.add(crossing);
      }
    }
    // Later pieces cover earlier ones, so the widest crossing is the one you see.
    crossings.sort(Comparator.comparingInt(c -> c.at.deep()));
    crossings.forEach(this::add);
    if (times == null) return;
    Eras eras = times.eras();
    Map<String, StreetPlan> byPath = new HashMap<>();
    plans.forEach(p -> byPath.put(p.street().path(), p));
    for (CityBuilding b : city.buildings()) {
      StreetPlan p = byPath.get(LayoutEngine.parentPath(b.path()));
      if (p != null)
        Safely.make(
            "the way in for " + b.path(),
            () -> {
              doorway(p, b, buildings, packs, eras);
              return null;
            },
            null);
    }
  }

  /** The ground each street's entrance stands on, by the street's path. */
  static Map<String, BlockRect> gates(City city, Packs packs) {
    if (packs.isEmpty()) return Map.of();
    StreetEras times = times(city, packs);
    Scale busy = busy(city);
    Map<String, BlockRect> out = new HashMap<>();
    for (StreetPlan p : StreetPlan.of(city)) {
      Turned road = new Turned(p.road(), p.entrance());
      if (road.wide() <= 0 || road.deep() <= 0) continue;
      Ground ground = ground(p, kind(p), road, busy);
      drawing(kind(p), ground, times.edits(path(p)), packs, times.eras())
          .ifPresent(
              d -> out.put(path(p), gate(road, d.pack.entrance(d.name, ground)).at()));
    }
    return out;
  }

  /** How deep each street's entrance will be, in blocks, by the street's path. */
  static Map<String, Integer> gateDepths(City city, Packs packs) {
    if (packs.isEmpty()) return Map.of();
    StreetEras times = times(city, packs);
    Scale busy = busy(city);
    Map<String, Integer> out = new HashMap<>();
    for (StreetPlan p : StreetPlan.of(city)) {
      // The street grows by the room its gate gets, so a short one mustn't rule a deep gate out.
      Ground longest =
          new Ground(
              p.street().width(), ROOM, p.facts().age(), number(p),
              tall(p, kind(p), busy));
      drawing(kind(p), longest, times.edits(path(p)), packs, times.eras())
          .ifPresent(
              d -> out.put(path(p), d.pack.entrance(d.name, longest).deep()));
    }
    return out;
  }

  private static Turned gate(Turned road, BuildingPack.Entrance e) {
    int deep = Math.min(e.deep(), road.deep());
    return road.part(0, road.deep() - deep, road.wide(), deep);
  }

  private static StreetEras times(City city, Packs packs) {
    return new StreetEras(city.buildings(), packs.eras());
  }

  private static Ground ground(StreetPlan p, Use use, Turned at, Scale busy) {
    return new Ground(
        at.wide(), at.deep(), p.facts().age(), number(p), tall(p, use, busy));
  }

  /** From the fewest to the most buildings right on any side street. */
  private static Scale busy(City city) {
    return Scale.of(
        city.streets().stream().filter(s -> !s.root()).mapToDouble(CityStreet::files));
  }

  /** The main street's gate holds the gem, and everything else is as high as it was drawn. */
  private static Double tall(StreetPlan p, Use use, Scale busy) {
    return use == Use.STREET ? busy.share(p.street().files()) : null;
  }

  private static long number(StreetPlan p) {
    return CityBuildings.number(p.street().path());
  }

  private static Use kind(StreetPlan p) {
    return p.from() == null ? Use.MAIN : Use.STREET;
  }

  private static boolean isRoad(Use use) {
    return use == Use.STREET || use == Use.MAIN;
  }

  private static String path(StreetPlan p) {
    return p.street().path();
  }

  private void add(Piece p) {
    BlockRect r = p.at.at();
    for (int cx = r.minX() >> 4; cx <= (r.maxX() - 1) >> 4; cx++)
      for (int cz = r.minZ() >> 4; cz <= (r.maxZ() - 1) >> 4; cz++)
        chunks.computeIfAbsent(ChunkPos.pack(cx, cz), k -> new ArrayList<>()).add(p);
  }

  private Piece piece(StreetPlan p, Use use, Turned at, Packs packs, StreetEras times) {
    if (at.wide() <= 0 || at.deep() <= 0) return null;
    Ground ground = ground(p, use, at, busy);
    return Safely.make(
        "the street " + path(p),
        () ->
            drawing(use, ground, times.edits(path(p)), packs, times.eras())
                .map(d -> new Piece(p, use, d, ground, at))
                .orElse(null),
        null);
  }

  /** Closes a street on its last rows. */
  private void end(StreetPlan p, Turned road, Packs packs, StreetEras times) {
    Piece drawn = piece(p, Use.END, road, packs, times);
    if (drawn == null) return;
    int deep = Math.min(road.deep(), drawn.pack().ownDepth(drawn.name()));
    Turned last = road.part(0, 0, road.wide(), deep);
    Ground own = new Ground(road.wide(), deep, drawn.ground.age(), drawn.ground.seed());
    ends.put(path(p), last.at());
    add(new Piece(p, Use.END, drawn.drawing, own, last));
  }

  private record Drawing(BuildingPack pack, String name, Optional<String> palette) {}

  /** From its own style, or else the nearest one that has a drawing for it. */
  private static Optional<Drawing> drawing(
      Use use, Ground ground, Integer edits, Packs packs, Eras eras) {
    int own = eras.style(edits);
    int all = packs.styles().size();
    for (int far = 0; far < all; far++)
      for (int style : new int[] {own + far, own - far}) {
        if (style < 0 || style >= all) continue;
        BuildingPack pack = packs.pack(style, ground.seed());
        Optional<String> name = pack.piece(use, ground);
        // A main street without a gate of its own gets one like the others.
        if (name.isEmpty() && use == Use.MAIN) name = pack.piece(Use.STREET, ground);
        if (name.isPresent()) {
          // A street that borrows another style's drawing isn't at either end of that one.
          double part = style == own ? eras.part(edits) : Eras.MIDDLE;
          return Optional.of(
              new Drawing(pack, name.get(), pack.palette(ground.seed(), part)));
        }
      }
    return Optional.empty();
  }

  private static BuildingPack.Entrance measured(Piece p) {
    return p == null ? new BuildingPack.Entrance(0, 0, 0, 0) : p.pack().entrance(p.name(), p.ground);
  }

  private static Vec3 top(Piece p, Turned road) {
    BuildingPack.Entrance e = measured(p);
    return road.place(road.wide() / 2.0, CityBuildings.STREET + e.high(), road.deep() - e.top());
  }

  /** The way from a building's door out onto its street. */
  private void doorway(
      StreetPlan p, CityBuilding b, CityBuildings buildings, Packs packs, Eras eras) {
    CityBuildings.Door door = buildings.frontDoor(b).orElse(null);
    if (door == null) return;
    int plot = door.plot().wide();
    int at = (int) Math.floor(door.along());
    int room = look.doorRoom();
    List<BlockRect> clear = doors.computeIfAbsent(p.street().path(), k -> new ArrayList<>());
    clear.add(door.plot().part(at - room, plot, 2 * room + 1, 2 * room).at());
    ways.computeIfAbsent(p.street().path(), k -> new ArrayList<>())
        .add(door.plot().part(at, plot, 1, 2).at());
    long seed = CityBuildings.number(b.path());
    Ground most = new Ground(plot, plot, b.age(), seed);
    if (look.cover())
      drawing(Use.PLOT, most, b.facts().edits(), packs, eras)
          .ifPresent(d -> add(new Piece(p, Use.PLOT, d, most, door.plot())));
    if (!look.doorways()) return;
    Drawing d = drawing(Use.DOORWAY, most, b.facts().edits(), packs, eras).orElse(null);
    if (d == null) return;
    int deep = door.before() + d.pack.ownDepth(d.name);
    // Its middle goes in front of the door, which is seldom in the middle of the plot.
    int aside = at - (plot - 1) / 2;
    Turned ground = door.plot().part(aside, plot - door.before(), plot, deep);
    int wide = d.pack.buildings().get(d.name).size().getX();
    clear.add(ground.part((plot - wide) / 2, 0, wide, deep).at());
    add(
        new Piece(
            p, Use.DOORWAY, d, new Ground(plot, deep, b.age(), seed), ground));
  }

  List<Entrance> entrances() {
    return entrances;
  }

  /** What there is of the streets in one chunk, in the order it's put there. */
  List<Spot> in(int chunkX, int chunkZ) {
    long chunk = ChunkPos.pack(chunkX, chunkZ);
    List<Done> all =
        chunks.getOrDefault(chunk, List.of()).stream().map(made::getUnchecked).toList();
    List<Spot> out = new ArrayList<>();
    // Whose each spot is in the end. A plant goes once something else is laid over its soil.
    Map<BlockPos, Done> from = new HashMap<>();
    // What stands comes last, or the ground of a road that crosses here would take away what it
    // stands on.
    for (Function<Done, Map<Long, List<Spot>>> part :
        List.<Function<Done, Map<Long, List<Spot>>>>of(Done::ground, Done::stands))
      for (Done d : all)
        for (Spot s : part.apply(d).getOrDefault(chunk, List.of())) {
          out.add(s);
          from.put(s.at(), d);
        }
    out.removeIf(
        s ->
            grows(s.state())
                && from.getOrDefault(s.at().below(), from.get(s.at())) != from.get(s.at()));
    return out;
  }

  /** Whether it needs its own soil. Fallen leaves lie on anything. */
  private static boolean grows(BlockState s) {
    return s.getBlock() instanceof VegetationBlock && !(s.getBlock() instanceof LeafLitterBlock);
  }

  /** All of the streets, in the order they are put in the world. */
  List<Spot> all() {
    return chunks.keySet().stream()
        .flatMap(c -> in(ChunkPos.getX(c), ChunkPos.getZ(c)).stream())
        .toList();
  }

  private Done make(Piece p) {
    Laid laid = p.pack().lay(p.name(), p.ground, p.drawing.palette, builder);
    Set<BlockPos> gone = new HashSet<>();
    double last = Double.NEGATIVE_INFINITY;
    int entrance = isRoad(p.use) ? p.pack().entrance(p.name(), p.ground).deep() : 0;
    int own = p.use == Use.DOORWAY ? p.ground.deep() - p.pack().ownDepth(p.name()) : 0;
    // Whatever leaves at the very end goes past what stands in front of the wall there.
    if (p.use == Use.END)
      laid.blocks().keySet().stream()
          .filter(b -> b.getZ() > 0 && inTheWay(p, p.at.place(b)))
          .forEach(gone::add);
    record Stands(Set<BlockPos> blocks, int near, int far) {}
    // What closes a street is all one thing, but only opens where it has to.
    List<Stands> all =
        (p.use == Use.END ? List.<Set<BlockPos>>of() : laid.standing()).stream()
            .map(
                s -> {
                  var z = s.stream().mapToInt(b -> p.ground.deep() - b.getZ()).summaryStatistics();
                  return new Stands(s, z.getMin(), z.getMax());
                })
            .sorted(Comparator.comparingInt(Stands::near))
            .toList();
    List<Stands> lamps = new ArrayList<>();
    for (Stands s : all) {
      // The arch stays whatever is beside it, but the curb still opens for a door.
      boolean edge = s.blocks.stream().allMatch(b -> curb(laid.blocks().get(b)));
      if (isRoad(p.use) && s.near <= entrance && !edge) {
        last = Math.max(last, s.far);
        // A curb or step that touches the arch still opens for a door.
        s.blocks.stream()
            .filter(b -> !s.blocks.contains(b.above()) && !s.blocks.contains(b.below()))
            .filter(b -> b.getY() == 0 && inTheWay(p, p.at.place(b)))
            .forEach(gone::add);
        // Where a whole plot lies beside the arch, its door gets a way through the arch's foot.
        s.blocks.stream()
            .filter(b -> b.getY() >= 0 && b.getY() < 2 && among(ways, p, p.at.place(b)))
            .forEach(gone::add);
        continue;
      }
      boolean lies = s.blocks.size() == 1;
      // Things across the road from each other are as far along it, and stay a pair.
      boolean close =
          isRoad(p.use) && !lies && s.near != last && s.near - last < look.apart();
      if (close || isRoad(p.use) && narrows(p, laid.blocks(), s.blocks) || s.blocks.stream()
              .anyMatch(b -> stops(laid.blocks().get(b)) && inTheWay(p, p.at.place(b)))) {
        gone.addAll(s.blocks);
      } else if (!lies) {
        last = s.near;
        lamps.add(s);
      }
    }
    int busy = (int) Math.round(look.busy() * (p.ground.deep() - entrance));
    // On a calmer street than it is drawn for, every so many of them are left out.
    if (isRoad(p.use))
      for (int i = 0; i < lamps.size() && lamps.size() > busy; i++)
        if ((i + 1) * busy / lamps.size() == i * busy / lamps.size())
          gone.addAll(lamps.get(i).blocks);
    Map<BlockPos, BlockState> blocks = laid.blocks();
    if (isRoad(p.use)) {
      mend(blocks, gone, p);
      all.forEach(s -> repave(blocks, gone, s.blocks, s.far - s.near + 1));
    }
    // On the plot there is only a path: whatever stands there belongs to the building.
    blocks.keySet().stream().filter(b -> b.getY() >= 0 && b.getZ() < own).forEach(gone::add);
    Set<BlockPos> meant = Held.loose(blocks);
    blocks.keySet().removeAll(gone);
    Held.drop(blocks, meant);
    Set<BlockPos> stands = new HashSet<>();
    all.stream().filter(s -> s.blocks.size() > 1).forEach(s -> stands.addAll(s.blocks));
    Done out = new Done();
    blocks.forEach(
        (from, state) -> {
          boolean up = (p.use == Use.END || stands.contains(from)) && !state.isAir();
          BlockPos to = p.at.place(from).above(CityBuildings.STREET);
          // Paving that has worn away shows what is under it, never a hole.
          if (state.isAir() && to.getY() < CityBuildings.STREET) return;
          put(up ? out.stands : out.ground, to, state.rotate(p.at.turn()));
        });
    if (isRoad(p.use)) things(p, blocks, entrance, busy - lamps.size(), out.stands);
    return out;
  }

  private static void put(Map<Long, List<Spot>> out, BlockPos to, BlockState state) {
    out.computeIfAbsent(ChunkPos.pack(to.getX() >> 4, to.getZ() >> 4), k -> new ArrayList<>())
        .add(new Spot(to, state));
  }

  /** Where a lamp was left out, the curb it stood in goes on. */
  private void mend(Map<BlockPos, BlockState> blocks, Set<BlockPos> gone, Piece p) {
    for (BlockPos g : List.copyOf(gone)) {
      BlockState beside = blocks.get(g.north());
      if (g.getY() != 0 || gone.contains(g.north()) || gone.contains(g.south())) continue;
      if (!curb(beside) || !curb(blocks.get(g.south())) || inTheWay(p, p.at.place(g))) continue;
      blocks.put(g, beside);
      gone.remove(g);
    }
  }

  /** Whether this thing in the road leaves too little beside it to walk through. */
  private boolean narrows(Piece p, Map<BlockPos, BlockState> blocks, Set<BlockPos> thing) {
    int wide = p.ground.wide();
    int wanted = Math.min(look.clearWay(), wide - 2);
    for (BlockPos b : thing) {
      if (b.getY() != 0 || b.getX() < 1 || b.getX() > wide - 2 || !stops(blocks.get(b))) continue;
      int free = 0;
      int most = 0;
      for (int x = 1; x < wide - 1; x++) {
        free = stops(blocks.get(new BlockPos(x, 0, b.getZ()))) ? 0 : free + 1;
        most = Math.max(most, free);
      }
      if (most < wanted) return true;
    }
    return false;
  }

  /** Where a bed was left out, the paving goes on over its soil, as it is a bed's length away. */
  private static void repave(
      Map<BlockPos, BlockState> blocks, Set<BlockPos> gone, Set<BlockPos> bed, int length) {
    Map<BlockPos, BlockState> paved = new HashMap<>();
    for (BlockPos b : bed) {
      BlockPos at = b.below();
      if (b.getY() != 0 || !gone.contains(b) || !soil(blocks.get(at))) continue;
      IntStream.range(length, length + ROOM)
          .boxed()
          .flatMap(far -> Stream.of(blocks.get(at.south(far)), blocks.get(at.north(far))))
          .filter(s -> s != null && !s.isAir() && !soil(s))
          .findFirst()
          .ifPresent(s -> paved.put(at, s));
    }
    blocks.putAll(paved);
  }

  private static boolean soil(BlockState s) {
    return s != null && s.is(BlockTags.SUBSTRATE_OVERWORLD);
  }

  private static boolean curb(BlockState s) {
    return s != null && stops(s) && BuildingPack.low(s);
  }

  /** Something may start here, this far along a street and on one of its sides. */
  private record Start(int along, boolean left, long seed) {}

  /**
   * Stands things along both sides until the street is as busy as asked, clear of doors, lamps and
   * other streets, with room to walk. Every spot gets its turn, in an order that never changes.
   */
  private void things(
      Piece p, Map<BlockPos, BlockState> road, int entrance, int many, Map<Long, List<Spot>> out) {
    int inner = p.ground.wide() - 2;
    int apart = look.apart();
    int length = p.ground.deep() - entrance - apart;
    if (many <= 0 || length <= 0) return;
    Set<BlockPos> taken = new HashSet<>();
    road.forEach(
        (at, s) -> {
          if (at.getY() >= 0 && stops(s) && !curb(s)) taken.add(at.atY(0));
        });
    Predicate<BlockPos> full =
        at -> taken.contains(at) || road.containsKey(at.below()) && inTheWay(p, p.at.place(at));
    List<Start> starts = new ArrayList<>();
    for (int z = 0; z < length; z++)
      for (boolean left : new boolean[] {true, false})
        starts.add(
            new Start(z, left, CityBuildings.number(path(p.street) + "/" + z + "/" + left)));
    starts.sort(Comparator.comparingDouble(s -> Palette.part(s.seed, 2)));
    int stands = 0;
    for (Start s : starts) {
      if (stands == many) return;
      String name = p.pack().thing(look.thingDeep(inner), s.seed).orElse(null);
      if (name == null) return;
      Vec3i size = p.pack().buildings().get(name).size();
      int x = s.left ? 1 : 1 + inner - size.getZ();
      int z = s.along;
      if (z + size.getX() > length) continue;
      if (BlockPos.betweenClosedStream(
              x - 1, 0, z - apart, x + size.getZ(), 0, z + size.getX() - 1 + apart)
          .anyMatch(full)) continue;
      Turned at = p.at.part(x, z, size.getZ(), size.getX()).from(s.left);
      Ground ground = new Ground(size.getX(), size.getZ(), p.ground.age(), s.seed);
      p.pack()
          .lay(name, ground, p.drawing.palette, builder)
          .blocks()
          .forEach(
              (from, state) -> {
                BlockPos to = at.place(from).above(CityBuildings.STREET);
                if (!state.isAir()) put(out, to, state.rotate(at.turn()));
              });
      level(p, road, x, z, size, out);
      BlockPos.betweenClosed(x, 0, z, x + size.getZ() - 1, 0, z + size.getX() - 1)
          .forEach(b -> taken.add(b.immutable()));
      stands++;
    }
  }

  /** Fills the holes in the paving under something that stands there. */
  private static void level(
      Piece p, Map<BlockPos, BlockState> road, int x, int z, Vec3i size,
      Map<Long, List<Spot>> out) {
    BlockPos.betweenClosed(x, -1, z, x + size.getZ() - 1, -1, z + size.getX() - 1)
        .forEach(
            b -> {
              BlockState s = road.get(b);
              if (s == null || !s.hasProperty(BlockStateProperties.SLAB_TYPE)) return;
              put(
                  out, p.at.place(b.immutable()).above(CityBuildings.STREET),
                  s.setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE));
            });
  }

  /** Leaves and flat moss are only something to walk over. */
  static boolean stops(BlockState s) {
    if (s == null) return false;
    var shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    return !shape.isEmpty() && shape.max(Direction.Axis.Y) > STEP;
  }

  /** Whether something standing here would block a door or the way into another street. */
  private boolean inTheWay(Piece p, BlockPos at) {
    BlockRect end = ends.get(path(p.street));
    if (p.use != Use.END && end != null && end.contains(at.getX(), at.getZ())) return true;
    int half = p.street.street().width() / 2;
    for (StreetPlan side : p.street.leaving())
      if (p.street.before(side).contains(at.getX(), at.getZ())
          && side.road().distance(at.getX(), at.getZ()) <= half) return true;
    if (p.use == Use.DOORWAY) {
      Turned road = new Turned(p.street.road(), p.street.entrance());
      return near(road, at);
    }
    return among(doors, p, at);
  }

  private static boolean among(Map<String, List<BlockRect>> all, Piece p, BlockPos at) {
    return all.getOrDefault(path(p.street), List.of()).stream()
        .anyMatch(d -> d.contains(at.getX(), at.getZ()));
  }

  private boolean near(Turned road, BlockPos at) {
    return chunks
        .getOrDefault(ChunkPos.pack(at.getX() >> 4, at.getZ() >> 4), List.of())
        .stream()
        .filter(o -> isRoad(o.use) && o.at.equals(road))
        .anyMatch(
            o ->
                gate(road, measured(o)).at().contains(at.getX(), at.getZ()));
  }
}
