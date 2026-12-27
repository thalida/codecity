package io.codecity.mod;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Facing;
import io.codecity.core.pack.Eras;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.Packs;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What the packs build for one city's files, each made when a chunk under it is first drawn. */
final class CityBuildings {
  /** The street's surface is at 0, and a pack counts from the first block on top of it. */
  private static final int STREET = 1;

  /**
   * What was picked for a file.
   *
   * @param peak the middle of its upper part on the plot, and how high it gets above the street
   * @param door how far along its front the door is, from the left
   */
  private record Plan(
      BuildingPack pack, Wanted file, String building, Vec3 peak, double door) {}

  /** What the labels need to know about a building, before it has grown. */
  private record Marks(OptionalInt door, Building.Bulk bulk) {}

  /** A block and where it goes in the city. */
  record Spot(BlockPos at, BlockState state) {}

  private final Map<String, Plan> plans = new HashMap<>();
  private final Map<Building, Marks> marks = new IdentityHashMap<>();
  private final LoadingCache<CityBuilding, Map<Long, List<Spot>>> made;

  CityBuildings(City city, Packs packs, Builder builder) {
    if (!packs.ages().isEmpty()) {
      Eras eras =
          new Eras(city.buildings().stream().map(CityBuilding::created).toList(), packs.ages());
      for (CityBuilding b : city.buildings()) if (!b.lot()) plan(b, eras, packs);
    }
    // A chunk needs a building once, and the ones beside it ask at about the same time.
    made =
        CacheBuilder.newBuilder()
            .expireAfterAccess(Duration.ofMinutes(1))
            .softValues()
            .build(CacheLoader.from(b -> make(b, builder)));
  }

  private void plan(CityBuilding b, Eras eras, Packs packs) {
    long file = number(b.path());
    BuildingPack pack = packs.pack(eras.style(b.created()), file);
    int plot = plot(b);
    int floors = b.height() / BlockGrid.BLOCKS_PER_FLOOR;
    Wanted wanted = new Wanted(plot, floors, b.color(), b.age(), file);
    pack.pick(wanted)
        .ifPresent(
            n -> {
              Marks m =
                  marks.computeIfAbsent(
                      pack.buildings().get(n), s -> new Marks(s.door(), s.bulk()));
              double door = pack.door(wanted, n, m.door).orElse(plot / 2.0);
              Vec3 peak = pack.peak(wanted, n, m.bulk);
              plans.put(b.path(), new Plan(pack, wanted, n, peak, door));
            });
  }

  /** A number for a path that is the same on every computer (64-bit FNV-1a). */
  private static long number(String path) {
    long n = 0xcbf29ce484222325L;
    for (int i = 0; i < path.length(); i++) n = (n ^ path.charAt(i)) * 0x100000001b3L;
    return n;
  }

  boolean has(CityBuilding b) {
    return plans.containsKey(b.path());
  }

  /** Right over the building: the middle of its upper part, at the first free height. */
  Vec3 top(CityBuilding b) {
    BlockRect r = b.base();
    if (!has(b))
      return new Vec3((r.minX() + r.maxX()) / 2.0, b.height() + 1, (r.minZ() + r.maxZ()) / 2.0);
    Vec3 peak = plans.get(b.path()).peak;
    return onPlot(b, peak.x, STREET + peak.y, peak.z);
  }

  /** Where the way to the front door leaves the plot, on top of the street. */
  Vec3 door(CityBuilding b) {
    int plot = plot(b);
    return onPlot(b, has(b) ? plans.get(b.path()).door : plot / 2.0, STREET, plot);
  }

  private static int plot(CityBuilding b) {
    return Math.min(b.base().maxX() - b.base().minX(), b.base().maxZ() - b.base().minZ());
  }

  /** A place counted from its plot's left corner at the back, turned to where that is in the city. */
  private static Vec3 onPlot(CityBuilding b, double x, double y, double z) {
    int plot = plot(b);
    Vec3 to =
        switch (turn(b.door())) {
          case NONE -> new Vec3(x, y, z);
          case CLOCKWISE_90 -> new Vec3(plot - z, y, x);
          case CLOCKWISE_180 -> new Vec3(plot - x, y, plot - z);
          case COUNTERCLOCKWISE_90 -> new Vec3(z, y, plot - x);
        };
    return to.add(b.base().minX(), 0, b.base().minZ());
  }

  /** What this building puts in one chunk. */
  List<Spot> in(CityBuilding b, int chunkX, int chunkZ) {
    if (!has(b)) return List.of();
    return made.getUnchecked(b).getOrDefault(ChunkPos.pack(chunkX, chunkZ), List.of());
  }

  private Map<Long, List<Spot>> make(CityBuilding b, Builder builder) {
    Plan p = plans.get(b.path());
    BlockRect base = b.base();
    int last = p.file.plot() - 1;
    Rotation turn = turn(b.door());
    Map<Long, List<Spot>> out = new HashMap<>();
    p.pack
        .make(p.file, p.building, p.pack.palette(p.file), builder)
        .blocks()
        .forEach(
            (at, state) -> {
              int x = at.getX();
              int z = at.getZ();
              BlockPos to =
                  switch (turn) {
                    case NONE -> new BlockPos(x, at.getY(), z);
                    case CLOCKWISE_90 -> new BlockPos(last - z, at.getY(), x);
                    case CLOCKWISE_180 -> new BlockPos(last - x, at.getY(), last - z);
                    case COUNTERCLOCKWISE_90 -> new BlockPos(z, at.getY(), last - x);
                  };
              to = to.offset(base.minX(), STREET, base.minZ());
              out.computeIfAbsent(
                      ChunkPos.pack(to.getX() >> 4, to.getZ() >> 4), k -> new ArrayList<>())
                  .add(new Spot(to, state.rotate(turn)));
            });
    return out;
  }

  /** Every building in a pack has its front to the south. */
  private static Rotation turn(Facing door) {
    return switch (door) {
      case SOUTH -> Rotation.NONE;
      case WEST -> Rotation.CLOCKWISE_90;
      case NORTH -> Rotation.CLOCKWISE_180;
      case EAST -> Rotation.COUNTERCLOCKWISE_90;
    };
  }
}
