package io.codecity.mod;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Someone pressed the key that calls what they ride. */
record RideCall() implements CustomPacketPayload {
  static final Type<RideCall> TYPE = new Type<>(CodeCityMod.id("ride_call"));
  static final StreamCodec<ByteBuf, RideCall> CODEC = StreamCodec.unit(new RideCall());

  @Override
  public Type<RideCall> type() {
    return TYPE;
  }
}
