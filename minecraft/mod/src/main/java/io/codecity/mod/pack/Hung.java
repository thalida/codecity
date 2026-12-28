package io.codecity.mod.pack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Where a picture is on a wall: it covers the outer face of these blocks.
 *
 * @param at the lowest one on the left, seen from in front
 * @param out the way they face
 */
public record Hung(BlockPos at, Direction out, int wide, int high) {
  public static final Codec<Hung> CODEC =
      RecordCodecBuilder.create(
          i ->
              i.group(
                      BlockPos.CODEC.fieldOf("at").forGetter(Hung::at),
                      Direction.CODEC.fieldOf("out").forGetter(Hung::out),
                      Codec.INT.fieldOf("wide").forGetter(Hung::wide),
                      Codec.INT.fieldOf("high").forGetter(Hung::high))
                  .apply(i, Hung::new));
  public static final StreamCodec<ByteBuf, Hung> STREAM_CODEC =
      StreamCodec.composite(
          BlockPos.STREAM_CODEC, Hung::at,
          Direction.STREAM_CODEC, Hung::out,
          ByteBufCodecs.VAR_INT, Hung::wide,
          ByteBufCodecs.VAR_INT, Hung::high,
          Hung::new);

  /** One of its blocks, counted from the lowest one on the left. */
  public BlockPos block(int along, int up) {
    return at.relative(out.getCounterClockWise(), along).above(up);
  }
}
