package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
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
   * One building's icon, color and file name. The place is right over its upper part.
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

  /**
   * The names over one street's entrance.
   *
   * @param y the top of the entrance
   * @param width how wide the street is
   * @param name the street's own, seen on the way in
   * @param out the one it leaves, seen on the way out
   * @param way the direction out, as an angle around the vertical
   */
  public record Street(
      float x, float y, float z, float width, String name, String out, float way) {
    /** What is ahead of someone here. */
    String seenFrom(Vec3 eye) {
      return (eye.x - x) * Math.sin(way) + (eye.z - z) * Math.cos(way) < 0 ? out : name;
    }

    static final StreamCodec<ByteBuf, Street> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Street::x,
            ByteBufCodecs.FLOAT, Street::y,
            ByteBufCodecs.FLOAT, Street::z,
            ByteBufCodecs.FLOAT, Street::width,
            ByteBufCodecs.STRING_UTF8, Street::name,
            ByteBufCodecs.STRING_UTF8, Street::out,
            ByteBufCodecs.FLOAT, Street::way,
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
        drawing.streets().entrances().stream().map(CityIcons::street).toList());
  }

  private static Street street(CityStreets.Entrance e) {
    CityStreet own = e.street().street();
    CityStreet from = e.street().from();
    double way =
        switch (e.street().entrance()) {
          case SOUTH -> 0;
          case EAST -> Math.PI / 2;
          case NORTH -> Math.PI;
          case WEST -> -Math.PI / 2;
        };
    return new Street(
        (float) e.top().x, (float) e.top().y, (float) e.top().z, own.width(), own.name(),
        (from == null ? own : from).name(), (float) way);
  }

  private static Icon icon(CityBuilding b, CityBuildings buildings) {
    Vec3 top = buildings.top(b);
    Vec3 door = buildings.door(b);
    return new Icon(
        (float) top.x,
        (float) top.y,
        (float) top.z,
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
