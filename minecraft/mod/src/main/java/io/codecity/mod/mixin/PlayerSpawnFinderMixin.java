package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.codecity.mod.CityWorlds;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Starts people inside the lobby. The game looks for open sky, which is on top of the room, unless
 * they only watch, when it starts them exactly where the world says.
 */
@Mixin(PlayerSpawnFinder.class)
abstract class PlayerSpawnFinderMixin {
  @ModifyExpressionValue(
      method = "findSpawn",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/level/storage/WorldData;"
                      + "getGameType()Lnet/minecraft/world/level/GameType;",
              ordinal = 0))
  private static GameType codecity$underARoof(
      GameType picked, @Local(argsOnly = true) ServerLevel level) {
    return CityWorlds.isLobby(level) ? GameType.SPECTATOR : picked;
  }
}
