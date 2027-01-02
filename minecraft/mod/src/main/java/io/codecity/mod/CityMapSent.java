package io.codecity.mod;

import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Relief;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;

/** Gives a player's game what it needs to draw a city's map sharply, and to move it along. */
public record CityMapSent(ResourceKey<Level> world, MapId id, CityMap map)
    implements CustomPacketPayload {
  private static final StreamCodec<ByteBuf, BlockRect> RECT =
      StreamCodec.composite(
          ByteBufCodecs.INT, BlockRect::minX,
          ByteBufCodecs.INT, BlockRect::minZ,
          ByteBufCodecs.INT, BlockRect::maxX,
          ByteBufCodecs.INT, BlockRect::maxZ,
          BlockRect::new);
  private static final StreamCodec<ByteBuf, CityMap.House> HOUSE =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, CityMap.House::path,
          RECT, CityMap.House::at,
          ByteBufCodecs.VAR_INT, CityMap.House::height,
          ByteBufCodecs.INT, CityMap.House::color,
          ByteBufCodecs.STRING_UTF8, CityMap.House::icon,
          ByteBufCodecs.DOUBLE, CityMap.House::wear,
          ByteBufCodecs.INT, CityMap.House::era,
          CityMap.House::new);
  private static final StreamCodec<ByteBuf, CityMap.Street> STREET =
      StreamCodec.composite(
          ByteBufCodecs.BOOL, CityMap.Street::main,
          RECT, CityMap.Street::at,
          ByteBufCodecs.BOOL, CityMap.Street::along,
          ByteBufCodecs.STRING_UTF8, CityMap.Street::name,
          ByteBufCodecs.INT, CityMap.Street::era,
          ByteBufCodecs.DOUBLE, CityMap.Street::wear,
          CityMap.Street::new);
  private static final StreamCodec<ByteBuf, CityMap.Tree> TREE =
      StreamCodec.composite(
          RECT, CityMap.Tree::at, ByteBufCodecs.INT, CityMap.Tree::color, CityMap.Tree::new);
  private static final StreamCodec<ByteBuf, CityMap.Thing> THING =
      StreamCodec.composite(
          ByteBufCodecs.idMapper(i -> CityMap.Kind.values()[i], CityMap.Kind::ordinal),
          CityMap.Thing::kind,
          RECT, CityMap.Thing::at,
          ByteBufCodecs.INT, CityMap.Thing::era,
          CityMap.Thing::new);
  private static final StreamCodec<ByteBuf, Relief> RELIEF =
      StreamCodec.composite(
          ByteBufCodecs.INT, Relief::west,
          ByteBufCodecs.INT, Relief::north,
          ByteBufCodecs.VAR_INT, Relief::step,
          ByteBufCodecs.VAR_INT, Relief::across,
          ByteBufCodecs.BYTE_ARRAY, Relief::heights,
          Relief::new);
  static final StreamCodec<ByteBuf, CityMap> MAP =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, CityMap::name,
          RECT, CityMap::land,
          RECT, CityMap::plaza,
          ByteBufCodecs.collection(ArrayList::new, STREET), CityMap::streets,
          ByteBufCodecs.collection(ArrayList::new, HOUSE), CityMap::houses,
          ByteBufCodecs.collection(ArrayList::new, TREE), CityMap::trees,
          ByteBufCodecs.collection(ArrayList::new, THING), CityMap::things,
          RELIEF, CityMap::relief,
          CityMap::new);

  static final Type<CityMapSent> TYPE = new Type<>(CodeCityMod.id("map"));
  static final StreamCodec<ByteBuf, CityMapSent> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityMapSent::world,
          MapId.STREAM_CODEC, CityMapSent::id,
          MAP, CityMapSent::map,
          CityMapSent::new);

  @Override
  public Type<CityMapSent> type() {
    return TYPE;
  }
}
