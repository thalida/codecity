package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockRect;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/**
 * Visits a real repo's city in the real game and takes pictures of it, for a person to look at. Run
 * with `just mc-look owner/repo`.
 */
public final class LookAround implements FabricClientGameTest {
  private static final int WAIT_TICKS = 20 * 180;

  private static ServerPlayer player(MinecraftServer server) {
    return server.getPlayerList().getPlayers().getFirst();
  }

  private static boolean inCity(MinecraftServer server) {
    return CityWorlds.isCity(player(server).level().dimension());
  }

  private static RepoAddress repo(String typed) {
    try {
      return RepoAddress.parse(typed, null);
    } catch (LoadException e) {
      throw new IllegalArgumentException(e.getMessage(), e);
    }
  }

  @Override
  public void runTest(ClientGameTestContext game) {
    RepoAddress repo = repo(System.getProperty("codecity.look", "thalida/codecity"));
    game.runOnClient(mc -> mc.options.renderDistance().set(24));
    TestWorldSave save;
    try (TestSingleplayerContext world = game.worldBuilder().create()) {
      long start = System.nanoTime();
      world.getServer().runOnServer(s -> CityTravel.visit(player(s), repo));
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      CodeCityMod.LOG.info("LOOK arrived in {} ms", (System.nanoTime() - start) / 1_000_000);
      shoot(game, "1-plaza");

      City city =
          world
              .getServer()
              .computeOnServer(
                  s -> {
                    var cities = CodeCityMod.services(s).cities();
                    return cities.city(cities.list().getFirst().number()).orElseThrow();
                  });
      BlockRect b = city.bounds();
      CodeCityMod.LOG.info(
          "LOOK {} buildings, {} streets, {}", city.buildings().size(), city.streets().size(), b);
      int icons = game.computeOnClient(mc -> IconRenderer.inCity().size());
      if (icons != city.buildings().size())
        throw new AssertionError(icons + " icons for " + city.buildings().size() + " buildings");
      double midX = (b.minX() + b.maxX()) / 2.0;
      double midZ = (b.minZ() + b.maxZ()) / 2.0;
      double wide = Math.max(b.maxX() - b.minX(), b.maxZ() - b.minZ());
      double up = Math.min(wide * 0.75, 250);

      fly(game, world, -40, 40, 60, -75, 25);
      shoot(game, "2-main-street");
      fly(game, world, midX, up, midZ, -90, 90);
      shoot(game, "3-from-above");
      fly(game, world, b.minX() - 40, up * 0.6, b.minZ() - 40, -45, 35);
      shoot(game, "4-corner");

      double slowest = 0;
      for (int i = 0; i <= 40; i++) {
        fly(game, world, b.minX() + (b.maxX() - b.minX()) * i / 40.0, 60, midZ, -90, 20);
        slowest =
            Math.max(
                slowest,
                world.getServer().computeOnServer(s -> s.getAverageTickTimeNanos() / 1e6));
      }
      CodeCityMod.LOG.info("LOOK slowest average tick while flying: {} ms", slowest);

      world.getServer().runOnServer(s -> CityTravel.goHome(player(s)));
      world.getServer().waitFor(s -> !inCity(s));
      world.getServer().runOnServer(s -> CityTravel.visit(player(s), repo));
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      save = world.getWorldSave();
    }
    reopen(save);
  }

  /** A player who quits in a city must come back to it. */
  private static void reopen(TestWorldSave save) {
    try (TestSingleplayerContext again = save.open()) {
      boolean back = again.getServer().computeOnServer(LookAround::inCity);
      if (!back) throw new AssertionError("Quit in a city, came back somewhere else");
      again.getServer().runOnServer(s -> CityTravel.goHome(player(s)));
      again.getServer().waitFor(s -> !inCity(s));
      CodeCityMod.LOG.info("LOOK quit in a city, came back to it, and still got home");
    }
  }

  private static void fly(
      ClientGameTestContext game,
      TestSingleplayerContext world,
      double x,
      double y,
      double z,
      float yaw,
      float pitch) {
    world
        .getServer()
        .runOnServer(
            s -> {
              ServerPlayer p = player(s);
              p.setGameMode(GameType.SPECTATOR);
              p.teleportTo(p.level(), x, y, z, Set.of(), yaw, pitch, true);
            });
    game.waitTicks(5);
  }

  private static int chunks(ClientGameTestContext game) {
    return game.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
  }

  private static void shoot(ClientGameTestContext game, String name) {
    // Fabric's own wait never ends in a city, so this goes by when nothing more arrives.
    int before = -1;
    for (int now = chunks(game); now != before; now = chunks(game)) {
      before = now;
      game.waitTicks(100);
    }
    game.takeScreenshot(TestScreenshotOptions.of("look-" + name).withSize(1600, 1000));
  }
}
