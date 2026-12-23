package io.codecity.mod;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.permissions.PermissionSet;

/** A player with nobody behind it, who remembers what they were told. */
final class TestPlayer extends ServerPlayer {
  final List<String> told = new ArrayList<>();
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
    server.getPlayerList().placeNewPlayer(connection, player, cookie);
    return player;
  }

  void leave() {
    server.getPlayerList().remove(this);
  }

  CommandSourceStack operator() {
    return createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
  }

  void run(String command) {
    server.getCommands().performPrefixedCommand(operator(), command);
  }

  boolean wasTold(String text) {
    return told.stream().anyMatch(t -> t.contains(text));
  }

  @Override
  public void sendSystemMessage(Component message, boolean overlay) {
    told.add(message.getString());
    super.sendSystemMessage(message, overlay);
  }
}
