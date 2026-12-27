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
   * What was picked for a file, and how high it gets above the street.
   *
   * @param door how far along its front the door is, from the left
   */
  private record Plan(BuildingPack pack, Wanted file, String building, int top, double door) {}

  /** A block and where it goes in the city. */
  record Spot(BlockPos at, BlockState state) {}

  private final Map<String, Plan> plans = new HashMap<>();
  private final Map<Building, OptionalInt> doors = new IdentityHashMap<>();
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
    int plot = Math.min(b.base().maxX() - b.base().minX(), b.base().maxZ() - b.base().minZ());
    int floors = b.height() / BlockGrid.BLOCKS_PER_FLOOR;
    Wanted wanted = new Wanted(plot, floors, b.color(), b.age(), file);
    pack.pick(wanted)
        .ifPresent(
            n -> {
              OptionalInt built =
                  doors.computeIfAbsent(pack.buildings().get(n), Building::door);
              double door = pack.door(wanted, n, built).orElse(plot / 2.0);
              plans.put(b.path(), new Plan(pack, wanted, n, pack.top(wanted, n), door));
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

  /** The first free height over the whole building. */
  int top(CityBuilding b) {
    return has(b) ? STREET + plans.get(b.path()).top : b.height() + 1;
  }

  /** Where the way to the front door leaves the plot, on top of the street. */
  Vec3 door(CityBuilding b) {
    BlockRect r = b.base();
    double wide = r.maxX() - r.minX();
    double deep = r.maxZ() - r.minZ();
    boolean across = b.door() == Facing.NORTH || b.door() == Facing.SOUTH;
    double along = has(b) ? plans.get(b.path()).door : (across ? wide : deep) / 2;
    return switch (b.door()) {
      case SOUTH -> new Vec3(r.minX() + along, STREET, r.maxZ());
      case WEST -> new Vec3(r.minX(), STREET, r.minZ() + along);
      case NORTH -> new Vec3(r.maxX() - along, STREET, r.minZ());
      case EAST -> new Vec3(r.maxX(), STREET, r.maxZ() - along);
    };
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
