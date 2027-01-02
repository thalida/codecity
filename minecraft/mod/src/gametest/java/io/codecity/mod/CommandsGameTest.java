package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/** Commands that work in a normal world work in CodeCity's too, and what they set stays. */
public class CommandsGameTest {
  /** Commands that change only what is put back below, a few for everything they can do. */
  private static final List<String> ALL =
      List.of(
          "time set day", "time set noon", "time set night", "time set midnight", "time set 1000",
          "time add 100", "time query time", "time pause", "time resume", "time rate 3",
          "weather rain", "weather thunder 60s", "weather clear", "gamemode creative",
          "gamemode survival", "gamemode adventure", "gamemode spectator", "gamemode survival",
          "gamerule keep_inventory", "gamerule fall_damage true", "gamerule spawn_mobs",
          "difficulty hard", "difficulty", "tp @s ~ ~5 ~", "teleport @s ~ ~-5 ~", "rotate @s 90 0",
          "spawnpoint", "setworldspawn", "summon minecraft:cow", "summon minecraft:zombie",
          "summon minecraft:lightning_bolt ~20 ~ ~", "data get entity @s Pos",
          "kill @e[type=minecraft:cow,distance=..8]", "kill @e[type=minecraft:zombie,distance=..8]",
          "give @s minecraft:stone 3", "item replace entity @s weapon.offhand with minecraft:torch",
          "enchant @s minecraft:unbreaking", "clear @s minecraft:stone",
          "effect give @s minecraft:speed 5", "effect give @s minecraft:poison 5",
          "effect clear @s", "damage @s 1", "damage @s 1 minecraft:fall", "experience add @s 5",
          "xp query @s points", "attribute @s minecraft:max_health get", "tag @s add seen",
          "tag @s remove seen", "setblock ~ ~6 ~ minecraft:stone",
          "fill ~ ~6 ~ ~2 ~7 ~2 minecraft:glass", "clone ~ ~6 ~ ~2 ~7 ~2 ~ ~9 ~",
          "fill ~ ~6 ~ ~2 ~11 ~2 minecraft:air", "fillbiome ~ ~ ~ ~4 ~4 ~4 minecraft:plains",
          "place feature minecraft:oak ~ ~6 ~", "particle minecraft:flame ~ ~1 ~",
          "playsound minecraft:block.bell.use master @s", "stopsound @s", "title @s title \"Hi\"",
          "tellraw @s \"Hi\"", "say hi", "me waves", "msg @s hi", "list", "help", "seed",
          "forceload add ~ ~", "forceload remove ~ ~", "worldborder get", "worldborder set 900",
          "scoreboard objectives add codecity dummy", "scoreboard objectives remove codecity",
          "team add codecity", "team remove codecity", "bossbar add codecity:a \"A\"",
          "bossbar remove codecity:a", "random value 1..6", "recipe give @s *", "recipe take @s *",
          "advancement grant @s everything", "advancement revoke @s everything",
          "loot give @s loot minecraft:chests/igloo_chest", "spreadplayers ~ ~ 1 8 false @s",
          "execute in minecraft:overworld run seed", "execute as @s at @s run data get entity @s Pos",
          "tick query", "schedule clear codecity:none", "locate biome minecraft:plains",
          "locate structure minecraft:village_plains", "datapack list", "waypoint list");

  private static MinecraftServer server(GameTestHelper helper) {
    return helper.getLevel().getServer();
  }

  private static void check(boolean ok, String otherwise) {
    if (!ok) throw new IllegalStateException(otherwise);
  }

