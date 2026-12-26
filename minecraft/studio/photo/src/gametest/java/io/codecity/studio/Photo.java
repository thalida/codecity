package io.codecity.studio;
import java.nio.file.*;import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
/** Builds saved block lists in the real game and photographs them. Job lines: cmd TEXT | build FILE X Z | serve DIR (y 1 is the first block above ground) */
public final class Photo implements FabricClientGameTest { static double lastX = 1e9;
  static final int G = -61;
  static void run(MinecraftServer s, String c) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c); }
  /** When a call for photos came in, from its file name: HOUSE-TIME-CALL-NUMBER.req. A call's own photos stay together. */
  static String asked(Path r) { String[] n = r.getFileName().toString().split("-"); return n[n.length - 3].substring(0, 10) + n[n.length - 2]; }

  static void shoot(ClientGameTestContext game, TestServerContext server, TestSingleplayerContext world, String id, double[] v, Path out) {
    double dx = v[3] - v[0], dy = v[4] - v[1], dz = v[5] - v[2]; double yaw = Math.toDegrees(Math.atan2(-dx, dz)), pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
    game.runOnClient(mc -> mc.options.fov().set((int) Math.round(v[6])));
    server.runOnServer(s -> run(s, String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.3f %.3f", v[0], v[1] + G - 1.62, v[2], yaw, pitch)));
    boolean near = Math.abs(v[0] - lastX) < 150; lastX = v[0]; game.waitTicks(near ? 24 : 140);
    game.takeScreenshot(TestScreenshotOptions.of(id).disableCounterPrefix().withSize(1100, 895).withDestinationDir(out));
  }
  @Override public void runTest(ClientGameTestContext game) {
    try {
      List<String> jobs = Files.readAllLines(Path.of(System.getProperty("photo.jobs")));
      Path out = Path.of(jobs.getFirst());
      game.runOnClient(mc -> { mc.options.renderDistance().set(16); mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED); mc.gui.hud.toggle(); });
      try (TestSingleplayerContext world = game.worldBuilder().create()) {
        var server = world.getServer();
        server.runOnServer(s -> { for (String c : new String[] {"gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:random_tick_speed 0", "difficulty peaceful", "gamerule minecraft:spawn_monsters false", "gamerule minecraft:spawn_patrols false", "gamerule minecraft:spawn_phantoms false", "gamerule minecraft:spawn_wandering_traders false", "gamerule minecraft:spawn_wardens false", "gamerule minecraft:raids false", "gamerule minecraft:spawner_blocks_work false", "gamerule minecraft:fire_spread_radius_around_player 0", "gamerule minecraft:block_drops false", "weather clear", "time set 3000", "kill @e[type=!player]"}) run(s, c);
          s.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SPECTATOR); });
        System.out.println("PHOTO rules " + server.computeOnServer(s -> { var r = s.overworld().getGameRules(); StringBuilder b = new StringBuilder(s.overworld().getDifficulty() + " "); r.availableRules().filter(x -> x.toString().matches(".*(spawn_|raids|advance_|random_tick).*")).forEach(x -> b.append(x).append('=').append(r.getAsString(x)).append(' ')); return b.toString(); }));
        for (String j : jobs.subList(1, jobs.size())) {
          String[] a = j.split(" ");
          if (a[0].equals("cmd")) { server.runOnServer(s -> run(s, j.substring(4))); }
          else if (a[0].equals("build")) {
            List<String> l = Files.readAllLines(Path.of(a[1])); int X = Integer.parseInt(a[2]), Z = Integer.parseInt(a[3]);
            server.runOnServer(s -> run(s, "tp @a " + X + " 0 " + (Z + 30))); game.waitTicks(60);
            int made = server.computeOnServer(s -> { for (int pass = 0; pass < 2; pass++) for (String q : l.subList(1, l.size())) { String[] p = q.split(" ", 4);
                boolean joins = p[3].matches(".*(_fence|_wall|_pane|_bars|_stairs)(\\[.*)?"); if (pass == 1 && !joins) continue;
                String at = (X + Integer.parseInt(p[0])) + " " + (G + Integer.parseInt(p[1])) + " " + (Z + Integer.parseInt(p[2]));
                if (pass == 1) run(s, "setblock " + at + " air strict"); run(s, "setblock " + at + " " + p[3] + (pass == 0 ? " strict" : " replace")); }
              int n = 0; for (String q : l.subList(1, l.size())) { String[] p = q.split(" ", 4); var st = s.overworld().getBlockState(new net.minecraft.core.BlockPos(X + Integer.parseInt(p[0]), G + Integer.parseInt(p[1]), Z + Integer.parseInt(p[2])));
                String want = p[3].replace("minecraft:", "").replaceAll("\\[.*", ""); if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().equals(want)) n++; else System.out.println("PHOTO missing " + q); } return n; });
            System.out.println("PHOTO built " + a[1] + " " + made + " of " + (l.size() - 1));
          } else if (a[0].equals("serve")) { // serve DIR : keeps the game open and takes every photo asked for in DIR/*.req until DIR/stop exists
            Path dir = Path.of(a[1]); System.out.println("PHOTO serving");
            while (!Files.exists(dir.resolve("stop"))) {
              List<Path> q; try (var f = Files.list(dir)) { q = f.filter(x -> x.toString().endsWith(".req")).sorted(Comparator.comparing(Photo::asked)).toList(); }
              if (q.isEmpty()) { game.waitTicks(4); continue; }
              for (Path r : q) { if (!asked(r).equals(asked(q.get(0)))) break; // the oldest call only, so nobody waits behind newer ones
                if (!Files.exists(r)) continue; String[] b = Files.readString(r).trim().split(" ");
                server.runOnServer(s -> run(s, "time set " + b[0])); double[] v = new double[7]; for (int i = 0; i < 7; i++) v[i] = Double.parseDouble(b[i + 2]);
                shoot(game, server, world, b[1], v, out); Files.deleteIfExists(r); }
            }
          }
        }
        System.out.println("PHOTO living things other than me: " + server.computeOnServer(s -> { int n = 0; for (var e : s.overworld().getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) { n++; System.out.println("PHOTO found " + e); } return n; }));
      }
    } catch (java.io.IOException e) { throw new RuntimeException(e); }
  }
}
