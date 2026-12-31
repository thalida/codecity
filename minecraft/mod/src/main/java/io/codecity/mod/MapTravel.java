package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;

/** Takes someone to a place in their city that they picked on the big map. */
final class MapTravel {
  /** How far from a front door to stand, so there is something to see of the building. */
  private static final double FROM_DOOR = 2.5;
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

  static void register() {
    PayloadTypeRegistry.serverboundPlay().register(Go.TYPE, Go.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Go.TYPE, (to, context) -> go(context.player(), to));
  }

  static void go(ServerPlayer player, Go to) {
    ServerLevel level = player.level();
    if (!SettingsLoader.mapTravels() || !CityWorlds.isCity(level.dimension())) return;
    if (player.isDeadOrDying()) return;
    CodeCityMod.services(level.getServer())
        .worlds()
        .city(level.dimension())
        .flatMap(city -> spot(city, level, to))
        .ifPresent(s -> CityTravel.move(player, level, free(level, s.at()), s.yaw(), 0));
  }

  /** In front of a building's door, on a street looking away from its entrance, or on the plaza. */
  private static Optional<CityTravel.Arrival> spot(CityDrawing city, ServerLevel level, Go to) {
    for (CityBuilding b : city.city().buildings()) {
      if (!b.base().contains(to.x, to.z)) continue;
      Vec3 at = city.buildings().door(b).add(out(b.door()).scale(FROM_DOOR));
      return Optional.of(new CityTravel.Arrival(at, back(b.door())));
    }
    if (city.city().plaza().contains(to.x, to.z)) return Optional.of(CityTravel.arrival(level));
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
          if (level.noCollision(EntityTypes.PLAYER.getDimensions().makeBoundingBox(spot))) return spot;
        }
    return at;
  }
}
