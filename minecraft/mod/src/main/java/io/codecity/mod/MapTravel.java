package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Takes someone to a place in their city that they picked on the big map. */
final class MapTravel {
  /** How far from a front door to stand, so there is something to see of the building. */
  private static final double FROM_DOOR = 2.5;
  /** The same from a tree's crown, and how much farther for each block it is tall. */
  private static final double FROM_TREE = 4;
  private static final double TALLER = 0.25;
  /** How far up a tree to look, and how many spots around it to try. */
  private static final double UP = 0.4;
  private static final int AROUND = 16;
  /** How much higher or lower than its trunk the ground there may be. */
  private static final int LEVEL = 4;
  /** How far aside to look for a spot where nothing stands. */
  private static final int ASIDE = 6;

  private MapTravel() {}

  /** Which block of the city was picked. */
  record Go(int x, int z) implements CustomPacketPayload {
    static final Type<Go> TYPE = new Type<>(CodeCityMod.id("go"));
    static final StreamCodec<ByteBuf, Go> CODEC =
        StreamCodec.composite(ByteBufCodecs.INT, Go::x, ByteBufCodecs.INT, Go::z, Go::new);

    @Override
    public Type<Go> type() {
      return TYPE;
    }
  }

  /** Whoever picked something is there now, or there was no way to go. */
  record There() implements CustomPacketPayload {
    static final Type<There> TYPE = new Type<>(CodeCityMod.id("there"));
    static final StreamCodec<ByteBuf, There> CODEC = StreamCodec.unit(new There());

    @Override
    public Type<There> type() {
      return TYPE;
    }
  }

  static void register() {
    PayloadTypeRegistry.clientboundPlay().register(There.TYPE, There.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Go.TYPE, Go.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Go.TYPE,
        (to, context) -> {
          go(context.player(), to);
          context.responseSender().sendPacket(new There());
        });
  }

  static void go(ServerPlayer player, Go to) {
    ServerLevel level = player.level();
    if (!SettingsLoader.mapTravels() || !CityWorlds.isCity(level.dimension())) return;
    if (player.isDeadOrDying()) return;
    CodeCityMod.services(level.getServer())
        .worlds()
        .city(level.dimension())
        .ifPresent(city -> go(player, level, city, to));
  }

  private static void go(ServerPlayer player, ServerLevel level, CityDrawing city, Go to) {
    // Crowns reach over whatever is beside a tree, so only its trunk stands for it.
    for (CityTree t : city.city().trees()) {
      if (t.x() != to.x || t.z() != to.z) continue;
      Vec3 at = beside(city, level, t);
      Vec3 trunk = new Vec3(t.x() + 0.5, 0, t.z() + 0.5);
      double up = city.ground().foot(t) + UP * t.height() - at.y - player.getEyeHeight();
      double far = Math.hypot(trunk.x - at.x, trunk.z - at.z);
      float yaw = (float) Math.toDegrees(Math.atan2(at.x - trunk.x, trunk.z - at.z));
      CityTravel.move(player, level, at, yaw, (float) -Math.toDegrees(Math.atan2(up, far)));
      return;
    }
    spot(city, level, to)
        .ifPresent(s -> CityTravel.move(player, level, free(level, s.at()), s.yaw(), 0));
  }

  /** On the ground next to a tree, on the side people arrive at if there is room. */
  private static Vec3 beside(CityDrawing city, ServerLevel level, CityTree t) {
    BlockRect plaza = city.city().plaza();
    double from =
        Math.atan2(
            (plaza.minZ() + plaza.maxZ()) / 2.0 - t.z(),
            (plaza.minX() + plaza.maxX()) / 2.0 - t.x());
    double far = t.width() / 2 + FROM_TREE + TALLER * t.height();
    int foot = city.ground().foot(t);
    for (int i = 0; i < AROUND; i++) {
      // To the left and to the right by turns, ever farther around.
      double way = from + (i % 2 == 0 ? i : -i - 1) * Math.PI / AROUND;
      int x = Mth.floor(t.x() + 0.5 + Math.cos(way) * far);
      int z = Mth.floor(t.z() + 0.5 + Math.sin(way) * far);
      if (city.city().buildings().stream().anyMatch(b -> b.base().contains(x, z))) continue;
      // It may be a part of the city nobody has been to yet.
      level.getChunk(x >> 4, z >> 4);
      int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
      Vec3 at = new Vec3(x + 0.5, y, z + 0.5);
      boolean wet = !level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty();
      if (Math.abs(y - foot) > LEVEL || wet || !fits(level, at)) continue;
      return at;
    }
    return free(level, new Vec3(t.x() + 1.5, foot + 1, t.z() + 0.5));
  }

  private static boolean fits(ServerLevel level, Vec3 at) {
    return level.noCollision(EntityTypes.PLAYER.getDimensions().makeBoundingBox(at));
  }

  /**
   * In front of the portal or a building's door, on a street looking away from its entrance, or on
   * the plaza.
   */
  private static Optional<CityTravel.Arrival> spot(CityDrawing city, ServerLevel level, Go to) {
    CityTravel.Arrival arrival = CityTravel.arrival(level);
    // People arrive right in front of the portal, with their back to it.
    if (MapRoom.wayBack(level.getServer(), city.city().plaza()).contains(to.x, to.z))
      return Optional.of(new CityTravel.Arrival(arrival.at(), arrival.yaw() + 180));
    for (CityBuilding b : city.city().buildings()) {
      if (!b.base().contains(to.x, to.z)) continue;
      Vec3 at = city.buildings().door(b).add(out(b.door()).scale(FROM_DOOR));
      return Optional.of(new CityTravel.Arrival(at, back(b.door())));
    }
    if (city.city().plaza().contains(to.x, to.z)) return Optional.of(arrival);
    return city.streets().entrances().stream()
        .map(CityStreets.Entrance::street)
        .filter(s -> s.road().contains(to.x, to.z))
        .findFirst()
        .map(
            s -> {
              BlockRect r = s.road();
              boolean along = s.street().axis() == Axis.X;
              double x = along ? to.x + 0.5 : (r.minX() + r.maxX()) / 2.0;
              double z = along ? (r.minZ() + r.maxZ()) / 2.0 : to.z + 0.5;
              return new CityTravel.Arrival(
                  new Vec3(x, CityBuildings.STREET, z), back(s.entrance()));
            });
  }

  private static Vec3 out(Facing way) {
    return switch (way) {
      case NORTH -> new Vec3(0, 0, -1);
      case SOUTH -> new Vec3(0, 0, 1);
      case EAST -> new Vec3(1, 0, 0);
      case WEST -> new Vec3(-1, 0, 0);
    };
  }

  /** The way someone looks who stands on this side and looks back. */
  private static float back(Facing way) {
    Vec3 out = out(way);
    return (float) Math.toDegrees(Math.atan2(out.x, -out.z));
  }

  /** The closest spot where nobody would be inside a lamp or a bench. */
  private static Vec3 free(ServerLevel level, Vec3 at) {
    for (int far = 0; far <= ASIDE; far++)
      for (int x = -far; x <= far; x++)
        for (int z = -far; z <= far; z++) {
          if (Math.max(Math.abs(x), Math.abs(z)) != far) continue;
          Vec3 spot = at.add(x, 0, z);
          // It may be a part of the city nobody has been to yet.
          level.getChunkAt(BlockPos.containing(spot));
          if (fits(level, spot)) return spot;
        }
    return at;
  }
}
