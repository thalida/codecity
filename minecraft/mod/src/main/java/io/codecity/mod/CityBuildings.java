package io.codecity.mod;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.Hung;
import io.codecity.mod.pack.Materials;
import io.codecity.mod.pack.Packs;
import io.codecity.mod.pack.Turned;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the packs build for one city's files, each made when a chunk under it is first drawn. A file
 * with nothing in it gets a drawing of an empty plot.
 */
final class CityBuildings {
  /** The street's surface is at 0, and a pack counts from the first block on top of it. */
  static final int STREET = 1;
  /** A door and a block to either side. */
  private static final int DOOR_ROOM = 3;

  /**
   * What was picked for a file.
   *
   * @param peak the middle of its upper part on the plot, and how high it gets above the street
   * @param door how far along its front the door is, from the left
   * @param before how many blocks of the plot are in front of it
   * @param flipped whether its left and right are swapped, so its door is clear of the street's gate
   */
  private record Plan(
      BuildingPack pack,
      Wanted file,
      String building,
      Optional<Materials> palette,
      Vec3 peak,
      double door,
      int before,
      boolean flipped) {}

  /** What the labels need to know about a building, before it has grown. */
  private record Marks(OptionalInt door, OptionalInt deep, Building.Bulk bulk) {}

  /** A block and where it goes in the city. */
  record Spot(BlockPos at, BlockState state) {}

  /** What one chunk gets of a building. */
  private record Part(List<Spot> blocks, List<CityPictures.Of> pictures) {
    static final Part NOTHING = new Part(List.of(), List.of());

    Part() {
      this(new ArrayList<>(), new ArrayList<>());
    }
  }

  /** What a building comes to when making it goes wrong. */
  private static final Map<Long, Part> FAILED = new HashMap<>();

  private final City city;
  private final Map<String, Plan> plans = new HashMap<>();
  private final Map<Building, Marks> marks = new IdentityHashMap<>();
  private final LoadingCache<CityBuilding, Map<Long, Part>> made;

