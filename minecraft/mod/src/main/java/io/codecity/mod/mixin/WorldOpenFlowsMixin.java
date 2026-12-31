package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;
import io.codecity.mod.CityWorlds;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.server.WorldStem;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The lobby alone is no reason for the warning about experimental worlds. Any other world keeps it. */
@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
  @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
  private static boolean codecity$make(
      boolean skip, @Local(argsOnly = true) CreateWorldScreen screen) {
    var world = screen.getUiState().getSettings();
    return skip
        || codecity$isOnlyOurs(
            world.selectedDimensions(), world.dataConfiguration().enabledFeatures());
  }

  @ModifyExpressionValue(
      method = "openWorldCheckWorldStemCompatibility",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()"
                      + "Lcom/mojang/serialization/Lifecycle;"))
  private Lifecycle codecity$open(
      Lifecycle known, @Local(argsOnly = true) WorldStem stem) {
    var world = stem.worldDataAndGenSettings();
    boolean ours =
        codecity$isOnlyOurs(world.genSettings().dimensions(), world.data().enabledFeatures());
    return ours ? Lifecycle.stable() : known;
  }

  /** Not with one of Minecraft's own experiments turned on, which it should still warn about. */
  private static boolean codecity$isOnlyOurs(WorldDimensions places, FeatureFlagSet on) {
    return CityWorlds.isOurs(places) && !FeatureFlags.isExperimental(on);
  }
}