  private static CommandSourceStack typed(TestPlayer player) {
    return player.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS);
  }

  /** @return why it didn't work, or nothing if it did */
  private static String run(TestPlayer player, String command) {
    boolean[] worked = {false};
    player.told.clear();
    player.level().getServer().getCommands()
        .performPrefixedCommand(
            typed(player).withCallback((success, result) -> worked[0] |= success), command);
    return worked[0] ? "" : player.told.isEmpty() ? "nothing said" : player.told.getFirst();
  }

  private static void works(TestPlayer player, String command) {
    String why = run(player, command);
    check(why.isEmpty(), "/" + command + ": " + why);
  }

  private static Map<String, String> runAll(TestPlayer player) {
    MinecraftServer server = player.level().getServer();
    var rules = server.getGameRules().copy(server.getWorldData().enabledFeatures());
    var spawn = server.getRespawnData();
    var difficulty = server.getWorldData().getDifficulty();
    var clock = server.clockManager();
    Map<String, String> failed = new TreeMap<>();
    player.hasLoaded();
    for (String command : ALL) {
      String why = run(player, command);
      if (!why.isEmpty()) failed.put(command, why);
      player.setHealth(player.getMaxHealth());
      player.setInvulnerableTime(0);
    }
    server.getGameRules().setAll(rules, server);
    server.setRespawnData(spawn);
    server.setDifficulty(difficulty, true);
    for (var c : server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).listElements().toList()) {
      clock.setPaused(c, false);
      clock.setRate(
          c,
          c.is(CityWorlds.CLOCK) ? (float) (20 / SettingsLoader.skyDay().minutes()) : 1);
    }
    return failed;
  }

  // On its own, as what it sets is for the whole game and other tests measure that.
  @GameTest(environment = "codecity-test:commands", maxTicks = 40_000)
  public void commandsWorkAsInAnyOtherWorld(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    TestPlayer usual = TestPlayer.join(server(helper));
    player.visit("test/commands" + Long.toString(System.nanoTime(), 36));
    ServerLevel normal = server(helper).overworld();
    Map<String, String> lobby = new TreeMap<>();
    helper
        .startSequence()
        .thenWaitUntil(
            () -> {
              boolean there = usual.level().isLoaded(usual.blockPosition().offset(16, 0, 16));
              helper.assertTrue(there, "The lobby isn't there yet");
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              lobby.putAll(runAll(usual));
              int y = normal.getHeight(Heightmap.Types.WORLD_SURFACE, 0, 0);
              usual.teleportTo(normal, 0.5, y + 1, 0.5, Set.of(), 0, 0, true);
              usual.hasChangedDimension();
            })
        .thenWaitUntil(
            () -> {
              boolean there = normal.isLoaded(usual.blockPosition().offset(16, 0, 16));
              helper.assertTrue(there, "The normal world isn't there yet");
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    CityWorlds.isCity(player.level().dimension()), "Not in a city"))
        .thenIdle(3)
        .thenExecute(
            () -> {
              var anywhere = runAll(usual);
              var city = runAll(player);
              List<String> differ = new ArrayList<>();
              for (String command : ALL) {
                String there = anywhere.getOrDefault(command, "");
                for (var ours : Map.of("lobby", lobby, "city", city).entrySet()) {
                  String here = ours.getValue().getOrDefault(command, "");
                  if (!here.isEmpty() && !here.equals(there))
                    differ.add(ours.getKey() + " /" + command + ": '" + here + "', not '" + there + "'");
                }
              }
              System.out.println("COMMANDS anywhere " + anywhere);
              differ.forEach(d -> System.out.println("COMMANDS differ " + d));
              // No plains or villages are there to find, and the lobby's tree would stand in the dome.
              differ.removeIf(d -> d.contains("/locate ") || d.startsWith("lobby /place feature"));
              check(differ.isEmpty(), String.join("; ", differ));
              player.leave();
              usual.leave();
            })
        .thenSucceed();
  }

  /** CodeCity's own rules are only for who didn't ask for something else. */
  @GameTest(environment = "codecity-test:kept_commands", maxTicks = 40_000)
  public void whatACommandSetsStays(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    TestPlayer player = TestPlayer.join(server);
    String repo = "test/stays" + Long.toString(System.nanoTime(), 36);
    player.setGameMode(GameType.SURVIVAL);
    helper
        .startSequence()
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(player.gameMode() == GameType.ADVENTURE, "In " + player.gameMode());
              works(player, "gamemode survival");
              player.visit(repo);
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    CityWorlds.isCity(player.level().dimension())
                        && player.level().getWorldBorder().getSize() < 10_000,
                    "Not in a city"))
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(player.gameMode() == GameType.SURVIVAL, "In " + player.gameMode());
              player.hasLoaded();
              player.setInvulnerableTime(0);
              var fall = player.damageSources().fall();
              check(!player.hurtServer(player.level(), fall, 1), "Falling hurts");
              float whole = player.getHealth();
              works(player, "damage @s 2");
              check(player.getHealth() < whole, "/damage did nothing");
              var rules = server.getGameRules();
              works(player, "gamerule fall_damage true");
              works(player, "gamerule advance_weather false");
              works(player, "time rate 7");
              works(player, "worldborder set 1234");
              WorldRules.started(server);
              var clock =
                  server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK)
                      .getOrThrow(CityWorlds.CLOCK);
              check(server.clockManager().getInstance(clock).rate() == 7, "The time's rate is lost");
              check(!rules.get(GameRules.ADVANCE_WEATHER), "The weather's rule is lost");
              check(rules.get(GameRules.FALL_DAMAGE), "The rule for falling is lost");
              // More than before, as Minecraft ignores anything less for a moment.
              check(player.hurtServer(player.level(), fall, 3), "Falling still does nothing");
              works(player, "time set noon");
              double turn =
                  server.clockManager().getInstance(clock).totalTicks() % CityWorlds.DAY
                      / (double) CityWorlds.DAY;
              check(Math.abs(turn - SkyDay.NOON) < 0.01, "Noon is at " + turn);
              server.clockManager()
                  .setRate(clock, (float) (20 / SettingsLoader.skyDay().minutes()));
              rules.set(GameRules.FALL_DAMAGE, false, server);
              rules.set(GameRules.ADVANCE_WEATHER, true, server);
              CityTravel.joined(player);
            })
        .thenIdle(40)
        .thenExecute(
            () -> {
              check(player.gameMode() == GameType.SURVIVAL, "Back in " + player.gameMode());
              double wide = player.level().getWorldBorder().getSize();
              check(wide == 1234, "The border is lost: " + wide);
              player.leave();
            })
        .thenSucceed();
  }
}
