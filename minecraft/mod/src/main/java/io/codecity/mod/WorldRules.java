package io.codecity.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData.RespawnData;

/** How a new CodeCity world is set up. Only once, so whoever has it can change any of it. */
final class WorldRules {
  private WorldRules() {}

  static void started(MinecraftServer server) {
    var lobby = CityWorlds.home(server);
    if (!CityWorlds.isLobby(lobby) || lobby.getGameTime() > 0) return;
    CityTravel.Arrival start = CityTravel.arrival(lobby);
    server.setRespawnData(
        RespawnData.of(lobby.dimension(), BlockPos.containing(start.at()), start.yaw(), 0));
    GameRules rules = server.getGameRules();
    rules.set(GameRules.RESPAWN_RADIUS, 0, server);
    rules.set(GameRules.ADVANCE_WEATHER, false, server);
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
