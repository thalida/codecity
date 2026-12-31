package io.codecity.mod;

import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.CityMap;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.netty.buffer.ByteBuf;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
  /** How many dots a picture is across. */
  private static final int SIZE = 256;
  private static final int SKY = 0;
  private static final int LONGEST = 512;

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

  record Picture(int number, byte[] png) implements CustomPacketPayload {
    static final Type<Picture> TYPE = new Type<>(CodeCityMod.id("atlas_picture"));
    static final StreamCodec<ByteBuf, Picture> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Picture::number,
            ByteBufCodecs.BYTE_ARRAY, Picture::png,
            Picture::new);

    @Override
    public Type<Picture> type() {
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

  /** How the way there is going. @param over whether it ended without getting there */
  record Says(String text, boolean over) implements CustomPacketPayload {
    static final Type<Says> TYPE = new Type<>(CodeCityMod.id("atlas_says"));
    static final StreamCodec<ByteBuf, Says> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Says::text, ByteBufCodecs.BOOL, Says::over, Says::new);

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
        .registerLarge(Picture.TYPE, Picture.CODEC, CityIcons.MOST_BYTES);
    PayloadTypeRegistry.clientboundPlay().register(Says.TYPE, Says.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Wanted.TYPE, Wanted.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Chosen.TYPE, Chosen.CODEC);
    PayloadTypeRegistry.serverboundPlay().register(Typed.TYPE, Typed.CODEC);
    ServerPlayNetworking.registerGlobalReceiver(
        Wanted.TYPE, (which, context) -> show(context.player(), which.number));
    ServerPlayNetworking.registerGlobalReceiver(
        Chosen.TYPE, (which, context) -> choose(context.player(), which.number));
    ServerPlayNetworking.registerGlobalReceiver(
        Typed.TYPE, (what, context) -> type(context.player(), what.repo));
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
    CityStore cities = store(player);
    CompletableFuture.supplyAsync(() -> cities.picture(number), Util.ioPool())
        .thenAcceptAsync(
            png -> png.ifPresent(is -> CityTravel.send(player, new Picture(number, is))),
            player.level().getServer());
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
      CityTravel.send(player, new Says(e.getMessage(), true));
    }
  }

  /** A city's map as a small picture for the book. Slow, so off the game's thread. */
  static byte[] draw(CityMap map) throws IOException {
    int[] dots = map.picture(SIZE, SKY, SettingsLoader.mapColors());
    BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < dots.length; i++)
      image.setRGB(i % SIZE, i / SIZE, dots[i] == SKY ? SKY : dots[i] | 0xFF000000);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(image, "png", out);
    return out.toByteArray();
  }
}
