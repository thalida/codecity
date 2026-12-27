package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.StreetSign;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Tells a player's game which icons and street names float in the city they're in. */
public record CityIcons(ResourceKey<Level> world, List<Icon> icons, List<Street> streets)
    implements CustomPacketPayload {
  /**
   * One building's icon, color and file name. The place is over its middle, at its top.
   *
   * @param doorX where its front door meets the street, on the ground
   */
  public record Icon(
      float x, float y, float z, String name, String color, String file, float doorX, float doorY,
      float doorZ) {
    static final StreamCodec<ByteBuf, Icon> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Icon::x,
            ByteBufCodecs.FLOAT, Icon::y,
            ByteBufCodecs.FLOAT, Icon::z,
            ByteBufCodecs.STRING_UTF8, Icon::name,
            ByteBufCodecs.STRING_UTF8, Icon::color,
            ByteBufCodecs.STRING_UTF8, Icon::file,
            ByteBufCodecs.FLOAT, Icon::doorX,
            ByteBufCodecs.FLOAT, Icon::doorY,
            ByteBufCodecs.FLOAT, Icon::doorZ,
            Icon::new);
  }

  /** One street's name, on the ground where it goes, and how wide the street is. */
  public record Street(float x, float y, float z, float width, String name) {
    static final StreamCodec<ByteBuf, Street> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Street::x,
            ByteBufCodecs.FLOAT, Street::y,
            ByteBufCodecs.FLOAT, Street::z,
            ByteBufCodecs.FLOAT, Street::width,
            ByteBufCodecs.STRING_UTF8, Street::name,
            Street::new);
  }

  static final Type<CityIcons> TYPE = new Type<>(CodeCityMod.id("icons"));
  static final StreamCodec<ByteBuf, CityIcons> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityIcons::world,
          ByteBufCodecs.collection(ArrayList::new, Icon.CODEC), CityIcons::icons,
          ByteBufCodecs.collection(ArrayList::new, Street.CODEC), CityIcons::streets,
          CityIcons::new);
  /** Sent in parts, and room for a few million files. */
  static final int MOST_BYTES = 1 << 27;

  static CityIcons of(ResourceKey<Level> world, CityDrawing drawing) {
    return new CityIcons(
        world,
        drawing.city().buildings().stream()
            .map(b -> icon(b, drawing.buildings()))
            .toList(),
        StreetSign.of(drawing.city()).stream()
            .map(
                s ->
                    new Street(
                        (float) s.x(), 1, (float) s.z(), s.street().width(), s.street().name()))
            .toList());
  }

  private static Icon icon(CityBuilding b, CityBuildings buildings) {
    Vec3 door = buildings.door(b);
    return new Icon(
        (b.base().minX() + b.base().maxX()) / 2f,
        buildings.top(b),
        (b.base().minZ() + b.base().maxZ()) / 2f,
        b.icon(),
        b.color(),
        b.path().substring(b.path().lastIndexOf('/') + 1),
        (float) door.x,
        (float) door.y,
        (float) door.z);
  }

  @Override
  public Type<CityIcons> type() {
    return TYPE;
  }
}