  /** @param gates where each street's entrance stands, by the street's path */
  CityBuildings(City city, Packs packs, Builder builder, Map<String, BlockRect> gates) {
    this.city = city;
    if (!packs.isEmpty()) {
      for (CityBuilding b : city.buildings()) {
        Plan plan =
            Safely.make(
                "a building for " + b.path(),
                () -> city.file(b).isEmpty() ? empty(b, packs) : plan(b, packs, gates),
                null);
        if (plan != null) plans.put(b.path(), plan);
      }
    }
    // A chunk needs a building once, and the ones beside it ask at about the same time.
    made =
        CacheBuilder.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(1))
            .softValues()
            .build(
                CacheLoader.from(
                    b ->
                        Safely.make(
                            "the building for " + b.path(), () -> make(b, builder), FAILED)));
  }

  /** Null if no pack has a drawing for it, and it stays bare ground. */
  private Plan empty(CityBuilding b, Packs packs) {
    FileFacts f = city.file(b);
    long file = number(b.path());
    BuildingPack pack = packs.pack(f.work().style(), file);
    int plot = plot(b);
    Wanted wanted = new Wanted(plot, 0, f.color(), f.work().wear(), file);
    Optional<Materials> palette = pack.palette(file, f.work().part());
    return pack.piece(Use.EMPTY, ground(wanted))
        .map(
            n -> {
              Building drawn = pack.buildings().get(n);
              double middle = plot / 2.0;
              Vec3 peak = new Vec3(middle, drawn.size().getY() - drawn.ground(), middle);
              return new Plan(pack, wanted, n, palette, peak, middle, 0, false);
            })
        .orElse(null);
  }

  private static BuildingPack.Ground ground(Wanted w) {
    return new BuildingPack.Ground(w.plot(), w.plot(), w.wear(), w.file());
  }

  /** Null if no pack has one, and it gets a plain box. */
  private Plan plan(CityBuilding b, Packs packs, Map<String, BlockRect> gates) {
    FileFacts f = city.file(b);
    long file = number(b.path());
    BuildingPack pack = packs.pack(f.work().style(), file);
    int plot = plot(b);
    int floors = b.height() / BlockGrid.BLOCKS_PER_FLOOR;
    Wanted wanted = new Wanted(plot, floors, f.color(), f.work().wear(), file);
    Optional<Materials> palette = pack.palette(file, f.work().part());
    BlockRect gate = gates.get(RepoPath.above(b.path()));
    ToIntFunction<Double> clear = door -> gate == null ? DOOR_ROOM : clear(b, gate, door);
    return pack.pick(
            wanted,
            n -> {
              double door = door(pack, wanted, n);
              return Math.max(clear.applyAsInt(door), clear.applyAsInt(plot - door)) == DOOR_ROOM;
            })
        .map(
            n -> {
              Marks m = marks(pack, n);
              double door = door(pack, wanted, n);
              Vec3 peak = pack.peak(wanted, n, m.bulk);
              int before = pack.beforeDoor(wanted, n, m.deep);
              if (clear.applyAsInt(door) >= clear.applyAsInt(plot - door))
                return new Plan(pack, wanted, n, palette, peak, door, before, false);
              Vec3 other = new Vec3(plot - peak.x, peak.y, peak.z);
              return new Plan(pack, wanted, n, palette, other, plot - door, before, true);
            })
        .orElse(null);
  }

  private Marks marks(BuildingPack pack, String name) {
    return marks.computeIfAbsent(
        pack.buildings().get(name), s -> new Marks(s.door(), s.doorDeep(), s.bulk()));
  }

  private double door(BuildingPack pack, Wanted w, String name) {
    return pack.door(w, name, marks(pack, name).door).orElse(w.plot() / 2.0);
  }

  /** How much of the way out of this door doesn't lead into the street's entrance, in blocks. */
  private static int clear(CityBuilding b, BlockRect gate, double door) {
    return (int)
        IntStream.range(0, DOOR_ROOM)
            .mapToDouble(i -> door + i - DOOR_ROOM / 2)
            .mapToObj(x -> BlockPos.containing(turned(b).place(x, STREET, plot(b) + 0.5)))
            .filter(at -> !gate.contains(at.getX(), at.getZ()))
            .count();
  }

  /** A number for a path that is the same on every computer (64-bit FNV-1a). */
  static long number(String path) {
    long n = 0xcbf29ce484222325L;
    for (int i = 0; i < path.length(); i++) n = (n ^ path.charAt(i)) * 0x100000001b3L;
    return n;
  }

  boolean has(CityBuilding b) {
    return plans.containsKey(b.path());
  }

  /** Whether it can also be made. Finding out takes as long as making it. */
  boolean stands(CityBuilding b) {
    return has(b) && made.getUnchecked(b) != FAILED;
  }

  /** What its card says about its era. */
  Badge badge(CityBuilding b) {
    if (!has(b)) return Badge.NONE;
    return plans.get(b.path()).pack.draft().badge(city.file(b).work().style());
  }

  /** Right over the building: the middle of its upper part, at the first free height. */
  Vec3 top(CityBuilding b) {
    BlockRect r = b.base();
    if (!has(b))
      return new Vec3((r.minX() + r.maxX()) / 2.0, b.height() + 1, (r.minZ() + r.maxZ()) / 2.0);
    Vec3 peak = plans.get(b.path()).peak;
    return turned(b).place(peak.x, STREET + peak.y, peak.z);
  }

  /** Where the way to the front door leaves the plot, on top of the street. */
  Vec3 door(CityBuilding b) {
    int plot = plot(b);
    return turned(b).place(has(b) ? plans.get(b.path()).door : plot / 2.0, STREET, plot);
  }

  private static int plot(CityBuilding b) {
    return Math.min(b.base().maxX() - b.base().minX(), b.base().maxZ() - b.base().minZ());
  }

  static Turned turned(CityBuilding b) {
    BlockRect r = b.base();
    int plot = plot(b);
    return new Turned(
        new BlockRect(r.minX(), r.minZ(), r.minX() + plot, r.minZ() + plot), b.door());
  }

  /**
   * @param along how far it is from the left of the plot
   * @param before how many blocks of the plot are in front of it
   */
  record Door(BuildingPack pack, Turned plot, double along, int before) {}

  Optional<Door> frontDoor(CityBuilding b) {
    return Optional.ofNullable(plans.get(b.path()))
        .map(p -> new Door(p.pack, turned(b), p.door, p.before));
  }

  /** What this building puts in one chunk. */
  List<Spot> in(CityBuilding b, int chunkX, int chunkZ) {
    return part(b, chunkX, chunkZ).blocks;
  }

  /** The pictures it has in that chunk. */
  List<CityPictures.Of> pictures(CityBuilding b, int chunkX, int chunkZ) {
    return part(b, chunkX, chunkZ).pictures;
  }

  private Part part(CityBuilding b, int chunkX, int chunkZ) {
    if (!has(b)) return Part.NOTHING;
    return made.getUnchecked(b).getOrDefault(ChunkPos.pack(chunkX, chunkZ), Part.NOTHING);
  }

  private Map<Long, Part> make(CityBuilding b, Builder builder) {
    Plan p = plans.get(b.path());
    Turned plot = turned(b);
    Map<Long, Part> out = new HashMap<>();
    Function<BlockPos, Part> at =
        to -> out.computeIfAbsent(ChunkPos.pack(to.getX() >> 4, to.getZ() >> 4), k -> new Part());
    FileFacts f = city.file(b);
    if (f.isEmpty()) {
      p.pack
          .lay(p.building, ground(p.file), p.palette, builder)
          .blocks()
          .forEach((from, state) -> add(at, plot, from, state));
      return out;
    }
    var all = p.pack.make(p.file, p.building, p.palette, builder);
    if (p.flipped) all = all.flipped(p.file.plot());
    PictureSettings as = SettingsLoader.pictures();
    if (as.shows(f.kind()))
      all = p.pack.withPicture(all, p.file, p.palette, builder, f.hung(), as);
    all.blocks().forEach((from, state) -> add(at, plot, from, state));
    for (Hung h : all.pictures()) {
      BlockPos to = plot.place(h.at()).above(STREET);
      Hung there = new Hung(to, plot.turn().rotate(h.out()), h.wide(), h.high());
      at.apply(to).pictures.add(new CityPictures.Of(b.path(), there));
    }
    return out;
  }

  private static void add(
      Function<BlockPos, Part> at, Turned plot, BlockPos from, BlockState state) {
    BlockPos to = plot.place(from).above(STREET);
    at.apply(to).blocks.add(new Spot(to, state.rotate(plot.turn())));
  }
}
