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

/** Tells a player's game which icon floats above each building of the city they're in. */
public record CityIcons(ResourceKey<Level> world, List<Icon> icons) implements CustomPacketPayload {
  /** One building's icon and color. The place is over its middle, at its top. */
  public record Icon(float x, float y, float z, String name, String color) {
    static final StreamCodec<ByteBuf, Icon> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Icon::x,
            ByteBufCodecs.FLOAT, Icon::y,
            ByteBufCodecs.FLOAT, Icon::z,
            ByteBufCodecs.STRING_UTF8, Icon::name,
            ByteBufCodecs.STRING_UTF8, Icon::color,
            Icon::new);
  }

  static final Type<CityIcons> TYPE = new Type<>(CodeCityMod.id("icons"));
  static final StreamCodec<ByteBuf, CityIcons> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityIcons::world,
          ByteBufCodecs.collection(ArrayList::new, Icon.CODEC), CityIcons::icons,
          CityIcons::new);
  /** Sent in parts, and room for a few million files. */
  static final int MOST_BYTES = 1 << 27;

  static CityIcons of(ResourceKey<Level> world, CityDrawing drawing) {
    return new CityIcons(
        world,
        drawing.city().buildings().stream()
            .map(
                b ->
                    new Icon(
                        (b.base().minX() + b.base().maxX()) / 2f,
                        drawing.buildings().top(b),
                        (b.base().minZ() + b.base().maxZ()) / 2f,
                        b.icon(),
                        b.color()))
            .toList());
  }

  @Override
  public Type<CityIcons> type() {
    return TYPE;
  }
}
