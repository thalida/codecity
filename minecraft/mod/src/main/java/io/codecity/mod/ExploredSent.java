package io.codecity.mod;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Tells a player's game which squares of a city's map to fill in.
 *
 * @param now whether they were found just now, rather than on an earlier day
 */
public record ExploredSent(ResourceKey<Level> world, List<Long> squares, boolean now)
    implements CustomPacketPayload {
  static final Type<ExploredSent> TYPE = new Type<>(CodeCityMod.id("explored"));
  static final StreamCodec<ByteBuf, ExploredSent> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), ExploredSent::world,
          ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.LONG), ExploredSent::squares,
          ByteBufCodecs.BOOL, ExploredSent::now,
          ExploredSent::new);

  @Override
  public Type<ExploredSent> type() {
    return TYPE;
  }
}
