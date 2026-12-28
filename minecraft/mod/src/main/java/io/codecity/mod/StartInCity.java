package io.codecity.mod;

import io.codecity.core.client.RepoAddress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Goes from the menus straight into a city, in one world the mod keeps for that. The city is built
 * again on the way in, as on any visit, so the world never has to be made anew for an update.
 */
public final class StartInCity {
  /** Its folder. Not a name someone would give a world of their own. */
  static final String WORLD = "codecity-cities";
  private static final String NAME = "CodeCity";

  private static volatile RepoAddress next;

  private StartInCity() {}

  @Environment(EnvType.CLIENT)
  static void open(Minecraft mc, Screen from, RepoAddress repo) {
    next = repo;
    if (mc.getLevelSource().levelExists(WORLD)) {
      mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.gui.setScreen(from));
      return;
    }
    var peaceful = new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false);
    mc.createWorldOpenFlows()
        .createFreshLevel(
            WORLD,
            new LevelSettings(
                NAME, GameType.SURVIVAL, peaceful, true, WorldDataConfiguration.DEFAULT),
            WorldOptions.defaultWithRandomSeed(),
            WorldPresets::createNormalWorldDimensions,
            from);
  }

  static void joined(ServerPlayer player) {
    RepoAddress repo = next;
    next = null;
    if (repo == null) return;
    var folder =
        player.level().getServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
    if (folder.endsWith(WORLD)) CityTravel.visit(player, repo);
  }
}
