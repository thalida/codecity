package io.codecity.mod;

import com.mojang.authlib.GameProfile;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/** A player with nobody behind it, who remembers what they were told. */
final class TestPlayer extends ServerPlayer {
  final List<String> told = new ArrayList<>();
  /** The last thing they were asked in a dialog, or null. */
  Dialog asked;
  private final MinecraftServer server;

  private TestPlayer(MinecraftServer server, CommonListenerCookie cookie) {
    super(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
    this.server = server;
  }

  static TestPlayer join(MinecraftServer server) {
    return join(server, UUID.randomUUID());
  }

  static TestPlayer join(MinecraftServer server, UUID id) {
    CommonListenerCookie cookie =
        CommonListenerCookie.createInitial(
            new GameProfile(id, "t" + id.toString().substring(0, 8)), false);
    TestPlayer player = new TestPlayer(server, cookie);
    var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
    new EmbeddedChannel(connection);
    // Minecraft reads their save before it puts them in the world.
    server.getPlayerList().loadPlayerData(new NameAndId(cookie.gameProfile()))
        .ifPresent(
            saved ->
                player.load(
                    TagValueInput.create(
                        ProblemReporter.DISCARDING, server.registryAccess(), saved)));
    server.getPlayerList().placeNewPlayer(connection, player, cookie);
    return player;
  }

  void leave() {
    server.getPlayerList().remove(this);
  }

  /** What a player's own game says once it shows where they are. They can't be hurt before that. */
  void hasLoaded() {
    hasChangedDimension();
    connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
  }

  void visit(String repo) {
    try {
      CityTravel.visit(this, RepoAddress.parse(repo, null));
    } catch (LoadException e) {
      throw new IllegalArgumentException(repo, e);
    }
  }

  boolean wasTold(String text) {
    return told.stream().anyMatch(t -> t.contains(text));
  }

  @Override
  public void sendSystemMessage(Component message, boolean overlay) {
    told.add(message.getString());
    super.sendSystemMessage(message, overlay);
  }

  @Override
  public void openDialog(Holder<Dialog> dialog) {
    asked = dialog.value();
  }
}
