package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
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
}
