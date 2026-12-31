package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The tests run in a CodeCity world, as its lobby and cities would on a server. */
@Mixin(GameTestServer.class)
abstract class GameTestServerMixin {
  @ModifyExpressionValue(
      method = "lambda$create$1",
      at =
          @At(
              value = "FIELD",
              target =
                  "Lnet/minecraft/world/level/levelgen/presets/WorldPresets;FLAT_ALL_DIMENSIONS:Lnet/minecraft/resources/ResourceKey;"))
  private static ResourceKey<WorldPreset> codecity$world(ResourceKey<WorldPreset> flat) {
    return ResourceKey.create(Registries.WORLD_PRESET, Identifier.fromNamespaceAndPath("codecity", "codecity"));
  }

  /** The game's own test runner starts everyone where the tests stand, which isn't the lobby. */
  @WrapWithCondition(
      method = "startTests",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/server/level/ServerLevel;setRespawnData("
                      + "Lnet/minecraft/world/level/storage/LevelData$RespawnData;)V"))
  private boolean codecity$startsInTheLobby(ServerLevel level, LevelData.RespawnData start) {
    return false;
  }
}
