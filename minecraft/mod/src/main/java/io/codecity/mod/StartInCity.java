package io.codecity.mod;

import io.codecity.core.client.RepoAddress;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** Takes whoever makes a CodeCity world straight to its city, the first time they are in it. */
public final class StartInCity {
  /** @param folder the new world's */
  private record Start(RepoAddress repo, String folder) {}

  private static volatile Start next;

  private StartInCity() {}

  public static void in(RepoAddress repo, String folder) {
    next = new Start(repo, folder);
  }

  static void joined(ServerPlayer player) {
    Start start = next;
    next = null;
    if (start == null) return;
    var folder =
        player.level().getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
    if (folder.endsWith(start.folder)) CityTravel.visit(player, start.repo);
  }
}
