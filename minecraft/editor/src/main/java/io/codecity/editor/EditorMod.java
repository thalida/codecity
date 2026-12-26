package io.codecity.editor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelResource;

/** Opens the workshop in its own world, and only in a game started from the CodeCity project. */
public final class EditorMod implements ModInitializer {
  static final String WORLD = "CodeCity pack editor";
  private static final int LOOK_EVERY = 5;

  private static volatile Workshop workshop;
  private static CityFile city;

  /** CodeCity's settings, which the menus change. */
  static CityFile city() {
    return city;
  }

  static Workshop workshop() {
    return workshop;
  }

  /** The project's own pack files, which Gradle passes in. */
  static Path project() {
    String path = System.getProperty("codecity.packs", "");
    if (!FabricLoader.getInstance().isDevelopmentEnvironment() || path.isEmpty())
      throw new IllegalStateException(
          "The CodeCity pack editor only runs from the CodeCity project, with `just mc-editor`");
    return Path.of(path);
  }

  @Override
  public void onInitialize() {
    Ground.register();
    Path project = project();
    if (!Files.isDirectory(project)) throw new IllegalStateException("No packs at " + project);
    Path game = FabricLoader.getInstance().getGameDir();
    city =
        new CityFile(
            Path.of(System.getProperty("codecity.settings")),
            game.resolve("codecity-settings.json"));
    ServerLifecycleEvents.SERVER_STARTED.register(
        server -> {
          if (server.getWorldData().getLevelName().equals(WORLD)) open(server, project);
        });
    ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> keep());
    ServerLifecycleEvents.SERVER_STOPPING.register(
        server -> {
          keep();
          workshop = null;
        });
    ServerTickEvents.END_SERVER_TICK.register(
        server -> {
          if (workshop != null && server.getTickCount() % LOOK_EVERY == 0) workshop.lookNearPlayers();
        });
    // Looking now, before another block goes there, is how the label goes with the broken one.
    PlayerBlockBreakEvents.AFTER.register(
        (world, player, at, state, entity) -> {
          if (workshop != null && !world.isClientSide()) workshop.lookNearPlayers();
        });
    // Digging is for making a building go down, so not between buildings.
    AttackBlockCallback.EVENT.register(
        (player, world, hand, at, side) -> {
          Workshop w = workshop;
          boolean fixed =
              w != null && Workshop.isWorkshop(at) && world.getBlockState(at).is(Ground.BLOCK)
                  && !w.shown().over(at);
          return fixed ? InteractionResult.FAIL : InteractionResult.PASS;
        });
  }

  private static void open(MinecraftServer server, Path project) {
    GameRules rules = server.overworld().getGameRules();
    rules.set(GameRules.ADVANCE_TIME, false, server);
    rules.set(GameRules.ADVANCE_WEATHER, false, server);
    rules.set(GameRules.SPAWN_MOBS, false, server);
    rules.set(GameRules.RANDOM_TICK_SPEED, 0, server);
    // A new world starts at sunrise, which colors everything.
    server
        .getCommands()
        .performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(), "time set noon");
    try {
      workshop =
          new Workshop(
              server.overworld(), project,
              server.getWorldPath(LevelResource.ROOT).resolve("drafts"));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void keep() {
    if (workshop == null) return;
    try {
      workshop.keep();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
