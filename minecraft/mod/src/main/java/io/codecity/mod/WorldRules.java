package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData.RespawnData;

/** How a CodeCity world is set up. Most of it only once, so whoever has it can change that. */
final class WorldRules {
  /** How long a day in Minecraft takes. */
  private static final double USUAL_MINUTES = 20;

  private WorldRules() {}

  static void started(MinecraftServer server) {
    var lobby = CityWorlds.home(server);
    if (!CityWorlds.isLobby(lobby)) return;
    GameRules rules = server.getGameRules();
    // CodeCity's settings say how often it rains.
    rules.set(GameRules.ADVANCE_WEATHER, true, server);
    var clocks = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
    server.clockManager().setRate(
        clocks.getOrThrow(CityWorlds.CLOCK),
        (float) (USUAL_MINUTES / SettingsLoader.skyDay().minutes()));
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
}
