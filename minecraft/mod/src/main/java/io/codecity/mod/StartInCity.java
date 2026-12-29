package io.codecity.mod;

import io.codecity.core.city.CityLoader.Stage;
import io.codecity.core.city.CityLoader.Step;
import io.codecity.core.client.RepoAddress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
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
  /** How far the load got before its world opened. */
  private static volatile Stage reached;
  /** The way in that is going on, until the player's game has seen where it ended. */
  private static volatile Going going;

  /** @param to the world it ended in, whether that is the city or not, or null until then */
  record Going(RepoAddress repo, Step step, ResourceKey<Level> to) {}

  private StartInCity() {}

  @Environment(EnvType.CLIENT)
  static void open(Minecraft mc, Screen from, RepoAddress repo, Stage so) {
    next = repo;
    reached = so;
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
    if (!folder.endsWith(WORLD)) return;
    going = new Going(repo, new Step(reached), null);
    CityTravel.visit(
        player,
        repo,
        new CityTravel.Watcher() {
          @Override
          public void hears(ServerPlayer p, Step step) {
            if (step.stage().compareTo(reached) >= 0) going = new Going(repo, step, null);
          }

          @Override
          public void ended(ServerPlayer p) {
            going = new Going(repo, going.step(), p.level().dimension());
          }
        });
  }

  static Going going() {
    return going;
  }

  static void done() {
    going = null;
  }
}
