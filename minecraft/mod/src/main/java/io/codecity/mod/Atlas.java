package io.codecity.mod;

import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.CityMap;
import io.codecity.core.store.CityStore;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;

/**
 * The lobby's book with a picture of every city, which takes people into them. It's an enchanting
 * table with a name of its own.
 */
public final class Atlas {
  static final String NAME = "Atlas";
  private static final int LONGEST = 512;
  /** Changes with what a map has in it, as older ones would be read wrong. */
  private static final int KEPT_AS = 0xC17E0003;

  /** A city in the book. @param build how often it was built again, as its picture changes then */
  public record City(int number, int build, String name) {
    static final StreamCodec<ByteBuf, City> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, City::number,
            ByteBufCodecs.VAR_INT, City::build,
            ByteBufCodecs.STRING_UTF8, City::name,
            City::new);
  }

  /** The book opens. @param cities the one someone went to last first */
  record Opened(List<City> cities) implements CustomPacketPayload {
    static final Type<Opened> TYPE = new Type<>(CodeCityMod.id("atlas"));
    static final StreamCodec<ByteBuf, Opened> CODEC =
        City.CODEC.apply(ByteBufCodecs.list()).map(Opened::new, Opened::cities);

    @Override
    public Type<Opened> type() {
      return TYPE;
    }
  }

  /** A player's game shows a page with this city on it. */
  record Wanted(int number) implements CustomPacketPayload {
    static final Type<Wanted> TYPE = new Type<>(CodeCityMod.id("atlas_wanted"));
    static final StreamCodec<ByteBuf, Wanted> CODEC =
        ByteBufCodecs.VAR_INT.map(Wanted::new, Wanted::number);

    @Override
    public Type<Wanted> type() {
      return TYPE;
    }
  }

  record Shown(int number, CityMap map) implements CustomPacketPayload {
    static final Type<Shown> TYPE = new Type<>(CodeCityMod.id("atlas_shown"));
    static final StreamCodec<ByteBuf, Shown> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Shown::number, CityMapSent.MAP, Shown::map, Shown::new);

    @Override
    public Type<Shown> type() {
      return TYPE;
    }
  }

  /** A player goes to a city in the book. */
  record Chosen(int number) implements CustomPacketPayload {
    static final Type<Chosen> TYPE = new Type<>(CodeCityMod.id("atlas_chosen"));
    static final StreamCodec<ByteBuf, Chosen> CODEC =
        ByteBufCodecs.VAR_INT.map(Chosen::new, Chosen::number);

    @Override
    public Type<Chosen> type() {
      return TYPE;
    }
  }

  /** A player goes to the repo they typed. */
  record Typed(String repo) implements CustomPacketPayload {
    static final Type<Typed> TYPE = new Type<>(CodeCityMod.id("atlas_typed"));
    static final StreamCodec<ByteBuf, Typed> CODEC =
        ByteBufCodecs.stringUtf8(LONGEST).map(Typed::new, Typed::repo);

    @Override
    public Type<Typed> type() {
      return TYPE;
    }
  }

  /** A player closed the book, so they don't want to go anywhere after all. */
  record Closed() implements CustomPacketPayload {
    static final Type<Closed> TYPE = new Type<>(CodeCityMod.id("atlas_closed"));
    static final StreamCodec<ByteBuf, Closed> CODEC = StreamCodec.unit(new Closed());

    @Override
    public Type<Closed> type() {
      return TYPE;
    }
  }

  /**
   * How the way to a repo is going.
   *
   * @param done how much of this step is done, from 0 to 1, or less than 0 if nobody knows
   * @param over whether it ended, where the text says why they didn't get there, if they didn't
   */
  record Says(String repo, String text, float done, boolean over) implements CustomPacketPayload {
    static final Type<Says> TYPE = new Type<>(CodeCityMod.id("atlas_says"));
    static final StreamCodec<ByteBuf, Says> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Says::repo,
            ByteBufCodecs.STRING_UTF8, Says::text,
            ByteBufCodecs.FLOAT, Says::done,
            ByteBufCodecs.BOOL, Says::over,
            Says::new);

    @Override
    public Type<Says> type() {
      return TYPE;
    }
  }

  private Atlas() {}

  static void register() {
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(Opened.TYPE, Opened.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay()
        .registerLarge(Shown.TYPE, Shown.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay().register(Says.TYPE, Says.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Wanted.TYPE, Wanted.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Chosen.TYPE, Chosen.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Typed.TYPE, Typed.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Closed.TYPE, Closed.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Wanted.TYPE, (which, context) -> show(context.player(), which.number));
    ServerPlayNetworking.registerGlobalReceiver(
        Chosen.TYPE, (which, context) -> choose(context.player(), which.number));
    ServerPlayNetworking.registerGlobalReceiver(
        Typed.TYPE, (what, context) -> type(context.player(), what.repo));
    ServerPlayNetworking.registerGlobalReceiver(
        Closed.TYPE, (nothing, context) -> CityTravel.stay(context.player()));
    // Only the server knows the table's name, and what it answers is all that counts.
    UseBlockCallback.EVENT.register(
        (player, level, hand, hit) -> {
          if (!(player instanceof ServerPlayer reader)
              || player.isSpectator()
              || player.isSecondaryUseActive()
              || !isOne(level, hit.getBlockPos())) return InteractionResult.PASS;
          CityTravel.send(reader, new Opened(cities(reader)));
          return InteractionResult.SUCCESS;
        });
  }

  static boolean isOne(Level level, BlockPos at) {
    return CityWorlds.isLobby(level)
        && level.getBlockEntity(at) instanceof EnchantingTableBlockEntity table
        && table.getCustomName() != null
        && table.getCustomName().getString().equals(NAME);
  }

  private static CityStore store(ServerPlayer player) {
    return CodeCityMod.services(player.level().getServer()).cities();
  }

  static List<City> cities(ServerPlayer player) {
    return store(player).list().stream()
        .map(e -> new City(e.number(), e.build(), e.name()))
        .toList();
  }

  private static void show(ServerPlayer player, int number) {
    if (!CityWorlds.isLobby(player.level())) return;
    MinecraftServer server = player.level().getServer();
    CompletableFuture.supplyAsync(() -> map(server, number), Util.ioPool())
        .thenAcceptAsync(
            map -> map.ifPresent(is -> CityTravel.send(player, new Shown(number, is))), server)
        .exceptionally(
            e -> {
              CodeCityMod.LOG.error("No map for city {}", number, e);
              return null;
            });
  }

  static void choose(ServerPlayer player, int number) {
    if (!CityWorlds.isLobby(player.level())) return;
    store(player).entry(number).ifPresent(e -> CityTravel.visit(player, e.repo()));
  }

  static void type(ServerPlayer player, String repo) {
    if (!CityWorlds.isLobby(player.level())) return;
    try {
      CityTravel.visit(player, RepoAddress.parse(repo, null));
    } catch (LoadException e) {
      CityTravel.send(player, new Says(repo, e.getMessage(), -1, true));
    }
  }

  /** Keeps a city's map, so the book needn't build the whole city for it. */
  static void keep(CityStore cities, int number, CityMap map) {
    ByteBuf plain = Unpooled.buffer();
    plain.writeInt(KEPT_AS);
    CityMapSent.MAP.encode(plain, map);
    ByteArrayOutputStream packed = new ByteArrayOutputStream();
    try {
      try (OutputStream out = new DeflaterOutputStream(packed)) {
        plain.readBytes(out, plain.readableBytes());
      }
      cities.saveMap(number, packed.toByteArray());
    } catch (IOException e) {
      CodeCityMod.LOG.error("Can't save the map of {}", map.name(), e);
    }
  }

  /** The map that was kept, or empty if there is none or another version of the mod wrote it. */
  static Optional<CityMap> kept(CityStore cities, int number) {
    return cities.map(number).flatMap(Atlas::read);
  }

  private static Optional<CityMap> read(byte[] packed) {
    try (InputStream in = new InflaterInputStream(new ByteArrayInputStream(packed))) {
      ByteBuf plain = Unpooled.wrappedBuffer(in.readAllBytes());
      if (plain.readInt() != KEPT_AS) return Optional.empty();
      CityMap map = CityMapSent.MAP.decode(plain);
      return plain.isReadable() ? Optional.empty() : Optional.of(map);
    } catch (IOException | RuntimeException e) {
      return Optional.empty();
    }
  }

  /** Slow for a city without a map, which has to be built for it. They are big, so one at a time. */
  static Optional<CityMap> map(MinecraftServer server, int number) {
    CityStore cities = CodeCityMod.services(server).cities();
    Optional<CityMap> kept = kept(cities, number);
    if (kept.isPresent()) return kept;
    synchronized (Atlas.class) {
      Optional<CityMap> since = kept(cities, number);
      if (since.isPresent()) return since;
      Optional<CityMap> made = cities.city(number).map(city -> CityMaps.of(server, city));
      made.ifPresent(map -> keep(cities, number, map));
      boolean open =
          cities.entry(number).filter(e -> server.getLevel(CityWorlds.key(e)) != null).isPresent();
      if (!open) cities.rest(number);
      return made;
    }
  }
}
