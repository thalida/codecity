package io.codecity.mod;

import com.mojang.serialization.Codec;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyDay;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData.RespawnData;

/**
 * How a CodeCity world is set up. Each thing is only set once, and again when its setting changes,
 * so whatever someone changes with a command stays.
 */
final class WorldRules {
  /** How long a day in Minecraft takes. */
  private static final double USUAL_MINUTES = 20;

  /** What each setting was when a place last went by it. */
  private static final AttachmentType<Map<String, String>> SET =
      AttachmentRegistry.createPersistent(
          CodeCityMod.id("set"), Codec.unboundedMap(Codec.STRING, Codec.STRING));

  private WorldRules() {}

  /** Loads this class, so what it keeps on places is known before any of them opens. */
  static void register() {}

  /** Sets something in a place, unless that was done already and its setting is still the same. */
  static void once(ServerLevel place, String what, Object setting, Runnable sets) {
    Map<String, String> all = new HashMap<>(place.getAttachedOrElse(SET, Map.of()));
    String now = setting.toString();
    if (now.equals(all.put(what, now))) return;
    sets.run();
    place.setAttached(SET, Map.copyOf(all));
  }

  static void started(MinecraftServer server) {
    var lobby = CityWorlds.home(server);
    if (!CityWorlds.isLobby(lobby)) return;
    GameRules rules = server.getGameRules();
    // CodeCity's settings say how often it rains.
    once(lobby, "weather", true, () -> rules.set(GameRules.ADVANCE_WEATHER, true, server));
    SkyDay day = SettingsLoader.skyDay();
    once(lobby, "day", day.changes() ? day.minutes() : "night", () -> turn(server, day));
    boolean hurt = SettingsLoader.peopleGetHurt();
    once(
        lobby, "hurt", hurt,
        () -> {
          for (var rule :
              List.of(
                  GameRules.FALL_DAMAGE, GameRules.DROWNING_DAMAGE, GameRules.FIRE_DAMAGE,
                  GameRules.FREEZE_DAMAGE)) rules.set(rule, hurt, server);
        });
    if (lobby.getGameTime() > 0) return;
    CityTravel.Arrival start = CityTravel.arrival(lobby);
    server.setRespawnData(
        RespawnData.of(lobby.dimension(), BlockPos.containing(start.at()), start.yaw(), 0));
    rules.set(GameRules.RESPAWN_RADIUS, 0, server);
    // What drops in a city is lost once it's built again.
    rules.set(GameRules.KEEP_INVENTORY, true, server);
    // The few creatures that don't go by what lives in a place.
    rules.set(GameRules.SPAWN_PHANTOMS, false, server);
    rules.set(GameRules.SPAWN_PATROLS, false, server);
    rules.set(GameRules.SPAWN_WANDERING_TRADERS, false, server);
    rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0, server);
    rules.set(GameRules.SPREAD_VINES, false, server);
  }

  private static void turn(MinecraftServer server, SkyDay day) {
    var clock =
        server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CityWorlds.CLOCK);
    var clocks = server.clockManager();
    clocks.setPaused(clock, !day.changes());
    clocks.setRate(clock, (float) (USUAL_MINUTES / day.minutes()));
    if (!day.changes()) clocks.setTotalTicks(clock, Math.round(SkyDay.MIDNIGHT * CityWorlds.DAY));
  }
}
