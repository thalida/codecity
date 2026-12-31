package io.codecity.mod;

import io.codecity.core.layout.Facing;
import io.codecity.core.city.Lobby;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CityBuildings.Spot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The portals of the lobby and of a city, made of what Minecraft's own are.
 *
 * @param spots their blocks, by chunk
 * @param ways where each block of a portal leads: a repo's key or one of {@link Lobby}'s
 */
record Portals(Map<Long, List<Spot>> spots, Map<BlockPos, String> ways) {
  /** How wide and high the way back is, inside its frame. */
  private static final int WIDE = 3;
  private static final int HIGH = 4;

  private Portals() {
    this(new HashMap<>(), new HashMap<>());
  }

  List<Spot> in(int chunkX, int chunkZ) {
    return spots.getOrDefault(ChunkPos.pack(chunkX, chunkZ), List.of());
  }

  private void put(BlockPos at, BlockState state) {
    spots.computeIfAbsent(ChunkPos.pack(at.getX() >> 4, at.getZ() >> 4), k -> new ArrayList<>())
        .add(new Spot(at, state));
  }

  private void way(BlockPos at, Direction.Axis along, String to) {
    put(at, Blocks.NETHER_PORTAL.defaultBlockState()
        .setValue(BlockStateProperties.HORIZONTAL_AXIS, along));
    ways.put(at, to);
  }

  /** Minecraft puts a portal out when something beside it changes, so they are lit again. */
  void light(ServerLevel level) {
    spots.forEach(
        (chunk, all) -> {
          if (!level.hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) return;
          for (Spot s : all)
            if (ways.containsKey(s.at()) && level.getBlockState(s.at()).isAir())
              level.setBlock(s.at(), s.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
  }

  /** Back to the lobby, at the far side of the plaza from the street. */
  static Portals back(BlockRect plaza) {
    Portals out = new Portals();
    BlockState frame = NamedBlocks.state(SettingsLoader.lobby().frame());
    int middle = Math.floorDiv(plaza.minX() + plaza.maxX(), 2);
    int z = plaza.maxZ() - 1;
    int half = WIDE / 2;
    for (int x = -half - 1; x <= half + 1; x++)
      for (int y = -1; y <= HIGH; y++) {
        BlockPos at = new BlockPos(middle + x, CityBuildings.STREET + y, z);
        if (Math.abs(x) > half || y < 0 || y == HIGH) out.put(at, frame);
        else out.way(at, Direction.Axis.X, Lobby.BACK);
      }
    return out;
  }

  /** One in the opening of every gate along the lobby's street. */
  static Portals gates(CityStreets streets) {
    Portals out = new Portals();
    Map<BlockPos, BlockState> all = new HashMap<>();
    streets.all().forEach(s -> all.put(s.at(), s.state()));
    for (CityStreets.Entrance e : streets.entrances())
      if (e.street().from() != null) out.fill(e.street(), e.top(), all);
    return out;
  }

  private void fill(StreetPlan gate, Vec3 top, Map<BlockPos, BlockState> all) {
    boolean east = gate.entrance() == Facing.WEST || gate.entrance() == Facing.EAST;
    BlockRect road = gate.road();
    int from = east ? road.minZ() : road.minX();
    int to = east ? road.maxZ() : road.maxX();
    int plane = (int) Math.floor(east ? top.x : top.z);
    int open = CityBuildings.STREET + SettingsLoader.lobby().doorHigh();
    int highest = Math.max(open, (int) Math.ceil(top.y));
    // Just under whatever is over each step of the way, where anything is.
    Map<Integer, Integer> under = new HashMap<>();
    for (int i = from; i < to; i++)
      for (int y = highest; y > CityBuildings.STREET; y--)
        if (stops(all, at(east, plane, i, y))) {
          under.put(i, y);
          break;
        }
    Deque<BlockPos> next = new ArrayDeque<>(List.of(at(east, plane, (from + to) / 2, CityBuildings.STREET)));
    Set<BlockPos> seen = new HashSet<>(next);
    while (!next.isEmpty()) {
      BlockPos p = next.poll();
      int i = east ? p.getZ() : p.getX();
      Integer roof = under.isEmpty() ? Integer.valueOf(open) : under.get(i);
      if (i < from || i >= to || roof == null || p.getY() < CityBuildings.STREET) continue;
      if (p.getY() >= roof || stops(all, p)) continue;
      way(p, east ? Direction.Axis.Z : Direction.Axis.X, gate.street().path());
      for (BlockPos n :
          List.of(p.above(), p.below(), at(east, plane, i - 1, p.getY()), at(east, plane, i + 1, p.getY())))
        if (seen.add(n)) next.add(n);
    }
  }

  private static BlockPos at(boolean east, int plane, int along, int y) {
    return east ? new BlockPos(plane, y, along) : new BlockPos(along, y, plane);
  }

  private static boolean stops(Map<BlockPos, BlockState> all, BlockPos at) {
    return CityStreets.stops(all.get(at));
  }
}
