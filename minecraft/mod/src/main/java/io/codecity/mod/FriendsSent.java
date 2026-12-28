package io.codecity.mod;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Tells a player's game where everyone else in the city is, for its map. */
public record FriendsSent(List<Friend> friends) implements CustomPacketPayload {
  /** One of them, by their name. */
  public record Friend(UUID id, String name, float x, float z) {
    static final StreamCodec<ByteBuf, Friend> CODEC =
        StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Friend::id,
            ByteBufCodecs.STRING_UTF8, Friend::name,
            ByteBufCodecs.FLOAT, Friend::x,
            ByteBufCodecs.FLOAT, Friend::z,
            Friend::new);
  }

  static final Type<FriendsSent> TYPE = new Type<>(CodeCityMod.id("friends"));
  static final StreamCodec<ByteBuf, FriendsSent> CODEC =
      Friend.CODEC.apply(ByteBufCodecs.list()).map(FriendsSent::new, FriendsSent::friends);

  /** Those a player may see: not themself, and nobody who is invisible or only watching. */
  static FriendsSent to(ServerPlayer player) {
    return new FriendsSent(
        player.level().players().stream()
            .filter(p -> p != player && !p.isSpectator() && !p.isInvisible())
            .map(
                p ->
                    new Friend(
                        p.getUUID(), p.getGameProfile().name(), (float) p.getX(), (float) p.getZ()))
            .toList());
  }

  @Override
  public Type<FriendsSent> type() {
    return TYPE;
  }
}
